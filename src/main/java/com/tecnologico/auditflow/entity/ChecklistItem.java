package com.tecnologico.auditflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "checklist_items")
public class ChecklistItem extends BaseEntity {

    @Column(nullable = false, length = 255)
    private String criterion;

    @Column(nullable = false)
    private Boolean compliant = false;

    @Column(length = 500)
    private String observations;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audit_id", nullable = false)
    private Audit audit;

    public String getCriterion() { return criterion; }
    public void setCriterion(String criterion) { this.criterion = criterion; }

    public Boolean getCompliant() { return compliant; }
    public void setCompliant(Boolean compliant) { this.compliant = compliant; }

    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }

    public Audit getAudit() { return audit; }
    public void setAudit(Audit audit) { this.audit = audit; }
}