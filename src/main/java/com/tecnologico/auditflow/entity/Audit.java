package com.tecnologico.auditflow.entity;

import com.tecnologico.auditflow.entity.enums.AuditStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "audits")
public class Audit extends BaseEntity {

    @Column(nullable = false, unique = true, length = 15)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "audited_area", nullable = false, length = 100)
    private String auditedArea;

    @Column(name = "commitment_date", nullable = false)
    private LocalDate commitmentDate;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditStatus status = AuditStatus.PLANEADA;

    @Column(name = "escalation_reason", length = 500)
    private String escalationReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_auditor_id", nullable = false)
    private User leadAuditor;

    @Builder.Default
    @OneToMany(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChecklistItem> checklistItems = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Finding> findings = new ArrayList<>();
}