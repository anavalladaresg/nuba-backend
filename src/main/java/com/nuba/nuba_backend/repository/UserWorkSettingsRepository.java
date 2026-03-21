package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.UserWorkSettings;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the user's core work-configuration record.
 */
public interface UserWorkSettingsRepository extends JpaRepository<UserWorkSettings, UUID> {

    Optional<UserWorkSettings> findByUserId(UUID userId);
}
