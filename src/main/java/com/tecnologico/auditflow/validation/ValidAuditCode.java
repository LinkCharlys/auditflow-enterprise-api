package com.tecnologico.auditflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = AuditCodeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidAuditCode {
    String message() default "El código de auditoría debe tener entre 3 y 15 caracteres alfanuméricos en mayúsculas (ej. OPE20, QUIKEX)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}