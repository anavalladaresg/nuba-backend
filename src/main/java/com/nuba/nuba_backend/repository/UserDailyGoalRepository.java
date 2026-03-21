package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.UserDailyGoal;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the weekly target minutes configured by each user.
 */
public interface UserDailyGoalRepository extends JpaRepository<UserDailyGoal, UUID> {

    List<UserDailyGoal> findAllByUserIdOrderByDayOfWeekAsc(UUID userId);

    Optional<UserDailyGoal> findByUserIdAndDayOfWeek(UUID userId, DayOfWeek dayOfWeek);
}
