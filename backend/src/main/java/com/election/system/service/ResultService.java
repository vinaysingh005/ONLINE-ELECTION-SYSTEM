package com.election.system.service;

import com.election.system.dto.ResultDtos.*;
import com.election.system.entity.Election;
import com.election.system.entity.ElectionCandidate;
import com.election.system.entity.enums.ElectionCandidateStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.exception.ForbiddenException;
import com.election.system.repository.ElectionCandidateRepository;
import com.election.system.repository.VoteRepository;
import com.election.system.repository.VoterElectionStatusRepository;
import com.election.system.repository.VoterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ResultService {

    private static final DateTimeFormatter HOUR_FORMATTER =
            DateTimeFormatter.ofPattern("MMM dd HH:00").withZone(ZoneId.systemDefault());

    private final ElectionService electionService;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final VoteRepository voteRepository;
    private final VoterRepository voterRepository;
    private final VoterElectionStatusRepository statusRepository;

    public ResultService(
            ElectionService electionService,
            ElectionCandidateRepository electionCandidateRepository,
            VoteRepository voteRepository,
            VoterRepository voterRepository,
            VoterElectionStatusRepository statusRepository
    ) {
        this.electionService = electionService;
        this.electionCandidateRepository = electionCandidateRepository;
        this.voteRepository = voteRepository;
        this.voterRepository = voterRepository;
        this.statusRepository = statusRepository;
    }

    @Transactional
    public ElectionResultDto getElectionResult(Long electionId, boolean isAdmin) {
        Election election = electionService.findAndSync(electionId);

        if (!isAdmin && !election.isPublishResults()) {
            throw new ForbiddenException("Results for '" + election.getTitle() + "' have not been published yet.");
        }

        List<ElectionCandidate> assignments = electionCandidateRepository
                .findByElectionIdOrderByBallotNumberAsc(electionId)
                .stream()
                .filter(ec -> ec.getStatus() == ElectionCandidateStatus.APPROVED)
                .toList();

        Map<Long, Long> voteCounts = new HashMap<>();
        for (Object[] row : voteRepository.countVotesByCandidateForElection(electionId)) {
            Long candidateId = (Long) row[0];
            Long count = (Long) row[1];
            voteCounts.put(candidateId, count);
        }

        long totalVotes = voteCounts.values().stream().mapToLong(Long::longValue).sum();
        long maxVotes = voteCounts.values().stream().mapToLong(Long::longValue).max().orElse(0L);

        List<Long> topCandidateIds = maxVotes > 0
                ? assignments.stream()
                        .map(ec -> ec.getCandidate().getId())
                        .filter(cid -> voteCounts.getOrDefault(cid, 0L) == maxVotes)
                        .toList()
                : List.of();

        boolean isTie = topCandidateIds.size() > 1;
        List<String> winnerNames = assignments.stream()
                .filter(ec -> topCandidateIds.contains(ec.getCandidate().getId()))
                .map(ec -> ec.getCandidate().getFullName())
                .toList();

        List<CandidateResultDto> candidateResults = assignments.stream()
                .map(ec -> {
                    Long cid = ec.getCandidate().getId();
                    long count = voteCounts.getOrDefault(cid, 0L);
                    double pct = totalVotes > 0 ? Math.round((count * 10000.0) / totalVotes) / 100.0 : 0.0;
                    boolean isWinner = maxVotes > 0 && count == maxVotes;
                    return new CandidateResultDto(
                            cid,
                            ec.getCandidate().getFullName(),
                            ec.getCandidate().getPartyName(),
                            ec.getCandidate().getPhotoUrl(),
                            ec.getBallotNumber(),
                            ec.getPositionTitle(),
                            count,
                            pct,
                            isWinner
                    );
                })
                .sorted(Comparator.comparingLong(CandidateResultDto::voteCount).reversed()
                        .thenComparingInt(CandidateResultDto::ballotNumber))
                .toList();

        long eligibleVoters = voterRepository.countByEligibilityStatus(EligibilityStatus.VERIFIED);
        long participationCount = statusRepository.countByElectionIdAndHasVotedTrue(electionId);
        long effectiveVotes = Math.max(totalVotes, participationCount);
        double turnout = eligibleVoters > 0
                ? Math.round((effectiveVotes * 10000.0) / eligibleVoters) / 100.0
                : 0.0;

        return new ElectionResultDto(
                election.getId(),
                election.getTitle(),
                election.getElectionType(),
                election.getStatus(),
                election.getStartDate(),
                election.getEndDate(),
                election.isPublishResults(),
                election.getResultsPublishedAt(),
                totalVotes,
                eligibleVoters,
                turnout,
                isTie,
                winnerNames,
                candidateResults
        );
    }

    @Transactional
    public ElectionAnalyticsDto getElectionAnalytics(Long electionId, boolean isAdmin) {
        ElectionResultDto result = getElectionResult(electionId, isAdmin);
        List<Instant> timestamps = voteRepository.findCastTimestampsByElectionId(electionId);

        Map<String, Long> buckets = new LinkedHashMap<>();
        for (Instant ts : timestamps) {
            String key = HOUR_FORMATTER.format(ts);
            buckets.merge(key, 1L, Long::sum);
        }

        List<TimelineBucketDto> timeline = buckets.entrySet().stream()
                .map(e -> new TimelineBucketDto(e.getKey(), e.getValue()))
                .toList();

        return new ElectionAnalyticsDto(result, timeline);
    }
}
