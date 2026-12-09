package com.election.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ElectionSystemIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void fullEndToEndWorkflow_adminAndVoterFlows() throws Exception {
        // 1. Public overview accessible without auth
        mockMvc.perform(get("/api/public/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElectionsCount").isNumber());

        // 2. Register a new voter
        String registerJson = """
                {
                  "fullName": "Integration Test Voter",
                  "email": "integration.voter@example.com",
                  "password": "ValidPassword123",
                  "dateOfBirth": "1998-06-15",
                  "nationalIdLast4": "9876",
                  "phone": "555-0144",
                  "address": "42 University Ave"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eligibilityStatus").value("PENDING"))
                .andReturn();

        // 3. Login as newly registered voter
        String voterToken = loginAndGetToken("integration.voter@example.com", "ValidPassword123");

        // 4. Voter cannot access admin dashboard (403 Forbidden)
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isForbidden());

        // 5. Login as seeded Admin
        String adminToken = loginAndGetToken("admin@election.local", "TestAdmin!2026");

        // 6. Admin views dashboard & verifies new voter
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegisteredVoters").isNumber());

        MvcResult votersSearch = mockMvc.perform(get("/api/admin/voters?search=integration.voter@example.com")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode votersPage = objectMapper.readTree(votersSearch.getResponse().getContentAsString());
        long voterId = votersPage.get("content").get(0).get("id").asLong();

        mockMvc.perform(patch("/api/admin/voters/" + voterId + "/eligibility")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eligibilityStatus\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligibilityStatus").value("VERIFIED"));

        // 7. Find active election and cast vote as verified voter
        MvcResult eligRes = mockMvc.perform(get("/api/votes/eligibility")
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode eligList = objectMapper.readTree(eligRes.getResponse().getContentAsString());
        long activeElectionId = -1;
        for (JsonNode item : eligList) {
            if ("ACTIVE".equals(item.get("status").asText())) {
                activeElectionId = item.get("electionId").asLong();
                break;
            }
        }

        MvcResult elecDetail = mockMvc.perform(get("/api/elections/" + activeElectionId)
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk())
                .andReturn();
        long candidateId = objectMapper.readTree(elecDetail.getResponse().getContentAsString())
                .get("candidates").get(0).get("candidateId").asLong();

        mockMvc.perform(post("/api/votes/cast")
                        .header("Authorization", "Bearer " + voterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"electionId\":" + activeElectionId + ",\"candidateId\":" + candidateId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptCode").isNotEmpty());

        // 8. Duplicate vote prevented (409 Conflict)
        mockMvc.perform(post("/api/votes/cast")
                        .header("Authorization", "Bearer " + voterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"electionId\":" + activeElectionId + ",\"candidateId\":" + candidateId + "}"))
                .andExpect(status().isConflict());

        // 9. Unpublished results blocked for voter (403 Forbidden)
        mockMvc.perform(get("/api/results/" + activeElectionId)
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isForbidden());

        // 10. Admin can create and delete a DRAFT election, but cannot delete an ACTIVE election
        String draftJson = """
                {
                  "title": "Temporary Draft Election",
                  "description": "Created during integration testing to verify draft deletion rules.",
                  "electionType": "GENERAL",
                  "startDate": "2027-01-10T09:00:00",
                  "endDate": "2027-01-15T18:00:00",
                  "status": "DRAFT"
                }
                """;
        MvcResult draftRes = mockMvc.perform(post("/api/elections")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(draftJson))
                .andExpect(status().isCreated())
                .andReturn();
        long draftId = objectMapper.readTree(draftRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/elections/" + draftId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/elections/" + activeElectionId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 11. Logout revokes JWT token
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
