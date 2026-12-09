package com.election.system.dto;

import com.election.system.entity.enums.ElectionStatus;
import com.election.system.entity.enums.NotificationType;

import java.time.Instant;
import java.util.List;

public class AdminDtos {

    public record ElectionParticipationSummaryDto(
            Long electionId,
            String title,
            ElectionStatus status,
            long candidateCount,
            long votesCast,
            long eligibleVoters,
            double turnoutPercentage
    ) {}

    public record AuditLogDto(
            Long id,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            String details,
            String ipAddress,
            Instant createdAt
    ) {}

    public record DashboardStatsDto(
            long totalRegisteredVoters,
            long verifiedVoters,
            long pendingVoters,
            long totalElections,
            long activeElections,
            long upcomingElections,
            long completedElections,
            long draftElections,
            long totalCandidates,
            long totalVotesCast,
            double overallTurnoutPercentage,
            List<ElectionParticipationSummaryDto> electionSummaries,
            List<AuditLogDto> recentActivities
    ) {}

    public record NotificationDto(
            Long id,
            String title,
            String message,
            NotificationType type,
            boolean read,
            Instant createdAt
    ) {}

    public record PublicOverviewDto(
            long verifiedVotersCount,
            long activeElectionsCount,
            long totalElectionsCount,
            long totalCandidatesCount,
            List<ElectionDtos.ElectionDto> featuredElections
    ) {}
}
