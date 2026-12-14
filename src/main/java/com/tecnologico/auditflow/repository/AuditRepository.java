package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AuditRepository extends JpaRepository<Audit, Long> {

    boolean existsByCode(String code);

    @Override
    @EntityGraph(attributePaths = {"leadAuditor"})
    Page<Audit> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"leadAuditor"})
    Page<Audit> findByStatus(AuditStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"leadAuditor", "checklistItems"})
    Optional<Audit> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"leadAuditor"})
    List<Audit> findByStatusInAndCommitmentDateBefore(List<AuditStatus> statuses, LocalDate date);
}