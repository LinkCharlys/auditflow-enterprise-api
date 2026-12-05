package com.tecnologico.auditflow.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AuditCodeValidator implements ConstraintValidator<ValidAuditCode, String> {

    private static final String CODE_PATTERN = "^[A-Z0-9]{3,15}$";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.matches(CODE_PATTERN);
    }
}