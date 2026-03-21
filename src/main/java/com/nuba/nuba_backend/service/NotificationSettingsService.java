package com.nuba.nuba_backend.service;

import com.nuba.nuba_backend.dto.NotificationSettingsResponse;
import com.nuba.nuba_backend.dto.UpdateNotificationSettingsRequest;
import com.nuba.nuba_backend.entity.NotificationSettings;
import com.nuba.nuba_backend.exception.PersistenceOperationException;
import com.nuba.nuba_backend.mapper.NotificationSettingsMapper;
import com.nuba.nuba_backend.repository.NotificationSettingsRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles retrieval and updates of per-user reminder preferences.
 */
@Service
@RequiredArgsConstructor
public class NotificationSettingsService {

    private final CurrentAppUserService currentAppUserService;
    private final NotificationSettingsRepository notificationSettingsRepository;
    private final NotificationSettingsMapper notificationSettingsMapper;
    private final Clock clock;

    /**
     * Returns the current user's notification settings.
     */
    @Transactional(readOnly = true)
    public NotificationSettingsResponse getSettings() {
        return notificationSettingsMapper.toResponse(getRequiredSettings());
    }

    /**
     * Updates the current user's notification settings.
     */
    @Transactional
    public NotificationSettingsResponse updateSettings(UpdateNotificationSettingsRequest request) {
        NotificationSettings settings = getRequiredSettings();
        settings.update(
                request.smartRemindersEnabled(),
                request.remindStart(),
                request.remindPause(),
                request.remindStop(),
                OffsetDateTime.now(clock)
        );
        return notificationSettingsMapper.toResponse(notificationSettingsRepository.save(settings));
    }

    private NotificationSettings getRequiredSettings() {
        return notificationSettingsRepository.findByUserId(currentAppUserService.getCurrentUser().getId())
                .orElseThrow(() -> new PersistenceOperationException(
                        "The current user does not have notification settings."
                ));
    }
}
