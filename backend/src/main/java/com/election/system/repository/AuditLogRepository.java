package com.election.system.repository;

import com.election.system.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop15ByOrderByCreatedAtDesc();

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:action IS NULL OR :action = '' OR a.action = :action)
              AND (:search IS NULL OR :search = '' OR
                   LOWER(a.actorEmail) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(a.details) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(a.entityType) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY a.createdAt DESC
            """)
    Page<AuditLog> searchLogs(
            @Param("action") String action,
            @Param("search") String search,
            Pageable pageable
    );
}
