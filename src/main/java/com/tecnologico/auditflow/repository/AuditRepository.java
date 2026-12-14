package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.dto.response.ActiveAuditMetricsResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AuditRepository extends JpaRepository<Audit, Long>, JpaSpecificationExecutor<Audit> {

    boolean existsByCode(String code);

    @Override
    @EntityGraph(attributePaths = {"leadAuditor"})
    Page<Audit> findAll(Specification<Audit> specification, Pageable pageable);

    @EntityGraph(attributePaths = {"leadAuditor", "checklistItems"})
    Optional<Audit> findDetailedById(Long id);

    @Query("""
            SELECT a FROM Audit a
            JOIN FETCH a.leadAuditor
            WHERE a.status IN :statuses AND a.commitmentDate < :date
            """)
    List<Audit> findOverdue(@Param("statuses") List<AuditStatus> statuses, @Param("date") LocalDate date);

    @Query("""
            SELECT new com.tecnologico.auditflow.dto.response.ActiveAuditMetricsResponse(
                a.id, a.code, a.name, a.status, a.commitmentDate,
                COUNT(f.id),
                SUM(CASE WHEN f.criticality = :critical THEN 1L ELSE 0L END))
            FROM Audit a
            LEFT JOIN a.findings f ON f.status <> :solved
            WHERE a.status <> :closed
            GROUP BY a.id, a.code, a.name, a.status, a.commitmentDate
            ORDER BY a.commitmentDate, a.id
            """)
    List<ActiveAuditMetricsResponse> findActiveAuditMetrics(@Param("closed") AuditStatus closed,
                                                            @Param("solved") FindingStatus solved,
                                                            @Param("critical") CriticalityLevel critical);
}