package com.nuba.nuba_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Represents a calendar date that should be treated as special by business rules,
 * such as public holidays.
 */
@Entity
@Table(name = "calendar_special_days")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CalendarSpecialDay {

    /**
     * Internal primary key for the special-day row.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Business date that should receive special treatment.
     */
    @Column(name = "special_date", nullable = false)
    private LocalDate specialDate;

    /**
     * Category of special-day rule.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "special_type", nullable = false, length = 50)
    private CalendarSpecialDayType specialType;

    /**
     * Human-readable name of the special day.
     */
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    /**
     * Optional region code when the day applies only to a subset of users.
     */
    @Column(name = "region_code", length = 20)
    private String regionCode;

    /**
     * Creation timestamp for the calendar row.
     */
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    /**
     * Creates a new special-day row for the business calendar.
     */
    public static CalendarSpecialDay create(
            LocalDate specialDate,
            CalendarSpecialDayType specialType,
            String name,
            String regionCode,
            OffsetDateTime createdAt
    ) {
        CalendarSpecialDay calendarSpecialDay = new CalendarSpecialDay();
        calendarSpecialDay.specialDate = specialDate;
        calendarSpecialDay.specialType = specialType;
        calendarSpecialDay.name = name;
        calendarSpecialDay.regionCode = regionCode;
        calendarSpecialDay.createdAt = createdAt;
        return calendarSpecialDay;
    }
}
