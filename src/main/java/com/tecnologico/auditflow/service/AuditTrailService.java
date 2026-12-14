package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.AuditTrail;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditTrailService {

    private static final int MAX_DETAIL_LENGTH = 500;

    private final AuditTrailRepository auditTrailRepository;

    @Transactional
    public AuditTrail recordEvent(Audit audit, String action, String detail) {
        return recordEventWithActor(audit, action, detail, resolveCurrentActor());
    }

    @Transactional
    public void recordSystemEvent(Audit audit, String action, String detail, String systemActor) {
        recordEventWithActor(audit, action, detail, systemActor);
    }

    private AuditTrail recordEventWithActor(Audit audit, String action, String detail, String actor) {
        String safeDetail = detail != null && detail.length() > MAX_DETAIL_LENGTH
                ? detail.substring(0, MAX_DETAIL_LENGTH)
                : detail;

        AuditTrail trail = AuditTrail.builder()
                .audit(audit)
                .action(action)
                .detail(safeDetail)
                .performedBy(actor)
                .occurredAt(LocalDateTime.now())
                .build();

        return auditTrailRepository.save(trail);
    }

    private String resolveCurrentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SYSTEM";
    }
}