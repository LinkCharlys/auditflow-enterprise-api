package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RemediateFindingRequest(
        @NotBlank(message = "La evidencia de solventación es obligatoria")
        String remediationEvidence
) {}