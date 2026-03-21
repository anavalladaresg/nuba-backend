package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.NotificationSettings;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for per-user notification preferences.
 */
public interface NotificationSettingsRepository extends JpaRepository<NotificationSettings, UUID> {

    Optional<NotificationSettings> findByUserId(UUID userId);
}
