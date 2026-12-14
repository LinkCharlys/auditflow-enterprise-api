package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateAuditRequest;
import com.tecnologico.auditflow.dto.request.EscalateAuditRequest;
import com.tecnologico.auditflow.dto.response.ActiveAuditMetricsResponse;
import com.tecnologico.auditflow.dto.response.AuditDetailResponse;
import com.tecnologico.auditflow.dto.response.AuditSummaryResponse;
import com.tecnologico.auditflow.dto.response.AuditTrailResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.ChecklistItem;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.DuplicateResourceException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.AuditMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.AuditSpecification;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditService {

    private static final int MAX_CRITERION_LENGTH = 255;

    private final AuditRepository auditRepository;
    private final UserRepository userRepository;
    private final FindingRepository findingRepository;
    private final AuditTrailRepository auditTrailRepository;
    private final AuditTrailService auditTrailService;
    private final AuditMapper auditMapper;

    @Transactional
    public AuditDetailResponse createAudit(CreateAuditRequest request) {
        if (auditRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("Ya existe una auditoría registrada con el código: " + request.code());
        }

        User leadAuditor = userRepository.findById(request.leadAuditorId())
                .orElseThrow(() -> new ResourceNotFoundException("Auditor líder no encontrado con ID: " + request.leadAuditorId()));

        if (!Boolean.TRUE.equals(leadAuditor.getActive())) {
            throw new BusinessRuleException("El auditor líder asignado se encuentra inactivo: " + leadAuditor.getEmail());
        }
        if (leadAuditor.getRole() != RoleName.ROLE_LEAD_AUDITOR && leadAuditor.getRole() != RoleName.ROLE_ADMIN) {
            throw new BusinessRuleException("El usuario asignado no tiene rol de Auditor Líder o Administrador");
        }

        Audit audit = Audit.builder()
                .code(request.code())
                .name(request.name())
                .auditedArea(request.auditedArea())
                .commitmentDate(request.commitmentDate())
                .status(AuditStatus.PLANEADA)
                .leadAuditor(leadAuditor)
                .build();

        if (request.initialChecklistCriteria() != null) {
            for (String criterion : request.initialChecklistCriteria()) {
                if (criterion == null || criterion.isBlank()) {
                    throw new BusinessRuleException("Los criterios del checklist no pueden estar vacíos");
                }
                if (criterion.length() > MAX_CRITERION_LENGTH) {
                    throw new BusinessRuleException("Cada criterio del checklist no debe exceder " + MAX_CRITERION_LENGTH + " caracteres");
                }
                ChecklistItem item = ChecklistItem.builder()
                        .criterion(criterion.trim())
                        .compliant(false)
                        .audit(audit)
                        .build();
                audit.getChecklistItems().add(item);
            }
        }

        Audit saved = auditRepository.save(audit);
        auditTrailService.recordEvent(saved, "AUDITORIA_CREADA",
                "Auditoría creada para el área '" + saved.getAuditedArea() + "' con fecha compromiso " + saved.getCommitmentDate());

        return auditMapper.toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<AuditSummaryResponse> getAllAudits(AuditStatus status, String projectCode, String area, Pageable pageable) {
        Page<Audit> page = auditRepository.findAll(AuditSpecification.withFilters(status, projectCode, area), pageable);
        return page.map(auditMapper::toSummaryResponse);
    }

    @Transactional(readOnly = true)
    public List<ActiveAuditMetricsResponse> getActiveAuditMetrics() {
        return auditRepository.findActiveAuditMetrics(
                AuditStatus.CERRADA, FindingStatus.SOLVENTADO, CriticalityLevel.CRITICA);
    }

    @Transactional(readOnly = true)
    public AuditDetailResponse getAuditById(Long id) {
        Audit audit = findDetailedAuditOrThrow(id);
        return auditMapper.toDetailResponse(audit);
    }

    @Transactional
    public AuditDetailResponse startAudit(Long id) {
        Audit audit = findDetailedAuditOrThrow(id);
        if (audit.getStatus() != AuditStatus.PLANEADA) {
            throw new BusinessRuleException("Solo se puede iniciar una auditoría en estado PLANEADA. Estado actual: " + audit.getStatus());
        }
        audit.setStatus(AuditStatus.EN_CURSO);
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_INICIADA", "Ejecución de auditoría iniciada");
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse submitForReview(Long id) {
        Audit audit = findDetailedAuditOrThrow(id);
        if (audit.getStatus() != AuditStatus.EN_CURSO) {
            throw new BusinessRuleException("Solo se puede enviar a revisión una auditoría en estado EN_CURSO. Estado actual: " + audit.getStatus());
        }
        audit.setStatus(AuditStatus.EN_REVISION);
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_ENVIADA_A_REVISION", "Auditoría enviada a fase de revisión final");
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse evaluateChecklistItem(Long auditId, Long itemId, boolean compliant, String observations) {
        Audit audit = findDetailedAuditOrThrow(auditId);
        ensureAuditIsModifiable(audit);

        if (audit.getStatus() == AuditStatus.PLANEADA) {
            throw new BusinessRuleException("Debe iniciar la auditoría (EN_CURSO) antes de evaluar el checklist");
        }

        ChecklistItem item = audit.getChecklistItems().stream()
                .filter(ci -> ci.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Ítem de checklist no encontrado con ID: " + itemId));

        item.setCompliant(compliant);
        item.setObservations(observations);

        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "CHECKLIST_ITEM_EVALUADO",
                "Ítem #" + itemId + " ('" + item.getCriterion() + "') marcado como " + (compliant ? "CUMPLE" : "NO CUMPLE"));
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse escalateAudit(Long id, EscalateAuditRequest request) {
        Audit audit = findDetailedAuditOrThrow(id);
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se puede escalar una auditoría que ya está cerrada (CERRADA)");
        }
        if (audit.getStatus() == AuditStatus.ESCALADA) {
            throw new BusinessRuleException("La auditoría ya se encuentra en estado ESCALADA");
        }
        audit.setStatus(AuditStatus.ESCALADA);
        audit.setEscalationReason(request.reason());
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_ESCALADA_MANUAL", "Escalamiento manual: " + request.reason());
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse resolveEscalation(Long id, LocalDate newCommitmentDate, String resolutionNote) {
        Audit audit = findDetailedAuditOrThrow(id);
        if (audit.getStatus() != AuditStatus.ESCALADA) {
            throw new BusinessRuleException("Solo se puede resolver el escalamiento de una auditoría en estado ESCALADA. Estado actual: " + audit.getStatus());
        }
        if (newCommitmentDate == null || newCommitmentDate.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("La nueva fecha compromiso debe ser igual o posterior a hoy");
        }
        if (resolutionNote == null || resolutionNote.isBlank()) {
            throw new BusinessRuleException("Debe proporcionar una nota de resolución del escalamiento");
        }

        LocalDate today = LocalDate.now();
        List<Finding> overdueFindings = audit.getFindings().stream()
                .filter(f -> f.getStatus() != FindingStatus.SOLVENTADO && f.getDueDate() != null && f.getDueDate().isBefore(today))
                .toList();

        audit.setStatus(AuditStatus.EN_CURSO);
        audit.setCommitmentDate(newCommitmentDate);
        audit.setEscalationReason(null);

        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_ESCALAMIENTO_RESUELTO",
                "Escalamiento resuelto; nueva fecha compromiso: " + newCommitmentDate + ". Nota: " + resolutionNote);

        for (Finding finding : overdueFindings) {
            LocalDate previousDueDate = finding.getDueDate();
            finding.setDueDate(newCommitmentDate);
            auditTrailService.recordEvent(updated, "HALLAZGO_FECHA_REPROGRAMADA",
                    "Fecha límite del hallazgo #" + finding.getId() + " ('" + finding.getTitle()
                            + "') reprogramada de " + previousDueDate + " a " + newCommitmentDate);
        }

        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse closeAudit(Long id) {
        Audit audit = findDetailedAuditOrThrow(id);
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("La auditoría ya se encuentra cerrada");
        }
        if (audit.getStatus() == AuditStatus.ESCALADA) {
            throw new BusinessRuleException("No se puede cerrar una auditoría en estado ESCALADA; primero debe resolverse el escalamiento");
        }
        if (audit.getStatus() != AuditStatus.EN_REVISION) {
            throw new BusinessRuleException("Solo se puede cerrar una auditoría que esté en estado EN_REVISION. Estado actual: " + audit.getStatus());
        }

        long pendingFindings = findingRepository.countOpenByAuditId(id, FindingStatus.SOLVENTADO);
        if (pendingFindings > 0) {
            throw new BusinessRuleException("No se puede cerrar la auditoría porque tiene " + pendingFindings + " hallazgo(s) sin solventar");
        }

        audit.setStatus(AuditStatus.CERRADA);
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_CERRADA", "Auditoría cerrada formalmente sin hallazgos pendientes");
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditTrailResponse addComment(Long id, String comment) {
        Audit audit = auditRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auditoría no encontrada con ID: " + id));
        // Una auditoría ESCALADA sí admite comentarios: sirven para acordar su resolución
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se permiten comentarios sobre una auditoría CERRADA");
        }
        return auditMapper.toTrailResponse(auditTrailService.recordEvent(audit, "COMMENT_ADDED", comment.trim()));
    }

    @Transactional(readOnly = true)
    public List<AuditTrailResponse> getAuditHistory(Long id) {
        if (!auditRepository.existsById(id)) {
            throw new ResourceNotFoundException("Auditoría no encontrada con ID: " + id);
        }
        return auditTrailRepository.findByAuditIdOrderByOccurredAtDesc(id)
                .stream()
                .map(auditMapper::toTrailResponse)
                .toList();
    }

    private void ensureAuditIsModifiable(Audit audit) {
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se permiten modificaciones sobre una auditoría CERRADA");
        }
        if (audit.getStatus() == AuditStatus.ESCALADA) {
            throw new BusinessRuleException("La auditoría está ESCALADA y bloqueada para modificaciones operativas hasta que se resuelva el escalamiento");
        }
    }

    private Audit findDetailedAuditOrThrow(Long id) {
        return auditRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auditoría no encontrada con ID: " + id));
    }
}