package com.tecnologico.auditflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "checklist_items")
public class ChecklistItem extends BaseEntity {

    @Column(nullable = false, length = 255)
    private String criterion;

    @Builder.Default
    @Column(nullable = false)
    private Boolean compliant = false;

    @Column(length = 500)
    private String observations;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audit_id", nullable = false)
    private Audit audit;
}