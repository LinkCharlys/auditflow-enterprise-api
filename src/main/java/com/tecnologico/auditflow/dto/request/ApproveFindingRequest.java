package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.Size;

public record ApproveFindingRequest(

        @Size(max = 400, message = "La nota de aprobación no debe exceder 400 caracteres")
        String reviewNote
) {
}