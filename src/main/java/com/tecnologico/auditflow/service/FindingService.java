package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.dto.request.CreateFindingRequest;
import com.tecnologico.auditflow.dto.request.RemediateFindingRequest;
import com.tecnologico.auditflow.dto.response.FindingResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.exception.BusinessRuleException;
import com.tecnologico.auditflow.exception.ResourceNotFoundException;
import com.tecnologico.auditflow.mapper.FindingMapper;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.FindingRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FindingService {

    private final FindingRepository findingRepository;
    private final AuditRepository auditRepository;
    private final UserRepository userRepository;
    private final AuditTrailService auditTrailService;
    private final FindingMapper findingMapper;

    public FindingService(FindingRepository findingRepository,
                          AuditRepository auditRepository,
                          UserRepository userRepository,
                          AuditTrailService auditTrailService,
                          FindingMapper findingMapper) {
        this.findingRepository = findingRepository;
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
        this.auditTrailService = auditTrailService;
        this.findingMapper = findingMapper;
    }

    @Transactional
    public FindingResponse createFinding(Long auditId, CreateFindingRequest request) {
        Audit audit = auditRepository.findById(auditId)
                .orElseThrow(() -> new ResourceNotFoundException("Auditoría no encontrada con ID: " + auditId));

        if (audit.getStatus() == AuditStatus.CERRADA) {
            throw new BusinessRuleException("No se pueden registrar hallazgos en una auditoría cerrada");
        }

        User responsible = userRepository.findById(request.responsibleUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario responsable no encontrado con ID: " + request.responsibleUserId()));

        Finding finding = new Finding();
        finding.setTitle(request.title());
        finding.setDescription(request.description());
        finding.setCriticality(request.criticality());
        finding.setStatus(FindingStatus.ABIERTO);
        finding.setDueDate(request.dueDate());
        finding.setAudit(audit);
        finding.setResponsibleUser(responsible);

        Finding saved = findingRepository.save(finding);
        auditTrailService.recordEvent(audit, "HALLAZGO_CREADO",
                "Hallazgo registrado [" + saved.getCriticality() + "]: " + saved.getTitle());

        return findingMapper.toResponse(saved);
    }

    @Transactional
    public FindingResponse remediateFinding(Long findingId, RemediateFindingRequest request) {
        Finding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new ResourceNotFoundException("Hallazgo no encontrado con ID: " + findingId));

        if (finding.getStatus() == FindingStatus.SOLVENTADO) {
            throw new BusinessRuleException("Este hallazgo ya fue marcado como solventado");
        }

        finding.setRemediationEvidence(request.remediationEvidence());
        finding.setStatus(FindingStatus.SOLVENTADO);

        Finding updated = findingRepository.save(finding);
        auditTrailService.recordEvent(finding.getAudit(), "HALLAZGO_SOLVENTADO",
                "Hallazgo solventado: " + finding.getTitle());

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
}