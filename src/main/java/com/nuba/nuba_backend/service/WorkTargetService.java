package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.CalendarSpecialDay;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.repository.CalendarSpecialDayRepository;
import com.nuba.nuba_backend.repository.UserDailyGoalRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Resolves the effective work target for a user on a specific business date.
 */
@Service
@RequiredArgsConstructor
public class WorkTargetService {

    /**
     * Repository that stores the user's default target minutes by weekday.
     */
    private final UserDailyGoalRepository userDailyGoalRepository;

    /**
     * Repository that marks special dates such as holidays.
     */
    private final CalendarSpecialDayRepository calendarSpecialDayRepository;

    /**
     * Returns zero minutes on weekends or special dates, otherwise the configured target for that weekday.
     */
    public int resolveTargetMinutes(AppUser appUser, LocalDate businessDate) {
        return resolveTarget(appUser, businessDate).targetMinutes();
    }

    /**
     * Returns the effective target rule, including whether the day is weekend or holiday.
     */
    public WorkTargetSnapshot resolveTarget(AppUser appUser, LocalDate businessDate) {
        CalendarSpecialDay specialDay = calendarSpecialDayRepository.findBySpecialDate(businessDate).orElse(null);
        boolean weekend = isWeekend(businessDate);
        boolean holiday = specialDay != null;
        int targetMinutes = weekend || holiday ? 0 : resolveWeekdayTargetMinutes(appUser, businessDate.getDayOfWeek());

        return new WorkTargetSnapshot(
                businessDate,
                targetMinutes,
                weekend,
                holiday,
                specialDay != null ? specialDay.getName() : null
        );
    }

    /**
     * Resolves target rules for a full inclusive date range in one pass.
     */
    public Map<LocalDate, WorkTargetSnapshot> resolveTargets(AppUser appUser, LocalDate fromDate, LocalDate toDate) {
        Map<DayOfWeek, Integer> goalsByDay = userDailyGoalRepository.findAllByUserIdOrderByDayOfWeekAsc(appUser.getId())
                .stream()
                .collect(
                        () -> new EnumMap<>(DayOfWeek.class),
                        (goals, goal) -> goals.put(goal.getDayOfWeek(), goal.getTargetMinutes()),
                        Map::putAll
                );

        Map<LocalDate, CalendarSpecialDay> holidaysByDate = calendarSpecialDayRepository.findAllBySpecialDateBetween(fromDate, toDate)
                .stream()
                .collect(java.util.stream.Collectors.toMap(CalendarSpecialDay::getSpecialDate, specialDay -> specialDay));

        Map<LocalDate, WorkTargetSnapshot> snapshots = new java.util.LinkedHashMap<>();
        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            CalendarSpecialDay specialDay = holidaysByDate.get(cursor);
            boolean weekend = isWeekend(cursor);
            boolean holiday = specialDay != null;
            int targetMinutes = weekend || holiday ? 0 : resolveWeekdayTargetMinutes(goalsByDay, cursor.getDayOfWeek());

            snapshots.put(cursor, new WorkTargetSnapshot(
                    cursor,
                    targetMinutes,
                    weekend,
                    holiday,
                    specialDay != null ? specialDay.getName() : null
            ));
            cursor = cursor.plusDays(1);
        }

        return snapshots;
    }

    /**
     * Identifies business dates that should behave as weekends even without calendar overrides.
     */
    private boolean isWeekend(LocalDate businessDate) {
        DayOfWeek dayOfWeek = businessDate.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    /**
     * Resolves weekday target minutes for a single date from persisted daily-goal data.
     */
    private int resolveWeekdayTargetMinutes(AppUser appUser, DayOfWeek dayOfWeek) {
        return userDailyGoalRepository.findByUserIdAndDayOfWeek(appUser.getId(), dayOfWeek)
                .map(goal -> goal.getTargetMinutes())
                .orElseThrow(() -> new PersistenceOperationException(
                        "The current user does not have a daily goal configured for " + dayOfWeek + "."
                ));
    }

    /**
     * Resolves weekday target minutes from a preloaded weekday map.
     */
    private int resolveWeekdayTargetMinutes(Map<DayOfWeek, Integer> goalsByDay, DayOfWeek dayOfWeek) {
        Integer targetMinutes = goalsByDay.get(dayOfWeek);
        if (targetMinutes == null) {
            throw new PersistenceOperationException(
                    "The current user does not have a daily goal configured for " + dayOfWeek + "."
            );
        }

        return targetMinutes;
    }
}
