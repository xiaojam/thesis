package id.go.kemenag.spn.workflow.impl;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.entity.ApplicationHandler;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.service.ApplicationHandlerService;
import id.go.kemenag.spn.service.ApplicationService;
import id.go.kemenag.spn.service.UserService;
import id.go.kemenag.spn.service.marriage.MarriageService;
import id.go.kemenag.spn.service.master.MasterService;
import id.go.kemenag.spn.util.MasterUtil;
import id.go.kemenag.spn.workflow.MarriageActivities;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class MarriageActivitiesImpl implements MarriageActivities {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private MarriageService marriageService;

    @Autowired
    private UserService userService;

    @Autowired
    private ApplicationHandlerService applicationHandlerService;

    @Autowired
    private MasterService masterService;

    @Override
    public void processMain(UUID applicationId, boolean cancelled) {
        var application = this.applicationService.findById(applicationId);
        if (application != null && !cancelled
            && ApplicationConstant.Status.CREATED.equals(application.getStatus())) {
            application.setStatus(ApplicationConstant.Status.PROCESSED);
            this.applicationService.save(application);
            log.info("Application {} marked as PROCESSED", applicationId);
        }
    }

    @Override
    public void setHandler(
        UUID applicationId,
        String role,
        String workplaceType,
        boolean secondProcess,
        String brideDistrictCode,
        String brideSubDistrictCode,
        String groomDistrictCode,
        String groomSubDistrictCode
    ) {
        log.info("Starting setHandler for Application ID: {}, role: {}, workplaceType: {}", applicationId, role, workplaceType);

        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            log.error("Marriage data not found for Application ID: {}", applicationId);
            return;
        }

        AuthConstant.Role newRole = AuthConstant.Role.fromString(role)
            .orElseThrow(() ->
                new BusinessErrorException(HttpStatus.NOT_FOUND, "Role not found: " + role)
            );

        ApplicationConstant.WorkplaceType wpType = ApplicationConstant.WorkplaceType.fromString(workplaceType)
            .orElseThrow(() ->
                new BusinessErrorException(HttpStatus.NOT_FOUND, "Workplace type not found: " + workplaceType)
            );

        String workplaceCode = determineWorkplaceCode(
            marriage,
            wpType,
            secondProcess,
            brideDistrictCode,
            brideSubDistrictCode,
            groomDistrictCode,
            groomSubDistrictCode
        );

        var user = this.userService.findByWorkplaceCodeAndRole(workplaceCode, newRole);
        var application = marriage.getApplication();

        ApplicationHandler newHandler = ApplicationHandler.builder()
            .role(newRole)
            .workplaceCode(workplaceCode)
            .application(application)
            .username(user != null ? user.getUsername() : null)
            .build();

        var savedHandler = this.applicationHandlerService.save(newHandler);
        log.info("Saved new handler -> Username: {}, Role: {}, Workplace: {}",
            savedHandler.getUsername(), savedHandler.getRole(), savedHandler.getWorkplaceCode());
    }

    @Override
    public void markCancelled(UUID applicationId) {
        log.info("Marking Application {} as CANCELLED", applicationId);
        var application = this.applicationService.findById(applicationId);
        if (application != null) {
            application.setStatus(ApplicationConstant.Status.CANCELLED);
            application.setDeleted(Boolean.TRUE);
            application.setDeletedAt(ZonedDateTime.now());
            this.applicationService.save(application);
        }
    }

    @Override
    public void markDone(UUID applicationId) {
        log.info("Marking Application {} as DONE", applicationId);
        var application = this.applicationService.findById(applicationId);
        if (application != null) {
            application.setStatus(ApplicationConstant.Status.DONE);
            this.applicationService.save(application);
        }
    }

    private String determineWorkplaceCode(
        Marriage marriage,
        ApplicationConstant.WorkplaceType workplaceType,
        boolean isSecondProcess,
        String brideDistrictCode,
        String brideSubDistrictCode,
        String groomDistrictCode,
        String groomSubDistrictCode
    ) {
        boolean isBrideLocationPrimary = List.of(
            MarriageConstant.LocationType.BRIDE_HOME,
            MarriageConstant.LocationType.BRIDE_KUA,
            MarriageConstant.LocationType.OTHER
        ).contains(marriage.getLocationType());

        String primaryLocationCode;
        String secondaryLocationCode;
        if (workplaceType == ApplicationConstant.WorkplaceType.VILLAGE) {
            primaryLocationCode = isBrideLocationPrimary ? brideSubDistrictCode : groomSubDistrictCode;
            secondaryLocationCode = isBrideLocationPrimary ? groomSubDistrictCode : brideSubDistrictCode;
        } else {
            var brideKUADistrictCode = getKUADistrictCode(brideDistrictCode);
            var groomKUADistrictCode = getKUADistrictCode(groomDistrictCode);

            primaryLocationCode = isBrideLocationPrimary ? brideKUADistrictCode : groomKUADistrictCode;
            secondaryLocationCode = isBrideLocationPrimary ? groomKUADistrictCode : brideKUADistrictCode;
        }

        return isSecondProcess ? primaryLocationCode : secondaryLocationCode;
    }

    private String getKUADistrictCode(String districtCode) {
        var data = this.masterService.findByGroupNameAndCode("WILAYAH", districtCode);
        var kua = MasterUtil.getKUA(data.getChildren());
        return kua.getCode();
    }
}
