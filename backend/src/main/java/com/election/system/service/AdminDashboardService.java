package com.election.system.service;

import com.election.system.dto.AdminDtos.*;
import com.election.system.dto.ElectionDtos.ElectionDto;
import com.election.system.entity.Election;
import com.election.system.entity.enums.ElectionStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminDashboardService {

    private final VoterRepository voterRepository;
    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final ElectionService electionService;
    private final AuditLogService auditLogService;

    public AdminDashboardService(
            VoterRepository voterRepository,
            ElectionRepository electionRepository,
            CandidateRepository candidateRepository,
            VoteRepository voteRepository,
            ElectionCandidateRepository electionCandidateRepository,
            ElectionService electionService,
            AuditLogService auditLogService
    ) {
        this.voterRepository = voterRepository;
        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
        this.electionCandidateRepository = electionCandidateRepository;
        this.electionService = electionService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public DashboardStatsDto getDashboardStats() {
        List<Election> elections = electionRepository.findAllByOrderByStartDateDesc()
                .stream()
                .map(electionService::syncStatusIfNeeded)
                .toList();

        long totalVoters = voterRepository.count();
        long verifiedVoters = voterRepository.countByEligibilityStatus(EligibilityStatus.VERIFIED);
        long pendingVoters = voterRepository.countByEligibilityStatus(EligibilityStatus.PENDING);

        long activeElections = elections.stream().filter(e -> e.getStatus() == ElectionStatus.ACTIVE).count();
        long upcomingElections = elections.stream().filter(e -> e.getStatus() == ElectionStatus.UPCOMING).count();
        long completedElections = elections.stream().filter(e -> e.getStatus() == ElectionStatus.COMPLETED).count();
        long draftElections = elections.stream().filter(e -> e.getStatus() == ElectionStatus.DRAFT).count();

        long totalCandidates = candidateRepository.count();
        long totalVotesCast = voteRepository.count();

        List<ElectionParticipationSummaryDto> summaries = elections.stream()
                .filter(e -> e.getStatus() != ElectionStatus.DRAFT)
                .map(e -> {
                    long votes = voteRepository.countByElectionId(e.getId());
                    long candidates = electionCandidateRepository.countByElectionIdAndStatus(
                            e.getId(), com.election.system.entity.enums.ElectionCandidateStatus.APPROVED);
                    double turnout = verifiedVoters > 0
                            ? Math.round((votes * 10000.0) / verifiedVoters) / 100.0
                            : 0.0;
                    return new ElectionParticipationSummaryDto(
                            e.getId(),
                            e.getTitle(),
                            e.getStatus(),
                            candidates,
                            votes,
                            verifiedVoters,
                            turnout
                    );
                })
                .toList();

        double overallTurnout = (!summaries.isEmpty() && verifiedVoters > 0)
                ? Math.round((summaries.stream().mapToDouble(ElectionParticipationSummaryDto::turnoutPercentage).average().orElse(0.0)) * 100.0) / 100.0
                : 0.0;

        return new DashboardStatsDto(
                totalVoters,
                verifiedVoters,
                pendingVoters,
                elections.size(),
                activeElections,
                upcomingElections,
                completedElections,
                draftElections,
                totalCandidates,
                totalVotesCast,
                overallTurnout,
                summaries,
                auditLogService.getRecentActivities()
        );
    }

    @Transactional
    public PublicOverviewDto getPublicOverview() {
        List<ElectionDto> featured = electionService.listElections(false);
        long verifiedVoters = voterRepository.countByEligibilityStatus(EligibilityStatus.VERIFIED);
        long activeCount = featured.stream().filter(e -> e.status() == ElectionStatus.ACTIVE).count();
        long totalCandidates = candidateRepository.count();

        return new PublicOverviewDto(
                verifiedVoters,
                activeCount,
                featured.size(),
                totalCandidates,
                featured
        );
    }
}
