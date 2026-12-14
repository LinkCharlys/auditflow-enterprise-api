package com.tecnologico.auditflow.dto.request;

import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateFindingRequest(
        @NotBlank(message = "El título del hallazgo es obligatorio")
        @Size(max = 150)
        String title,

        @NotBlank(message = "La descripción es obligatoria")
        String description,

        @NotNull(message = "El nivel de criticidad es obligatorio")
        CriticalityLevel criticality,

        @NotNull(message = "La fecha límite es obligatoria")
        @FutureOrPresent(message = "La fecha límite debe ser hoy o futura")
        LocalDate dueDate,

        @NotNull(message = "El usuario responsable es obligatorio")
        Long responsibleUserId,

        // Opcional: criterio del checklist de la misma auditoría
        Long checklistItemId
) {}