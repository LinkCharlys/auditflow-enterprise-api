package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuditEscalationScheduler {

    private static final String SCHEDULER_ACTOR = "SYSTEM_SCHEDULER";
    private static final Set<AuditStatus> ESCALATABLE_STATUSES = EnumSet.of(
            AuditStatus.PLANEADA,
            AuditStatus.EN_CURSO,
            AuditStatus.EN_REVISION
    );

    private final AuditRepository auditRepository;
    private final FindingRepository findingRepository;
    private final AuditTrailService auditTrailService;

    @Scheduled(cron = "${auditflow.scheduler.escalation-cron}")
    @Transactional
    public void autoEscalateOverdueAudits() {
        LocalDate today = LocalDate.now();

        List<Audit> overdueAudits = auditRepository.findByStatusInAndCommitmentDateBefore(
                List.copyOf(ESCALATABLE_STATUSES),
                today
        );

        for (Audit audit : overdueAudits) {
            String reason = "Escalamiento automático por vencimiento de fecha compromiso (" + audit.getCommitmentDate() + ")";
            escalateAuditAutomatically(audit, reason);
        }

        List<Finding> overdueCriticalFindings = findingRepository.findByCriticalityAndStatusNotAndDueDateBefore(
                CriticalityLevel.CRITICA,
                FindingStatus.SOLVENTADO,
                today
        );

        for (Finding finding : overdueCriticalFindings) {
            Audit audit = finding.getAudit();
            if (ESCALATABLE_STATUSES.contains(audit.getStatus())) {
                String reason = "Escalamiento automático por hallazgo CRÍTICO vencido (#" + finding.getId()
                        + ": '" + finding.getTitle() + "', vencido el " + finding.getDueDate() + ")";
                escalateAuditAutomatically(audit, reason);
            }
        }
    }

    private void escalateAuditAutomatically(Audit audit, String reason) {
        log.info("Escalando automáticamente auditoría {} ({}): {}", audit.getCode(), audit.getId(), reason);
        audit.setStatus(AuditStatus.ESCALADA);
        audit.setEscalationReason(reason);
        auditRepository.save(audit);
        auditTrailService.recordSystemEvent(audit, "AUDITORIA_ESCALADA_AUTO", reason, SCHEDULER_ACTOR);
    }
}