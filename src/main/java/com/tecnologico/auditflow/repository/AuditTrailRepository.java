package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.AuditTrail;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface AuditTrailRepository extends Repository<AuditTrail, Long> {

    AuditTrail save(AuditTrail auditTrail);

    List<AuditTrail> findByAuditIdOrderByOccurredAtDesc(Long auditId);
}