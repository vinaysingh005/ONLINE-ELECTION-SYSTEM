package com.election.system.repository;

import com.election.system.entity.Voter;
import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoterRepository extends JpaRepository<Voter, Long> {

    Optional<Voter> findByUserId(Long userId);

    Optional<Voter> findByUserEmailIgnoreCase(String email);

    boolean existsByVoterIdNumber(String voterIdNumber);

    long countByEligibilityStatus(EligibilityStatus status);

    List<Voter> findByEligibilityStatus(EligibilityStatus status);

    @Query("""
            SELECT v FROM Voter v
            JOIN v.user u
            WHERE (:search IS NULL OR :search = '' OR
                   LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(v.voterIdNumber) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:eligibility IS NULL OR v.eligibilityStatus = :eligibility)
              AND (:accountStatus IS NULL OR u.status = :accountStatus)
            ORDER BY v.createdAt DESC
            """)
    Page<Voter> searchVoters(
            @Param("search") String search,
            @Param("eligibility") EligibilityStatus eligibility,
            @Param("accountStatus") AccountStatus accountStatus,
            Pageable pageable
    );
}
