package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.ChecklistItemResponse;
import com.tecnologico.auditflow.entity.ChecklistItem;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ChecklistItemMapper {

    ChecklistItemResponse toResponse(ChecklistItem item);
}