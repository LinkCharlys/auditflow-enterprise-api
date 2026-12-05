package com.tecnologico.auditflow.dto.response;

import com.tecnologico.auditflow.entity.enums.AuditStatus;
import java.time.LocalDate;
import java.util.List;

public record AuditDetailResponse(
        Long id,
        String code,
        String name,
        String auditedArea,
        LocalDate commitmentDate,
        AuditStatus status,
        String escalationReason,
        String leadAuditorName,
        List<ChecklistItemResponse> checklistItems,
        List<FindingResponse> findings
) {}