package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.FindingResponse;
import com.tecnologico.auditflow.entity.Finding;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FindingMapper {

    @Mapping(target = "responsibleUserName", source = "responsibleUser.fullName")
    FindingResponse toResponse(Finding entity);
}