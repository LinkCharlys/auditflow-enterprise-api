package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.AuditTrail;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditTrailService {

    private final AuditTrailRepository auditTrailRepository;

    public AuditTrailService(AuditTrailRepository auditTrailRepository) {
        this.auditTrailRepository = auditTrailRepository;
    }

    @Transactional
    public void recordEvent(Audit audit, String action, String detail) {
        AuditTrail trail = new AuditTrail();
        trail.setAudit(audit);
        trail.setAction(action);
        trail.setDetail(detail);
        trail.setPerformedBy(resolveCurrentActor());
        trail.setOccurredAt(LocalDateTime.now());
        auditTrailRepository.save(trail);
    }

    private String resolveCurrentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SYSTEM_SCHEDULER";
    }
}