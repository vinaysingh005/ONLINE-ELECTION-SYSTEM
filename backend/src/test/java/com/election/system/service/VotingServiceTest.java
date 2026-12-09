package com.election.system.service;

import com.election.system.dto.VoteDtos.CastVoteRequest;
import com.election.system.dto.VoteDtos.VoteReceiptDto;
import com.election.system.entity.*;
import com.election.system.entity.enums.*;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ConflictException;
import com.election.system.exception.ForbiddenException;
import com.election.system.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VotingServiceTest {

    @Mock private VoterRepository voterRepository;
    @Mock private ElectionRepository electionRepository;
    @Mock private ElectionCandidateRepository electionCandidateRepository;
    @Mock private VoterElectionStatusRepository statusRepository;
    @Mock private VoteRepository voteRepository;
    @Mock private ElectionService electionService;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    private Clock fixedClock;
    private VotingService votingService;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        votingService = new VotingService(
                voterRepository, electionRepository, electionCandidateRepository,
                statusRepository, voteRepository, electionService,
                auditLogService, notificationService, fixedClock
        );
    }

    @Test
    void castVote_succeedsAndRecordsDecoupledBallot() {
        Voter voter = buildVoter(1L, 100L, EligibilityStatus.VERIFIED, AccountStatus.ACTIVE);
        Election election = buildElection(10L, ElectionStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 9, 0, 0),
                LocalDateTime.of(2026, 12, 12, 0, 0));
        Candidate candidate = buildCandidate(5L);
        ElectionCandidate ec = buildAssignment(election, candidate);

        when(voterRepository.findByUserId(100L)).thenReturn(Optional.of(voter));
        when(electionService.findAndSync(10L)).thenReturn(election);
        when(electionCandidateRepository.findByElectionIdAndCandidateId(10L, 5L)).thenReturn(Optional.of(ec));
        when(statusRepository.findForUpdateByVoterIdAndElectionId(1L, 10L)).thenReturn(Optional.empty());
        when(statusRepository.save(any(VoterElectionStatus.class))).thenAnswer(inv -> inv.getArgument(0));
        when(voteRepository.save(any(Vote.class))).thenAnswer(inv -> inv.getArgument(0));

        VoteReceiptDto receipt = votingService.castVote(100L, new CastVoteRequest(10L, 5L));

        assertEquals(10L, receipt.electionId());
        assertTrue(receipt.receiptCode().startsWith("RCPT-"));

        ArgumentCaptor<Vote> voteCaptor = ArgumentCaptor.forClass(Vote.class);
        verify(voteRepository).save(voteCaptor.capture());
        assertEquals(5L, voteCaptor.getValue().getCandidate().getId());
        assertNotNull(voteCaptor.getValue().getBallotTokenHash());
    }

    @Test
    void castVote_preventsDuplicateVoting() {
        Voter voter = buildVoter(1L, 100L, EligibilityStatus.VERIFIED, AccountStatus.ACTIVE);
        Election election = buildElection(10L, ElectionStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 9, 0, 0),
                LocalDateTime.of(2026, 12, 12, 0, 0));
        Candidate candidate = buildCandidate(5L);
        ElectionCandidate ec = buildAssignment(election, candidate);

        VoterElectionStatus alreadyVoted = new VoterElectionStatus();
        alreadyVoted.setVoter(voter);
        alreadyVoted.setElection(election);
        alreadyVoted.setEligible(true);
        alreadyVoted.setHasVoted(true);

        when(voterRepository.findByUserId(100L)).thenReturn(Optional.of(voter));
        when(electionService.findAndSync(10L)).thenReturn(election);
        when(electionCandidateRepository.findByElectionIdAndCandidateId(10L, 5L)).thenReturn(Optional.of(ec));
        when(statusRepository.findForUpdateByVoterIdAndElectionId(1L, 10L)).thenReturn(Optional.of(alreadyVoted));

        assertThrows(ConflictException.class, () -> votingService.castVote(100L, new CastVoteRequest(10L, 5L)));
        verify(voteRepository, never()).save(any());
    }

    @Test
    void castVote_blocksUnverifiedVoter() {
        Voter voter = buildVoter(1L, 100L, EligibilityStatus.PENDING, AccountStatus.ACTIVE);
        when(voterRepository.findByUserId(100L)).thenReturn(Optional.of(voter));

        assertThrows(ForbiddenException.class, () -> votingService.castVote(100L, new CastVoteRequest(10L, 5L)));
    }

    @Test
    void castVote_rejectsOutsideTimeWindow() {
        Voter voter = buildVoter(1L, 100L, EligibilityStatus.VERIFIED, AccountStatus.ACTIVE);
        Election expired = buildElection(10L, ElectionStatus.COMPLETED,
                LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 5, 0, 0));

        when(voterRepository.findByUserId(100L)).thenReturn(Optional.of(voter));
        when(electionService.findAndSync(10L)).thenReturn(expired);

        assertThrows(BadRequestException.class, () -> votingService.castVote(100L, new CastVoteRequest(10L, 5L)));
    }

    private Voter buildVoter(Long voterId, Long userId, EligibilityStatus elig, AccountStatus status) {
        User u = new User();
        u.setId(userId);
        u.setEmail("voter@example.com");
        u.setStatus(status);

        Voter v = new Voter();
        v.setId(voterId);
        v.setUser(u);
        v.setVoterIdNumber("VTR-2026-100001");
        v.setEligibilityStatus(elig);
        return v;
    }

    private Election buildElection(Long id, ElectionStatus status, LocalDateTime start, LocalDateTime end) {
        Election e = new Election();
        e.setId(id);
        e.setTitle("Test Election");
        e.setStatus(status);
        e.setStartDate(start);
        e.setEndDate(end);
        return e;
    }

    private Candidate buildCandidate(Long id) {
        Candidate c = new Candidate();
        c.setId(id);
        c.setFullName("Candidate A");
        c.setPartyName("Party A");
        c.setStatus(CandidateStatus.ACTIVE);
        return c;
    }

    private ElectionCandidate buildAssignment(Election e, Candidate c) {
        ElectionCandidate ec = new ElectionCandidate();
        ec.setElection(e);
        ec.setCandidate(c);
        ec.setBallotNumber(1);
        ec.setStatus(ElectionCandidateStatus.APPROVED);
        return ec;
    }
}
