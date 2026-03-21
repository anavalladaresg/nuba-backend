package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.nuba.nuba_backend.dto.UpdateDailyGoalItemRequest;
import com.nuba.nuba_backend.dto.UpdateDailyGoalsRequest;
import com.nuba.nuba_backend.dto.UpdateUserSettingsRequest;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.mapper.AppUserMapper;
import com.nuba.nuba_backend.mapper.UserSettingsMapper;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserSettingsServiceTest {

    private UserSettingsService userSettingsService;

    @BeforeEach
    void setUp() {
        userSettingsService = new UserSettingsService(
                mock(CurrentAppUserService.class),
                mock(UserWorkSettingsRepository.class),
                mock(UserDailyGoalRepository.class),
                new AppUserMapper(new UserSettingsMapper()),
                new UserSettingsMapper(),
                Clock.fixed(Instant.parse("2026-03-20T09:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void updateSettingsRejectsInvalidTimeZone() {
        assertThatThrownBy(() -> userSettingsService.updateSettings(new UpdateUserSettingsRequest(true, "Mars/Phobos")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("The provided time zone is not valid.");
    }

    @Test
    void updateDailyGoalsRejectsIncompleteWeek() {
        UpdateDailyGoalsRequest request = new UpdateDailyGoalsRequest(List.of(
                new UpdateDailyGoalItemRequest(DayOfWeek.MONDAY, 480)
        ));

        assertThatThrownBy(() -> userSettingsService.updateDailyGoals(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Exactly seven daily goals, one per day of the week, are required.");
    }
}
