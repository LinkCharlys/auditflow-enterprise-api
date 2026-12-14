package com.tecnologico.auditflow.security;

import com.tecnologico.auditflow.config.SecurityConfig;
import com.tecnologico.auditflow.controller.AuditController;
import com.tecnologico.auditflow.controller.AuthController;
import com.tecnologico.auditflow.controller.FindingController;
import com.tecnologico.auditflow.entity.User;
import com.tecnologico.auditflow.entity.enums.RoleName;
import com.tecnologico.auditflow.repository.UserRepository;
import com.tecnologico.auditflow.service.AuditService;
import com.tecnologico.auditflow.service.FindingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static com.tecnologico.auditflow.entity.enums.RoleName.ROLE_ADMIN;
import static com.tecnologico.auditflow.entity.enums.RoleName.ROLE_AUDITED_AREA;
import static com.tecnologico.auditflow.entity.enums.RoleName.ROLE_JUNIOR_AUDITOR;
import static com.tecnologico.auditflow.entity.enums.RoleName.ROLE_LEAD_AUDITOR;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cadena de seguridad real (filtro JWT, UserDetailsService, @PreAuthorize) con los servicios simulados.
 */
@WebMvcTest(controllers = {AuditController.class, FindingController.class, AuthController.class})
@Import({SecurityConfig.class, JwtService.class, CustomUserDetailsService.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
@ActiveProfiles("test")
class SecurityRbacTest {

    private static final String PASSWORD = "Clave-de-prueba-1";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private AuditService auditService;
    @MockitoBean private FindingService findingService;

    private record Endpoint(HttpMethod method, String path, String body, int okStatus, Set<RoleName> allowed) {
    }

    private static List<Endpoint> endpoints() {
        String date = LocalDate.now().plusDays(30).toString();
        String audit = """
                {"code":"TEST01","name":"n","auditedArea":"a","commitmentDate":"%s","leadAuditorId":2}""".formatted(date);
        String finding = """
                {"title":"t","description":"d","criticality":"ALTA","dueDate":"%s","responsibleUserId":4}""".formatted(date);
        String resolve = """
                {"newCommitmentDate":"%s","resolutionNote":"nota"}""".formatted(date);

        Set<RoleName> all = EnumSet.allOf(RoleName.class);
        Set<RoleName> managers = EnumSet.of(ROLE_ADMIN, ROLE_LEAD_AUDITOR);
        Set<RoleName> auditors = EnumSet.of(ROLE_ADMIN, ROLE_LEAD_AUDITOR, ROLE_JUNIOR_AUDITOR);
        Set<RoleName> area = EnumSet.of(ROLE_ADMIN, ROLE_AUDITED_AREA);

        return List.of(
                new Endpoint(HttpMethod.POST, "/api/v1/audits", audit, 201, managers),
                new Endpoint(HttpMethod.GET, "/api/v1/audits", null, 200, all),
                new Endpoint(HttpMethod.GET, "/api/v1/audits/1", null, 200, all),
                new Endpoint(HttpMethod.GET, "/api/v1/audits/metrics", null, 200, all),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/start", null, 200, managers),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/submit-review", null, 200, managers),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/checklist/1", "{\"compliant\":true}", 200, auditors),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/escalate", "{\"reason\":\"r\"}", 200, managers),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/resolve-escalation", resolve, 200, managers),
                new Endpoint(HttpMethod.PATCH, "/api/v1/audits/1/close", null, 200, managers),
                new Endpoint(HttpMethod.GET, "/api/v1/audits/1/history", null, 200, all),
                new Endpoint(HttpMethod.POST, "/api/v1/audits/1/comments", "{\"comment\":\"c\"}", 201, all),
                new Endpoint(HttpMethod.POST, "/api/v1/audits/1/findings", finding, 201, auditors),
                new Endpoint(HttpMethod.GET, "/api/v1/audits/1/findings", null, 200, all),
                new Endpoint(HttpMethod.PATCH, "/api/v1/findings/1/start-remediation", null, 200, area),
                new Endpoint(HttpMethod.PATCH, "/api/v1/findings/1/remediate",
                        "{\"remediationEvidence\":\"e\"}", 200, area),
                new Endpoint(HttpMethod.PATCH, "/api/v1/findings/1/approve", null, 200, managers),
                new Endpoint(HttpMethod.PATCH, "/api/v1/findings/1/reject",
                        "{\"rejectionReason\":\"r\"}", 200, managers));
    }

    static Stream<Arguments> matrix() {
        List<Arguments> cases = new ArrayList<>();
        for (Endpoint endpoint : endpoints()) {
            for (RoleName role : RoleName.values()) {
                int expected = endpoint.allowed().contains(role) ? endpoint.okStatus() : 403;
                cases.add(Arguments.of(role, endpoint.method(), endpoint.path(), endpoint.body(), expected));
            }
        }
        return cases.stream();
    }

    private User givenUser(RoleName role, boolean active) {
        User user = User.builder()
                .fullName("Usuario de prueba")
                .email(role.name().toLowerCase() + "@auditflow.com")
                .password(passwordEncoder.encode(PASSWORD))
                .role(role)
                .active(active)
                .build();
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        return user;
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(userDetailsService.loadUserByUsername(user.getEmail()));
    }

    private static String loginBody(User user, String password) {
        return """
                {"email":"%s","password":"%s"}""".formatted(user.getEmail(), password);
    }

    @ParameterizedTest(name = "{0} {1} {2} -> {4}")
    @MethodSource("matrix")
    @DisplayName("Matriz RBAC completa")
    void rbacMatrix(RoleName role, HttpMethod method, String path, String body, int expected) throws Exception {
        User user = givenUser(role, true);
        MockHttpServletRequestBuilder builder = request(method, path).header(HttpHeaders.AUTHORIZATION, bearer(user));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }

        mockMvc.perform(builder).andExpect(status().is(expected));

        if (expected == 403) {
            verifyNoInteractions(auditService, findingService);
        }
    }

    static Stream<Arguments> protectedRoutes() {
        return endpoints().stream().map(endpoint -> Arguments.of(endpoint.method(), endpoint.path()));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("protectedRoutes")
    @DisplayName("Sin token todas las rutas protegidas responden 401")
    void withoutToken_isUnauthorized(HttpMethod method, String path) throws Exception {
        mockMvc.perform(request(method, path))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("GET /auth/me sin token responde 401")
    void me_withoutToken_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token inválido responde 401")
    void invalidToken_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/audits").header(HttpHeaders.AUTHORIZATION, "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login correcto es público y devuelve token y rol")
    void login_withValidCredentials_returnsToken() throws Exception {
        User user = givenUser(ROLE_LEAD_AUDITOR, true);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(user, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ROLE_LEAD_AUDITOR"));
    }

    @Test
    @DisplayName("Login con contraseña incorrecta responde 401")
    void login_withWrongPassword_isUnauthorized() throws Exception {
        User user = givenUser(ROLE_ADMIN, true);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(user, "incorrecta")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login de un usuario inactivo responde 401")
    void login_withInactiveUser_isUnauthorized() throws Exception {
        User user = givenUser(ROLE_ADMIN, false);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(user, PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token emitido antes de desactivar al usuario deja de servir")
    void tokenOfDeactivatedUser_isUnauthorized() throws Exception {
        User user = givenUser(ROLE_ADMIN, true);
        String token = bearer(user);
        user.setActive(false);

        mockMvc.perform(get("/api/v1/audits").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
    }
}
