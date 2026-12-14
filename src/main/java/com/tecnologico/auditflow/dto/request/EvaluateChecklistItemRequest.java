package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvaluateChecklistItemRequest(

        @NotNull(message = "El resultado de cumplimiento (compliant) es obligatorio")
        Boolean compliant,

        @Size(max = 500, message = "Las observaciones no deben exceder 500 caracteres")
        String observations
) {
}