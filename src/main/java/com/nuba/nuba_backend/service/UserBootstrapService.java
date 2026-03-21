package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.configuration.ApplicationDefaultsProperties;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.NotificationSettings;
import com.nuba.nuba_backend.entity.UserDailyGoal;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Creates the internal business user model on first authenticated access and
 * guarantees that dependent default records exist.
 */
@Service
@RequiredArgsConstructor
public class UserBootstrapService {

    /**
     * Repository for the root business user.
     */
    private final AppUserRepository appUserRepository;

    /**
     * Repository for the per-user work-settings record.
     */
    private final UserWorkSettingsRepository userWorkSettingsRepository;

    /**
     * Repository for the per-user notification-settings record.
     */
    private final NotificationSettingsRepository notificationSettingsRepository;

    /**
     * Repository for the per-day target minutes configured for the user.
     */
    private final UserDailyGoalRepository userDailyGoalRepository;

    /**
     * Configured defaults used when bootstrapping new users.
     */
    private final ApplicationDefaultsProperties applicationDefaultsProperties;

    /**
     * Clock abstraction used to timestamp bootstrap operations deterministically.
     */
    private final Clock clock;

    /**
     * Returns the internal user aggregate, recovering safely from concurrent bootstrap attempts.
     */
    @Transactional
    public AppUser getOrCreateUser(AuthenticatedUser authenticatedUser) {
        try {
            return bootstrapUser(authenticatedUser);
        } catch (DataIntegrityViolationException exception) {
            return recoverFromConcurrentBootstrap(authenticatedUser, exception);
        }
    }

    /**
     * Creates or updates the user aggregate and ensures all dependent default rows exist.
     */
    private AppUser bootstrapUser(AuthenticatedUser authenticatedUser) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        AppUser appUser = appUserRepository.findByClerkUserId(authenticatedUser.clerkUserId())
                .orElseGet(() -> appUserRepository.saveAndFlush(createNewUser(authenticatedUser, now)));

        if (StringUtils.hasText(authenticatedUser.email()) || authenticatedUser.displayName() != null) {
            appUser.syncIdentity(authenticatedUser.email(), authenticatedUser.displayName(), now);
        }

        ensureWorkSettings(appUser, now);
        ensureNotificationSettings(appUser, now);
        ensureDailyGoals(appUser, now);
        return appUser;
    }

    /**
     * Reloads the already-created user when a race condition produced a unique-constraint conflict.
     */
    private AppUser recoverFromConcurrentBootstrap(
            AuthenticatedUser authenticatedUser,
            DataIntegrityViolationException exception
    ) {
        AppUser existingUser = appUserRepository.findByClerkUserId(authenticatedUser.clerkUserId())
                .orElseThrow(() -> new PersistenceOperationException(
                        "The user bootstrap flow failed and the existing user could not be recovered.",
                        exception
                ));

        OffsetDateTime now = OffsetDateTime.now(clock);
        if (StringUtils.hasText(authenticatedUser.email()) || authenticatedUser.displayName() != null) {
            existingUser.syncIdentity(authenticatedUser.email(), authenticatedUser.displayName(), now);
        }
        ensureWorkSettings(existingUser, now);
        ensureNotificationSettings(existingUser, now);
        ensureDailyGoals(existingUser, now);
        return existingUser;
    }

    /**
     * Creates a brand-new internal user from authenticated token data.
     */
    private AppUser createNewUser(AuthenticatedUser authenticatedUser, OffsetDateTime now) {
        if (!StringUtils.hasText(authenticatedUser.email())) {
            throw new InvalidRequestException(
                    "The authenticated token must include an email claim to bootstrap a new user."
            );
        }

        return AppUser.create(authenticatedUser, applicationDefaultsProperties.getBusinessTimeZone(), now);
    }

    /**
     * Ensures the user has a work-settings row seeded with application defaults.
     */
    private void ensureWorkSettings(AppUser appUser, OffsetDateTime now) {
        userWorkSettingsRepository.findByUserId(appUser.getId())
                .orElseGet(() -> userWorkSettingsRepository.save(
                        UserWorkSettings.create(
                                appUser,
                                applicationDefaultsProperties.isSameHoursEachDayByDefault(),
                                applicationDefaultsProperties.getDefaultWeekdayGoalMinutes(),
                                false,
                                true,
                                now
                        )
                ));
    }

    /**
     * Ensures notification preferences exist for the user.
     */
    private void ensureNotificationSettings(AppUser appUser, OffsetDateTime now) {
        notificationSettingsRepository.findByUserId(appUser.getId())
                .orElseGet(() -> notificationSettingsRepository.save(NotificationSettings.create(appUser, now)));
    }

    /**
     * Ensures the user has one target row for each day of the week.
     */
    private void ensureDailyGoals(AppUser appUser, OffsetDateTime now) {
        Map<DayOfWeek, UserDailyGoal> goalsByDay = userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(appUser.getId())
                .stream()
                .collect(Collectors.toMap(UserDailyGoal::getDayOfWeek, Function.identity()));

        for (DayOfWeek dayOfWeek : EnumSet.allOf(DayOfWeek.class)) {
            if (!goalsByDay.containsKey(dayOfWeek)) {
                userDailyGoalRepository.save(UserDailyGoal.create(
                        appUser,
                        dayOfWeek,
                        defaultMinutesFor(dayOfWeek),
                        now
                ));
            }
        }
    }

    /**
     * Resolves the default work target for the given day from configured weekday/weekend defaults.
     */
    private int defaultMinutesFor(DayOfWeek dayOfWeek) {
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
                ? applicationDefaultsProperties.getDefaultWeekendGoalMinutes()
                : applicationDefaultsProperties.getDefaultWeekdayGoalMinutes();
    }
}
