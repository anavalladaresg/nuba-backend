package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.CurrentUserResponse;
import com.nuba.nuba_backend.dto.DailyGoalsResponse;
import com.nuba.nuba_backend.dto.UpdateDailyGoalItemRequest;
import com.nuba.nuba_backend.dto.UpdateDailyGoalsRequest;
import com.nuba.nuba_backend.dto.UpdateUserSettingsRequest;
import com.nuba.nuba_backend.dto.UserSettingsResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.UserDailyGoal;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.exception.InvalidRequestException;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.mapper.AppUserMapper;
import com.nuba.nuba_backend.mapper.UserSettingsMapper;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles retrieval and updates of the authenticated user's configurable preferences.
 */
@Service
@RequiredArgsConstructor
public class UserSettingsService {

    /**
     * Resolves the current authenticated user aggregate.
     */
    private final CurrentAppUserService currentAppUserService;

    /**
     * Repository for the base work-settings record.
     */
    private final UserWorkSettingsRepository userWorkSettingsRepository;

    /**
     * Repository for per-day target minutes.
     */
    private final UserDailyGoalRepository userDailyGoalRepository;

    /**
     * Mapper used to expose the current user profile.
     */
    private final AppUserMapper appUserMapper;

    /**
     * Mapper used to expose settings and daily-goal responses.
     */
    private final UserSettingsMapper userSettingsMapper;

    /**
     * Clock abstraction used to timestamp updates deterministically.
     */
    private final Clock clock;

    /**
     * Returns the full profile of the authenticated user together with settings.
     */
    @Transactional
    public CurrentUserResponse getCurrentUserProfile() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        return appUserMapper.toResponse(appUser, userWorkSettings);
    }

    /**
     * Returns the current user's persisted work settings.
     */
    @Transactional
    public UserSettingsResponse getSettings() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        return userSettingsMapper.toResponse(appUser, getRequiredWorkSettings(appUser.getId()));
    }

    /**
     * Updates the current user's time-zone and same-hours-each-day preference.
     */
    @Transactional
    public UserSettingsResponse updateSettings(UpdateUserSettingsRequest request) {
        validateTimeZone(request.timeZone());

        AppUser appUser = currentAppUserService.getCurrentUser();
        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        OffsetDateTime now = OffsetDateTime.now(clock);

        appUser.changeTimezone(request.timeZone(), now);
        userWorkSettings.update(
                request.sameHoursEachDay(),
                resolveDefaultDailyMinutes(appUser.getId(), request.sameHoursEachDay()),
                now
        );

        return userSettingsMapper.toResponse(appUser, userWorkSettingsRepository.save(userWorkSettings));
    }

    /**
     * Returns the current user's seven daily target rows ordered by weekday.
     */
    @Transactional
    public DailyGoalsResponse getDailyGoals() {
        AppUser appUser = currentAppUserService.getCurrentUser();
        List<UserDailyGoal> dailyGoals = userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(appUser.getId());
        return userSettingsMapper.toResponse(dailyGoals);
    }

    /**
     * Replaces the current user's full weekly target definition and refreshes the default weekday value when possible.
     */
    @Transactional
    public DailyGoalsResponse updateDailyGoals(UpdateDailyGoalsRequest request) {
        validateDailyGoals(request);

        AppUser appUser = currentAppUserService.getCurrentUser();
        OffsetDateTime now = OffsetDateTime.now(clock);

        Map<DayOfWeek, UserDailyGoal> existingGoals = userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(appUser.getId())
                .stream()
                .collect(Collectors.toMap(UserDailyGoal::getDayOfWeek, goal -> goal, (left, right) -> left, () -> new EnumMap<>(DayOfWeek.class)));

        for (UpdateDailyGoalItemRequest item : request.goals()) {
            UserDailyGoal existingGoal = existingGoals.get(item.dayOfWeek());
            if (existingGoal == null) {
                existingGoal = userDailyGoalRepository.save(UserDailyGoal.create(
                        appUser,
                        item.dayOfWeek(),
                        item.targetMinutes(),
                        now
                ));
                existingGoals.put(item.dayOfWeek(), existingGoal);
            } else {
                existingGoal.updateTargetMinutes(item.targetMinutes(), now);
            }
        }

        UserWorkSettings userWorkSettings = getRequiredWorkSettings(appUser.getId());
        userWorkSettings.updateDefaultDailyMinutes(
                deriveDefaultDailyMinutes(existingGoals, userWorkSettings.isSameHoursEveryDay()),
                now
        );

        return userSettingsMapper.toResponse(
                existingGoals.values()
                        .stream()
                        .sorted((left, right) -> Integer.compare(left.getDayOfWeek().getValue(), right.getDayOfWeek().getValue()))
                        .toList()
        );
    }

    /**
     * Recomputes the shared default weekday minutes when the user keeps the same schedule every day.
     */
    private Integer resolveDefaultDailyMinutes(java.util.UUID userId, boolean sameHoursEachDay) {
        if (!sameHoursEachDay) {
            return null;
        }

        Map<DayOfWeek, UserDailyGoal> existingGoals = userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(userId)
                .stream()
                .collect(Collectors.toMap(UserDailyGoal::getDayOfWeek, Function.identity(), (left, right) -> left, () -> new EnumMap<>(DayOfWeek.class)));

        return deriveDefaultDailyMinutes(existingGoals, true);
    }

    /**
     * Returns a single weekday default only when Monday to Friday all share the same target.
     */
    private Integer deriveDefaultDailyMinutes(Map<DayOfWeek, UserDailyGoal> goalsByDay, boolean sameHoursEachDay) {
        if (!sameHoursEachDay) {
            return null;
        }

        Integer weekdayMinutes = null;
        for (DayOfWeek dayOfWeek : List.of(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
        )) {
            UserDailyGoal goal = goalsByDay.get(dayOfWeek);
            if (goal == null) {
                return null;
            }

            if (weekdayMinutes == null) {
                weekdayMinutes = goal.getTargetMinutes();
            } else if (!weekdayMinutes.equals(goal.getTargetMinutes())) {
                return null;
            }
        }

        return weekdayMinutes;
    }

    /**
     * Loads the user's work-settings row or fails fast if bootstrap invariants were broken.
     */
    private UserWorkSettings getRequiredWorkSettings(java.util.UUID userId) {
        return userWorkSettingsRepository.findByUserId(userId)
                .orElseThrow(() -> new PersistenceOperationException("The current user does not have work settings."));
    }

    /**
     * Validates that the supplied time-zone identifier is recognized by the JVM.
     */
    private void validateTimeZone(String timeZone) {
        try {
            ZoneId.of(timeZone);
        } catch (Exception exception) {
            throw new InvalidRequestException("The provided time zone is not valid.");
        }
    }

    /**
     * Validates that the request contains exactly one target for each day from Monday to Sunday.
     */
    private void validateDailyGoals(UpdateDailyGoalsRequest request) {
        if (request.goals().size() != 7) {
            throw new InvalidRequestException("Exactly seven daily goals, one per day of the week, are required.");
        }

        EnumSet<DayOfWeek> distinctDays = EnumSet.noneOf(DayOfWeek.class);
        for (UpdateDailyGoalItemRequest goal : request.goals()) {
            if (!distinctDays.add(goal.dayOfWeek())) {
                throw new InvalidRequestException("Each day of the week can only appear once in the request.");
            }
        }

        if (!distinctDays.containsAll(EnumSet.allOf(DayOfWeek.class))) {
            throw new InvalidRequestException("The request must include all days from Monday to Sunday.");
        }
    }
}
