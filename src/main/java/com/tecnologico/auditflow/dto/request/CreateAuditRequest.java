package com.tecnologico.auditflow.dto.request;

import com.tecnologico.auditflow.validation.ValidAuditCode;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateAuditRequest(
        @NotBlank(message = "El código es obligatorio")
        @ValidAuditCode
        String code,

        @NotBlank(message = "El nombre de la auditoría es obligatorio")
        @Size(max = 150)
        String name,

        @NotBlank(message = "El área auditada es obligatoria")
        @Size(max = 100)
        String auditedArea,

        @NotNull(message = "La fecha compromiso es obligatoria")
        @FutureOrPresent(message = "La fecha compromiso no puede estar en el pasado")
        LocalDate commitmentDate,

        @NotNull(message = "El ID del auditor líder es obligatorio")
        Long leadAuditorId,

        List<@NotBlank String> initialChecklistCriteria
) {}