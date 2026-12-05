package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.ChecklistItemResponse;
import com.tecnologico.auditflow.entity.ChecklistItem;
import org.springframework.stereotype.Component;

@Component
public class ChecklistItemMapper {

    public ChecklistItemResponse toResponse(ChecklistItem entity) {
        if (entity == null) {
            return null;
        }
        return new ChecklistItemResponse(
                entity.getId(),
                entity.getCriterion(),
                entity.getCompliant(),
                entity.getObservations()
        );
    }
}