package com.nuba.nuba_backend.mapper;

import com.nuba.nuba_backend.dto.NotificationSettingsResponse;
import com.nuba.nuba_backend.entity.NotificationSettings;
import org.springframework.stereotype.Component;

/**
 * Maps persisted notification preferences into API payloads.
 */
@Component
public class NotificationSettingsMapper {

    /**
     * Converts the persistent reminder settings into the response contract.
     */
    public NotificationSettingsResponse toResponse(NotificationSettings settings) {
        return new NotificationSettingsResponse(
                settings.isSmartRemindersEnabled(),
                settings.isRemindStart(),
                settings.isRemindPause(),
                settings.isRemindStop()
        );
    }
}
