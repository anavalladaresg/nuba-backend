package com.nuba.nuba_backend.mapper;

import com.nuba.nuba_backend.dto.DailyGoalItemResponse;
import com.nuba.nuba_backend.dto.DailyGoalsResponse;
import com.nuba.nuba_backend.dto.UserSettingsResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.UserDailyGoal;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Converts user settings and daily goals into API response DTOs.
 */
@Component
public class UserSettingsMapper {

    /**
     * Maps the persistent settings state into the response contract returned to clients.
     */
    public UserSettingsResponse toResponse(AppUser appUser, UserWorkSettings userWorkSettings) {
        return new UserSettingsResponse(
                userWorkSettings.isSameHoursEveryDay(),
                appUser.getTimezone(),
                userWorkSettings.isLunchCountsAsWorkTime(),
                userWorkSettings.getDefaultDailyMinutes()
        );
    }

    /**
     * Maps a list of daily-goal entities into a weekday-ordered API response.
     */
    public DailyGoalsResponse toResponse(List<UserDailyGoal> dailyGoals) {
        List<DailyGoalItemResponse> goals = dailyGoals.stream()
                .sorted(Comparator.comparing(goal -> goal.getDayOfWeek().getValue()))
                .map(goal -> new DailyGoalItemResponse(goal.getDayOfWeek(), goal.getTargetMinutes()))
                .toList();

        return new DailyGoalsResponse(goals);
    }
}
