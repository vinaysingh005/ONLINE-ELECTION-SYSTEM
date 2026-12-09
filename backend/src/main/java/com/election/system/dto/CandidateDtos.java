package com.election.system.dto;

import com.election.system.entity.enums.CandidateStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public class CandidateDtos {

    public record CandidateRequest(
            @NotBlank(message = "Candidate full name is required")
            @Size(min = 2, max = 120)
            String fullName,

            @NotBlank(message = "Party or group name is required")
            @Size(min = 2, max = 120)
            String partyName,

            @Size(max = 3000)
            String biography,

            @Size(max = 5000)
            String manifesto,

            @Size(max = 500)
            String photoUrl,

            CandidateStatus status
    ) {}

    public record CandidateAssignmentSummary(
            Long electionId,
            String electionTitle,
            Integer ballotNumber,
            String positionTitle
    ) {}

    public record CandidateDto(
            Long id,
            String fullName,
            String partyName,
            String biography,
            String manifesto,
            String photoUrl,
            CandidateStatus status,
            Instant createdAt,
            Instant updatedAt,
            List<CandidateAssignmentSummary> elections
    ) {}
}
