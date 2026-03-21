package com.nuba.nuba_backend.mapper;

import com.nuba.nuba_backend.dto.BreakSessionResponse;
import com.nuba.nuba_backend.dto.ManualEditLogResponse;
import com.nuba.nuba_backend.dto.WorkTimelineEventResponse;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.BreakSession;
import com.nuba.nuba_backend.entity.ManualEditLog;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.service.WorkSessionComputation;
import org.springframework.stereotype.Component;

/**
 * Converts work session entities into API responses.
 */
@Component
public class WorkSessionMapper {

    /**
     * Maps a work session entity into the payload returned after lifecycle operations.
     */
    public WorkSessionResponse toResponse(WorkSession workSession, WorkSessionComputation computation) {
        return toResponse(
                workSession,
                computation.workedMinutes(),
                computation.breakMinutes(),
                computation.extraMinutes(),
                computation.projectedEndTime()
        );
    }

    /**
     * Maps a work session entity into the payload returned after lifecycle operations,
     * allowing callers to override derived read-model fields when they depend on day-level context.
     */
    public WorkSessionResponse toResponse(
            WorkSession workSession,
            int workedMinutes,
            int breakMinutes,
            int extraMinutes,
            java.time.OffsetDateTime projectedEndTime
    ) {
        return new WorkSessionResponse(
                workSession.getId(),
                workSession.getWorkDate(),
                workSession.getStartTime(),
                workSession.getEndTime(),
                workSession.getGoalMinutes(),
                workedMinutes,
                breakMinutes,
                extraMinutes,
                projectedEndTime,
                workSession.isOpen(),
                workSession.getStatus().name(),
                workSession.getNotes()
        );
    }

    /**
     * Maps a persisted break interval into the API contract.
     */
    public BreakSessionResponse toResponse(BreakSession breakSession, int durationMinutes) {
        return new BreakSessionResponse(
                breakSession.getId(),
                breakSession.getBreakType().name(),
                breakSession.getStartTime(),
                breakSession.getEndTime(),
                durationMinutes,
                breakSession.isOpen()
        );
    }

    /**
     * Maps a manual edit log into the API contract.
     */
    public ManualEditLogResponse toResponse(ManualEditLog manualEditLog) {
        return new ManualEditLogResponse(
                manualEditLog.getId(),
                manualEditLog.getFieldChanged(),
                manualEditLog.getOldValue(),
                manualEditLog.getNewValue(),
                manualEditLog.getReason(),
                manualEditLog.getEditedAt()
        );
    }

    /**
     * Creates a timeline event response from already ordered domain data.
     */
    public WorkTimelineEventResponse toTimelineEvent(
            java.util.UUID workSessionId,
            java.util.UUID breakSessionId,
            String type,
            java.time.OffsetDateTime occurredAt
    ) {
        return new WorkTimelineEventResponse(workSessionId, breakSessionId, type, occurredAt);
    }
}
