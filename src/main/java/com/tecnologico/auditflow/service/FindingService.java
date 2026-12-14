package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateFindingRequest;
import com.tecnologico.auditflow.dto.request.RemediateFindingRequest;
import com.tecnologico.auditflow.dto.response.FindingResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.ChecklistItem;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.FindingMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.ChecklistItemRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FindingService {

    private final FindingRepository findingRepository;
    private final AuditRepository auditRepository;
    private final UserRepository userRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final AuditTrailService auditTrailService;
    private final FindingMapper findingMapper;

    @Transactional
    public FindingResponse createFinding(Long auditId, CreateFindingRequest request) {
        Audit audit = auditRepository.findById(auditId)
                .orElseThrow(() -> new ResourceNotFoundException("Auditoría no encontrada con ID: " + auditId));

        ensureAuditAllowsFindingChanges(audit);
        if (audit.getStatus() == AuditStatus.PLANEADA) {
            throw new BusinessRuleException("Debe iniciar la auditoría (EN_CURSO) antes de registrar hallazgos");
        }
        if (audit.getStatus() == AuditStatus.ESCALADA) {
            throw new BusinessRuleException("No se pueden registrar nuevos hallazgos mientras la auditoría está ESCALADA");
        }

        User responsible = userRepository.findById(request.responsibleUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario responsable no encontrado con ID: " + request.responsibleUserId()));

        if (!Boolean.TRUE.equals(responsible.getActive())) {
            throw new BusinessRuleException("El usuario responsable asignado se encuentra inactivo: " + responsible.getEmail());
        }

        ChecklistItem checklistItem = resolveChecklistItem(auditId, request.checklistItemId());

        Finding finding = Finding.builder()
                .title(request.title())
                .description(request.description())
                .criticality(request.criticality())
                .status(FindingStatus.ABIERTO)
                .dueDate(request.dueDate())
                .audit(audit)
                .checklistItem(checklistItem)
                .responsibleUser(responsible)
                .build();

        Finding saved = findingRepository.save(finding);
        auditTrailService.recordEvent(audit, "HALLAZGO_CREADO",
                "Hallazgo registrado [" + saved.getCriticality() + "]: " + saved.getTitle());

        return findingMapper.toResponse(saved);
    }

    @Transactional
    public FindingResponse startRemediation(Long findingId) {
        Finding finding = findDetailedFindingOrThrow(findingId);
        ensureAuditAllowsFindingChanges(finding.getAudit());

        if (finding.getStatus() != FindingStatus.ABIERTO && finding.getStatus() != FindingStatus.RECHAZADO) {
            throw new BusinessRuleException("Solo se puede iniciar solventación desde ABIERTO o RECHAZADO. Estado actual: " + finding.getStatus());
        }

        finding.setStatus(FindingStatus.EN_SOLVENTACION);
        Finding updated = findingRepository.save(finding);
        auditTrailService.recordEvent(finding.getAudit(), "HALLAZGO_EN_SOLVENTACION",
                "Atención de solventación iniciada para: " + finding.getTitle());

        return findingMapper.toResponse(updated);
    }

    @Transactional
    public FindingResponse remediateFinding(Long findingId, RemediateFindingRequest request) {
        Finding finding = findDetailedFindingOrThrow(findingId);
        ensureAuditAllowsFindingChanges(finding.getAudit());

        if (finding.getStatus() == FindingStatus.SOLVENTADO) {
            throw new BusinessRuleException("Este hallazgo ya fue aprobado como SOLVENTADO");
        }
        if (finding.getStatus() == FindingStatus.EN_REVISION) {
            throw new BusinessRuleException("Este hallazgo ya tiene evidencia enviada pendiente de revisión por el auditor líder");
        }
        if (request.remediationEvidence() == null || request.remediationEvidence().isBlank()) {
            throw new BusinessRuleException("Debe proporcionar evidencia de solventación antes de enviar a revisión");
        }

        finding.setRemediationEvidence(request.remediationEvidence().trim());
        finding.setStatus(FindingStatus.EN_REVISION);

        Finding updated = findingRepository.save(finding);
        auditTrailService.recordEvent(finding.getAudit(), "HALLAZGO_EVIDENCIA_ENVIADA",
                "Evidencia enviada a revisión para hallazgo: " + finding.getTitle());

        return findingMapper.toResponse(updated);
    }

    @Transactional
    public FindingResponse approveFinding(Long findingId, String reviewNote) {
        Finding finding = findDetailedFindingOrThrow(findingId);
        ensureAuditAllowsFindingChanges(finding.getAudit());

        if (finding.getStatus() != FindingStatus.EN_REVISION) {
            throw new BusinessRuleException("Solo se puede aprobar un hallazgo que esté en estado EN_REVISION. Estado actual: " + finding.getStatus());
        }

        finding.setStatus(FindingStatus.SOLVENTADO);
        Finding updated = findingRepository.save(finding);

        String detail = "Hallazgo aprobado como SOLVENTADO: " + finding.getTitle()
                + (reviewNote != null && !reviewNote.isBlank() ? ". Nota: " + reviewNote.trim() : "");
        auditTrailService.recordEvent(finding.getAudit(), "HALLAZGO_APROBADO", detail);

        return findingMapper.toResponse(updated);
    }

    @Transactional
    public FindingResponse rejectFinding(Long findingId, String rejectionReason) {
        Finding finding = findDetailedFindingOrThrow(findingId);
        ensureAuditAllowsFindingChanges(finding.getAudit());

        if (finding.getStatus() != FindingStatus.EN_REVISION) {
            throw new BusinessRuleException("Solo se puede rechazar un hallazgo que esté en estado EN_REVISION. Estado actual: " + finding.getStatus());
        }
        if (rejectionReason == null || rejectionReason.isBlank()) {
            throw new BusinessRuleException("Debe indicar el motivo de rechazo de la evidencia");
        }

        finding.setStatus(FindingStatus.RECHAZADO);
        Finding updated = findingRepository.save(finding);
        auditTrailService.recordEvent(finding.getAudit(), "HALLAZGO_RECHAZADO",
                "Evidencia rechazada para '" + finding.getTitle() + "'. Motivo: " + rejectionReason.trim());

        return findingMapper.toResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<FindingResponse> getFindingsByAudit(Long auditId) {
        if (!auditRepository.existsById(auditId)) {
            throw new ResourceNotFoundException("Auditoría no encontrada con ID: " + auditId);
        }
        return findingRepository.findByAuditId(auditId)
                .stream()
                .map(findingMapper::toResponse)
                .toList();
    }

    private Finding findDetailedFindingOrThrow(Long findingId) {
        return findingRepository.findDetailedById(findingId)
                .orElseThrow(() -> new ResourceNotFoundException("Hallazgo no encontrado con ID: " + findingId));
    }

    private ChecklistItem resolveChecklistItem(Long auditId, Long checklistItemId) {
        if (checklistItemId == null) {
            return null;
        }
        ChecklistItem item = checklistItemRepository.findById(checklistItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Ítem de checklist no encontrado con ID: " + checklistItemId));
        if (!item.getAudit().getId().equals(auditId)) {
            throw new BusinessRuleException("El ítem de checklist #" + checklistItemId + " no pertenece a la auditoría #" + auditId);
        }
        return item;
    }

    private void ensureAuditAllowsFindingChanges(Audit audit) {
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se permiten operaciones sobre hallazgos de una auditoría CERRADA");
        }
    }
}