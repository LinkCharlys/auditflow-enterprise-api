package com.tecnologico.auditflow.dto.response;

import com.tecnologico.auditflow.entity.enums.AuditStatus;
import java.time.LocalDate;

public record AuditSummaryResponse(
        Long id,
        String code,
        String name,
        String auditedArea,
        LocalDate commitmentDate,
        AuditStatus status,
        String leadAuditorName
) {}