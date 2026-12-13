package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateAuditRequest;
import com.tecnologico.auditflow.dto.request.EscalateAuditRequest;
import com.tecnologico.auditflow.dto.response.AuditDetailResponse;
import com.tecnologico.auditflow.dto.response.AuditSummaryResponse;
import com.tecnologico.auditflow.dto.response.AuditTrailResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.ChecklistItem;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.AuditMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private final AuditRepository auditRepository;
    private final UserRepository userRepository;
    private final FindingRepository findingRepository;
    private final AuditTrailRepository auditTrailRepository;
    private final AuditTrailService auditTrailService;
    private final AuditMapper auditMapper;

    public AuditService(AuditRepository auditRepository,
                        UserRepository userRepository,
                        FindingRepository findingRepository,
                        AuditTrailRepository auditTrailRepository,
                        AuditTrailService auditTrailService,
                        AuditMapper auditMapper) {
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
        this.findingRepository = findingRepository;
        this.auditTrailRepository = auditTrailRepository;
        this.auditTrailService = auditTrailService;
        this.auditMapper = auditMapper;
    }

    @Transactional
    public AuditDetailResponse createAudit(CreateAuditRequest request) {
        if (auditRepository.existsByCode(request.code())) {
            throw new BusinessRuleException("Ya existe una auditoría registrada con el código: " + request.code());
        }

        User leadAuditor = userRepository.findById(request.leadAuditorId())
                .orElseThrow(() -> new ResourceNotFoundException("Auditor líder no encontrado con ID: " + request.leadAuditorId()));

        Audit audit = new Audit();
        audit.setCode(request.code());
        audit.setName(request.name());
        audit.setAuditedArea(request.auditedArea());
        audit.setCommitmentDate(request.commitmentDate());
        audit.setStatus(AuditStatus.PLANEADA);
        audit.setLeadAuditor(leadAuditor);

        if (request.initialChecklistCriteria() != null) {
            for (String criterion : request.initialChecklistCriteria()) {
                ChecklistItem item = new ChecklistItem();
                item.setCriterion(criterion);
                item.setCompliant(false);
                item.setAudit(audit);
                audit.getChecklistItems().add(item);
            }
        }

        Audit saved = auditRepository.save(audit);
        auditTrailService.recordEvent(saved, "AUDITORIA_CREADA",
                "Auditoría creada para el área '" + saved.getAuditedArea() + "' con fecha compromiso " + saved.getCommitmentDate());

        return auditMapper.toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<AuditSummaryResponse> getAllAudits(AuditStatus status, Pageable pageable) {
        Page<Audit> page = (status != null)
                ? auditRepository.findByStatus(status, pageable)
                : auditRepository.findAll(pageable);
        return page.map(auditMapper::toSummaryResponse);
    }

    @Transactional(readOnly = true)
    public AuditDetailResponse getAuditById(Long id) {
        Audit audit = findAuditOrThrow(id);
        return auditMapper.toDetailResponse(audit);
    }

    @Transactional
    public AuditDetailResponse startAudit(Long id) {
        Audit audit = findAuditOrThrow(id);
        if (audit.getStatus() != AuditStatus.PLANEADA) {
            throw new BusinessRuleException("Solo se puede iniciar una auditoría en estado PLANEADA. Estado actual: " + audit.getStatus());
        }
        audit.setStatus(AuditStatus.EN_CURSO);
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_INICIADA", "Ejecución de auditoría iniciada");
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse escalateAudit(Long id, EscalateAuditRequest request) {
        Audit audit = findAuditOrThrow(id);
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se puede escalar una auditoría que ya está cerrada (CERRADA)");
        }
        audit.setStatus(AuditStatus.ESCALADA);
        audit.setEscalationReason(request.reason());
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_ESCALADA_MANUAL", "Escalamiento manual: " + request.reason());
        return auditMapper.toDetailResponse(updated);
    }

    @Transactional
    public AuditDetailResponse closeAudit(Long id) {
        Audit audit = findAuditOrThrow(id);
        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("La auditoría ya se encuentra cerrada");
        }

        long pendingFindings = findingRepository.countByAuditIdAndStatusNot(id, FindingStatus.SOLVENTADO);
        if (pendingFindings > 0) {
            throw new BusinessRuleException("No se puede cerrar la auditoría porque tiene " + pendingFindings + " hallazgo(s) sin solventar");
        }

        audit.setStatus(AuditStatus.CERRADA);
        Audit updated = auditRepository.save(audit);
        auditTrailService.recordEvent(updated, "AUDITORIA_CERRADA", "Auditoría cerrada formalmente sin hallazgos pendientes");
        return auditMapper.toDetailResponse(updated);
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

    private Audit findAuditOrThrow(Long id) {
        return auditRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auditoría no encontrada con ID: " + id));
    }
}