package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.entity.WorkSessionStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Repository for work-session lifecycle queries.
 */
public interface WorkSessionRepository extends JpaRepository<WorkSession, UUID> {

    boolean existsByUserIdAndStatusIn(UUID userId, Collection<WorkSessionStatus> statuses);

    Optional<WorkSession> findFirstByUserIdAndStatusIn(UUID userId, Collection<WorkSessionStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WorkSession> findFirstByUserIdAndStatusInOrderByStartTimeDesc(
            UUID userId,
            Collection<WorkSessionStatus> statuses
    );

    Optional<WorkSession> findByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select workSession
            from WorkSession workSession
            where workSession.id = :id
              and workSession.user.id = :userId
            """)
    Optional<WorkSession> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    Optional<WorkSession> findFirstByUserIdAndWorkDateOrderByStartTimeDesc(UUID userId, LocalDate workDate);

    List<WorkSession> findAllByUserIdAndWorkDateOrderByStartTimeAsc(UUID userId, LocalDate workDate);

    List<WorkSession> findAllByUserIdAndWorkDateBetweenOrderByWorkDateAscStartTimeAsc(
            UUID userId,
            LocalDate fromDate,
            LocalDate toDate
    );

    @Query("""
            select workSession
            from WorkSession workSession
            where workSession.user.id = :userId
              and (:fromDate is null or workSession.workDate >= :fromDate)
              and (:toDate is null or workSession.workDate <= :toDate)
            order by workSession.workDate desc, workSession.startTime desc
            """)
    Page<WorkSession> findHistoryByUserId(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );
}
