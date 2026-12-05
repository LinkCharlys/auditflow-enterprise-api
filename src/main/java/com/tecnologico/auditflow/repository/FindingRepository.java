package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface FindingRepository extends JpaRepository<Finding, Long>, JpaSpecificationExecutor<Finding> {

    boolean existsByAuditIdAndCriticalityAndStatusNot(Long auditId, CriticalityLevel criticality, FindingStatus status);

    @Query("SELECT f FROM Finding f JOIN FETCH f.audit a WHERE f.dueDate < :today AND f.status <> :solvedStatus AND f.criticality = :criticality")
    List<Finding> findOverdueCriticalFindings(@Param("today") LocalDate today,
                                              @Param("solvedStatus") FindingStatus solvedStatus,
                                              @Param("criticality") CriticalityLevel criticality);
}