package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/** Filtros dinámicos de auditorías. Un criterio vacío no agrega condición a la consulta. */
public final class AuditSpecification {

    private static final char ESCAPE = '\\';

    private AuditSpecification() {
    }

    public static Specification<Audit> withFilters(AuditStatus status, String projectCode, String area) {
        return Specification.allOf(hasStatus(status), codeContains(projectCode), areaContains(area));
    }

    public static Specification<Audit> hasStatus(AuditStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<Audit> codeContains(String projectCode) {
        return containsIgnoreCase("code", projectCode);
    }

    public static Specification<Audit> areaContains(String area) {
        return containsIgnoreCase("auditedArea", area);
    }

    private static Specification<Audit> containsIgnoreCase(String attribute, String value) {
        return (root, query, cb) -> {
            if (value == null || value.isBlank()) {
                return null;
            }
            // % y _ se buscan como texto, no como comodines
            String escaped = value.trim().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            return cb.like(cb.lower(root.get(attribute)), "%" + escaped + "%", ESCAPE);
        };
    }
}
