package com.election.system.controller;

import com.election.system.dto.CandidateDtos.CandidateDto;
import com.election.system.dto.CandidateDtos.CandidateRequest;
import com.election.system.security.CustomUserDetails;
import com.election.system.service.CandidateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CandidateDto> createCandidate(
            @Valid @RequestBody CandidateRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(candidateService.createCandidate(request, principal.getId()));
    }

    @GetMapping
    public ResponseEntity<List<CandidateDto>> listCandidates() {
        return ResponseEntity.ok(candidateService.listCandidates());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CandidateDto> getCandidate(@PathVariable Long id) {
        return ResponseEntity.ok(candidateService.getCandidate(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CandidateDto> updateCandidate(
            @PathVariable Long id,
            @Valid @RequestBody CandidateRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(candidateService.updateCandidate(id, request, principal.getId()));
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CandidateDto> uploadPhoto(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(candidateService.uploadPhoto(id, file, principal.getId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteCandidate(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        candidateService.deleteCandidate(id, principal.getId());
        return ResponseEntity.ok(Map.of("message", "Candidate deleted successfully."));
    }
}
