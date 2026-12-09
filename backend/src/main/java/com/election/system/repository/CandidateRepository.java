package com.election.system.repository;

import com.election.system.entity.Candidate;
import com.election.system.entity.enums.CandidateStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    List<Candidate> findAllByOrderByCreatedAtDesc();
    List<Candidate> findByStatusOrderByFullNameAsc(CandidateStatus status);
    long countByStatus(CandidateStatus status);
}
