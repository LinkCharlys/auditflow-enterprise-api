package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateAuditRequest;
import com.tecnologico.auditflow.dto.request.EscalateAuditRequest;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.DuplicateResourceException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.AuditMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock private AuditRepository auditRepository;
    @Mock private UserRepository userRepository;
    @Mock private FindingRepository findingRepository;
    @Mock private AuditTrailRepository auditTrailRepository;
    @Mock private AuditTrailService auditTrailService;
    @Mock private AuditMapper auditMapper;

    @InjectMocks private AuditService auditService;

    private CreateAuditRequest createRequest() {
        return new CreateAuditRequest("OPE99", "Auditoría", "TI",
                LocalDate.now().plusDays(30), 2L, List.of("Criterio A", "Criterio B"));
    }

    @Test
    @DisplayName("Crear auditoría: queda PLANEADA con su checklist y se registra en la cronología")
    void createAudit_savesPlannedAuditWithChecklist() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(TestData.user(2L, RoleName.ROLE_LEAD_AUDITOR, true)));
        when(auditRepository.save(any(Audit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        auditService.createAudit(createRequest());

        ArgumentCaptor<Audit> captor = ArgumentCaptor.forClass(Audit.class);
        verify(auditRepository).save(captor.capture());
        assertEquals(AuditStatus.PLANEADA, captor.getValue().getStatus());
        assertEquals(2, captor.getValue().getChecklistItems().size());
        verify(auditTrailService).recordEvent(eq(captor.getValue()), eq("AUDITORIA_CREADA"), any());
    }

    @Test
    @DisplayName("Crear auditoría: un código repetido lanza conflicto y no guarda nada")
    void createAudit_duplicateCode_throwsConflict() {
        when(auditRepository.existsByCode("OPE99")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> auditService.createAudit(createRequest()));

        verify(auditRepository, never()).save(any());
        verifyNoInteractions(auditTrailService);
    }

    @Test
    @DisplayName("Crear auditoría: el líder debe tener rol de líder o administrador")
    void createAudit_juniorAsLead_isRejected() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(TestData.user(2L, RoleName.ROLE_JUNIOR_AUDITOR, true)));

        assertThrows(BusinessRuleException.class, () -> auditService.createAudit(createRequest()));

        verify(auditRepository, never()).save(any());
    }

    @Test
    @DisplayName("Iniciar: PLANEADA pasa a EN_CURSO")
    void startAudit_fromPlanned_movesToInProgress() {
        Audit audit = TestData.audit(1L, AuditStatus.PLANEADA);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));
        when(auditRepository.save(audit)).thenReturn(audit);

        auditService.startAudit(1L);

        assertEquals(AuditStatus.EN_CURSO, audit.getStatus());
        verify(auditTrailService).recordEvent(eq(audit), eq("AUDITORIA_INICIADA"), any());
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"EN_CURSO", "EN_REVISION", "ESCALADA", "CERRADA"})
    @DisplayName("Iniciar: cualquier estado distinto de PLANEADA se rechaza")
    void startAudit_fromOtherStatus_isRejected(AuditStatus status) {
        Audit audit = TestData.audit(1L, status);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));

        assertThrows(BusinessRuleException.class, () -> auditService.startAudit(1L));

        assertEquals(status, audit.getStatus());
        verifyNoInteractions(auditTrailService);
    }

    @Test
    @DisplayName("Cerrar: con hallazgos sin solventar no se puede cerrar")
    void closeAudit_withPendingFindings_isRejected() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_REVISION);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));
        when(findingRepository.countOpenByAuditId(1L, FindingStatus.SOLVENTADO)).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> auditService.closeAudit(1L));

        assertEquals(AuditStatus.EN_REVISION, audit.getStatus());
        verify(auditRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cerrar: EN_REVISION sin pendientes pasa a CERRADA")
    void closeAudit_inReviewWithoutPending_closes() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_REVISION);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));
        when(findingRepository.countOpenByAuditId(1L, FindingStatus.SOLVENTADO)).thenReturn(0L);
        when(auditRepository.save(audit)).thenReturn(audit);

        auditService.closeAudit(1L);

        assertEquals(AuditStatus.CERRADA, audit.getStatus());
        verify(auditTrailService).recordEvent(eq(audit), eq("AUDITORIA_CERRADA"), any());
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANEADA", "EN_CURSO", "ESCALADA", "CERRADA"})
    @DisplayName("Cerrar: solo se permite desde EN_REVISION")
    void closeAudit_fromOtherStatus_isRejected(AuditStatus status) {
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(TestData.audit(1L, status)));

        assertThrows(BusinessRuleException.class, () -> auditService.closeAudit(1L));

        verify(auditRepository, never()).save(any());
    }

    @Test
    @DisplayName("Escalar manualmente: guarda el motivo y lo registra")
    void escalateAudit_storesReason() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_CURSO);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));
        when(auditRepository.save(audit)).thenReturn(audit);

        auditService.escalateAudit(1L, new EscalateAuditRequest("Sin respuesta del área"));

        assertEquals(AuditStatus.ESCALADA, audit.getStatus());
        assertEquals("Sin respuesta del área", audit.getEscalationReason());
        verify(auditTrailService).recordEvent(eq(audit), eq("AUDITORIA_ESCALADA_MANUAL"),
                contains("Sin respuesta del área"));
    }

    @Test
    @DisplayName("Resolver escalamiento: reprograma hallazgos vencidos y registra cada cambio")
    void resolveEscalation_reschedulesOverdueFindings() {
        Audit audit = TestData.audit(1L, AuditStatus.ESCALADA);
        audit.setEscalationReason("Vencida");
        Finding overdue = TestData.finding(7L, audit, FindingStatus.ABIERTO);
        overdue.setDueDate(LocalDate.now().minusDays(3));
        audit.getFindings().add(overdue);
        when(auditRepository.findDetailedById(1L)).thenReturn(Optional.of(audit));
        when(auditRepository.save(audit)).thenReturn(audit);
        LocalDate newDate = LocalDate.now().plusDays(15);

        auditService.resolveEscalation(1L, newDate, "Se replanifica");

        assertEquals(AuditStatus.EN_CURSO, audit.getStatus());
        assertEquals(newDate, overdue.getDueDate());
        assertNull(audit.getEscalationReason());
        verify(auditTrailService).recordEvent(eq(audit), eq("HALLAZGO_FECHA_REPROGRAMADA"), contains("#7"));
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANEADA", "EN_CURSO", "EN_REVISION", "ESCALADA"})
    @DisplayName("Comentar: se registra como COMMENT_ADDED mientras la auditoría no esté cerrada")
    void addComment_onOpenAudit_recordsTrail(AuditStatus status) {
        Audit audit = TestData.audit(1L, status);
        when(auditRepository.findById(1L)).thenReturn(Optional.of(audit));

        auditService.addComment(1L, "  Revisar evidencia  ");

        verify(auditTrailService).recordEvent(audit, "COMMENT_ADDED", "Revisar evidencia");
    }

    @Test
    @DisplayName("Comentar: una auditoría CERRADA no admite comentarios")
    void addComment_onClosedAudit_isRejected() {
        when(auditRepository.findById(1L))
                .thenReturn(Optional.of(TestData.audit(1L, AuditStatus.CERRADA)));

        assertThrows(BusinessRuleException.class, () -> auditService.addComment(1L, "tarde"));

        verifyNoInteractions(auditTrailService);
    }

    @Test
    @DisplayName("Comentar: una auditoría inexistente responde no encontrada")
    void addComment_unknownAudit_isNotFound() {
        when(auditRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> auditService.addComment(1L, "hola"));

        verifyNoInteractions(auditTrailService);
    }

    @Test
    @DisplayName("Checklist: no se puede modificar una auditoría ESCALADA")
    void evaluateChecklist_onEscalatedAudit_isBlocked() {
        when(auditRepository.findDetailedById(1L))
                .thenReturn(Optional.of(TestData.audit(1L, AuditStatus.ESCALADA)));

        assertThrows(BusinessRuleException.class,
                () -> auditService.evaluateChecklistItem(1L, 1L, true, "ok"));

        verifyNoInteractions(auditTrailService);
    }
}
