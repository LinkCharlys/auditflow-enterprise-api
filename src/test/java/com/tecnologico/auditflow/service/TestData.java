package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;

import java.time.LocalDate;

/** Objetos de dominio para las pruebas unitarias. */
final class TestData {

    private TestData() {
    }

    static User user(Long id, RoleName role, boolean active) {
        User user = User.builder()
                .fullName("Usuario " + id)
                .email("usuario" + id + "@auditflow.com")
                .password("hash")
                .role(role)
                .active(active)
                .build();
        user.setId(id);
        return user;
    }

    static Audit audit(Long id, AuditStatus status) {
        Audit audit = Audit.builder()
                .code("AUD" + id)
                .name("Auditoría " + id)
                .auditedArea("TI")
                .commitmentDate(LocalDate.now().plusDays(10))
                .status(status)
                .leadAuditor(user(2L, RoleName.ROLE_LEAD_AUDITOR, true))
                .build();
        audit.setId(id);
        return audit;
    }

    static Finding finding(Long id, Audit audit, FindingStatus status) {
        Finding finding = Finding.builder()
                .title("Hallazgo " + id)
                .description("Descripción")
                .criticality(CriticalityLevel.CRITICA)
                .status(status)
                .dueDate(LocalDate.now().plusDays(5))
                .audit(audit)
                .responsibleUser(user(4L, RoleName.ROLE_AUDITED_AREA, true))
                .build();
        finding.setId(id);
        return finding;
    }
}
