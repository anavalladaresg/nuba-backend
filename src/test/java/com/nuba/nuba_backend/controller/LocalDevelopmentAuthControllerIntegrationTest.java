package com.nuba.nuba_backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.CalendarSpecialDayRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import com.nuba.nuba_backend.support.FixedClockTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:nuba-local-dev;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.jpa.hibernate.ddl-auto=validate",
        "nuba.security.local-dev.secret=test-local-dev-signing-secret-32-bytes-long",
        "nuba.security.local-dev.issuer=nuba-local-dev"
})
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
@Import(FixedClockTestConfiguration.class)
class LocalDevelopmentAuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private BreakSessionRepository breakSessionRepository;
    @Autowired
    private ManualEditLogRepository manualEditLogRepository;
    @Autowired
    private WorkSessionRepository workSessionRepository;
    @Autowired
    private UserDailyGoalRepository userDailyGoalRepository;
    @Autowired
    private NotificationSettingsRepository notificationSettingsRepository;
    @Autowired
    private UserWorkSettingsRepository userWorkSettingsRepository;
    @Autowired
    private CalendarSpecialDayRepository calendarSpecialDayRepository;
    @Autowired
    private AppUserRepository appUserRepository;

    @BeforeEach
    void setUp() {
        breakSessionRepository.deleteAll();
        manualEditLogRepository.deleteAll();
        workSessionRepository.deleteAll();
        calendarSpecialDayRepository.deleteAll();
        userDailyGoalRepository.deleteAll();
        notificationSettingsRepository.deleteAll();
        userWorkSettingsRepository.deleteAll();
        appUserRepository.deleteAll();
    }

    @Test
    void localTokenEndpointIssuesBearerTokenUsableAgainstProtectedApi() throws Exception {
        MvcResult tokenResponse = mockMvc.perform(get("/dev/auth/token")
                        .param("sub", "clerk_local_user")
                        .param("email", "local@nuba.app")
                        .param("name", "Local Ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.subject").value("clerk_local_user"))
                .andExpect(jsonPath("$.email").value("local@nuba.app"))
                .andReturn();

        String accessToken = objectMapper.readTree(tokenResponse.getResponse().getContentAsString())
                .get("accessToken")
                .asText();

        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clerkUserId").value("clerk_local_user"))
                .andExpect(jsonPath("$.email").value("local@nuba.app"))
                .andExpect(jsonPath("$.displayName").value("Local Ana"));
    }
}
