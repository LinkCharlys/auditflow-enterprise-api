package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EscalateAuditRequest(
        @NotBlank(message = "El motivo del escalamiento es obligatorio")
        @Size(max = 500)
        String reason
) {}