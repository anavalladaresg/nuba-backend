package com.nuba.nuba_backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nuba.nuba_backend.support.FixedClockTestConfiguration;
import com.nuba.nuba_backend.support.TestJwtDecoderConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({FixedClockTestConfiguration.class, TestJwtDecoderConfiguration.class})
class ExportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void exportCsvWithoutRequiredFromParameterReturnsApiError() throws Exception {
        mockMvc.perform(get("/api/exports/csv")
                        .param("to", "2026-03-31")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required request parameter 'from' is missing."))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("from"));
    }
}
