package com.election.system.controller;

import com.election.system.dto.ResultDtos.ElectionAnalyticsDto;
import com.election.system.dto.ResultDtos.ElectionResultDto;
import com.election.system.security.CustomUserDetails;
import com.election.system.service.ReportService;
import com.election.system.service.ResultService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/results")
public class ResultController {

    private final ResultService resultService;
    private final ReportService reportService;

    public ResultController(ResultService resultService, ReportService reportService) {
        this.resultService = resultService;
        this.reportService = reportService;
    }

    @GetMapping("/{electionId}")
    public ResponseEntity<ElectionResultDto> getResult(
            @PathVariable Long electionId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        boolean isAdmin = hasAdminRole(principal);
        return ResponseEntity.ok(resultService.getElectionResult(electionId, isAdmin));
    }

    @GetMapping("/{electionId}/analytics")
    public ResponseEntity<ElectionAnalyticsDto> getAnalytics(
            @PathVariable Long electionId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        boolean isAdmin = hasAdminRole(principal);
        return ResponseEntity.ok(resultService.getElectionAnalytics(electionId, isAdmin));
    }

    @GetMapping("/{electionId}/export/csv")
    public ResponseEntity<String> exportCsv(
            @PathVariable Long electionId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        boolean isAdmin = hasAdminRole(principal);
        String csv = reportService.exportElectionResultCsv(electionId, isAdmin);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"election-" + electionId + "-results.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    private boolean hasAdminRole(CustomUserDetails principal) {
        return principal != null && principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
