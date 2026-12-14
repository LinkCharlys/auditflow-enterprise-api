package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateFindingRequest;
import com.tecnologico.auditflow.dto.request.RemediateFindingRequest;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.ChecklistItem;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.FindingMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.ChecklistItemRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FindingServiceTest {

    @Mock private FindingRepository findingRepository;
    @Mock private AuditRepository auditRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChecklistItemRepository checklistItemRepository;
    @Mock private AuditTrailService auditTrailService;
    @Mock private FindingMapper findingMapper;

    @InjectMocks private FindingService findingService;

    private Finding givenFinding(FindingStatus status, AuditStatus auditStatus) {
        Finding finding = TestData.finding(5L, TestData.audit(1L, auditStatus), status);
        when(findingRepository.findDetailedById(5L)).thenReturn(Optional.of(finding));
        return finding;
    }

    private CreateFindingRequest createRequest() {
        return createRequest(null);
    }

    private CreateFindingRequest createRequest(Long checklistItemId) {
        return new CreateFindingRequest("Sin respaldos", "No hay política", CriticalityLevel.ALTA,
                LocalDate.now().plusDays(7), 4L, checklistItemId);
    }

    private void givenAuditInProgressWithResponsible() {
        when(auditRepository.findById(1L))
                .thenReturn(Optional.of(TestData.audit(1L, AuditStatus.EN_CURSO)));
        when(userRepository.findById(4L))
                .thenReturn(Optional.of(TestData.user(4L, RoleName.ROLE_AUDITED_AREA, true)));
    }

    private ChecklistItem checklistItemOfAudit(Long auditId) {
        ChecklistItem item = ChecklistItem.builder()
                .criterion("Criterio")
                .audit(TestData.audit(auditId, AuditStatus.EN_CURSO))
                .build();
        item.setId(9L);
        return item;
    }

    @Test
    @DisplayName("Registrar hallazgo: queda ligado al criterio de su misma auditoría")
    void createFinding_withChecklistItem_linksIt() {
        givenAuditInProgressWithResponsible();
        ChecklistItem item = checklistItemOfAudit(1L);
        when(checklistItemRepository.findById(9L)).thenReturn(Optional.of(item));
        when(findingRepository.save(any(Finding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        findingService.createFinding(1L, createRequest(9L));

        ArgumentCaptor<Finding> captor = ArgumentCaptor.forClass(Finding.class);
        verify(findingRepository).save(captor.capture());
        assertEquals(item, captor.getValue().getChecklistItem());
    }

    @Test
    @DisplayName("Registrar hallazgo: un criterio de otra auditoría se rechaza")
    void createFinding_checklistItemFromOtherAudit_isRejected() {
        givenAuditInProgressWithResponsible();
        when(checklistItemRepository.findById(9L)).thenReturn(Optional.of(checklistItemOfAudit(2L)));

        assertThrows(BusinessRuleException.class, () -> findingService.createFinding(1L, createRequest(9L)));

        verify(findingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registrar hallazgo: un criterio inexistente responde no encontrado")
    void createFinding_unknownChecklistItem_isNotFound() {
        givenAuditInProgressWithResponsible();
        when(checklistItemRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> findingService.createFinding(1L, createRequest(9L)));

        verify(findingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registrar hallazgo: queda ABIERTO y se registra en la cronología")
    void createFinding_onAuditInProgress_savesOpenFinding() {
        Audit audit = TestData.audit(1L, AuditStatus.EN_CURSO);
        when(auditRepository.findById(1L)).thenReturn(Optional.of(audit));
        when(userRepository.findById(4L))
                .thenReturn(Optional.of(TestData.user(4L, RoleName.ROLE_AUDITED_AREA, true)));
        when(findingRepository.save(any(Finding.class))).thenAnswer(invocation -> invocation.getArgument(0));

        findingService.createFinding(1L, createRequest());

        verify(auditTrailService).recordEvent(eq(audit), eq("HALLAZGO_CREADO"), contains("Sin respaldos"));
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANEADA", "ESCALADA", "CERRADA"})
    @DisplayName("Registrar hallazgo: se rechaza en PLANEADA, ESCALADA y CERRADA")
    void createFinding_onBlockedStatus_isRejected(AuditStatus status) {
        when(auditRepository.findById(1L)).thenReturn(Optional.of(TestData.audit(1L, status)));

        assertThrows(BusinessRuleException.class, () -> findingService.createFinding(1L, createRequest()));

        verify(findingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Registrar hallazgo: el responsable no puede estar inactivo")
    void createFinding_inactiveResponsible_isRejected() {
        when(auditRepository.findById(1L))
                .thenReturn(Optional.of(TestData.audit(1L, AuditStatus.EN_CURSO)));
        when(userRepository.findById(4L))
                .thenReturn(Optional.of(TestData.user(4L, RoleName.ROLE_AUDITED_AREA, false)));

        assertThrows(BusinessRuleException.class, () -> findingService.createFinding(1L, createRequest()));

        verify(findingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Enviar evidencia: el hallazgo pasa a EN_REVISION, no queda solventado solo")
    void remediate_movesToReview() {
        Finding finding = givenFinding(FindingStatus.EN_SOLVENTACION, AuditStatus.EN_CURSO);
        when(findingRepository.save(finding)).thenReturn(finding);

        findingService.remediateFinding(5L, new RemediateFindingRequest("  Evidencia  "));

        assertEquals(FindingStatus.EN_REVISION, finding.getStatus());
        assertEquals("Evidencia", finding.getRemediationEvidence());
        verify(auditTrailService).recordEvent(eq(finding.getAudit()), eq("HALLAZGO_EVIDENCIA_ENVIADA"), any());
    }

    @Test
    @DisplayName("Aprobar: EN_REVISION pasa a SOLVENTADO")
    void approve_fromReview_solves() {
        Finding finding = givenFinding(FindingStatus.EN_REVISION, AuditStatus.EN_REVISION);
        when(findingRepository.save(finding)).thenReturn(finding);

        findingService.approveFinding(5L, "Conforme");

        assertEquals(FindingStatus.SOLVENTADO, finding.getStatus());
        verify(auditTrailService).recordEvent(eq(finding.getAudit()), eq("HALLAZGO_APROBADO"), contains("Conforme"));
    }

    @ParameterizedTest
    @EnumSource(value = FindingStatus.class, names = {"ABIERTO", "EN_SOLVENTACION", "SOLVENTADO", "RECHAZADO"})
    @DisplayName("Aprobar: sin evidencia en revisión se rechaza")
    void approve_fromOtherStatus_isRejected(FindingStatus status) {
        givenFinding(status, AuditStatus.EN_CURSO);

        assertThrows(BusinessRuleException.class, () -> findingService.approveFinding(5L, null));

        verifyNoInteractions(auditTrailService);
    }

    @Test
    @DisplayName("Rechazar: EN_REVISION pasa a RECHAZADO con motivo")
    void reject_fromReview_rejects() {
        Finding finding = givenFinding(FindingStatus.EN_REVISION, AuditStatus.EN_CURSO);
        when(findingRepository.save(finding)).thenReturn(finding);

        findingService.rejectFinding(5L, "Incompleta");

        assertEquals(FindingStatus.RECHAZADO, finding.getStatus());
        verify(auditTrailService).recordEvent(eq(finding.getAudit()), eq("HALLAZGO_RECHAZADO"), contains("Incompleta"));
    }

    @Test
    @DisplayName("Auditoría CERRADA: no admite operaciones sobre sus hallazgos")
    void startRemediation_onClosedAudit_isRejected() {
        givenFinding(FindingStatus.ABIERTO, AuditStatus.CERRADA);

        assertThrows(BusinessRuleException.class, () -> findingService.startRemediation(5L));

        verify(findingRepository, never()).save(any());
    }
}
