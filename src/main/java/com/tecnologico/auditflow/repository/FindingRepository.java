package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FindingRepository extends JpaRepository<Finding, Long> {

    List<Finding> findByAuditId(Long auditId);

    long countByAuditIdAndStatusNot(Long auditId, FindingStatus status);
}