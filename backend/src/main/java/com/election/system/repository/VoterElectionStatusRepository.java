package com.election.system.repository;

import com.election.system.entity.VoterElectionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoterElectionStatusRepository extends JpaRepository<VoterElectionStatus, Long> {

    Optional<VoterElectionStatus> findByVoterIdAndElectionId(Long voterId, Long electionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ves FROM VoterElectionStatus ves WHERE ves.voter.id = :voterId AND ves.election.id = :electionId")
    Optional<VoterElectionStatus> findForUpdateByVoterIdAndElectionId(
            @Param("voterId") Long voterId,
            @Param("electionId") Long electionId
    );

    List<VoterElectionStatus> findByVoterIdOrderByUpdatedAtDesc(Long voterId);

    long countByElectionIdAndHasVotedTrue(Long electionId);

    long countByElectionIdAndEligibleTrue(Long electionId);

    long countByHasVotedTrue();
}
