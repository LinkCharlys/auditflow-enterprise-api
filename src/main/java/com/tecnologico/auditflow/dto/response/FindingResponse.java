package com.tecnologico.auditflow.dto.response;

import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import java.time.LocalDate;

public record FindingResponse(
        Long id,
        String title,
        String description,
        CriticalityLevel criticality,
        FindingStatus status,
        LocalDate dueDate,
        String responsibleUserName,
        String remediationEvidence,
        Long checklistItemId
) {}