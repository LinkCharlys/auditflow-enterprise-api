package com.tecnologico.auditflow.controller;

import com.tecnologico.auditflow.dto.request.AddCommentRequest;
import com.tecnologico.auditflow.dto.request.CreateAuditRequest;
import com.tecnologico.auditflow.dto.request.EscalateAuditRequest;
import com.tecnologico.auditflow.dto.request.EvaluateChecklistItemRequest;
import com.tecnologico.auditflow.dto.request.ResolveEscalationRequest;
import com.tecnologico.auditflow.dto.response.ActiveAuditMetricsResponse;
import com.tecnologico.auditflow.dto.response.AuditDetailResponse;
import com.tecnologico.auditflow.dto.response.AuditSummaryResponse;
import com.tecnologico.auditflow.dto.response.AuditTrailResponse;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.service.AuditService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audits")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> createAudit(@Valid @RequestBody CreateAuditRequest request) {
        AuditDetailResponse created = auditService.createAudit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<AuditSummaryResponse>> getAllAudits(
            @RequestParam(required = false) AuditStatus status,
            @RequestParam(required = false) String projectCode,
            @RequestParam(required = false) String area,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(auditService.getAllAudits(status, projectCode, area, pageable));
    }

    @GetMapping("/metrics")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ActiveAuditMetricsResponse>> getActiveAuditMetrics() {
        return ResponseEntity.ok(auditService.getActiveAuditMetrics());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuditDetailResponse> getAuditById(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.getAuditById(id));
    }

    @PatchMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> startAudit(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.startAudit(id));
    }

    @PatchMapping("/{id}/submit-review")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> submitForReview(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.submitForReview(id));
    }

    @PatchMapping("/{auditId}/checklist/{itemId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR', 'JUNIOR_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> evaluateChecklistItem(
            @PathVariable Long auditId,
            @PathVariable Long itemId,
            @Valid @RequestBody EvaluateChecklistItemRequest request) {
        return ResponseEntity.ok(
                auditService.evaluateChecklistItem(auditId, itemId, request.compliant(), request.observations())
        );
    }

    @PatchMapping("/{id}/escalate")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> escalateAudit(
            @PathVariable Long id,
            @Valid @RequestBody EscalateAuditRequest request) {
        return ResponseEntity.ok(auditService.escalateAudit(id, request));
    }

    @PatchMapping("/{id}/resolve-escalation")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> resolveEscalation(
            @PathVariable Long id,
            @Valid @RequestBody ResolveEscalationRequest request) {
        return ResponseEntity.ok(
                auditService.resolveEscalation(id, request.newCommitmentDate(), request.resolutionNote())
        );
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<AuditDetailResponse> closeAudit(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.closeAudit(id));
    }

    @PostMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR', 'JUNIOR_AUDITOR', 'AUDITED_AREA')")
    public ResponseEntity<AuditTrailResponse> addComment(
            @PathVariable Long id,
            @Valid @RequestBody AddCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auditService.addComment(id, request.comment()));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<AuditTrailResponse>> getAuditHistory(@PathVariable Long id) {
        return ResponseEntity.ok(auditService.getAuditHistory(id));
    }
}