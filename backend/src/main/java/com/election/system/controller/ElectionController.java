package com.election.system.controller;

import com.election.system.dto.ElectionDtos.*;
import com.election.system.entity.enums.ElectionStatus;
import com.election.system.security.CustomUserDetails;
import com.election.system.service.ElectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/elections")
public class ElectionController {

    private final ElectionService electionService;

    public ElectionController(ElectionService electionService) {
        this.electionService = electionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> createElection(
            @Valid @RequestBody ElectionRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(electionService.createElection(request, principal.getId()));
    }

    @GetMapping
    public ResponseEntity<List<ElectionDto>> listElections(@AuthenticationPrincipal CustomUserDetails principal) {
        boolean isAdmin = hasAdminRole(principal);
        return ResponseEntity.ok(electionService.listElections(isAdmin));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ElectionDto> getElection(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        boolean isAdmin = hasAdminRole(principal);
        return ResponseEntity.ok(electionService.getElectionDetails(id, isAdmin));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> updateElection(
            @PathVariable Long id,
            @Valid @RequestBody ElectionRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.updateElection(id, request, principal.getId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteElection(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        electionService.deleteDraftElection(id, principal.getId());
        return ResponseEntity.ok(Map.of("message", "Draft election deleted successfully."));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> publishElection(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.publishElection(id, principal.getId()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> updateStatus(
            @PathVariable Long id,
            @RequestParam ElectionStatus status,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.updateElectionStatus(id, status, principal.getId()));
    }

    @PostMapping("/{id}/publish-results")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> publishResults(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean publish,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.setPublishResults(id, publish, principal.getId()));
    }

    @PostMapping("/{id}/candidates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> assignCandidate(
            @PathVariable Long id,
            @Valid @RequestBody AssignCandidateRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.assignCandidate(id, request, principal.getId()));
    }

    @DeleteMapping("/{id}/candidates/{candidateId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ElectionDto> removeCandidate(
            @PathVariable Long id,
            @PathVariable Long candidateId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(electionService.removeCandidate(id, candidateId, principal.getId()));
    }

    private boolean hasAdminRole(CustomUserDetails principal) {
        return principal != null && principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
