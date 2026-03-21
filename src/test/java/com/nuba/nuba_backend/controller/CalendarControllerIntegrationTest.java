package com.nuba.nuba_backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nuba.nuba_backend.entity.CalendarSpecialDay;
import com.nuba.nuba_backend.entity.CalendarSpecialDayType;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
class CalendarControllerIntegrationTest {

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
    void getMonthReturnsHolidayAndWeekendWithZeroTarget() throws Exception {
        calendarSpecialDayRepository.save(CalendarSpecialDay.create(
                LocalDate.of(2026, 3, 20),
                CalendarSpecialDayType.HOLIDAY,
                "Founders Day",
                null,
                OffsetDateTime.now(ZoneOffset.UTC)
        ));

        mockMvc.perform(get("/api/me")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/calendar/month")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("clerk_user_1")
                                .claim("email", "user1@nuba.app")))
                        .param("year", "2026")
                        .param("month", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days[19].date").value("2026-03-20"))
                .andExpect(jsonPath("$.days[19].holiday").value(true))
                .andExpect(jsonPath("$.days[19].weekend").value(false))
                .andExpect(jsonPath("$.days[19].targetMinutes").value(0))
                .andExpect(jsonPath("$.days[19].specialDayName").value("Founders Day"))
                .andExpect(jsonPath("$.days[20].date").value("2026-03-21"))
                .andExpect(jsonPath("$.days[20].weekend").value(true))
                .andExpect(jsonPath("$.days[20].holiday").value(false))
                .andExpect(jsonPath("$.days[20].targetMinutes").value(0));
    }
}
