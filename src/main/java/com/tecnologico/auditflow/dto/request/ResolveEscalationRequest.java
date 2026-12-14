package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ResolveEscalationRequest(

        @NotNull(message = "La nueva fecha compromiso es obligatoria")
        @FutureOrPresent(message = "La nueva fecha compromiso debe ser hoy o una fecha futura")
        LocalDate newCommitmentDate,

        @NotBlank(message = "La nota de resolución del escalamiento es obligatoria")
        @Size(max = 400, message = "La nota de resolución no debe exceder 400 caracteres")
        String resolutionNote
) {
}