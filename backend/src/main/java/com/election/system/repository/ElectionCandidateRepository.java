package com.election.system.repository;

import com.election.system.entity.ElectionCandidate;
import com.election.system.entity.enums.ElectionCandidateStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ElectionCandidateRepository extends JpaRepository<ElectionCandidate, Long> {
    List<ElectionCandidate> findByElectionIdOrderByBallotNumberAsc(Long electionId);
    List<ElectionCandidate> findByElectionIdAndStatusOrderByBallotNumberAsc(Long electionId, ElectionCandidateStatus status);
    Optional<ElectionCandidate> findByElectionIdAndCandidateId(Long electionId, Long candidateId);
    boolean existsByElectionIdAndCandidateId(Long electionId, Long candidateId);
    boolean existsByElectionIdAndBallotNumber(Long electionId, Integer ballotNumber);
    long countByElectionIdAndStatus(Long electionId, ElectionCandidateStatus status);
    List<ElectionCandidate> findByCandidateId(Long candidateId);
}
