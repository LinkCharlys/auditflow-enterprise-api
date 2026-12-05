package com.tecnologico.auditflow.dto.response;

public record AuthResponse(String token, String type, String email, String role) {}