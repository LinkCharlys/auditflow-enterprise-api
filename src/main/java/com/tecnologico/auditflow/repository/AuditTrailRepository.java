package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.AuditTrail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditTrailRepository extends JpaRepository<AuditTrail, Long> {
    List<AuditTrail> findByAuditIdOrderByOccurredAtDesc(Long auditId);
}