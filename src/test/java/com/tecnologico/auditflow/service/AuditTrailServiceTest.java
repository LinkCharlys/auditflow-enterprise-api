package com.tecnologico.auditflow.service;

import com.tecnologico.auditflow.entity.AuditTrail;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.repository.AuditTrailRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditTrailServiceTest {

    @Mock private AuditTrailRepository auditTrailRepository;

    @InjectMocks private AuditTrailService auditTrailService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private AuditTrail savedTrail() {
        ArgumentCaptor<AuditTrail> captor = ArgumentCaptor.forClass(AuditTrail.class);
        verify(auditTrailRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("La cronología registra al usuario autenticado")
    void recordEvent_usesAuthenticatedUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("lead@auditflow.com", null, List.of()));

        auditTrailService.recordEvent(TestData.audit(1L, AuditStatus.EN_CURSO), "ACCION", "detalle");

        assertEquals("lead@auditflow.com", savedTrail().getPerformedBy());
    }

    @Test
    @DisplayName("Sin sesión registra SYSTEM y recorta el detalle a 500 caracteres")
    void recordEvent_withoutSession_usesSystemAndTruncates() {
        auditTrailService.recordEvent(TestData.audit(1L, AuditStatus.EN_CURSO), "ACCION", "x".repeat(600));

        AuditTrail trail = savedTrail();
        assertEquals("SYSTEM", trail.getPerformedBy());
        assertEquals(500, trail.getDetail().length());
    }
}
