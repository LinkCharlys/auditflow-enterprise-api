package com.tecnologico.auditflow.repository;

import com.tecnologico.auditflow.config.JpaAuditingConfig;
import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class AuditSpecificationTest {

    @Autowired private AuditRepository auditRepository;
    @Autowired private UserRepository userRepository;

    private User lead;

    @BeforeEach
    void setUp() {
        lead = userRepository.save(User.builder()
                .fullName("Líder").email("lider@auditflow.com").password("hash")
                .role(RoleName.ROLE_LEAD_AUDITOR).build());
        saveAudit("OPE20", "Desarrollo Core", AuditStatus.EN_CURSO);
        saveAudit("OPE21", "Infraestructura Cloud", AuditStatus.PLANEADA);
        saveAudit("QUIKEX", "Infraestructura Cloud", AuditStatus.EN_CURSO);
    }

    private void saveAudit(String code, String area, AuditStatus status) {
        auditRepository.save(Audit.builder()
                .code(code).name("Auditoría " + code).auditedArea(area)
                .commitmentDate(LocalDate.now().plusDays(10))
                .status(status).leadAuditor(lead).build());
    }

    private List<String> codes(AuditStatus status, String projectCode, String area) {
        return auditRepository.findAll(AuditSpecification.withFilters(status, projectCode, area), PageRequest.of(0, 10))
                .map(Audit::getCode).stream().sorted().toList();
    }

    @Test
    @DisplayName("Sin filtros devuelve todas las auditorías")
    void withoutFilters_returnsAll() {
        assertEquals(List.of("OPE20", "OPE21", "QUIKEX"), codes(null, null, "  "));
    }

    @Test
    @DisplayName("Filtra por estado")
    void filtersByStatus() {
        assertEquals(List.of("OPE20", "QUIKEX"), codes(AuditStatus.EN_CURSO, null, null));
    }

    @Test
    @DisplayName("Filtra por código y área sin distinguir mayúsculas")
    void filtersByCodeAndAreaIgnoringCase() {
        assertEquals(List.of("OPE20", "OPE21"), codes(null, "ope", null));
        assertEquals(List.of("OPE21", "QUIKEX"), codes(null, null, "CLOUD"));
    }

    @Test
    @DisplayName("Los filtros se combinan con AND")
    void combinesFilters() {
        assertEquals(List.of("QUIKEX"), codes(AuditStatus.EN_CURSO, null, "cloud"));
    }

    @Test
    @DisplayName("Los comodines de LIKE se tratan como texto")
    void likeWildcardsAreLiteral() {
        assertEquals(List.of(), codes(null, "%", null));
        assertEquals(List.of(), codes(null, "OPE_0", null));
    }

    @Test
    @DisplayName("La paginación respeta los filtros")
    void paginationUsesFilteredTotal() {
        Page<Audit> page = auditRepository.findAll(
                AuditSpecification.withFilters(null, "OPE", null), PageRequest.of(0, 1));

        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getContent().size());
    }
}
