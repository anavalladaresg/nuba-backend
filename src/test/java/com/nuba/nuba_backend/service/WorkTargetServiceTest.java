package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.CalendarSpecialDay;
import com.nuba.nuba_backend.entity.CalendarSpecialDayType;
import com.nuba.nuba_backend.entity.UserDailyGoal;
import com.nuba.nuba_backend.repository.CalendarSpecialDayRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WorkTargetServiceTest {

    @Mock
    private UserDailyGoalRepository userDailyGoalRepository;
    @Mock
    private CalendarSpecialDayRepository calendarSpecialDayRepository;

    private WorkTargetService workTargetService;
    private AppUser appUser;

    @BeforeEach
    void setUp() {
        workTargetService = new WorkTargetService(userDailyGoalRepository, calendarSpecialDayRepository);
        appUser = AppUser.create(
                new AuthenticatedUser("clerk_user_1", "user@example.com", "Ana"),
                "Europe/Madrid",
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        ReflectionTestUtils.setField(appUser, "id", UUID.fromString("746ca061-0f9f-4b78-afcc-b286f8ff4783"));
    }

    @Test
    void resolveTargetMinutesReturnsZeroForWeekend() {
        int targetMinutes = workTargetService.resolveTargetMinutes(appUser, LocalDate.of(2026, 3, 21));

        assertThat(targetMinutes).isZero();
    }

    @Test
    void resolveTargetMinutesReturnsZeroForHoliday() {
        LocalDate holiday = LocalDate.of(2026, 3, 20);
        when(calendarSpecialDayRepository.findBySpecialDate(holiday))
                .thenReturn(Optional.of(CalendarSpecialDay.create(
                        holiday,
                        CalendarSpecialDayType.HOLIDAY,
                        "Founders Day",
                        null,
                        OffsetDateTime.now(ZoneOffset.UTC)
                )));

        int targetMinutes = workTargetService.resolveTargetMinutes(appUser, holiday);

        assertThat(targetMinutes).isZero();
    }

    @Test
    void resolveTargetMinutesReturnsConfiguredGoalForWorkingDay() {
        LocalDate businessDate = LocalDate.of(2026, 3, 20);
        when(calendarSpecialDayRepository.findBySpecialDate(businessDate)).thenReturn(Optional.empty());
        when(userDailyGoalRepository.findByUserIdAndDayOfWeek(appUser.getId(), DayOfWeek.FRIDAY))
                .thenReturn(Optional.of(UserDailyGoal.create(appUser, DayOfWeek.FRIDAY, 360, OffsetDateTime.now(ZoneOffset.UTC))));

        int targetMinutes = workTargetService.resolveTargetMinutes(appUser, businessDate);

        assertThat(targetMinutes).isEqualTo(360);
    }
}
