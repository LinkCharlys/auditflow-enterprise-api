package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.config.JpaAuditingConfig;
import com.tecnologico.auditflow.dto.response.ActiveAuditMetricsResponse;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.Finding;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.CriticalityLevel;
import com.tecnologico.auditflow.entity.enums.FindingStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class JpqlQueriesTest {

    @Autowired private AuditRepository auditRepository;
    @Autowired private FindingRepository findingRepository;
    @Autowired private UserRepository userRepository;

    private User lead;
    private Audit withFindings;
    private Audit overdue;

    @BeforeEach
    void setUp() {
        lead = userRepository.save(User.builder()
                .fullName("Líder").email("lider@auditflow.com").password("hash")
                .role(RoleName.ROLE_LEAD_AUDITOR).build());
        withFindings = saveAudit("OPE20", AuditStatus.EN_CURSO, LocalDate.now().plusDays(10));
        overdue = saveAudit("OPE21", AuditStatus.EN_REVISION, LocalDate.now().minusDays(1));
        saveAudit("OPE22", AuditStatus.CERRADA, LocalDate.now().minusDays(5));

        saveFinding(withFindings, CriticalityLevel.CRITICA, FindingStatus.ABIERTO);
        saveFinding(withFindings, CriticalityLevel.BAJA, FindingStatus.RECHAZADO);
        saveFinding(withFindings, CriticalityLevel.CRITICA, FindingStatus.SOLVENTADO);
    }

    private Audit saveAudit(String code, AuditStatus status, LocalDate commitmentDate) {
        return auditRepository.save(Audit.builder()
                .code(code).name("Auditoría " + code).auditedArea("TI")
                .commitmentDate(commitmentDate).status(status).leadAuditor(lead).build());
    }

    private void saveFinding(Audit audit, CriticalityLevel criticality, FindingStatus status) {
        findingRepository.save(Finding.builder()
                .title("Hallazgo").description("Descripción").criticality(criticality).status(status)
                .dueDate(LocalDate.now().plusDays(3)).audit(audit).responsibleUser(lead).build());
    }

    @Test
    @DisplayName("Cuenta solo los hallazgos sin solventar de la auditoría")
    void countOpenByAuditId_ignoresSolved() {
        assertEquals(2, findingRepository.countOpenByAuditId(withFindings.getId(), FindingStatus.SOLVENTADO));
        assertEquals(0, findingRepository.countOpenByAuditId(overdue.getId(), FindingStatus.SOLVENTADO));
    }

    @Test
    @DisplayName("Métricas: excluye cerradas y agrega hallazgos abiertos y críticos")
    void activeAuditMetrics_aggregatesPerAudit() {
        List<ActiveAuditMetricsResponse> metrics = auditRepository.findActiveAuditMetrics(
                AuditStatus.CERRADA, FindingStatus.SOLVENTADO, CriticalityLevel.CRITICA);

        assertEquals(List.of("OPE21", "OPE20"), metrics.stream().map(ActiveAuditMetricsResponse::code).toList());
        assertEquals(0L, metrics.get(0).openFindings());
        assertEquals(0L, metrics.get(0).openCriticalFindings());
        assertEquals(2L, metrics.get(1).openFindings());
        assertEquals(1L, metrics.get(1).openCriticalFindings());
    }

    @Test
    @DisplayName("Vencidas: filtra por estado y fecha compromiso")
    void findOverdue_filtersByStatusAndDate() {
        List<Audit> result = auditRepository.findOverdue(
                List.of(AuditStatus.EN_CURSO, AuditStatus.EN_REVISION), LocalDate.now());

        assertEquals(List.of("OPE21"), result.stream().map(Audit::getCode).toList());
    }
}
