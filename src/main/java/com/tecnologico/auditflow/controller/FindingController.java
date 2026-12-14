package com.tecnologico.auditflow.controller;

import com.tecnologico.auditflow.dto.request.ApproveFindingRequest;
import com.tecnologico.auditflow.dto.request.CreateFindingRequest;
import com.tecnologico.auditflow.dto.request.RejectFindingRequest;
import com.tecnologico.auditflow.dto.request.RemediateFindingRequest;
import com.tecnologico.auditflow.dto.response.FindingResponse;
import com.tecnologico.auditflow.service.FindingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FindingController {

    private final FindingService findingService;

    @PostMapping("/audits/{auditId}/findings")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR', 'JUNIOR_AUDITOR')")
    public ResponseEntity<FindingResponse> createFinding(
            @PathVariable Long auditId,
            @Valid @RequestBody CreateFindingRequest request) {
        FindingResponse created = findingService.createFinding(auditId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/audits/{auditId}/findings")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FindingResponse>> getFindingsByAudit(@PathVariable Long auditId) {
        return ResponseEntity.ok(findingService.getFindingsByAudit(auditId));
    }

    @PatchMapping("/findings/{findingId}/start-remediation")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITED_AREA')")
    public ResponseEntity<FindingResponse> startRemediation(@PathVariable Long findingId) {
        return ResponseEntity.ok(findingService.startRemediation(findingId));
    }

    @PatchMapping("/findings/{findingId}/remediate")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITED_AREA')")
    public ResponseEntity<FindingResponse> remediateFinding(
            @PathVariable Long findingId,
            @Valid @RequestBody RemediateFindingRequest request) {
        return ResponseEntity.ok(findingService.remediateFinding(findingId, request));
    }

    @PatchMapping("/findings/{findingId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<FindingResponse> approveFinding(
            @PathVariable Long findingId,
            @Valid @RequestBody(required = false) ApproveFindingRequest request) {
        String reviewNote = (request != null) ? request.reviewNote() : null;
        return ResponseEntity.ok(findingService.approveFinding(findingId, reviewNote));
    }

    @PatchMapping("/findings/{findingId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LEAD_AUDITOR')")
    public ResponseEntity<FindingResponse> rejectFinding(
            @PathVariable Long findingId,
            @Valid @RequestBody RejectFindingRequest request) {
        return ResponseEntity.ok(findingService.rejectFinding(findingId, request.rejectionReason()));
    }
}