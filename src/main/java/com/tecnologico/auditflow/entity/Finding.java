package com.tecnologico.auditflow.entity;

import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "findings")
public class Finding extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CriticalityLevel criticality;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FindingStatus status = FindingStatus.ABIERTO;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "remediation_evidence", columnDefinition = "TEXT")
    private String remediationEvidence;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audit_id", nullable = false)
    private Audit audit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responsible_user_id", nullable = false)
    private User responsibleUser;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public CriticalityLevel getCriticality() { return criticality; }
    public void setCriticality(CriticalityLevel criticality) { this.criticality = criticality; }

    public FindingStatus getStatus() { return status; }
    public void setStatus(FindingStatus status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public String getRemediationEvidence() { return remediationEvidence; }
    public void setRemediationEvidence(String remediationEvidence) { this.remediationEvidence = remediationEvidence; }

    public Audit getAudit() { return audit; }
    public void setAudit(Audit audit) { this.audit = audit; }

    public User getResponsibleUser() { return responsibleUser; }
    public void setResponsibleUser(User responsibleUser) { this.responsibleUser = responsibleUser; }
}