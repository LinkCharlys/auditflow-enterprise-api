package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectFindingRequest(

        @NotBlank(message = "El motivo de rechazo es obligatorio")
        @Size(max = 400, message = "El motivo de rechazo no debe exceder 400 caracteres")
        String rejectionReason
) {
}