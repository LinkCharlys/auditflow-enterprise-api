package com.tecnologico.auditflow.security;

import com.tecnologico.auditflow.entity.Audit;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.AuditStatus;
import com.tecnologico.auditflow.entity.enums.RoleName;
import com.tecnologico.auditflow.repository.AuditRepository;
import com.tecnologico.auditflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Flujo completo sin simulaciones: JWT, controlador, servicio, bitácora y base H2. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditCommentFlowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private UserRepository userRepository;
    @Autowired private AuditRepository auditRepository;

    private Audit audit;
    private String bearer;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(User.builder()
                .fullName("Responsable de área").email("area.flujo@auditflow.com").password("hash")
                .role(RoleName.ROLE_AUDITED_AREA).build());
        audit = auditRepository.save(Audit.builder()
                .code("FLUJO1").name("Auditoría de flujo").auditedArea("TI")
                .commitmentDate(LocalDate.now().plusDays(10))
                .status(AuditStatus.EN_CURSO).leadAuditor(user).build());
        bearer = "Bearer " + jwtService.generateToken(userDetailsService.loadUserByUsername(user.getEmail()));
    }

    @Test
    @DisplayName("El comentario queda en la bitácora a nombre del usuario del token")
    void comment_isRecordedWithJwtUser() throws Exception {
        mockMvc.perform(post("/api/v1/audits/{id}/comments", audit.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"Adjuntamos evidencia mañana\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("COMMENT_ADDED"))
                .andExpect(jsonPath("$.performedBy").value("area.flujo@auditflow.com"));

        mockMvc.perform(get("/api/v1/audits/{id}/history", audit.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].detail").value("Adjuntamos evidencia mañana"));
    }

    @Test
    @DisplayName("Un comentario vacío responde 400")
    void blankComment_isBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/audits/{id}/comments", audit.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.comment").exists());
    }
}
