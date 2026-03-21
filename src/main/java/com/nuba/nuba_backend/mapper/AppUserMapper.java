package com.nuba.nuba_backend.mapper;

import com.nuba.nuba_backend.dto.CurrentUserResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps the internal user aggregate into the API representation returned by
 * the current-user endpoint.
 */
@Component
@RequiredArgsConstructor
public class AppUserMapper {

    /**
     * Reuses the settings mapping logic to keep profile responses consistent.
     */
    private final UserSettingsMapper userSettingsMapper;

    /**
     * Builds the API view of the authenticated user.
     */
    public CurrentUserResponse toResponse(AppUser appUser, UserWorkSettings userWorkSettings) {
        return new CurrentUserResponse(
                appUser.getId(),
                appUser.getClerkUserId(),
                appUser.getEmail(),
                appUser.getDisplayName(),
                appUser.getCreatedAt(),
                userSettingsMapper.toResponse(appUser, userWorkSettings)
        );
    }
}
