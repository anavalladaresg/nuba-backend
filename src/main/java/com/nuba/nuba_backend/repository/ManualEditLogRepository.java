package com.nuba.nuba_backend.repository;

import com.nuba.nuba_backend.entity.ManualEditLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for audit entries created after manual work-time corrections.
 */
public interface ManualEditLogRepository extends JpaRepository<ManualEditLog, UUID> {

    List<ManualEditLog> findAllByWorkSessionIdOrderByEditedAtDesc(UUID workSessionId);
}
