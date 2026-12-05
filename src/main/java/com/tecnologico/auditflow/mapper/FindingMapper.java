package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.FindingResponse;
import com.tecnologico.auditflow.entity.Finding;
import org.springframework.stereotype.Component;

@Component
public class FindingMapper {

    public FindingResponse toResponse(Finding entity) {
        if (entity == null) {
            return null;
        }
        String responsibleName = entity.getResponsibleUser() != null
                ? entity.getResponsibleUser().getFullName()
                : null;

        return new FindingResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getCriticality(),
                entity.getStatus(),
                entity.getDueDate(),
                responsibleName,
                entity.getRemediationEvidence()
        );
    }
}