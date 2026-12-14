package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FindingRepository extends JpaRepository<Finding, Long> {

    @EntityGraph(attributePaths = {"responsibleUser", "checklistItem"})
    List<Finding> findByAuditId(Long auditId);

    @EntityGraph(attributePaths = {"audit", "responsibleUser"})
    Optional<Finding> findDetailedById(Long id);

    @Query("SELECT COUNT(f) FROM Finding f WHERE f.audit.id = :auditId AND f.status <> :solved")
    long countOpenByAuditId(@Param("auditId") Long auditId, @Param("solved") FindingStatus solved);

    @EntityGraph(attributePaths = {"audit", "responsibleUser"})
    List<Finding> findByCriticalityAndStatusNotAndDueDateBefore(
            CriticalityLevel criticality,
            FindingStatus excludedStatus,
            LocalDate date
    );
}