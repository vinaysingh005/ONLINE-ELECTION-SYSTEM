package com.election.system.dto;

import com.election.system.entity.enums.ElectionStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public class ResultDtos {

    public record CandidateResultDto(
            Long candidateId,
            String fullName,
            String partyName,
            String photoUrl,
            Integer ballotNumber,
            String positionTitle,
            long voteCount,
            double percentage,
            boolean winner
    ) {}

    public record ElectionResultDto(
            Long electionId,
            String electionTitle,
            String electionType,
            ElectionStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            boolean publishResults,
            Instant resultsPublishedAt,
            long totalVotes,
            long eligibleVotersCount,
            double turnoutPercentage,
            boolean tie,
            List<String> winnerNames,
            List<CandidateResultDto> candidates
    ) {}

    public record TimelineBucketDto(
            String label,
            long votes
    ) {}

    public record ElectionAnalyticsDto(
            ElectionResultDto result,
            List<TimelineBucketDto> hourlyTimeline
    ) {}
}
