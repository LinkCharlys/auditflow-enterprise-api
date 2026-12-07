package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.repository.AuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class AuditEscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuditEscalationScheduler.class);

    private final AuditRepository auditRepository;
    private final AuditTrailService auditTrailService;

    public AuditEscalationScheduler(AuditRepository auditRepository,
                                    AuditTrailService auditTrailService) {
        this.auditRepository = auditRepository;
        this.auditTrailService = auditTrailService;
    }

    @Scheduled(cron = "${auditflow.scheduler.escalation-cron}")
    @Transactional
    public void autoEscalateOverdueAudits() {
        LocalDate today = LocalDate.now();
        List<AuditStatus> activeStatuses = List.of(AuditStatus.PLANNED, AuditStatus.IN_PROGRESS);
        List<Audit> overdueAudits = auditRepository.findByStatusInAndCommitmentDateBefore(activeStatuses, today);

        if (overdueAudits.isEmpty()) {
            return;
        }

        log.info("Ejecutando escalamiento automático: {} auditoría(s) vencida(s) detectada(s)", overdueAudits.size());

        for (Audit audit : overdueAudits) {
            String reason = "Escalamiento automático por vencimiento de fecha compromiso (" + audit.getCommitmentDate() + ")";
            audit.setStatus(AuditStatus.ESCALATED);
            audit.setEscalationReason(reason);
            auditRepository.save(audit);
            auditTrailService.recordEvent(audit, "AUDIT_ESCALATED_AUTO", reason);
        }
    }
}