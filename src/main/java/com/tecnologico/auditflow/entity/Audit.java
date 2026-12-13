package com.tecnologico.auditflow.entity;

import com.tecnologico.auditflow.entity.enums.AuditStatus;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuditStatus status = AuditStatus.PLANEADA;

    @Column(name = "escalation_reason", length = 500)
    private String escalationReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_auditor_id", nullable = false)
    private User leadAuditor;

    @OneToMany(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChecklistItem> checklistItems = new ArrayList<>();

    @OneToMany(mappedBy = "audit", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Finding> findings = new ArrayList<>();

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAuditedArea() { return auditedArea; }
    public void setAuditedArea(String auditedArea) { this.auditedArea = auditedArea; }

    public LocalDate getCommitmentDate() { return commitmentDate; }
    public void setCommitmentDate(LocalDate commitmentDate) { this.commitmentDate = commitmentDate; }

    public AuditStatus getStatus() { return status; }
    public void setStatus(AuditStatus status) { this.status = status; }

    public String getEscalationReason() { return escalationReason; }
    public void setEscalationReason(String escalationReason) { this.escalationReason = escalationReason; }

    public User getLeadAuditor() { return leadAuditor; }
    public void setLeadAuditor(User leadAuditor) { this.leadAuditor = leadAuditor; }

    public List<ChecklistItem> getChecklistItems() { return checklistItems; }
    public void setChecklistItems(List<ChecklistItem> checklistItems) { this.checklistItems = checklistItems; }

    public List<Finding> getFindings() { return findings; }
    public void setFindings(List<Finding> findings) { this.findings = findings; }
}