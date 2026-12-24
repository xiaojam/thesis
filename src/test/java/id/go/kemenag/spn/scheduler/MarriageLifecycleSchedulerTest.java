package id.go.kemenag.spn.scheduler;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.entity.marriage.MarriagePreserve;
import id.go.kemenag.spn.entity.marriage.RafakSchedule;
import id.go.kemenag.spn.repository.marriage.MarriagePreserveRepository;
import id.go.kemenag.spn.repository.marriage.MarriageRepository;
import id.go.kemenag.spn.repository.marriage.RafakScheduleRepository;
import id.go.kemenag.spn.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarriageLifecycleSchedulerTest {

    @Mock
    private RafakScheduleRepository rafakScheduleRepository;

    @Mock
    private MarriageRepository marriageRepository;

    @Mock
    private MarriagePreserveRepository marriagePreserveRepository;

    @Mock
    private ApplicationService applicationService;

    @InjectMocks
    private MarriageLifecycleScheduler scheduler;

    @Test
    void syncRafakStatuses_dayHBecomesOnProgress_andNextDayBecomesDone() {
        ZoneId jakarta = ZoneId.of("Asia/Jakarta");
        LocalDate today = LocalDate.of(2026, 8, 10);

        Application app = Application.builder().id(UUID.randomUUID()).status(ApplicationConstant.Status.DONE).build();
        RafakSchedule todayRafak = RafakSchedule.builder()
            .id(UUID.randomUUID())
            .application(app)
            .rafakDatetime(ZonedDateTime.of(2026, 8, 10, 9, 0, 0, 0, jakarta))
            .status(MarriageConstant.EventProgressStatus.SCHEDULED)
            .build();
        RafakSchedule yesterdayRafak = RafakSchedule.builder()
            .id(UUID.randomUUID())
            .application(app)
            .rafakDatetime(ZonedDateTime.of(2026, 8, 9, 9, 0, 0, 0, jakarta))
            .status(MarriageConstant.EventProgressStatus.ON_PROGRESS)
            .build();

        when(rafakScheduleRepository.findAllByDeletedFalseAndStatusIn(any()))
            .thenReturn(List.of(todayRafak, yesterdayRafak));

        scheduler.syncRafakStatuses(today);

        assertEquals(MarriageConstant.EventProgressStatus.ON_PROGRESS, todayRafak.getStatus());
        assertEquals(MarriageConstant.EventProgressStatus.DONE, yesterdayRafak.getStatus());
        verify(rafakScheduleRepository, times(2)).save(any());
    }

    @Test
    void syncNikahStatuses_dayHBecomesOnProgress_andNextDayBecomesDone() {
        LocalDate today = LocalDate.of(2026, 8, 20);
        Application app = Application.builder().id(UUID.randomUUID()).status(ApplicationConstant.Status.DONE).build();
        Marriage todayNikah = Marriage.builder()
            .id(UUID.randomUUID())
            .application(app)
            .datetime(LocalDateTime.of(2026, 8, 20, 8, 0))
            .nikahStatus(MarriageConstant.EventProgressStatus.SCHEDULED)
            .build();
        Marriage yesterdayNikah = Marriage.builder()
            .id(UUID.randomUUID())
            .application(app)
            .datetime(LocalDateTime.of(2026, 8, 19, 8, 0))
            .nikahStatus(MarriageConstant.EventProgressStatus.ON_PROGRESS)
            .build();

        when(marriageRepository.findAllByDeletedFalseAndNikahStatusIn(any()))
            .thenReturn(List.of(todayNikah, yesterdayNikah));

        scheduler.syncNikahStatuses(today);

        assertEquals(MarriageConstant.EventProgressStatus.ON_PROGRESS, todayNikah.getNikahStatus());
        assertEquals(MarriageConstant.EventProgressStatus.DONE, yesterdayNikah.getNikahStatus());
        verify(marriageRepository, times(2)).save(any());
    }

    @Test
    void expirePreserveCredentials_marksExpiredPreserves() {
        ZonedDateTime now = ZonedDateTime.now();
        MarriagePreserve expiredPreserve = MarriagePreserve.builder()
            .id(UUID.randomUUID())
            .preserveCode("PRS-TEST1")
            .status(MarriagePreserve.Status.APPROVED)
            .credentialsExpiresAt(now.minusHours(1))
            .build();

        when(marriagePreserveRepository.findAllByDeletedFalseAndStatusAndCredentialsExpiresAtBefore(
            MarriagePreserve.Status.APPROVED, now
        )).thenReturn(List.of(expiredPreserve));

        scheduler.expirePreserveCredentials(now);

        assertEquals(MarriagePreserve.Status.EXPIRED, expiredPreserve.getStatus());
        verify(marriagePreserveRepository).save(expiredPreserve);
    }
}
