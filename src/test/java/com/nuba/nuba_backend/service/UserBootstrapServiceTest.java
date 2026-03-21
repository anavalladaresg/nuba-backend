package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nuba.nuba_backend.configuration.ApplicationDefaultsProperties;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.NotificationSettings;
import com.nuba.nuba_backend.entity.UserDailyGoal;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserBootstrapServiceTest {

    private static final UUID USER_ID = UUID.fromString("2c61848d-bf88-4ce8-9c78-a30285bc1dab");
    private static final AuthenticatedUser AUTHENTICATED_USER =
            new AuthenticatedUser("clerk_user_1", "user@example.com", "Ana");

    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private UserWorkSettingsRepository userWorkSettingsRepository;
    @Mock
    private NotificationSettingsRepository notificationSettingsRepository;
    @Mock
    private UserDailyGoalRepository userDailyGoalRepository;

    private UserBootstrapService userBootstrapService;

    @BeforeEach
    void setUp() {
        ApplicationDefaultsProperties defaults = new ApplicationDefaultsProperties();
        Clock clock = Clock.fixed(Instant.parse("2026-03-20T09:00:00Z"), ZoneOffset.UTC);
        userBootstrapService = new UserBootstrapService(
                appUserRepository,
                userWorkSettingsRepository,
                notificationSettingsRepository,
                userDailyGoalRepository,
                defaults,
                clock
        );
    }

    @Test
    void getOrCreateUserCreatesUserAndDefaultRecordsWhenMissing() {
        when(appUserRepository.findByClerkUserId("clerk_user_1")).thenReturn(Optional.empty());
        when(appUserRepository.saveAndFlush(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser appUser = invocation.getArgument(0);
            ReflectionTestUtils.setField(appUser, "id", USER_ID);
            return appUser;
        });
        when(userWorkSettingsRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(notificationSettingsRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(USER_ID)).thenReturn(List.of());

        AppUser result = userBootstrapService.getOrCreateUser(AUTHENTICATED_USER);

        assertThat(result.getId()).isEqualTo(USER_ID);
        assertThat(result.getClerkUserId()).isEqualTo("clerk_user_1");
        assertThat(result.getEmail()).isEqualTo("user@example.com");
        verify(appUserRepository).saveAndFlush(any(AppUser.class));
        verify(userWorkSettingsRepository).save(any(UserWorkSettings.class));
        verify(notificationSettingsRepository).save(any(NotificationSettings.class));
        verify(userDailyGoalRepository, times(7)).save(any(UserDailyGoal.class));
    }

    @Test
    void getOrCreateUserDoesNotDuplicateDefaultsWhenUserAlreadyExists() {
        AppUser existingUser = AppUser.create(
                AUTHENTICATED_USER,
                "Europe/Madrid",
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        ReflectionTestUtils.setField(existingUser, "id", USER_ID);

        when(appUserRepository.findByClerkUserId("clerk_user_1")).thenReturn(Optional.of(existingUser));
        when(userWorkSettingsRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(UserWorkSettings.create(
                        existingUser,
                        true,
                        480,
                        false,
                        true,
                        OffsetDateTime.now(ZoneOffset.UTC)
                )));
        when(notificationSettingsRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(NotificationSettings.create(existingUser, OffsetDateTime.now(ZoneOffset.UTC))));
        when(userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(USER_ID))
                .thenReturn(Arrays.stream(java.time.DayOfWeek.values())
                        .map(day -> UserDailyGoal.create(existingUser, day, 480, OffsetDateTime.now(ZoneOffset.UTC)))
                        .toList());

        AppUser result = userBootstrapService.getOrCreateUser(AUTHENTICATED_USER);

        assertThat(result).isSameAs(existingUser);
        verify(appUserRepository, never()).saveAndFlush(any(AppUser.class));
        verify(userWorkSettingsRepository, never()).save(any(UserWorkSettings.class));
        verify(notificationSettingsRepository, never()).save(any(NotificationSettings.class));
        verify(userDailyGoalRepository, never()).save(any(UserDailyGoal.class));
    }
}
