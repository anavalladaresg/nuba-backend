package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.BreakSession;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for persisted break intervals inside work sessions.
 */
public interface BreakSessionRepository extends JpaRepository<BreakSession, UUID> {

    Optional<BreakSession> findByWorkSessionIdAndEndTimeIsNull(UUID workSessionId);

    List<BreakSession> findAllByWorkSessionIdOrderByStartTimeAsc(UUID workSessionId);

    List<BreakSession> findAllByWorkSessionIdInOrderByStartTimeAsc(Collection<UUID> workSessionIds);
}
