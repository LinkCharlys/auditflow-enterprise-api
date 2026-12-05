package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AuditRepository extends JpaRepository<Audit, Long>, JpaSpecificationExecutor<Audit> {

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = {"leadAuditor"})
    Page<Audit> findAll(Specification<Audit> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"leadAuditor", "checklistItems", "findings", "findings.responsibleUser"})
    Optional<Audit> findWithDetailsById(Long id);

    @Query("SELECT a FROM Audit a WHERE a.commitmentDate < :today AND a.status NOT IN :excludedStatuses")
    List<Audit> findOverdueAudits(@Param("today") LocalDate today,
                                  @Param("excludedStatuses") List<AuditStatus> excludedStatuses);
}