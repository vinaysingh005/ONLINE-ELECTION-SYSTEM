package com.election.system.controller;

import com.election.system.dto.AdminDtos.AuditLogDto;
import com.election.system.dto.AdminDtos.DashboardStatsDto;
import com.election.system.dto.ElectionDtos.ElectionDto;
import com.election.system.dto.VoterDtos.*;
import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.security.CustomUserDetails;
import com.election.system.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminDashboardService dashboardService;
    private final VoterService voterService;
    private final ElectionService electionService;
    private final AuditLogService auditLogService;
    private final ReportService reportService;

    public AdminController(
            AdminDashboardService dashboardService,
            VoterService voterService,
            ElectionService electionService,
            AuditLogService auditLogService,
            ReportService reportService
    ) {
        this.dashboardService = dashboardService;
        this.voterService = voterService;
        this.electionService = electionService;
        this.auditLogService = auditLogService;
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardStatsDto> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboardStats());
    }

    @GetMapping("/elections")
    public ResponseEntity<List<ElectionDto>> getAllElections() {
        return ResponseEntity.ok(electionService.listElections(true));
    }

    @GetMapping("/voters")
    public ResponseEntity<Page<VoterDto>> getVoters(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) EligibilityStatus eligibility,
            @RequestParam(required = false) AccountStatus accountStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(voterService.searchVoters(
                search, eligibility, accountStatus, PageRequest.of(page, Math.min(size, 100))
        ));
    }

    @GetMapping("/voters/{id}")
    public ResponseEntity<VoterDto> getVoter(@PathVariable Long id) {
        return ResponseEntity.ok(voterService.getVoter(id));
    }

    @PatchMapping("/voters/{id}/eligibility")
    public ResponseEntity<VoterDto> verifyVoterEligibility(
            @PathVariable Long id,
            @Valid @RequestBody VerifyEligibilityRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(voterService.verifyEligibility(id, request, principal.getId()));
    }

    @PatchMapping("/voters/{id}/status")
    public ResponseEntity<VoterDto> updateVoterAccountStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAccountStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(voterService.updateAccountStatus(id, request, principal.getId()));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogDto>> getAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(auditLogService.searchLogs(action, search, PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/reports/voters/csv")
    public ResponseEntity<String> exportVotersCsv() {
        return csvResponse("voters-report.csv", reportService.exportVotersCsv());
    }

    @GetMapping("/reports/candidates/csv")
    public ResponseEntity<String> exportCandidatesCsv() {
        return csvResponse("candidates-report.csv", reportService.exportCandidatesCsv());
    }

    @GetMapping("/reports/elections/csv")
    public ResponseEntity<String> exportElectionsCsv() {
        return csvResponse("elections-report.csv", reportService.exportElectionsCsv());
    }

    private ResponseEntity<String> csvResponse(String filename, String csv) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
