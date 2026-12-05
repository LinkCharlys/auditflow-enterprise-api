package com.tecnologico.auditflow.dto.response;

import java.time.LocalDateTime;

public record AuditTrailResponse(
        Long id,
        String action,
        String detail,
        String performedBy,
        LocalDateTime occurredAt
) {}