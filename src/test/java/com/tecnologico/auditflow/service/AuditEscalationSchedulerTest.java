package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditEscalationSchedulerTest {

    @Mock private AuditRepository auditRepository;
    @Mock private FindingRepository findingRepository;
    @Mock private AuditTrailService auditTrailService;

    @InjectMocks private AuditEscalationScheduler scheduler;

    private void givenOverdue(List<Audit> audits, List<Finding> criticalFindings) {
        when(auditRepository.findByStatusInAndCommitmentDateBefore(anyList(), any(LocalDate.class)))
                .thenReturn(audits);
        when(findingRepository.findByCriticalityAndStatusNotAndDueDateBefore(
                eq(CriticalityLevel.CRITICA), eq(FindingStatus.SOLVENTADO), any(LocalDate.class)))
                .thenReturn(criticalFindings);
    }

    @Test
    @DisplayName("Auditoría vencida: pasa a ESCALADA y queda registrada como SYSTEM_SCHEDULER")
    void overdueAudit_isEscalated() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_CURSO);
        audit.setCommitmentDate(LocalDate.now().minusDays(1));
        givenOverdue(List.of(audit), List.of());

        scheduler.autoEscalateOverdueAudits();

        assertEquals(AuditStatus.ESCALADA, audit.getStatus());
        verify(auditTrailService).recordSystemEvent(eq(audit), eq("AUDITORIA_ESCALADA_AUTO"),
                contains("fecha compromiso"), eq("SYSTEM_SCHEDULER"));
    }

    @Test
    @DisplayName("Hallazgo crítico vencido: escala su auditoría aunque esta no haya vencido")
    void overdueCriticalFinding_escalatesAudit() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_REVISION);
        givenOverdue(List.of(), List.of(TestData.finding(3L, audit, FindingStatus.ABIERTO)));

        scheduler.autoEscalateOverdueAudits();

        assertEquals(AuditStatus.ESCALADA, audit.getStatus());
        verify(auditTrailService).recordSystemEvent(eq(audit), eq("AUDITORIA_ESCALADA_AUTO"),
                contains("CRÍTICO"), eq("SYSTEM_SCHEDULER"));
    }

    @Test
    @DisplayName("Auditorías CERRADA o ya ESCALADA no se vuelven a escalar")
    void closedOrEscalatedAudits_areIgnored() {
        Audit closed = TestData.audit(1L, AuditStatus.CERRADA);
        Audit escalated = TestData.audit(2L, AuditStatus.ESCALADA);
        givenOverdue(List.of(), List.of(
                TestData.finding(3L, closed, FindingStatus.ABIERTO),
                TestData.finding(4L, escalated, FindingStatus.ABIERTO)));

        scheduler.autoEscalateOverdueAudits();

        assertEquals(AuditStatus.CERRADA, closed.getStatus());
        verify(auditRepository, never()).save(any());
        verifyNoInteractions(auditTrailService);
    }
}
