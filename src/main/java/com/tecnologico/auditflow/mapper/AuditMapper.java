package com.tecnologico.auditflow.mapper;

import com.tecnologico.auditflow.dto.response.AuditDetailResponse;
import com.tecnologico.auditflow.dto.response.AuditSummaryResponse;
import com.tecnologico.auditflow.dto.response.AuditTrailResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.AuditTrail;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {ChecklistItemMapper.class, FindingMapper.class})
public interface AuditMapper {

    @Mapping(target = "leadAuditorName", source = "leadAuditor.fullName")
    AuditSummaryResponse toSummaryResponse(Audit audit);

    @Mapping(target = "leadAuditorName", source = "leadAuditor.fullName")
    AuditDetailResponse toDetailResponse(Audit audit);

    AuditTrailResponse toTrailResponse(AuditTrail trail);
}