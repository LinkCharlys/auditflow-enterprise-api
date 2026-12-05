package com.tecnologico.auditflow.dto.response;

public record ChecklistItemResponse(Long id, String criterion, Boolean compliant, String observations) {}