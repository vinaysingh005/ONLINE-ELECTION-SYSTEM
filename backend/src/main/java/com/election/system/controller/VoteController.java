package com.election.system.controller;

import com.election.system.dto.VoteDtos.*;
import com.election.system.security.CustomUserDetails;
import com.election.system.service.VotingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/votes")
@PreAuthorize("hasRole('VOTER')")
public class VoteController {

    private final VotingService votingService;

    public VoteController(VotingService votingService) {
        this.votingService = votingService;
    }

    @GetMapping("/eligibility")
    public ResponseEntity<List<VoterElectionEligibilityDto>> getEligibility(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(votingService.getEligibleElections(principal.getId()));
    }

    @PostMapping("/cast")
    public ResponseEntity<VoteReceiptDto> castVote(
            @Valid @RequestBody CastVoteRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(votingService.castVote(principal.getId(), request));
    }

    @GetMapping("/status")
    public ResponseEntity<List<VoteParticipationStatusDto>> getStatus(
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(votingService.getVoterParticipationStatus(principal.getId()));
    }
}
