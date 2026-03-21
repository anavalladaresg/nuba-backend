package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Stores the expected working minutes for a user on a given day of the week.
 */
@Entity
@Table(
        name = "user_daily_goals",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_user_daily_goal_unique",
                columnNames = {"user_id", "day_of_week"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserDailyGoal {

    /**
     * Internal primary key for the daily goal row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * User that owns this target row.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    /**
     * ISO weekday represented by this target row.
     */
    @Convert(converter = DayOfWeekAttributeConverter.class)
    @Column(name = "day_of_week", nullable = false)
    private DayOfWeek dayOfWeek;

    /**
     * Expected amount of work for the represented day, expressed in minutes.
     */
    @Column(name = "target_minutes", nullable = false)
    private int targetMinutes;

    /**
     * Creation timestamp for this weekday target.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Last modification timestamp for this weekday target.
     */
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * Creates a new daily-goal row for the given user and weekday.
     */
    public static UserDailyGoal create(AppUser user, DayOfWeek dayOfWeek, int targetMinutes, OffsetDateTime now) {
        UserDailyGoal goal = new UserDailyGoal();
        goal.user = user;
        goal.dayOfWeek = dayOfWeek;
        goal.targetMinutes = targetMinutes;
        goal.createdAt = now;
        goal.updatedAt = now;
        return goal;
    }

    /**
     * Updates the target minutes for the represented weekday.
     */
    public void updateTargetMinutes(int targetMinutes, OffsetDateTime now) {
        this.targetMinutes = targetMinutes;
        this.updatedAt = now;
    }
}
