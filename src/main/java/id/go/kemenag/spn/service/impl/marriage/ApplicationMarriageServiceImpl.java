package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.constant.*;
import id.go.kemenag.spn.dto.application.request.*;
import id.go.kemenag.spn.dto.application.response.*;
import id.go.kemenag.spn.dto.bride.request.BrideFatherUpdateRequest;
import id.go.kemenag.spn.dto.bride.request.BrideMotherUpdateRequest;
import id.go.kemenag.spn.dto.bride.request.BrideUpdateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomFatherUpdateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomMotherUpdateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomUpdateRequest;
import id.go.kemenag.spn.dto.guardian.request.GuardianUpdateRequest;
import id.go.kemenag.spn.dto.marriage.request.MarriageCreateRequest;
import id.go.kemenag.spn.dto.marriage.request.MarriageUpdateRequest;
import id.go.kemenag.spn.dto.previouspartner.request.PreviousPartnerCreateRequest;
import id.go.kemenag.spn.dto.previouspartner.request.PreviousPartnerUpdateRequest;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.UpdateHistory;
import id.go.kemenag.spn.entity.marriage.*;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.exception.BusinessErrorsException;
import id.go.kemenag.spn.mapper.*;
import id.go.kemenag.spn.service.*;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
import id.go.kemenag.spn.service.marriage.BrideService;
import id.go.kemenag.spn.service.marriage.GroomService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import id.go.kemenag.spn.service.marriage.MarriageService;
import id.go.kemenag.spn.service.master.MasterService;
import id.go.kemenag.spn.util.CommonUtil;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ApplicationMarriageServiceImpl implements ApplicationMarriageService {

    @Autowired
    private BrideService brideService;

    @Autowired
    private BrideMapper brideMapper;

    @Autowired
    private BrideFatherMapper brideFatherMapper;

    @Autowired
    private BrideMotherMapper brideMotherMapper;

    @Autowired
    private GroomService groomService;

    @Autowired
    private GroomMapper groomMapper;

    @Autowired
    private GroomFatherMapper groomFatherMapper;

    @Autowired
    private GroomMotherMapper groomMotherMapper;

    @Autowired
    private GuardianMapper guardianMapper;

    @Autowired
    private PreviousPartnerMapper previousPartnerMapper;

    @Autowired
    private MarriageMapper marriageMapper;

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private MarriageService marriageService;

    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private ApplicationHandlerService applicationHandlerService;

    @Autowired
    private AuthService authService;

    @Autowired
    private DocumentService documentService;

    @Autowired
    private MasterService masterService;

    @Autowired
    private UpdateHistoryService updateHistoryService;

    @Autowired
    private UserService userService;

    @Autowired(required = false)
    private MarriagePreserveService marriagePreserveService;

    @Autowired(required = false)
    private TelegramService telegramService;

    @Autowired(required = false)
    private id.go.kemenag.spn.repository.marriage.RafakScheduleRepository rafakScheduleRepository;

    @Autowired(required = false)
    private id.go.kemenag.spn.repository.marriage.DigitalSignatureRepository digitalSignatureRepository;

    @Autowired(required = false)
    private id.go.kemenag.spn.repository.marriage.ParentConsentRepository parentConsentRepository;

    @Autowired(required = false)
    private id.go.kemenag.spn.service.marriage.MarriageAttachmentService marriageAttachmentService;

    @Override
    public ApplicationCreateResponse createMarriage(ApplicationMarriageCreateRequest request) {
        if (ApplicationConstant.ProcessMode.SINGLE.equals(request.getProcessMode())) {
            return this.createSingleMarriage(request);
        }

        var checkApplicationExist = this.applicationService
            .findByBrideAndGroomIdentityId(
                request.getBride().getIdentityId(),
                request.getGroom().getIdentityId(),
                ApplicationConstant.Type.MARRIAGE
            );

        if (checkApplicationExist) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Pengajuan pernikahan dengan data pengantin tersebut sudah ada dalam sistem.");
        }

        var application = Application
            .builder()
            .type(ApplicationConstant.Type.MARRIAGE)
            .status(ApplicationConstant.Status.CREATED)
            .processMode(ApplicationConstant.ProcessMode.WORKFLOW)
            .build();

        application = this.applicationService.save(application);

        var brideFather = this.processBrideFather(request);
        var brideMother = this.processBrideMother(request);
        var groomFather = this.processGroomFather(request);
        var groomMother = this.processGroomMother(request);
        var guardian = this.processGuardian(request);
        var previousGroomPartner = this.processGroomPreviousPartner(request);
        var previousBridePartner = this.processBridePreviousPartner(request);

        var cancelled = this.applicationHandlerService.setInitialMarriageHandler(application, request);

        var bride = this.processBride(application, request, brideFather, brideMother, guardian, previousBridePartner);
        var groom = this.processGroom(application, request, groomFather, groomMother, previousGroomPartner);
        var marriage = this.processMarriage(request.getMarriage(), application, bride, groom);

        var isMuslim = MarriageConstant.Religion.ISLAM.equals(bride.getReligion())
            && MarriageConstant.Religion.ISLAM.equals(groom.getReligion());

        var processId = this.workflowService.invokeMarriageProcess(
            cancelled,
            marriage,
            isMuslim
        );
        application.setProcessId(processId);
        application.setApplicationCode(generateApplicationCode(groom, bride, marriage));
        if (this.marriagePreserveService != null && request.getPreserveId() != null) {
            String telegramContact = this.marriagePreserveService.validateAndMarkCompleted(request.getPreserveId(), application.getId());
            application.setTelegramContact(telegramContact);
            application.setPreserveCode(this.marriagePreserveService.findPreserveCodeById(request.getPreserveId()));
        }
        saveApplicantDigitalSignature(application, request, bride, groom);
        var parentConsents = evaluateAndSaveParentConsents(application, bride, brideFather, brideMother, groom, groomFather, groomMother, bride.getGuardian(), marriage);
        if (!parentConsents.isEmpty()) {
            application.setStatus(ApplicationConstant.Status.WAITING_PARENT_APPROVAL);
        }
        application = this.applicationService.save(application);

        return ApplicationCreateResponse
            .builder()
            .applicationId(application.getId())
            .applicationCode(application.getApplicationCode())
            .preserveCode(application.getPreserveCode())
            .processId(processId)
            .status(!parentConsents.isEmpty()
                ? ApplicationConstant.Status.WAITING_PARENT_APPROVAL
                : (cancelled ? ApplicationConstant.Status.CANCELLED : ApplicationConstant.Status.CREATED))
            .parentConsents(parentConsents)
            .build();
    }

    @Override
    public ApplicationCreateResponse createSingleMarriage(ApplicationMarriageCreateRequest request) {
        var checkApplicationExist = this.applicationService
            .findByBrideAndGroomIdentityId(
                request.getBride().getIdentityId(),
                request.getGroom().getIdentityId(),
                ApplicationConstant.Type.MARRIAGE
            );

        if (checkApplicationExist) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Pengajuan pernikahan dengan data pengantin tersebut sudah ada dalam sistem.");
        }

        var application = Application
            .builder()
            .type(ApplicationConstant.Type.MARRIAGE)
            .status(ApplicationConstant.Status.DONE)
            .processMode(ApplicationConstant.ProcessMode.SINGLE)
            .build();

        application = this.applicationService.save(application);

        var brideFather = this.processBrideFather(request);
        var brideMother = this.processBrideMother(request);
        var groomFather = this.processGroomFather(request);
        var groomMother = this.processGroomMother(request);
        var guardian = this.processGuardian(request);
        var previousGroomPartner = this.processGroomPreviousPartner(request);
        var previousBridePartner = this.processBridePreviousPartner(request);

        var bride = this.processBride(application, request, brideFather, brideMother, guardian, previousBridePartner);
        var groom = this.processGroom(application, request, groomFather, groomMother, previousGroomPartner);
        var marriage = this.processMarriage(request.getMarriage(), application, bride, groom);
        application.setApplicationCode(generateApplicationCode(groom, bride, marriage));
        if (this.marriagePreserveService != null && request.getPreserveId() != null) {
            String telegramContact = this.marriagePreserveService.validateAndMarkCompleted(request.getPreserveId(), application.getId());
            application.setTelegramContact(telegramContact);
            application.setPreserveCode(this.marriagePreserveService.findPreserveCodeById(request.getPreserveId()));
        }
        saveApplicantDigitalSignature(application, request, bride, groom);
        var parentConsents = evaluateAndSaveParentConsents(application, bride, brideFather, brideMother, groom, groomFather, groomMother, bride.getGuardian(), marriage);
        if (!parentConsents.isEmpty()) {
            application.setStatus(ApplicationConstant.Status.WAITING_PARENT_APPROVAL);
        }
        application = this.applicationService.save(application);

        return ApplicationCreateResponse
            .builder()
            .applicationId(application.getId())
            .applicationCode(application.getApplicationCode())
            .preserveCode(application.getPreserveCode())
            .processId(null)
            .status(application.getStatus())
            .parentConsents(parentConsents)
            .build();
    }

    @Override
    public ApplicationMarriageStatusResponse checkMarriageStatus(ApplicationMarriageRequest request) {
        var groom = this.groomService.findFirstByIdentityId(request.getGroomIdentityId());
        var bride = this.brideService.findFirstByIdentityId(request.getBrideIdentityId());

        this.validateCoupleData(request, groom, bride);

        var app = groom.getApplication();
        var marriage = this.marriageService.findByApplicationId(app.getId());
        return buildStatusResponse(app, bride, groom, marriage);
    }

    private ApplicationMarriageStatusResponse buildStatusResponse(
        Application app,
        Bride bride,
        Groom groom,
        Marriage marriage
    ) {
        var handlers = this.applicationHandlerService.findAllByApplicationId(app.getId());
        boolean isDone = ApplicationConstant.Status.DONE.equals(app.getStatus());
        List<TimelineStepResponse> timeline = new ArrayList<>();
        if (handlers != null) {
            for (int i = 0; i < handlers.size(); i++) {
                var h = handlers.get(i);
                boolean completed = isDone || (i < handlers.size() - 1);
                timeline.add(TimelineStepResponse.builder()
                    .role(h.getRole() != null ? h.getRole().name() : null)
                    .workplaceCode(h.getWorkplaceCode())
                    .handlerUsername(h.getUsername())
                    .assignedAt(h.getCreatedAt())
                    .completed(completed)
                    .build());
            }
        }

        LocalDateTime marriageDt = marriage != null ? marriage.getDatetime() : null;
        boolean isMuslim = MarriageConstant.Religion.ISLAM.equals(bride.getReligion())
            && MarriageConstant.Religion.ISLAM.equals(groom.getReligion());
        boolean canCancel = !ApplicationConstant.Status.CANCELLED.equals(app.getStatus())
            && (marriageDt == null || LocalDateTime.now().isBefore(marriageDt));

        var rafakOpt = (this.rafakScheduleRepository != null)
            ? this.rafakScheduleRepository.findFirstByApplicationIdAndDeletedFalse(app.getId())
            : java.util.Optional.<id.go.kemenag.spn.entity.marriage.RafakSchedule>empty();

        var parentConsentResponses = (this.parentConsentRepository != null)
            ? this.parentConsentRepository.findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(app.getId())
                .stream().map(this::toParentConsentResponse).toList()
            : List.<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse>of();

        var signatureResponses = this.listSignatures(app.getId());
        boolean outsideKua = marriage != null && isOutsideKua(marriage.getLocationType());
        LocalDate rafakDate = rafakOpt.map(r -> r.getRafakDatetime().toLocalDate()).orElse(null);
        LocalDate nikahDate = marriageDt != null ? marriageDt.toLocalDate() : null;
        String rafakStatus = computeEventProgressStatus(app.getStatus(), rafakDate).name();
        String nikahStatus = computeEventProgressStatus(app.getStatus(), nikahDate).name();

        return ApplicationMarriageStatusResponse
            .builder()
            .applicationId(app.getId())
            .status(app.getStatus().name())
            .processMode(app.getProcessMode())
            .muslim(isMuslim)
            .groomName(String.format("%s %s", groom.getFirstName(), groom.getLastName()))
            .brideName(String.format("%s %s", bride.getFirstName(), bride.getLastName()))
            .marriageDatetime(marriageDt)
            .canCancel(canCancel)
            .rafakDatetime(rafakOpt.map(id.go.kemenag.spn.entity.marriage.RafakSchedule::getRafakDatetime).orElse(null))
            .rafakLocation(rafakOpt.map(id.go.kemenag.spn.entity.marriage.RafakSchedule::getRafakLocation).orElse(null))
            .rafakNotes(rafakOpt.map(id.go.kemenag.spn.entity.marriage.RafakSchedule::getRafakNotes).orElse(null))
            .outsideKua(outsideKua)
            .ntpn(marriage != null ? marriage.getNtpn() : null)
            .paymentStatus(marriage != null && marriage.getPaymentStatus() != null
                ? marriage.getPaymentStatus().name()
                : (outsideKua ? MarriageConstant.PaymentStatus.PENDING_UPLOAD.name() : MarriageConstant.PaymentStatus.NOT_REQUIRED.name()))
            .paymentNotes(marriage != null ? marriage.getPaymentNotes() : null)
            .rafakStatus(rafakStatus)
            .nikahStatus(nikahStatus)
            .timeline(timeline)
            .parentConsents(parentConsentResponses)
            .digitalSignatures(signatureResponses)
            .build();
    }

    @Override
    public List<ApplicationMarriageResponse> findAllApplication() {
        var applications = this.applicationService
            .findAllByStatusInAndType(
                List.of(ApplicationConstant.Status.PROCESSED),
                ApplicationConstant.Type.MARRIAGE
            );

        if (applications.isEmpty()) {
            return List.of();
        }

        var applicationIds = this.applicationService.collectIds(applications);
        var brides = this.brideService.findAllByApplicationIds(applicationIds);
        var grooms = this.groomService.findAllByApplicationIds(applicationIds);
        var marriages = this.marriageService.findAllByApplicationIds(applicationIds);

        Map<UUID, Bride> brideMap = brides
            .stream()
            .collect(Collectors.toMap(b -> b.getApplication().getId(), Function.identity()));

        Map<UUID, Groom> groomMap = grooms
            .stream()
            .collect(Collectors.toMap(g -> g.getApplication().getId(), Function.identity()));

        Map<UUID, Marriage> marriageMap = marriages
            .stream()
            .collect(Collectors.toMap(m -> m.getApplication().getId(), Function.identity()));

        return applications
            .stream()
            .map(application -> {
                var bride = brideMap.get(application.getId());
                var groom = groomMap.get(application.getId());
                var marriage = marriageMap.get(application.getId());

                if (bride != null && groom != null && marriage != null) {
                    return this.buildApplicationMarriageResponse(application, bride, groom, marriage);
                }

                return null;
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    @Override
    public ApplicationMarriageResponse findApplicationById(UUID applicationId) {
        var application = this.applicationService.findById(applicationId);
        if (application == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Marriage not found for application");
        }

        return this.buildApplicationMarriageResponse(
            application,
            marriage.getBride(),
            marriage.getGroom(),
            marriage
        );
    }

    @Override
    public List<ApplicationMarriageResponse> findAllApplicationBasedOnHandler() {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "You are not authorized to access application");
        }

        var applications = this.applicationService
            .findAllABasedOnHandler(
                List.of(ApplicationConstant.Status.PROCESSED, ApplicationConstant.Status.DONE),
                ApplicationConstant.Type.MARRIAGE,
                user.getRole(),
                user.getWorkplaceCode()
            );

        if (applications.isEmpty()) {
            return List.of();
        }

        var applicationIds = this.applicationService.collectIds(applications);
        var brides = this.brideService.findAllByApplicationIds(applicationIds);
        var grooms = this.groomService.findAllByApplicationIds(applicationIds);
        var marriages = this.marriageService.findAllByApplicationIds(applicationIds);

        Map<UUID, Bride> brideMap = brides
            .stream()
            .collect(Collectors.toMap(b -> b.getApplication().getId(), Function.identity()));

        Map<UUID, Groom> groomMap = grooms
            .stream()
            .collect(Collectors.toMap(g -> g.getApplication().getId(), Function.identity()));

        Map<UUID, Marriage> marriageMap = marriages
            .stream()
            .collect(Collectors.toMap(m -> m.getApplication().getId(), Function.identity()));

        return applications
            .stream()
            .map(application -> {
                var bride = brideMap.get(application.getId());
                var groom = groomMap.get(application.getId());
                var marriage = marriageMap.get(application.getId());

                if (bride != null && groom != null && marriage != null) {
                    return this.buildApplicationMarriageResponse(application, bride, groom, marriage);
                }

                return null;
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    @Override
    public ApplicationMarriageResponse findApplicationByIdBasedOnHandler(UUID applicationId) {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "You are not authorized to access application");
        }

        var application = this.applicationService.findByIdBasedOnHandler(
            applicationId,
            user.getRole(),
            user.getWorkplaceCode()
        );

        if (application == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Marriage not found for application");
        }

        return this.buildApplicationMarriageResponse(
            application,
            marriage.getBride(),
            marriage.getGroom(),
            marriage
        );
    }

    @Override
    public ApplicationMarriageApproveResponse approveApplication(ApplicationMarriageApproveRequest request) {
        var marriage = this.marriageService.findByApplicationId(request.getApplicationId());
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var handler = this.applicationHandlerService.validateHandler(request.getApplicationId());
        var application = marriage.getApplication();

        recordOfficerSignature(application, handler, request.getApprovedStatus());

        if (ApplicationConstant.ProcessMode.SINGLE.equals(application.getProcessMode())
            || application.getProcessId() == null) {
            application.setStatus(
                ApplicationConstant.ApprovedStatus.APPROVED.equals(request.getApprovedStatus())
                    ? ApplicationConstant.Status.DONE
                    : ApplicationConstant.Status.CANCELLED
            );
            this.applicationService.save(application);
            return ApplicationMarriageApproveResponse
                .builder()
                .applicationId(application.getId())
                .approvedStatus(request.getApprovedStatus())
                .build();
        }

        this.workflowService.completeUserTask(
            application.getProcessId(),
            request.getApprovedStatus(),
            handler
        );

        return ApplicationMarriageApproveResponse
            .builder()
            .applicationId(marriage.getApplication().getId())
            .approvedStatus(request.getApprovedStatus())
            .build();
    }

    @Override
    public ApplicationMarriageUpdateResponse updateApplicationById(UUID applicationId, ApplicationMarriageUpdateRequest request) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var user = this.authService.getCurrentUser();
        var userFullName = user.getUsername();
        var userDetails = this.userService.findByUsername(userFullName);
        if (userDetails != null) {
            userFullName = CommonUtil.buildFullName(
                userDetails.getFirstName(), userDetails.getLastName(), null
            );
        }

        List<UpdateHistory> updateHistories = new ArrayList<>();

        var bride = marriage.getBride();
        var brideMother = bride.getBrideMother();
        var brideFather = bride.getBrideFather();
        var groom = marriage.getGroom();
        var groomMother = groom.getGroomMother();
        var groomFather = groom.getGroomFather();
        var guardian = bride.getGuardian();
        var previousGroomPartner = groom.getPreviousPartner();
        var previousBridePartner = bride.getPreviousPartner();

        this.updateGroomFather(applicationId, request.getGroomFather(), groomFather, updateHistories, userFullName);
        this.updateGroomMother(applicationId, request.getGroomMother(), groomMother, updateHistories, userFullName);
        this.updateBrideFather(applicationId, request.getBrideFather(), brideFather, updateHistories, userFullName);
        this.updateBrideMother(applicationId, request.getBrideMother(), brideMother, updateHistories, userFullName);
        this.updateGuardian(applicationId, request.getGuardian(), guardian, updateHistories, userFullName);
        this.updatePreviousPartner(applicationId, request.getPreviousGroomPartner(), previousGroomPartner, true, updateHistories, userFullName);
        this.updatePreviousPartner(applicationId, request.getPreviousBridePartner(), previousBridePartner, false, updateHistories, userFullName);
        this.updateGroom(applicationId, request.getGroom(), groom, updateHistories, userFullName);
        this.updateBride(applicationId, request.getBride(), bride, updateHistories, userFullName);
        this.updateMarriage(applicationId, request.getMarriage(), marriage, updateHistories, userFullName);

        this.groomFatherMapper.copy(request.getGroomFather(), marriage.getGroom().getGroomFather());
        this.groomMotherMapper.copy(request.getGroomMother(), marriage.getGroom().getGroomMother());
        this.brideFatherMapper.copy(request.getBrideFather(), marriage.getBride().getBrideFather());
        this.brideMotherMapper.copy(request.getBrideMother(), marriage.getBride().getBrideMother());
        this.guardianMapper.copy(request.getGuardian(), marriage.getBride().getGuardian());
        this.previousPartnerMapper.copy(request.getPreviousGroomPartner(), marriage.getGroom().getPreviousPartner());
        this.previousPartnerMapper.copy(request.getPreviousBridePartner(), marriage.getBride().getPreviousPartner());

        this.groomMapper.copy(request.getGroom(), marriage.getGroom());
        this.brideMapper.copy(request.getBride(), marriage.getBride());

        this.marriageMapper.copy(request.getMarriage(), marriage);

        this.marriageService.save(marriage);
        this.updateHistoryService.saveAll(updateHistories);

        return ApplicationMarriageUpdateResponse
            .builder()
            .applicationId(applicationId)
            .build();
    }

    private void updateMarriage(
        UUID applicationId,
        MarriageUpdateRequest request,
        Marriage marriage,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldMarriageDate = marriage.getDatetime() != null
            ? CommonUtil.normalizeDateTime(marriage.getDatetime())
            : null;
        var newMarriageDate = request.getDatetime() != null
            ? CommonUtil.normalizeDateTime(request.getDatetime())
            : null;
        if (!Objects.equals(oldMarriageDate, newMarriageDate)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("marriage_time");
            updateHistory.setOldValue(oldMarriageDate);
            updateHistory.setNewValue(newMarriageDate);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldMarriagePlace = CommonUtil.buildFullAddress(
            marriage.getAddress(),
            marriage.getRt(),
            marriage.getRw(),
            marriage.getSubDistrictName(),
            marriage.getDistrictName(),
            marriage.getCityName(),
            marriage.getProvinceName(),
            marriage.getZipCode()
        );
        var newMarriagePlace = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldMarriagePlace, newMarriagePlace)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("marriage_location");
            updateHistory.setOldValue(oldMarriagePlace);
            updateHistory.setNewValue(newMarriagePlace);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldDowry = marriage.getDowry();
        var newDowry = request.getDowry();
        if (!Objects.equals(oldDowry, newDowry)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("marriage_dowry");
            updateHistory.setOldValue(oldDowry);
            updateHistory.setNewValue(newDowry);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateBride(
        UUID applicationId,
        BrideUpdateRequest request,
        Bride bride,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            bride.getFirstName(),
            bride.getLastName(),
            bride.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = bride.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            bride.getBirthPlace(),
            bride.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            bride.getAddress(),
            bride.getRt(),
            bride.getRw(),
            bride.getSubDistrictName(),
            bride.getDistrictName(),
            bride.getCityName(),
            bride.getProvinceName(),
            bride.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateGroom(
        UUID applicationId,
        GroomUpdateRequest request,
        Groom groom,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            groom.getFirstName(),
            groom.getLastName(),
            groom.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = groom.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            groom.getBirthPlace(),
            groom.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            groom.getAddress(),
            groom.getRt(),
            groom.getRw(),
            groom.getSubDistrictName(),
            groom.getDistrictName(),
            groom.getCityName(),
            groom.getProvinceName(),
            groom.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

    }

    private void updatePreviousPartner(
        UUID applicationId,
        PreviousPartnerUpdateRequest request,
        PreviousPartner previousPartner,
        Boolean isGroom,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            previousPartner.getFirstName(),
            previousPartner.getLastName(),
            previousPartner.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        var labelPrefix = isGroom ? "previous_groom_partner_" : "previous_bride_partner_";
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            previousPartner.getBirthPlace(),
            previousPartner.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldDeathInfo = CommonUtil.buildBirthInfo(
            previousPartner.getBirthPlace(),
            previousPartner.getBirthDate()
        );
        var newDeathInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldDeathInfo, newDeathInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "death_info");
            updateHistory.setOldValue(oldDeathInfo);
            updateHistory.setNewValue(newDeathInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = previousPartner.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = previousPartner.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            previousPartner.getAddress(),
            previousPartner.getRt(),
            previousPartner.getRw(),
            previousPartner.getSubDistrictName(),
            previousPartner.getDistrictName(),
            previousPartner.getCityName(),
            previousPartner.getProvinceName(),
            previousPartner.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel(labelPrefix + "address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateGuardian(
        UUID applicationId,
        GuardianUpdateRequest request,
        Guardian guardian,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            guardian.getFirstName(),
            guardian.getLastName(),
            guardian.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("guardian_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            guardian.getBirthPlace(),
            guardian.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("guardian_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = guardian.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("guardian_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = guardian.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("guardian_father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            guardian.getAddress(),
            guardian.getRt(),
            guardian.getRw(),
            guardian.getSubDistrictName(),
            guardian.getDistrictName(),
            guardian.getCityName(),
            guardian.getProvinceName(),
            guardian.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("guardian_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateBrideMother(
        UUID applicationId,
        BrideMotherUpdateRequest request,
        BrideMother brideMother,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            brideMother.getFirstName(),
            brideMother.getLastName(),
            brideMother.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_mother_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            brideMother.getBirthPlace(),
            brideMother.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_mother_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = brideMother.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_mother_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = brideMother.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_mother_father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            brideMother.getAddress(),
            brideMother.getRt(),
            brideMother.getRw(),
            brideMother.getSubDistrictName(),
            brideMother.getDistrictName(),
            brideMother.getCityName(),
            brideMother.getProvinceName(),
            brideMother.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_mother_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateBrideFather(
        UUID applicationId,
        BrideFatherUpdateRequest request,
        BrideFather brideFather,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            brideFather.getFirstName(),
            brideFather.getLastName(),
            brideFather.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_father_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            brideFather.getBirthPlace(),
            brideFather.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_father_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = brideFather.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_father_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = brideFather.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_father_father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            brideFather.getAddress(),
            brideFather.getRt(),
            brideFather.getRw(),
            brideFather.getSubDistrictName(),
            brideFather.getDistrictName(),
            brideFather.getCityName(),
            brideFather.getProvinceName(),
            brideFather.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("bride_father_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateGroomFather(
        UUID applicationId,
        GroomFatherUpdateRequest request,
        GroomFather groomFather,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            groomFather.getFirstName(),
            groomFather.getLastName(),
            groomFather.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_father_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            groomFather.getBirthPlace(),
            groomFather.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_father_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = groomFather.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_father_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = groomFather.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_father_father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            groomFather.getAddress(),
            groomFather.getRt(),
            groomFather.getRw(),
            groomFather.getSubDistrictName(),
            groomFather.getDistrictName(),
            groomFather.getCityName(),
            groomFather.getProvinceName(),
            groomFather.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_father_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    private void updateGroomMother(
        UUID applicationId,
        GroomMotherUpdateRequest request,
        GroomMother groomMother,
        List<UpdateHistory> updateHistories,
        String userFullName
    ) {
        if (request == null) return;
        var oldFullName = CommonUtil.buildFullName(
            groomMother.getFirstName(),
            groomMother.getLastName(),
            groomMother.getAlias()
        );
        var newFullName = CommonUtil.buildFullName(
            request.getFirstName(),
            request.getLastName(),
            request.getAlias()
        );
        if (!Objects.equals(oldFullName, newFullName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_mother_full_name");
            updateHistory.setOldValue(oldFullName);
            updateHistory.setNewValue(newFullName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldBirthInfo = CommonUtil.buildBirthInfo(
            groomMother.getBirthPlace(),
            groomMother.getBirthDate()
        );
        var newBirthInfo = CommonUtil.buildBirthInfo(
            request.getBirthPlace(),
            request.getBirthDate()
        );
        if (!Objects.equals(oldBirthInfo, newBirthInfo)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_mother_birth_info");
            updateHistory.setOldValue(oldBirthInfo);
            updateHistory.setNewValue(newBirthInfo);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldIdentityId = groomMother.getIdentityId();
        var newIdentityId = request.getIdentityId();
        if (!Objects.equals(oldIdentityId, newIdentityId)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_mother_identity_id");
            updateHistory.setOldValue(oldIdentityId);
            updateHistory.setNewValue(newIdentityId);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldFatherName = groomMother.getFatherName();
        var newFatherName = request.getFatherName();
        if (!Objects.equals(oldFatherName, newFatherName)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_mother_father_name");
            updateHistory.setOldValue(oldFatherName);
            updateHistory.setNewValue(newFatherName);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }

        var oldAddress = CommonUtil.buildFullAddress(
            groomMother.getAddress(),
            groomMother.getRt(),
            groomMother.getRw(),
            groomMother.getSubDistrictName(),
            groomMother.getDistrictName(),
            groomMother.getCityName(),
            groomMother.getProvinceName(),
            groomMother.getZipCode()
        );
        var newAddress = CommonUtil.buildFullAddress(
            request.getAddress(),
            request.getRt(),
            request.getRw(),
            request.getSubDistrictName(),
            request.getDistrictName(),
            request.getCityName(),
            request.getProvinceName(),
            request.getZipCode()
        );
        if (!Objects.equals(oldAddress, newAddress)) {
            var updateHistory = new UpdateHistory();
            updateHistory.setApplicationId(applicationId);
            updateHistory.setLabel("groom_mother_address");
            updateHistory.setOldValue(oldAddress);
            updateHistory.setNewValue(newAddress);
            updateHistory.setUpdatedBy(userFullName);
            updateHistories.add(updateHistory);
        }
    }

    @Override
    public byte[] downloadMarriageDocument(UUID applicationId) {
        var user = this.authService.getCurrentUser();

        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var userWorkplaceCode = user.getWorkplaceCode();
        var brideSubDistrictCode = marriage.getBride().getSubDistrictCode();
        var groomSubDistrictCode = marriage.getGroom().getSubDistrictCode();

        DocumentConstant.BundleMarriageType bundleType;
        if (Objects.equals(userWorkplaceCode, brideSubDistrictCode) && Objects.equals(userWorkplaceCode, groomSubDistrictCode)) {
            bundleType = DocumentConstant.BundleMarriageType.COMPLETE;
        } else if (Objects.equals(userWorkplaceCode, brideSubDistrictCode)) {
            bundleType = DocumentConstant.BundleMarriageType.BRIDE_ONLY;
        } else if (Objects.equals(userWorkplaceCode, groomSubDistrictCode)) {
            bundleType = DocumentConstant.BundleMarriageType.GROOM_ONLY;
        } else {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "You are not authorized to download this document");
        }

        return this.documentService.downloadMarriageDocument(marriage, user, bundleType);
    }

    @Override
    public byte[] redownloadMarriageDocument(UUID applicationId) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var app = marriage.getApplication();
        boolean allowed = ApplicationConstant.Status.DONE.equals(app.getStatus())
            || ApplicationConstant.ProcessMode.SINGLE.equals(app.getProcessMode());
        if (!allowed) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Dokumen hanya dapat diunduh ulang jika status sudah DONE atau dalam mode SINGLE."
            );
        }

        return this.documentService.redownloadMarriageDocument(marriage);
    }

    @Override
    public String previewMarriageDocumentHtml(UUID applicationId) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }
        return this.documentService.previewMarriageDocumentHtml(marriage);
    }

    @Override
    public ApplicationMarriageStatusResponse scheduleRafak(UUID applicationId, RafakScheduleRequest request) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var app = marriage.getApplication();
        boolean isMuslim = MarriageConstant.Religion.ISLAM.equals(marriage.getBride().getReligion())
            && MarriageConstant.Religion.ISLAM.equals(marriage.getGroom().getReligion());
        if (!isMuslim) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Penjadwalan Rafak KUA hanya berlaku untuk pasangan beragama Islam."
            );
        }

        if (ApplicationConstant.ProcessMode.SINGLE.equals(app.getProcessMode())) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Penjadwalan Rafak hanya tersedia untuk mode Workflow (bukan mode Single)."
            );
        }

        if (!ApplicationConstant.Status.DONE.equals(app.getStatus())) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Penjadwalan Rafak hanya dapat dilakukan setelah verifikasi berkas selesai (DONE)."
            );
        }

        if (isOutsideKua(marriage.getLocationType())
            && !MarriageConstant.PaymentStatus.APPROVED.equals(marriage.getPaymentStatus())) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Pembayaran PNBP (NTPN & Bukti Bayar) untuk nikah di luar KUA harus diunggah oleh catin dan disetujui petugas sebelum menjadwalkan Rafak."
            );
        }

        if (this.rafakScheduleRepository != null) {
            var schedule = this.rafakScheduleRepository.findFirstByApplicationIdAndDeletedFalse(app.getId())
                .orElseGet(() -> id.go.kemenag.spn.entity.marriage.RafakSchedule.builder().application(app).build());
            schedule.setRafakDatetime(request.getRafakDatetime());
            schedule.setRafakLocation(request.getRafakLocation());
            schedule.setRafakNotes(request.getRafakNotes());
            schedule.setStatus(computeEventProgressStatus(app.getStatus(), request.getRafakDatetime().toLocalDate()));
            var currentUser = this.authService.getCurrentUser();
            if (currentUser != null) {
                schedule.setScheduledBy(currentUser.getUsername());
            }
            this.rafakScheduleRepository.save(schedule);
        }

        if (this.telegramService != null && app.getTelegramContact() != null) {
            String brideName = CommonUtil.buildFullName(marriage.getBride().getFirstName(), marriage.getBride().getLastName(), null);
            String groomName = CommonUtil.buildFullName(marriage.getGroom().getFirstName(), marriage.getGroom().getLastName(), null);
            String dtText = request.getRafakDatetime().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
            this.telegramService.sendRafakSchedule(
                app.getTelegramContact(),
                brideName,
                groomName,
                dtText,
                request.getRafakLocation(),
                request.getRafakNotes()
            );
        }

        return buildStatusResponse(app, marriage.getBride(), marriage.getGroom(), marriage);
    }

    @Override
    public ApplicationMarriageStatusResponse cancelBeforeWedding(UUID applicationId) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Application not found");
        }

        var app = marriage.getApplication();
        if (ApplicationConstant.Status.CANCELLED.equals(app.getStatus())) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Pengajuan sudah dibatalkan sebelumnya.");
        }

        if (marriage.getDatetime() != null && !LocalDateTime.now().isBefore(marriage.getDatetime())) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Pengajuan tidak dapat dibatalkan karena hari-H akad nikah sudah tiba atau terlewati."
            );
        }

        app.setStatus(ApplicationConstant.Status.CANCELLED);
        app = this.applicationService.save(app);

        return buildStatusResponse(app, marriage.getBride(), marriage.getGroom(), marriage);
    }

    @Override
    public ApplicationMarriageStatusResponse submitPaymentProof(
        UUID applicationId,
        String ntpn,
        org.springframework.web.multipart.MultipartFile file
    ) {
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Pengajuan pernikahan tidak ditemukan.");
        }
        if (!isOutsideKua(marriage.getLocationType())) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Nikah di dalam KUA tidak memerlukan pembayaran PNBP / NTPN.");
        }
        if (ntpn == null || ntpn.isBlank()) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Nomor NTPN wajib diisi.");
        }
        if (file != null && !file.isEmpty() && this.marriageAttachmentService != null) {
            this.marriageAttachmentService.uploadAttachment(applicationId, "BUKTI_BAYAR", file);
        }
        marriage.setNtpn(ntpn.trim());
        marriage.setPaymentStatus(MarriageConstant.PaymentStatus.PENDING_VERIFICATION);
        marriage.setPaymentNotes(null);
        marriage = this.marriageService.save(marriage);

        var app = marriage.getApplication();
        return buildStatusResponse(app, marriage.getBride(), marriage.getGroom(), marriage);
    }

    @Override
    public ApplicationMarriageResponse approvePayment(
        UUID applicationId,
        id.go.kemenag.spn.dto.marriage.request.PaymentApproveRequest request
    ) {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses.");
        }
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Pengajuan pernikahan tidak ditemukan.");
        }
        if (!isOutsideKua(marriage.getLocationType())) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Nikah di dalam KUA tidak memerlukan verifikasi pembayaran.");
        }

        boolean approve = request != null && request.isApprove();
        marriage.setPaymentStatus(approve
            ? MarriageConstant.PaymentStatus.APPROVED
            : MarriageConstant.PaymentStatus.REJECTED);
        marriage.setPaymentVerifiedBy(user.getUsername());
        marriage.setPaymentVerifiedAt(ZonedDateTime.now());
        marriage.setPaymentNotes(request != null ? request.getNotes() : null);
        marriage = this.marriageService.save(marriage);

        var app = marriage.getApplication();
        if (this.digitalSignatureRepository != null) {
            String displayName = user.getUsername();
            String identifier = user.getWorkplaceCode();
            if (this.userService != null) {
                var u = this.userService.findByUsername(user.getUsername());
                if (u != null) {
                    String base = CommonUtil.buildFullName(u.getFirstName(), u.getLastName(), null);
                    String withFront = (u.getFrontTitle() != null && !u.getFrontTitle().isBlank()) ? u.getFrontTitle().trim() + " " + base : base;
                    displayName = (u.getBackTitle() != null && !u.getBackTitle().isBlank()) ? withFront + ", " + u.getBackTitle().trim() : withFront;
                    if (u.getEmployeeId() != null && !u.getEmployeeId().isBlank()) {
                        identifier = "NIP. " + u.getEmployeeId().trim();
                    }
                }
            }
            this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
                .application(app)
                .signerName(displayName)
                .signerRole(user.getRole() != null ? user.getRole().name() : "OFFICER")
                .signerIdentifier(identifier)
                .signatureData("PAYMENT_VERIFY:" + user.getUsername())
                .consentText(approve
                    ? "Verifikasi Pembayaran PNBP (NTPN: " + marriage.getNtpn() + ")"
                    : "Penolakan Bukti Pembayaran PNBP" + (marriage.getPaymentNotes() != null ? " - " + marriage.getPaymentNotes() : ""))
                .signedAt(ZonedDateTime.now())
                .build());
        }

        return buildApplicationMarriageResponse(app, marriage.getBride(), marriage.getGroom(), marriage);
    }

    @Override
    public ApplicationMarriageStatusResponse cancelByFinalKuaApprover(UUID applicationId, String reason) {
        var user = this.authService.getCurrentUser();
        if (user == null || !AuthConstant.Role.APPROVER.equals(user.getRole())) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Hanya Kepala KUA (APPROVER) yang dapat membatalkan pernikahan setelah disetujui.");
        }
        var marriage = this.marriageService.findByApplicationId(applicationId);
        if (marriage == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Pengajuan pernikahan tidak ditemukan.");
        }
        var app = marriage.getApplication();
        if (ApplicationConstant.Status.CANCELLED.equals(app.getStatus())) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "Pengajuan sudah dibatalkan sebelumnya.");
        }
        app.setStatus(ApplicationConstant.Status.CANCELLED);
        app = this.applicationService.save(app);

        if (this.digitalSignatureRepository != null) {
            this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
                .application(app)
                .signerName(user.getUsername())
                .signerRole("APPROVER")
                .signerIdentifier(user.getWorkplaceCode())
                .signatureData("KUA_CANCEL:" + user.getUsername())
                .consentText("Pembatalan Pernikahan oleh Kepala KUA" + (reason != null && !reason.isBlank() ? ": " + reason.trim() : ""))
                .signedAt(ZonedDateTime.now())
                .build());
        }

        return buildStatusResponse(app, marriage.getBride(), marriage.getGroom(), marriage);
    }

    private boolean isOutsideKua(MarriageConstant.LocationType locationType) {
        return locationType != null
            && !MarriageConstant.LocationType.BRIDE_KUA.equals(locationType)
            && !MarriageConstant.LocationType.GROOM_KUA.equals(locationType);
    }

    private MarriageConstant.EventProgressStatus computeEventProgressStatus(
        ApplicationConstant.Status appStatus,
        LocalDate eventDate
    ) {
        if (ApplicationConstant.Status.CANCELLED.equals(appStatus)) {
            return MarriageConstant.EventProgressStatus.CANCELLED;
        }
        if (eventDate == null) {
            return MarriageConstant.EventProgressStatus.NOT_SCHEDULED;
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(eventDate)) {
            return MarriageConstant.EventProgressStatus.SCHEDULED;
        }
        if (today.isEqual(eventDate)) {
            return MarriageConstant.EventProgressStatus.ON_PROGRESS;
        }
        return MarriageConstant.EventProgressStatus.DONE;
    }

    private void validateCoupleData(ApplicationMarriageRequest request, Groom groom, Bride bride) {
        Map<String, String> errors = new HashMap<>();

        if (groom == null) {
            errors.put("groom_identity_id", String.format("Data dengan NIK %s tidak ditemukan.", request.getGroomIdentityId()));
        }

        if (bride == null) {
            errors.put("bride_identity_id", String.format("Data dengan NIK %s tidak ditemukan.", request.getBrideIdentityId()));
        }

        if (!errors.isEmpty()) {
            throw new BusinessErrorsException(HttpStatus.NOT_FOUND, "Data calon pengantin tidak ditemukan.", errors);
        }

        if (!groom.getApplication().getId().equals(bride.getApplication().getId())) {
            errors.put("data_mismatch", "Data calon pengantin tidak terdaftar dalam satu pengajuan yang sama.");
            throw new BusinessErrorsException(HttpStatus.BAD_REQUEST, "Data pengantin tidak cocok.", errors);
        }
    }

    private Bride processBride(
        Application application,
        ApplicationMarriageCreateRequest request,
        BrideFather brideFather,
        BrideMother brideMother,
        Guardian guardian,
        PreviousPartner previousBridePartner
    ) {
        var bride = Bride
            .builder()
            .application(application)
            .brideMother(brideMother)
            .brideFather(brideFather)
            .guardian(guardian)
            .previousPartner(previousBridePartner)
            .firstName(request.getBride().getFirstName())
            .lastName(request.getBride().getLastName())
            .alias(request.getBride().getAlias())
            .identityId(request.getBride().getIdentityId())
            .birthPlace(request.getBride().getBirthPlace())
            .birthDate(request.getBride().getBirthDate())
            .gender(request.getBride().getGender())
            .job(request.getBride().getJob())
            .nationality(request.getBride().getNationality())
            .religion(request.getBride().getReligion())
            .maritalStatus(request.getBride().getMaritalStatus())
            .phoneNumber(request.getBride().getPhoneNumber())
            .provinceCode(request.getBride().getProvinceCode())
            .provinceName(request.getBride().getProvinceName())
            .cityCode(request.getBride().getCityCode())
            .cityName(request.getBride().getCityName())
            .districtCode(request.getBride().getDistrictCode())
            .districtName(request.getBride().getDistrictName())
            .subDistrictCode(request.getBride().getSubDistrictCode())
            .subDistrictName(request.getBride().getSubDistrictName())
            .address(request.getBride().getAddress())
            .rw(request.getBride().getRw())
            .rt(request.getBride().getRt())
            .zipCode(request.getBride().getZipCode())
            .build();

        return this.brideService.save(bride);
    }

    private BrideFather processBrideFather(ApplicationMarriageCreateRequest request) {
        return this.brideFatherMapper.convert(request.getBrideFather());
    }

    private BrideMother processBrideMother(ApplicationMarriageCreateRequest request) {
        return this.brideMotherMapper.convert(request.getBrideMother());
    }

    private Groom processGroom(
        Application application,
        ApplicationMarriageCreateRequest request,
        GroomFather groomFather,
        GroomMother groomMother,
        PreviousPartner previousGroomPartner
    ) {
        var groom = Groom
            .builder()
            .application(application)
            .groomFather(groomFather)
            .groomMother(groomMother)
            .previousPartner(previousGroomPartner)
            .firstName(request.getGroom().getFirstName())
            .lastName(request.getGroom().getLastName())
            .alias(request.getGroom().getAlias())
            .identityId(request.getGroom().getIdentityId())
            .birthPlace(request.getGroom().getBirthPlace())
            .birthDate(request.getGroom().getBirthDate())
            .gender(request.getGroom().getGender())
            .job(request.getGroom().getJob())
            .nationality(request.getGroom().getNationality())
            .religion(request.getGroom().getReligion())
            .maritalStatus(request.getGroom().getMaritalStatus())
            .phoneNumber(request.getGroom().getPhoneNumber())
            .provinceCode(request.getGroom().getProvinceCode())
            .provinceName(request.getGroom().getProvinceName())
            .cityCode(request.getGroom().getCityCode())
            .cityName(request.getGroom().getCityName())
            .districtCode(request.getGroom().getDistrictCode())
            .districtName(request.getGroom().getDistrictName())
            .subDistrictCode(request.getGroom().getSubDistrictCode())
            .subDistrictName(request.getGroom().getSubDistrictName())
            .address(request.getGroom().getAddress())
            .rw(request.getGroom().getRw())
            .rt(request.getGroom().getRt())
            .zipCode(request.getGroom().getZipCode())
            .build();

        return this.groomService.save(groom);
    }

    private GroomFather processGroomFather(ApplicationMarriageCreateRequest request) {
        return this.groomFatherMapper.convert(request.getGroomFather());
    }

    private GroomMother processGroomMother(ApplicationMarriageCreateRequest request) {
        return this.groomMotherMapper.convert(request.getGroomMother());
    }

    private Guardian processGuardian(ApplicationMarriageCreateRequest request) {
        return this.guardianMapper.convert(request.getGuardian());
    }

    private Marriage processMarriage(
        MarriageCreateRequest request, Application application, Bride bride, Groom groom
    ) {
        var marriage = this.marriageMapper.convert(request);
        marriage.setApplication(application);
        marriage.setBride(bride);
        marriage.setGroom(groom);
        if (isOutsideKua(marriage.getLocationType())) {
            if (request.getNtpn() != null && !request.getNtpn().isBlank()) {
                marriage.setNtpn(request.getNtpn().trim());
                marriage.setPaymentStatus(MarriageConstant.PaymentStatus.PENDING_VERIFICATION);
            } else {
                marriage.setPaymentStatus(MarriageConstant.PaymentStatus.PENDING_UPLOAD);
            }
        } else {
            marriage.setPaymentStatus(MarriageConstant.PaymentStatus.NOT_REQUIRED);
        }
        marriage.setNikahStatus(computeEventProgressStatus(
            application.getStatus(),
            marriage.getDatetime() != null ? marriage.getDatetime().toLocalDate() : null
        ));

        return this.marriageService.save(marriage);
    }

    private PreviousPartner processGroomPreviousPartner(ApplicationMarriageCreateRequest request) {
        var groomStatus = request.getGroom().getMaritalStatus();
        var previousPartnerDto = request.getPreviousGroomPartner();

        return this.processPreviousPartner(previousPartnerDto, groomStatus);
    }

    private PreviousPartner processBridePreviousPartner(ApplicationMarriageCreateRequest request) {
        var brideStatus = request.getBride().getMaritalStatus();
        var previousPartnerDto = request.getPreviousBridePartner();

        return this.processPreviousPartner(previousPartnerDto, brideStatus);
    }

    private PreviousPartner processPreviousPartner(
        PreviousPartnerCreateRequest previousPartnerDto,
        MarriageConstant.MaritalStatus maritalStatus
    ) {
        boolean isNotSingle = !MarriageConstant.MaritalStatus.SINGLE.equals(maritalStatus);
        boolean isPreviousPartnerMissing = previousPartnerDto == null;

        if (isNotSingle && isPreviousPartnerMissing) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST,
                "Data pasangan sebelumnya wajib diisi jika status pernikahan bukan lajang"
            );
        }

        return (previousPartnerDto != null)
            ? this.previousPartnerMapper.convert(previousPartnerDto)
            : null;
    }

    private ApplicationMarriageResponse buildApplicationMarriageResponse(
        Application application,
        Bride bride,
        Groom groom,
        Marriage marriage
    ) {
        var brideResponse = this.brideMapper.convert(bride);
        var brideFatherResponse = this.brideFatherMapper.convert(bride.getBrideFather());
        var brideMotherResponse = this.brideMotherMapper.convert(bride.getBrideMother());
        var brideGuardianResponse = this.guardianMapper.convert(bride.getGuardian());
        var bridePreviousPartnerResponse = this.previousPartnerMapper.convert(bride.getPreviousPartner());
        var groomResponse = this.groomMapper.convert(groom);
        var groomFatherResponse = this.groomFatherMapper.convert(groom.getGroomFather());
        var groomMotherResponse = this.groomMotherMapper.convert(groom.getGroomMother());
        var groomPreviousPartnerResponse = this.previousPartnerMapper.convert(groom.getPreviousPartner());
        var marriageResponse = this.marriageMapper.convert(marriage);
        if (marriageResponse != null) {
            boolean outsideKua = isOutsideKua(marriage.getLocationType());
            marriageResponse.setOutsideKua(outsideKua);
            if (marriageResponse.getPaymentStatus() == null) {
                marriageResponse.setPaymentStatus(outsideKua
                    ? MarriageConstant.PaymentStatus.PENDING_UPLOAD
                    : MarriageConstant.PaymentStatus.NOT_REQUIRED);
            }
        }

        return ApplicationMarriageResponse
            .builder()
            .applicationId(application.getId())
            .applicationCode(application.getApplicationCode())
            .preserveCode(application.getPreserveCode())
            .status(application.getStatus())
            .processId(application.getProcessId())
            .bride(brideResponse)
            .brideFather(brideFatherResponse)
            .brideMother(brideMotherResponse)
            .previousBridePartner(bridePreviousPartnerResponse)
            .guardian(brideGuardianResponse)
            .groom(groomResponse)
            .groomFather(groomFatherResponse)
            .groomMother(groomMotherResponse)
            .previousGroomPartner(groomPreviousPartnerResponse)
            .marriage(marriageResponse)
            .build();
    }

    private String generateApplicationCode(Groom groom, Bride bride, Marriage marriage) {
        String gInit = (groom != null && groom.getFirstName() != null && !groom.getFirstName().isBlank())
            ? groom.getFirstName().trim().substring(0, 1).toUpperCase()
            : "X";
        String gDob = (groom != null && groom.getBirthDate() != null)
            ? groom.getBirthDate().format(DateTimeFormatter.ofPattern("ddMM"))
            : "0000";
        String bInit = (bride != null && bride.getFirstName() != null && !bride.getFirstName().isBlank())
            ? bride.getFirstName().trim().substring(0, 1).toUpperCase()
            : "X";
        String bDob = (bride != null && bride.getBirthDate() != null)
            ? bride.getBirthDate().format(DateTimeFormatter.ofPattern("ddMM"))
            : "0000";
        String mDate = (marriage != null && marriage.getDatetime() != null)
            ? marriage.getDatetime().format(DateTimeFormatter.ofPattern("ddMMyy"))
            : "000000";
        return gInit + gDob + bInit + bDob + mDate;
    }

    @Override
    public List<id.go.kemenag.spn.dto.signature.DigitalSignatureResponse> listSignatures(UUID applicationId) {
        if (this.digitalSignatureRepository == null || applicationId == null) {
            return List.of();
        }
        return this.digitalSignatureRepository.findAllByApplicationIdAndDeletedFalseOrderBySignedAtAsc(applicationId)
            .stream()
            .map(s -> id.go.kemenag.spn.dto.signature.DigitalSignatureResponse.builder()
                .id(s.getId())
                .applicationId(applicationId)
                .signerName(s.getSignerName())
                .signerRole(s.getSignerRole())
                .signerIdentifier(s.getSignerIdentifier())
                .signatureData(s.getSignatureData())
                .consentText(s.getConsentText())
                .signedAt(s.getSignedAt())
                .build())
            .toList();
    }

    @Override
    public id.go.kemenag.spn.dto.base.PageResponse<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> listParentConsentsForCurrentHandler(int page, int size) {
        var user = this.authService.getCurrentUser();
        if (user == null || this.parentConsentRepository == null) {
            return id.go.kemenag.spn.dto.base.PageResponse.<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse>builder()
                .content(List.of()).page(0).size(size).totalElements(0).totalPages(0).build();
        }
        var result = this.parentConsentRepository.findAllByVillageCodeAndDeletedFalseOrderByCreatedAtDesc(
            user.getWorkplaceCode(),
            org.springframework.data.domain.PageRequest.of(Math.max(0, page), Math.max(1, size))
        );
        return id.go.kemenag.spn.dto.base.PageResponse.<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse>builder()
            .content(result.getContent().stream().map(this::toParentConsentResponse).toList())
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .build();
    }

    @Override
    public id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse approveParentConsent(
        UUID consentId,
        id.go.kemenag.spn.dto.parentconsent.ParentConsentApproveRequest request
    ) {
        var user = this.authService.getCurrentUser();
        if (user == null) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses.");
        }
        if (this.parentConsentRepository == null) {
            throw new BusinessErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Repository persetujuan orang tua tidak tersedia.");
        }
        var consent = this.parentConsentRepository.findByIdAndDeletedFalse(consentId)
            .orElseThrow(() -> new BusinessErrorException(HttpStatus.NOT_FOUND, "Data persetujuan orang tua tidak ditemukan."));

        if (!consent.getVillageCode().equals(user.getWorkplaceCode())) {
            throw new BusinessErrorException(HttpStatus.FORBIDDEN, "Anda bukan petugas desa domisili calon pengantin yang bersangkutan.");
        }

        consent.setStatus(request.isApprove()
            ? id.go.kemenag.spn.entity.marriage.ParentConsent.Status.APPROVED
            : id.go.kemenag.spn.entity.marriage.ParentConsent.Status.REJECTED);
        consent.setNotes(request.getNotes());
        consent.setApprovedBy(user.getUsername());
        consent.setApprovedAt(ZonedDateTime.now());
        consent = this.parentConsentRepository.save(consent);

        var app = consent.getApplication();
        if (this.digitalSignatureRepository != null) {
            String party = consent.getParty() != null ? consent.getParty().toUpperCase() : "";
            String sigRole = switch (party) {
                case "GUARDIAN" -> "GUARDIAN";
                case "BRIDE_FATHER" -> "BRIDE_FATHER";
                case "BRIDE_MOTHER" -> "BRIDE_MOTHER";
                case "GROOM_FATHER" -> "GROOM_FATHER";
                case "GROOM_MOTHER" -> "GROOM_MOTHER";
                case "BRIDE" -> "BRIDE_PARENT";
                case "GROOM" -> "GROOM_PARENT";
                default -> "PARENT_GUARDIAN";
            };
            String sigConsentText = switch (party) {
                case "GUARDIAN" -> "Persetujuan Wali Nikah & Surat Pengantar Wali (" + consent.getVillageName() + ")";
                case "BRIDE_FATHER" -> "Izin Ayah Pengantin Wanita (<21 Tahun) - " + consent.getChildName();
                case "BRIDE_MOTHER" -> "Izin Ibu Pengantin Wanita (<21 Tahun) - " + consent.getChildName();
                case "GROOM_FATHER" -> "Izin Ayah Pengantin Pria (<21 Tahun) - " + consent.getChildName();
                case "GROOM_MOTHER" -> "Izin Ibu Pengantin Pria (<21 Tahun) - " + consent.getChildName();
                case "BRIDE" -> "Izin Orang Tua Pengantin Wanita (<21 Tahun) - " + consent.getChildName();
                case "GROOM" -> "Izin Orang Tua Pengantin Pria (<21 Tahun) - " + consent.getChildName();
                default -> "Izin Orang Tua / Wali (<21 Tahun) - " + consent.getChildName();
            };
            this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
                .application(app)
                .signerName(consent.getParentName())
                .signerRole(sigRole)
                .signerIdentifier("Verifikasi Petugas: " + user.getUsername())
                .signatureData("VERIFIED_IN_PERSON:" + user.getUsername())
                .consentText(sigConsentText)
                .signedAt(ZonedDateTime.now())
                .build());
        }

        if (!request.isApprove()) {
            app.setStatus(ApplicationConstant.Status.CANCELLED);
            this.applicationService.save(app);
        } else {
            var allConsents = this.parentConsentRepository.findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(app.getId());
            boolean allApproved = allConsents.stream()
                .allMatch(c -> id.go.kemenag.spn.entity.marriage.ParentConsent.Status.APPROVED.equals(c.getStatus()));
            if (allApproved && ApplicationConstant.Status.WAITING_PARENT_APPROVAL.equals(app.getStatus())) {
                app.setStatus(ApplicationConstant.Status.PROCESSED);
                this.applicationService.save(app);
            }
        }

        return toParentConsentResponse(consent);
    }

    private void saveApplicantDigitalSignature(
        Application application,
        ApplicationMarriageCreateRequest request,
        Bride bride,
        Groom groom
    ) {
        if (this.digitalSignatureRepository == null) return;
        var sigReq = request.getDigitalSignature();
        String brideFullName = CommonUtil.buildFullName(bride.getFirstName(), bride.getLastName(), null);
        String groomFullName = CommonUtil.buildFullName(groom.getFirstName(), groom.getLastName(), null);
        String sigData = (sigReq != null && sigReq.getSignatureData() != null && !sigReq.getSignatureData().isBlank())
            ? sigReq.getSignatureData()
            : "DIGITAL_CONSENT:" + brideFullName + " & " + groomFullName;
        ZonedDateTime now = ZonedDateTime.now();

        this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
            .application(application)
            .signerName(brideFullName)
            .signerRole("APPLICANT_BRIDE")
            .signerIdentifier(bride.getIdentityId())
            .signatureData(sigData)
            .consentText("Persetujuan & Kebenaran Data Pendaftaran (Calon Pengantin Wanita)")
            .signedAt(now)
            .build());

        this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
            .application(application)
            .signerName(groomFullName)
            .signerRole("APPLICANT_GROOM")
            .signerIdentifier(groom.getIdentityId())
            .signatureData(sigData)
            .consentText("Persetujuan & Kebenaran Data Pendaftaran (Calon Pengantin Pria)")
            .signedAt(now)
            .build());
    }

    private void recordOfficerSignature(
        Application application,
        id.go.kemenag.spn.entity.ApplicationHandler handler,
        ApplicationConstant.ApprovedStatus approvedStatus
    ) {
        if (this.digitalSignatureRepository == null || handler == null) return;
        String displayName = handler.getUsername();
        String identifier = handler.getWorkplaceCode();
        if (this.userService != null) {
            var u = this.userService.findByUsername(handler.getUsername());
            if (u != null) {
                String base = CommonUtil.buildFullName(u.getFirstName(), u.getLastName(), null);
                String withFront = (u.getFrontTitle() != null && !u.getFrontTitle().isBlank()) ? u.getFrontTitle().trim() + " " + base : base;
                displayName = (u.getBackTitle() != null && !u.getBackTitle().isBlank()) ? withFront + ", " + u.getBackTitle().trim() : withFront;
                if (u.getEmployeeId() != null && !u.getEmployeeId().isBlank()) {
                    identifier = "NIP. " + u.getEmployeeId().trim();
                }
            }
        }
        boolean approved = ApplicationConstant.ApprovedStatus.APPROVED.equals(approvedStatus);
        String roleName = handler.getRole() != null ? handler.getRole().name() : "OFFICER";
        String context = switch (roleName) {
            case "REGISTRAR" -> approved ? "Verifikasi Berkas Tingkat Desa" : "Penolakan Berkas Tingkat Desa";
            case "HEADMAN" -> approved ? "Pengesahan Surat Pengantar Desa" : "Penolakan Pengesahan Desa";
            case "OFFICER" -> approved ? "Verifikasi Berkas Tingkat KUA" : "Penolakan Berkas KUA";
            case "APPROVER" -> approved ? "Persetujuan Akhir Kepala KUA" : "Penolakan Akhir Kepala KUA";
            default -> approved ? "Persetujuan Berkas" : "Penolakan Berkas";
        };
        this.digitalSignatureRepository.save(id.go.kemenag.spn.entity.marriage.DigitalSignature.builder()
            .application(application)
            .signerName(displayName)
            .signerRole(roleName)
            .signerIdentifier(identifier)
            .signatureData("OFFICER_APPROVAL:" + handler.getUsername() + ":" + approvedStatus.name())
            .consentText(context)
            .signedAt(ZonedDateTime.now())
            .build());
    }

    private List<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> evaluateAndSaveParentConsents(
        Application application,
        Bride bride,
        BrideFather brideFather,
        BrideMother brideMother,
        Groom groom,
        GroomFather groomFather,
        GroomMother groomMother,
        Guardian guardian,
        Marriage marriage
    ) {
        if (this.parentConsentRepository == null) return List.of();
        LocalDate refDate = (marriage != null && marriage.getDatetime() != null)
            ? marriage.getDatetime().toLocalDate()
            : LocalDate.now();
        List<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> results = new ArrayList<>();

        if (bride != null && bride.getBirthDate() != null) {
            int brideAge = java.time.Period.between(bride.getBirthDate(), refDate).getYears();
            if (brideAge < 21) {
                String brideFullName = CommonUtil.buildFullName(bride.getFirstName(), bride.getLastName(), null);
                if (brideFather != null && !brideFather.isDeceased()) {
                    var saved = this.parentConsentRepository.save(id.go.kemenag.spn.entity.marriage.ParentConsent.builder()
                        .application(application)
                        .party("BRIDE_FATHER")
                        .childName(brideFullName)
                        .childIdentityId(bride.getIdentityId())
                        .childAge(brideAge)
                        .parentName(CommonUtil.buildFullName(brideFather.getFirstName(), brideFather.getLastName(), null))
                        .villageCode(bride.getSubDistrictCode())
                        .villageName(bride.getSubDistrictName())
                        .status(id.go.kemenag.spn.entity.marriage.ParentConsent.Status.PENDING_PARENT_VISIT)
                        .build());
                    results.add(toParentConsentResponse(saved));
                }
                if (brideMother != null && !brideMother.isDeceased()) {
                    var saved = this.parentConsentRepository.save(id.go.kemenag.spn.entity.marriage.ParentConsent.builder()
                        .application(application)
                        .party("BRIDE_MOTHER")
                        .childName(brideFullName)
                        .childIdentityId(bride.getIdentityId())
                        .childAge(brideAge)
                        .parentName(CommonUtil.buildFullName(brideMother.getFirstName(), brideMother.getLastName(), null))
                        .villageCode(bride.getSubDistrictCode())
                        .villageName(bride.getSubDistrictName())
                        .status(id.go.kemenag.spn.entity.marriage.ParentConsent.Status.PENDING_PARENT_VISIT)
                        .build());
                    results.add(toParentConsentResponse(saved));
                }
            }
        }

        if (groom != null && groom.getBirthDate() != null) {
            int groomAge = java.time.Period.between(groom.getBirthDate(), refDate).getYears();
            if (groomAge < 21) {
                String groomFullName = CommonUtil.buildFullName(groom.getFirstName(), groom.getLastName(), null);
                if (groomFather != null && !groomFather.isDeceased()) {
                    var saved = this.parentConsentRepository.save(id.go.kemenag.spn.entity.marriage.ParentConsent.builder()
                        .application(application)
                        .party("GROOM_FATHER")
                        .childName(groomFullName)
                        .childIdentityId(groom.getIdentityId())
                        .childAge(groomAge)
                        .parentName(CommonUtil.buildFullName(groomFather.getFirstName(), groomFather.getLastName(), null))
                        .villageCode(groom.getSubDistrictCode())
                        .villageName(groom.getSubDistrictName())
                        .status(id.go.kemenag.spn.entity.marriage.ParentConsent.Status.PENDING_PARENT_VISIT)
                        .build());
                    results.add(toParentConsentResponse(saved));
                }
                if (groomMother != null && !groomMother.isDeceased()) {
                    var saved = this.parentConsentRepository.save(id.go.kemenag.spn.entity.marriage.ParentConsent.builder()
                        .application(application)
                        .party("GROOM_MOTHER")
                        .childName(groomFullName)
                        .childIdentityId(groom.getIdentityId())
                        .childAge(groomAge)
                        .parentName(CommonUtil.buildFullName(groomMother.getFirstName(), groomMother.getLastName(), null))
                        .villageCode(groom.getSubDistrictCode())
                        .villageName(groom.getSubDistrictName())
                        .status(id.go.kemenag.spn.entity.marriage.ParentConsent.Status.PENDING_PARENT_VISIT)
                        .build());
                    results.add(toParentConsentResponse(saved));
                }
            }
        }

        if (guardian != null
            && !MarriageConstant.GuardianStatus.HAKIM.equals(guardian.getStatus())
            && bride != null) {
            int brideAge = (bride.getBirthDate() != null)
                ? java.time.Period.between(bride.getBirthDate(), refDate).getYears()
                : 21;
            String guardianName = CommonUtil.buildFullName(guardian.getFirstName(), guardian.getLastName(), null);
            String guardianVillageCode = (guardian.getSubDistrictCode() != null && !guardian.getSubDistrictCode().isBlank())
                ? guardian.getSubDistrictCode()
                : bride.getSubDistrictCode();
            String guardianVillageName = (guardian.getSubDistrictName() != null && !guardian.getSubDistrictName().isBlank())
                ? guardian.getSubDistrictName()
                : bride.getSubDistrictName();
            var saved = this.parentConsentRepository.save(id.go.kemenag.spn.entity.marriage.ParentConsent.builder()
                .application(application)
                .party("GUARDIAN")
                .childName(CommonUtil.buildFullName(bride.getFirstName(), bride.getLastName(), null))
                .childIdentityId(guardian.getIdentityId() != null ? guardian.getIdentityId() : bride.getIdentityId())
                .childAge(brideAge)
                .parentName(guardianName)
                .villageCode(guardianVillageCode)
                .villageName(guardianVillageName)
                .status(id.go.kemenag.spn.entity.marriage.ParentConsent.Status.PENDING_PARENT_VISIT)
                .build());
            results.add(toParentConsentResponse(saved));
        }

        return results;
    }

    private id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse toParentConsentResponse(
        id.go.kemenag.spn.entity.marriage.ParentConsent c
    ) {
        return id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse.builder()
            .id(c.getId())
            .applicationId(c.getApplication() != null ? c.getApplication().getId() : null)
            .party(c.getParty())
            .childName(c.getChildName())
            .childIdentityId(c.getChildIdentityId())
            .childAge(c.getChildAge())
            .parentName(c.getParentName())
            .villageCode(c.getVillageCode())
            .villageName(c.getVillageName())
            .status(c.getStatus().name())
            .notes(c.getNotes())
            .approvedBy(c.getApprovedBy())
            .approvedAt(c.getApprovedAt())
            .build();
    }
}
