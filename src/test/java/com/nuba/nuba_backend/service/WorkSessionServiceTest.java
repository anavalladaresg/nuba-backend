package com.nuba.nuba_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuba.nuba_backend.dto.WorkSessionResponse;
import com.nuba.nuba_backend.entity.AppUser;
import com.nuba.nuba_backend.entity.UserWorkSettings;
import com.nuba.nuba_backend.entity.WorkSession;
import com.nuba.nuba_backend.exception.BusinessRuleViolationException;
import com.nuba.nuba_backend.repository.AppUserRepository;
import com.nuba.nuba_backend.repository.BreakSessionRepository;
import com.nuba.nuba_backend.repository.ManualEditLogRepository;
import com.nuba.nuba_backend.repository.UserWorkSettingsRepository;
import com.nuba.nuba_backend.repository.WorkSessionRepository;
import com.nuba.nuba_backend.security.AuthenticatedUser;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class WorkSessionServiceTest {

    @Mock
    private CurrentAppUserService currentAppUserService;
    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private WorkSessionRepository workSessionRepository;
    @Mock
    private BreakSessionRepository breakSessionRepository;
    @Mock
    private ManualEditLogRepository manualEditLogRepository;
    @Mock
    private UserWorkSettingsRepository userWorkSettingsRepository;
    @Mock
    private WorkTargetService workTargetService;
    @Mock
    private WorkSessionProjectionService workSessionProjectionService;

    private WorkSessionService workSessionService;
    private AppUser appUser;
    private UserWorkSettings userWorkSettings;

    @BeforeEach
    void setUp() {
        workSessionService = new WorkSessionService(
                currentAppUserService,
                appUserRepository,
                workSessionRepository,
                breakSessionRepository,
                manualEditLogRepository,
                userWorkSettingsRepository,
                workTargetService,
                new WorkTimeCalculationService(),
                workSessionProjectionService,
                new com.nuba.nuba_backend.mapper.WorkSessionMapper(),
                new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-03-20T09:00:00Z"), ZoneOffset.UTC),
                ZoneId.of("Europe/Madrid")
        );

        appUser = AppUser.create(
                new AuthenticatedUser("clerk_user_1", "user@example.com", "Ana"),
                "Europe/Madrid",
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        ReflectionTestUtils.setField(appUser, "id", UUID.fromString("23537da4-4d44-49d6-bae5-d31700cc28ea"));

        userWorkSettings = UserWorkSettings.create(
                appUser,
                true,
                480,
                false,
                true,
                OffsetDateTime.now(ZoneOffset.UTC)
        );
    }

    @Test
    void startWorkSessionCreatesSessionWhenNoneIsActive() {
        when(currentAppUserService.getCurrentUser()).thenReturn(appUser);
        when(appUserRepository.findByIdForUpdate(appUser.getId())).thenReturn(Optional.of(appUser));
        when(userWorkSettingsRepository.findByUserId(appUser.getId())).thenReturn(Optional.of(userWorkSettings));
        when(workSessionRepository.findFirstByUserIdAndStatusInOrderByStartTimeDesc(eq(appUser.getId()), any()))
                .thenReturn(Optional.empty());
        when(workTargetService.resolveTarget(appUser, LocalDate.of(2026, 3, 20)))
                .thenReturn(new WorkTargetSnapshot(LocalDate.of(2026, 3, 20), 480, false, false, null));
        when(workSessionRepository.save(any(WorkSession.class))).thenAnswer(invocation -> {
            WorkSession workSession = invocation.getArgument(0);
            ReflectionTestUtils.setField(workSession, "id", UUID.fromString("0e97de2e-f92b-4b14-a4d6-3aa055de06e6"));
            return workSession;
        });
        when(workSessionProjectionService.toSessionResponse(any(WorkSession.class), any(), eq(false), any()))
                .thenAnswer(invocation -> {
                    WorkSession workSession = invocation.getArgument(0);
                    return new WorkSessionResponse(
                            workSession.getId(),
                            workSession.getWorkDate(),
                            workSession.getStartTime(),
                            workSession.getEndTime(),
                            workSession.getGoalMinutes(),
                            0,
                            0,
                            0,
                            workSession.getStartTime().plusMinutes(workSession.getGoalMinutes()),
                            true,
                            workSession.getStatus().name(),
                            workSession.getNotes()
                    );
                });

        WorkSessionResponse response = workSessionService.startWorkSession();

        assertThat(response.id()).isEqualTo(UUID.fromString("0e97de2e-f92b-4b14-a4d6-3aa055de06e6"));
        assertThat(response.workDate()).isEqualTo(LocalDate.of(2026, 3, 20));
        assertThat(response.targetMinutes()).isEqualTo(480);
        assertThat(response.active()).isTrue();
        assertThat(response.status()).isEqualTo("ACTIVE");
    }

    @Test
    void startWorkSessionRejectsDuplicateActiveSession() {
        when(currentAppUserService.getCurrentUser()).thenReturn(appUser);
        when(appUserRepository.findByIdForUpdate(appUser.getId())).thenReturn(Optional.of(appUser));
        when(userWorkSettingsRepository.findByUserId(appUser.getId())).thenReturn(Optional.of(userWorkSettings));
        when(workSessionRepository.findFirstByUserIdAndStatusInOrderByStartTimeDesc(eq(appUser.getId()), any()))
                .thenReturn(Optional.of(WorkSession.start(
                        appUser,
                        LocalDate.of(2026, 3, 20),
                        OffsetDateTime.parse("2026-03-20T09:00:00Z"),
                        480
                )));

        assertThatThrownBy(() -> workSessionService.startWorkSession())
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("The current user already has an active work session.");
    }
}
