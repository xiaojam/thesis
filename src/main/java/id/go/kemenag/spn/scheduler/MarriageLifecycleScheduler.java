package id.go.kemenag.spn.scheduler;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.entity.marriage.MarriagePreserve;
import id.go.kemenag.spn.entity.marriage.RafakSchedule;
import id.go.kemenag.spn.repository.marriage.MarriagePreserveRepository;
import id.go.kemenag.spn.repository.marriage.MarriageRepository;
import id.go.kemenag.spn.repository.marriage.RafakScheduleRepository;
import id.go.kemenag.spn.service.ApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Slf4j
@Component
public class MarriageLifecycleScheduler {

    private static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");

    @Autowired(required = false)
    private RafakScheduleRepository rafakScheduleRepository;

    @Autowired(required = false)
    private MarriageRepository marriageRepository;

    @Autowired(required = false)
    private MarriagePreserveRepository marriagePreserveRepository;

    @Autowired(required = false)
    private ApplicationService applicationService;

    @Scheduled(cron = "0 */15 * * * *", zone = "Asia/Jakarta")
    @Transactional
    public void runLifecycleTasks() {
        LocalDate today = LocalDate.now(JAKARTA_ZONE);
        ZonedDateTime now = ZonedDateTime.now(JAKARTA_ZONE);

        syncRafakStatuses(today);
        syncNikahStatuses(today);
        expirePreserveCredentials(now);

        if (this.applicationService != null) {
            this.applicationService.dropExpiredApplications();
        }
    }

    public void syncRafakStatuses(LocalDate today) {
        if (this.rafakScheduleRepository == null) return;
        List<RafakSchedule> active = this.rafakScheduleRepository.findAllByDeletedFalseAndStatusIn(
            List.of(
                MarriageConstant.EventProgressStatus.SCHEDULED,
                MarriageConstant.EventProgressStatus.ON_PROGRESS
            )
        );
        for (RafakSchedule rafak : active) {
            var app = rafak.getApplication();
            MarriageConstant.EventProgressStatus nextStatus = computeStatus(
                app != null ? app.getStatus() : null,
                rafak.getRafakDatetime() != null ? rafak.getRafakDatetime().withZoneSameInstant(JAKARTA_ZONE).toLocalDate() : null,
                today
            );
            if (nextStatus != rafak.getStatus()) {
                rafak.setStatus(nextStatus);
                this.rafakScheduleRepository.save(rafak);
                log.info("Scheduler updated RafakSchedule {} status to {}", rafak.getId(), nextStatus);
            }
        }
    }

    public void syncNikahStatuses(LocalDate today) {
        if (this.marriageRepository == null) return;
        List<Marriage> active = this.marriageRepository.findAllByDeletedFalseAndNikahStatusIn(
            List.of(
                MarriageConstant.EventProgressStatus.SCHEDULED,
                MarriageConstant.EventProgressStatus.ON_PROGRESS
            )
        );
        for (Marriage marriage : active) {
            var app = marriage.getApplication();
            MarriageConstant.EventProgressStatus nextStatus = computeStatus(
                app != null ? app.getStatus() : null,
                marriage.getDatetime() != null ? marriage.getDatetime().toLocalDate() : null,
                today
            );
            if (nextStatus != marriage.getNikahStatus()) {
                marriage.setNikahStatus(nextStatus);
                this.marriageRepository.save(marriage);
                log.info("Scheduler updated Marriage {} nikahStatus to {}", marriage.getId(), nextStatus);
            }
        }
    }

    public void expirePreserveCredentials(ZonedDateTime now) {
        if (this.marriagePreserveRepository == null) return;
        List<MarriagePreserve> expired = this.marriagePreserveRepository
            .findAllByDeletedFalseAndStatusAndCredentialsExpiresAtBefore(MarriagePreserve.Status.APPROVED, now);
        for (MarriagePreserve preserve : expired) {
            preserve.setStatus(MarriagePreserve.Status.EXPIRED);
            this.marriagePreserveRepository.save(preserve);
            log.info("Scheduler expired MarriagePreserve {} ({})", preserve.getId(), preserve.getPreserveCode());
        }
    }

    public static MarriageConstant.EventProgressStatus computeStatus(
        ApplicationConstant.Status appStatus,
        LocalDate eventDate,
        LocalDate today
    ) {
        if (ApplicationConstant.Status.CANCELLED.equals(appStatus)) {
            return MarriageConstant.EventProgressStatus.CANCELLED;
        }
        if (eventDate == null) {
            return MarriageConstant.EventProgressStatus.NOT_SCHEDULED;
        }
        if (today.isBefore(eventDate)) {
            return MarriageConstant.EventProgressStatus.SCHEDULED;
        }
        if (today.isEqual(eventDate)) {
            return MarriageConstant.EventProgressStatus.ON_PROGRESS;
        }
        return MarriageConstant.EventProgressStatus.DONE;
    }
}
