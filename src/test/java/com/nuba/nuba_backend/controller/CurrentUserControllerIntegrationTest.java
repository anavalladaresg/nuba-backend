package com.nuba.nuba_backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.CalendarSpecialDayRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import com.nuba.nuba_backend.support.FixedClockTestConfiguration;
import com.nuba.nuba_backend.support.TestJwtDecoderConfiguration;
import org.junit.jupiter.api.BeforeEach;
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
class CurrentUserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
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
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void openApiDocumentationIsPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Nuba Backend API"))
                .andExpect(jsonPath("$.paths['/api/me']").exists());
    }

    @Test
    void apiEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getCurrentUserBootstrapsTheInternalUser() throws Exception {
        mockMvc.perform(get("/api/me").with(jwt().jwt(jwt -> jwt
                        .subject("clerk_user_1")
                        .claim("email", "user1@nuba.app")
                        .claim("name", "Ana"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clerkUserId").value("clerk_user_1"))
                .andExpect(jsonPath("$.email").value("user1@nuba.app"))
                .andExpect(jsonPath("$.displayName").value("Ana"))
                .andExpect(jsonPath("$.settings.timeZone").value("Europe/Madrid"))
                .andExpect(jsonPath("$.settings.sameHoursEachDay").value(true))
                .andExpect(jsonPath("$.settings.lunchBreakCountsAsWork").value(false))
                .andExpect(jsonPath("$.settings.defaultDailyMinutes").value(480));

        org.assertj.core.api.Assertions.assertThat(appUserRepository.count()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(userWorkSettingsRepository.count()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(notificationSettingsRepository.count()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(userDailyGoalRepository.count()).isEqualTo(7);
    }

    @Test
    void updateSettingsPersistsChanges() throws Exception {
        mockMvc.perform(put("/api/me/settings")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app")))
                        .contentType("application/json")
                        .content("""
                                {
                                  "sameHoursEachDay": false,
                                  "timeZone": "Europe/Paris"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameHoursEachDay").value(false))
                .andExpect(jsonPath("$.timeZone").value("Europe/Paris"))
                .andExpect(jsonPath("$.lunchBreakCountsAsWork").value(false))
                .andExpect(jsonPath("$.defaultDailyMinutes").doesNotExist());
    }

    @Test
    void updateDailyGoalsReplacesTheWeeklyPlan() throws Exception {
        mockMvc.perform(put("/api/me/daily-goals")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app")))
                        .contentType("application/json")
                        .content("""
                                {
                                  "goals": [
                                    {"dayOfWeek": "MONDAY", "targetMinutes": 420},
                                    {"dayOfWeek": "TUESDAY", "targetMinutes": 420},
                                    {"dayOfWeek": "WEDNESDAY", "targetMinutes": 420},
                                    {"dayOfWeek": "THURSDAY", "targetMinutes": 420},
                                    {"dayOfWeek": "FRIDAY", "targetMinutes": 360},
                                    {"dayOfWeek": "SATURDAY", "targetMinutes": 0},
                                    {"dayOfWeek": "SUNDAY", "targetMinutes": 0}
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goals", hasSize(7)))
                .andExpect(jsonPath("$.goals[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.goals[4].targetMinutes").value(360));
    }
}
