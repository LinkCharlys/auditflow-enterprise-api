package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AuditRepository extends JpaRepository<Audit, Long> {

    boolean existsByCode(String code);

    Page<Audit> findByStatus(AuditStatus status, Pageable pageable);

    List<Audit> findByStatusInAndCommitmentDateBefore(List<AuditStatus> statuses, LocalDate date);
}