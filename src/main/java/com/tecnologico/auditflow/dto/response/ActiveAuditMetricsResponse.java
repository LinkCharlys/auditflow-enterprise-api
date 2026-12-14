package com.tecnologico.auditflow.dto.response;

import com.tecnologico.auditflow.entity.enums.AuditStatus;

import java.time.LocalDate;

/** Resumen de una auditoría no cerrada. Se construye directamente desde JPQL. */
public record ActiveAuditMetricsResponse(
        Long auditId,
        String code,
        String name,
        AuditStatus status,
        LocalDate commitmentDate,
        Long openFindings,
        Long openCriticalFindings
) {}
