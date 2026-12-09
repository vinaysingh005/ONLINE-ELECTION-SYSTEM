package com.election.system.repository;

import com.election.system.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    long countByElectionId(Long electionId);

    @Query("SELECT v.candidate.id, COUNT(v) FROM Vote v WHERE v.election.id = :electionId GROUP BY v.candidate.id")
    List<Object[]> countVotesByCandidateForElection(@Param("electionId") Long electionId);

    @Query("SELECT v.castAt FROM Vote v WHERE v.election.id = :electionId ORDER BY v.castAt ASC")
    List<java.time.Instant> findCastTimestampsByElectionId(@Param("electionId") Long electionId);
}
