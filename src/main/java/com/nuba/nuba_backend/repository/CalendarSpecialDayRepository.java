package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.CalendarSpecialDay;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for business-calendar exceptions such as holidays.
 */
public interface CalendarSpecialDayRepository extends JpaRepository<CalendarSpecialDay, UUID> {

    boolean existsBySpecialDate(LocalDate specialDate);

    Optional<CalendarSpecialDay> findBySpecialDate(LocalDate specialDate);

    List<CalendarSpecialDay> findAllBySpecialDateBetween(LocalDate fromDate, LocalDate toDate);
}
