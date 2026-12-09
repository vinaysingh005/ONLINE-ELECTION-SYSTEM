package com.election.system.repository;

import com.election.system.entity.Election;
import com.election.system.entity.enums.ElectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ElectionRepository extends JpaRepository<Election, Long> {
    List<Election> findAllByOrderByStartDateDesc();
    List<Election> findByStatusInOrderByStartDateAsc(Collection<ElectionStatus> statuses);
    long countByStatus(ElectionStatus status);
}
