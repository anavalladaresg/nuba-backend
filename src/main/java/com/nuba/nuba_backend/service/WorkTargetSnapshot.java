package com.nuba.nuba_backend.service;

import java.time.LocalDate;

/**
 * Describes the effective target rules that apply to a business date.
 */
public record WorkTargetSnapshot(
        LocalDate date,
        int targetMinutes,
        boolean weekend,
        boolean holiday,
        String specialDayName
) {
}
