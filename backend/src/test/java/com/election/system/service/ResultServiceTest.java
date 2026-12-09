package com.election.system.service;

import com.election.system.dto.ResultDtos.ElectionResultDto;
import com.election.system.entity.Candidate;
import com.election.system.entity.Election;
import com.election.system.entity.ElectionCandidate;
import com.election.system.entity.enums.ElectionCandidateStatus;
import com.election.system.entity.enums.ElectionStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.exception.ForbiddenException;
import com.election.system.repository.ElectionCandidateRepository;
import com.election.system.repository.VoteRepository;
import com.election.system.repository.VoterElectionStatusRepository;
import com.election.system.repository.VoterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResultServiceTest {

    @Mock private ElectionService electionService;
    @Mock private ElectionCandidateRepository electionCandidateRepository;
    @Mock private VoteRepository voteRepository;
    @Mock private VoterRepository voterRepository;
    @Mock private VoterElectionStatusRepository statusRepository;

    private ResultService resultService;

    @BeforeEach
    void setUp() {
        resultService = new ResultService(
                electionService, electionCandidateRepository, voteRepository, voterRepository, statusRepository
        );
    }

    @Test
    void getElectionResult_blocksVoterWhenResultsNotPublished() {
        Election election = new Election();
        election.setId(1L);
        election.setTitle("Secret Election");
        election.setStatus(ElectionStatus.COMPLETED);
        election.setPublishResults(false);

        when(electionService.findAndSync(1L)).thenReturn(election);

        assertThrows(ForbiddenException.class, () -> resultService.getElectionResult(1L, false));
    }

    @Test
    void getElectionResult_calculatesWinnerAndPercentages() {
        Election election = new Election();
        election.setId(1L);
        election.setTitle("General Election");
        election.setStatus(ElectionStatus.COMPLETED);
        election.setPublishResults(true);

        Candidate c1 = new Candidate();
        c1.setId(10L);
        c1.setFullName("Alice Candidate");
        c1.setPartyName("Party One");

        Candidate c2 = new Candidate();
        c2.setId(20L);
        c2.setFullName("Bob Candidate");
        c2.setPartyName("Party Two");

        ElectionCandidate ec1 = new ElectionCandidate();
        ec1.setCandidate(c1);
        ec1.setBallotNumber(1);
        ec1.setPositionTitle("President");
        ec1.setStatus(ElectionCandidateStatus.APPROVED);

        ElectionCandidate ec2 = new ElectionCandidate();
        ec2.setCandidate(c2);
        ec2.setBallotNumber(2);
        ec2.setPositionTitle("President");
        ec2.setStatus(ElectionCandidateStatus.APPROVED);

        when(electionService.findAndSync(1L)).thenReturn(election);
        when(electionCandidateRepository.findByElectionIdOrderByBallotNumberAsc(1L)).thenReturn(List.of(ec1, ec2));
        when(voteRepository.countVotesByCandidateForElection(1L))
                .thenReturn(List.of(new Object[]{10L, 7L}, new Object[]{20L, 3L}));
        when(voterRepository.countByEligibilityStatus(EligibilityStatus.VERIFIED)).thenReturn(20L);
        when(statusRepository.countByElectionIdAndHasVotedTrue(1L)).thenReturn(10L);

        ElectionResultDto result = resultService.getElectionResult(1L, false);

        assertEquals(10L, result.totalVotes());
        assertEquals(50.0, result.turnoutPercentage());
        assertFalse(result.tie());
        assertEquals(List.of("Alice Candidate"), result.winnerNames());
        assertEquals(70.0, result.candidates().get(0).percentage());
        assertTrue(result.candidates().get(0).winner());
    }
}
