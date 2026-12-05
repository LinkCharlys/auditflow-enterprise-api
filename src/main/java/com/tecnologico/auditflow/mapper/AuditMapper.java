package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.AuditDetailResponse;
import com.tecnologico.auditflow.dto.response.AuditSummaryResponse;
import com.tecnologico.auditflow.dto.response.AuditTrailResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.AuditTrail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AuditMapper {

    private final ChecklistItemMapper checklistItemMapper;
    private final FindingMapper findingMapper;

    public AuditSummaryResponse toSummaryResponse(Audit audit) {
        if (audit == null) {
            return null;
        }
        String auditorName = audit.getLeadAuditor() != null
                ? audit.getLeadAuditor().getFullName()
                : null;

        return new AuditSummaryResponse(
                audit.getId(),
                audit.getCode(),
                audit.getName(),
                audit.getAuditedArea(),
                audit.getCommitmentDate(),
                audit.getStatus(),
                auditorName
        );
    }

    public AuditDetailResponse toDetailResponse(Audit audit) {
        if (audit == null) {
            return null;
        }
        String auditorName = audit.getLeadAuditor() != null
                ? audit.getLeadAuditor().getFullName()
                : null;

        List<com.tecnologico.auditflow.dto.response.ChecklistItemResponse> items = audit.getChecklistItems() != null
                ? audit.getChecklistItems().stream().map(checklistItemMapper::toResponse).toList()
                : Collections.emptyList();

        List<com.tecnologico.auditflow.dto.response.FindingResponse> findings = audit.getFindings() != null
                ? audit.getFindings().stream().map(findingMapper::toResponse).toList()
                : Collections.emptyList();

        return new AuditDetailResponse(
                audit.getId(),
                audit.getCode(),
                audit.getName(),
                audit.getAuditedArea(),
                audit.getCommitmentDate(),
                audit.getStatus(),
                audit.getEscalationReason(),
                auditorName,
                items,
                findings
        );
    }

    public AuditTrailResponse toTrailResponse(AuditTrail trail) {
        if (trail == null) {
            return null;
        }
        return new AuditTrailResponse(
                trail.getId(),
                trail.getAction(),
                trail.getDetail(),
                trail.getPerformedBy(),
                trail.getOccurredAt()
        );
    }
}