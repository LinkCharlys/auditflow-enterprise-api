package com.tecnologico.auditflow.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Usa el contexto completo porque Actuator y springdoc no forman parte de un @WebMvcTest. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicRoutesTest {

    @Autowired private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/info", "/v3/api-docs", "/swagger-ui/index.html"})
    @DisplayName("Las rutas públicas responden 200 sin token")
    void publicRoutes_areOpen(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }
}
