package com.election.system.dto;

import com.election.system.entity.enums.ElectionStatus;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDateTime;

public class VoteDtos {

    public record CastVoteRequest(
            @NotNull(message = "Election ID is required")
            Long electionId,

            @NotNull(message = "Candidate ID is required")
            Long candidateId
    ) {}

    public record VoteReceiptDto(
            Long electionId,
            String electionTitle,
            String receiptCode,
            Instant votedAt,
            String notice
    ) {}

    public record VoterElectionEligibilityDto(
            Long electionId,
            String title,
            String description,
            String electionType,
            LocalDateTime startDate,
            LocalDateTime endDate,
            ElectionStatus status,
            boolean voterVerified,
            boolean eligible,
            boolean withinVotingWindow,
            boolean hasVoted,
            Instant votedAt,
            String receiptCode,
            long candidateCount
    ) {}

    public record VoteParticipationStatusDto(
            Long electionId,
            String electionTitle,
            ElectionStatus electionStatus,
            boolean hasVoted,
            Instant votedAt,
            String receiptCode
    ) {}
}
