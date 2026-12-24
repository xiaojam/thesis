package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageApproveRequest;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageCreateRequest;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageRequest;
import id.go.kemenag.spn.dto.application.request.RafakScheduleRequest;
import id.go.kemenag.spn.dto.bride.request.BrideCreateRequest;
import id.go.kemenag.spn.dto.bride.request.BrideFatherCreateRequest;
import id.go.kemenag.spn.dto.bride.request.BrideMotherCreateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomCreateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomFatherCreateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomMotherCreateRequest;
import id.go.kemenag.spn.dto.guardian.request.GuardianCreateRequest;
import id.go.kemenag.spn.dto.marriage.request.MarriageCreateRequest;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.ApplicationHandler;
import id.go.kemenag.spn.entity.marriage.*;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.mapper.*;
import id.go.kemenag.spn.service.*;
import id.go.kemenag.spn.service.marriage.BrideService;
import id.go.kemenag.spn.service.marriage.GroomService;
import id.go.kemenag.spn.service.marriage.MarriageService;
import id.go.kemenag.spn.service.master.MasterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationMarriageServiceImplTest {

    @Mock private BrideService brideService;
    @Mock private BrideMapper brideMapper;
    @Mock private BrideFatherMapper brideFatherMapper;
    @Mock private BrideMotherMapper brideMotherMapper;
    @Mock private GroomService groomService;
    @Mock private GroomMapper groomMapper;
    @Mock private GroomFatherMapper groomFatherMapper;
    @Mock private GroomMotherMapper groomMotherMapper;
    @Mock private GuardianMapper guardianMapper;
    @Mock private PreviousPartnerMapper previousPartnerMapper;
    @Mock private MarriageMapper marriageMapper;
    @Mock private ApplicationService applicationService;
    @Mock private MarriageService marriageService;
    @Mock private WorkflowService workflowService;
    @Mock private ApplicationHandlerService applicationHandlerService;
    @Mock private id.go.kemenag.spn.repository.marriage.RafakScheduleRepository rafakScheduleRepository;
    @Mock private AuthService authService;
    @Mock private DocumentService documentService;
    @Mock private MasterService masterService;
    @Mock private UpdateHistoryService updateHistoryService;
    @Mock private UserService userService;
    @Mock private TelegramService telegramService;

    @InjectMocks
    private ApplicationMarriageServiceImpl service;

    private ApplicationMarriageCreateRequest buildCreateRequest() {
        return ApplicationMarriageCreateRequest.builder()
            .bride(BrideCreateRequest.builder()
                .firstName("Siti").lastName("Aisyah")
                .identityId("3525154101990001")
                .religion(MarriageConstant.Religion.ISLAM)
                .maritalStatus(MarriageConstant.MaritalStatus.SINGLE)
                .districtCode("35.25.15").subDistrictCode("35.25.15.2013")
                .build())
            .brideFather(BrideFatherCreateRequest.builder().firstName("Ahmad").build())
            .brideMother(BrideMotherCreateRequest.builder().firstName("Fatimah").build())
            .groom(GroomCreateRequest.builder()
                .firstName("Budi").lastName("Santoso")
                .identityId("3507091203980001")
                .religion(MarriageConstant.Religion.ISLAM)
                .maritalStatus(MarriageConstant.MaritalStatus.SINGLE)
                .districtCode("35.07.09").subDistrictCode("35.07.09.2014")
                .build())
            .groomFather(GroomFatherCreateRequest.builder().firstName("Slamet").build())
            .groomMother(GroomMotherCreateRequest.builder().firstName("Sri").build())
            .guardian(GuardianCreateRequest.builder().firstName("Ahmad").build())
            .marriage(MarriageCreateRequest.builder()
                .datetime(LocalDateTime.now().plusDays(7))
                .locationType(MarriageConstant.LocationType.BRIDE_HOME)
                .dowry("Emas 10g")
                .build())
            .build();
    }

    @Test
    void createMarriage_workflowMode_startsTemporalWorkflow() {
        var req = buildCreateRequest();
        UUID appId = UUID.randomUUID();
        UUID procId = appId;

        when(applicationService.findByBrideAndGroomIdentityId(any(), any(), eq(ApplicationConstant.Type.MARRIAGE)))
            .thenReturn(false);
        when(applicationService.save(any(Application.class))).thenAnswer(inv -> {
            Application app = inv.getArgument(0);
            if (app.getId() == null) app.setId(appId);
            return app;
        });
        when(brideFatherMapper.convert(any(BrideFatherCreateRequest.class))).thenReturn(new BrideFather());
        when(brideMotherMapper.convert(any(BrideMotherCreateRequest.class))).thenReturn(new BrideMother());
        when(groomFatherMapper.convert(any(GroomFatherCreateRequest.class))).thenReturn(new GroomFather());
        when(groomMotherMapper.convert(any(GroomMotherCreateRequest.class))).thenReturn(new GroomMother());
        when(guardianMapper.convert(any(GuardianCreateRequest.class))).thenReturn(new Guardian());
        when(brideMapper.convert(any(BrideCreateRequest.class))).thenReturn(Bride.builder().religion(MarriageConstant.Religion.ISLAM).build());
        when(groomMapper.convert(any(GroomCreateRequest.class))).thenReturn(Groom.builder().religion(MarriageConstant.Religion.ISLAM).build());
        when(marriageMapper.convert(any(MarriageCreateRequest.class))).thenReturn(new Marriage());
        when(brideService.save(any(Bride.class))).thenAnswer(inv -> inv.getArgument(0));
        when(groomService.save(any(Groom.class))).thenAnswer(inv -> inv.getArgument(0));
        when(marriageService.save(any(Marriage.class))).thenAnswer(inv -> inv.getArgument(0));
        when(applicationHandlerService.setInitialMarriageHandler(any(), any())).thenReturn(false);
        when(workflowService.invokeMarriageProcess(anyBoolean(), any(), anyBoolean())).thenReturn(procId);

        var res = service.createMarriage(req);

        assertEquals(appId, res.getApplicationId());
        assertEquals(procId, res.getProcessId());
        assertEquals(ApplicationConstant.Status.CREATED, res.getStatus());
        verify(workflowService).invokeMarriageProcess(eq(false), any(Marriage.class), eq(true));
    }

    @Test
    void createSingleMarriage_noWorkflowOrHandlerDependencies_marksDone() {
        var req = buildCreateRequest();
        UUID appId = UUID.randomUUID();

        when(applicationService.findByBrideAndGroomIdentityId(any(), any(), eq(ApplicationConstant.Type.MARRIAGE)))
            .thenReturn(false);
        when(applicationService.save(any(Application.class))).thenAnswer(inv -> {
            Application app = inv.getArgument(0);
            if (app.getId() == null) app.setId(appId);
            return app;
        });
        when(brideFatherMapper.convert(any(BrideFatherCreateRequest.class))).thenReturn(new BrideFather());
        when(brideMotherMapper.convert(any(BrideMotherCreateRequest.class))).thenReturn(new BrideMother());
        when(groomFatherMapper.convert(any(GroomFatherCreateRequest.class))).thenReturn(new GroomFather());
        when(groomMotherMapper.convert(any(GroomMotherCreateRequest.class))).thenReturn(new GroomMother());
        when(guardianMapper.convert(any(GuardianCreateRequest.class))).thenReturn(new Guardian());
        when(brideMapper.convert(any(BrideCreateRequest.class))).thenReturn(new Bride());
        when(groomMapper.convert(any(GroomCreateRequest.class))).thenReturn(new Groom());
        when(marriageMapper.convert(any(MarriageCreateRequest.class))).thenReturn(new Marriage());
        when(brideService.save(any(Bride.class))).thenAnswer(inv -> inv.getArgument(0));
        when(groomService.save(any(Groom.class))).thenAnswer(inv -> inv.getArgument(0));
        when(marriageService.save(any(Marriage.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = service.createSingleMarriage(req);

        assertEquals(appId, res.getApplicationId());
        assertNull(res.getProcessId());
        assertEquals(ApplicationConstant.Status.DONE, res.getStatus());
        verifyNoInteractions(workflowService);
        verifyNoInteractions(applicationHandlerService);
    }

    @Test
    void createMarriage_duplicateCouple_throwsBadRequest() {
        var req = buildCreateRequest();
        when(applicationService.findByBrideAndGroomIdentityId(any(), any(), eq(ApplicationConstant.Type.MARRIAGE)))
            .thenReturn(true);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () -> service.createMarriage(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void checkMarriageStatus_returnsApplicationIdAndNames() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder().id(appId).status(ApplicationConstant.Status.DONE).build();
        Groom groom = Groom.builder().firstName("Budi").lastName("Santoso").application(app).build();
        Bride bride = Bride.builder().firstName("Siti").lastName("Aisyah").application(app).build();

        when(groomService.findFirstByIdentityId("3507091203980001")).thenReturn(groom);
        when(brideService.findFirstByIdentityId("3525154101990001")).thenReturn(bride);
        when(marriageService.findByApplicationId(appId)).thenReturn(
            Marriage.builder().application(app).datetime(LocalDateTime.now().plusDays(5)).build()
        );
        when(applicationHandlerService.findAllByApplicationId(appId)).thenReturn(List.of());

        var res = service.checkMarriageStatus(ApplicationMarriageRequest.builder()
            .brideIdentityId("3525154101990001")
            .groomIdentityId("3507091203980001")
            .build());

        assertEquals(appId, res.getApplicationId());
        assertEquals("DONE", res.getStatus());
        assertTrue(res.isCanCancel());
        assertEquals("Budi Santoso", res.getGroomName());
        assertEquals("Siti Aisyah", res.getBrideName());
    }

    @Test
    void scheduleRafak_workflowDone_savesAndSendsTelegram() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder()
            .id(appId)
            .status(ApplicationConstant.Status.DONE)
            .processMode(ApplicationConstant.ProcessMode.WORKFLOW)
            .telegramContact("123456789")
            .build();
        Marriage marriage = Marriage.builder()
            .application(app)
            .bride(Bride.builder().firstName("Siti").lastName("Aisyah").religion(MarriageConstant.Religion.ISLAM).build())
            .groom(Groom.builder().firstName("Budi").lastName("Santoso").religion(MarriageConstant.Religion.ISLAM).build())
            .datetime(LocalDateTime.now().plusDays(10))
            .build();

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);
        when(rafakScheduleRepository.findFirstByApplicationIdAndDeletedFalse(appId))
            .thenReturn(java.util.Optional.empty(), java.util.Optional.of(
                id.go.kemenag.spn.entity.marriage.RafakSchedule.builder()
                    .application(app)
                    .rafakDatetime(ZonedDateTime.now().plusDays(3))
                    .rafakLocation("KUA Driyorejo")
                    .rafakNotes("Bawa KTP asli")
                    .build()
            ));
        when(rafakScheduleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(applicationHandlerService.findAllByApplicationId(appId)).thenReturn(List.of());

        ZonedDateTime rafakTime = ZonedDateTime.now().plusDays(3);
        var res = service.scheduleRafak(appId, RafakScheduleRequest.builder()
            .rafakDatetime(rafakTime)
            .rafakLocation("KUA Driyorejo")
            .rafakNotes("Bawa KTP asli")
            .build());

        assertEquals("KUA Driyorejo", res.getRafakLocation());
        verify(telegramService).sendRafakSchedule(eq("123456789"), anyString(), anyString(), anyString(), eq("KUA Driyorejo"), eq("Bawa KTP asli"));
    }

    @Test
    void scheduleRafak_nonMuslim_throwsBadRequest() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder()
            .id(appId)
            .status(ApplicationConstant.Status.DONE)
            .processMode(ApplicationConstant.ProcessMode.WORKFLOW)
            .build();
        Marriage marriage = Marriage.builder()
            .application(app)
            .bride(Bride.builder().firstName("Maria").religion(MarriageConstant.Religion.CHRISTIAN).build())
            .groom(Groom.builder().firstName("Yohanes").religion(MarriageConstant.Religion.CHRISTIAN).build())
            .build();

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () ->
            service.scheduleRafak(appId, RafakScheduleRequest.builder()
                .rafakDatetime(ZonedDateTime.now().plusDays(3))
                .rafakLocation("KUA")
                .build())
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void cancelBeforeWedding_beforeWeddingDay_marksCancelled() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder().id(appId).status(ApplicationConstant.Status.DONE).build();
        Marriage marriage = Marriage.builder()
            .application(app)
            .bride(Bride.builder().firstName("Siti").lastName("Aisyah").build())
            .groom(Groom.builder().firstName("Budi").lastName("Santoso").build())
            .datetime(LocalDateTime.now().plusDays(2))
            .build();

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);
        when(applicationService.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(applicationHandlerService.findAllByApplicationId(appId)).thenReturn(List.of());

        var res = service.cancelBeforeWedding(appId);
        assertEquals("CANCELLED", res.getStatus());
        assertFalse(res.isCanCancel());
    }

    @Test
    void approveApplication_signalsTemporalWorkflow() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder().id(appId).processId(appId).build();
        Marriage marriage = Marriage.builder().application(app).build();
        ApplicationHandler handler = ApplicationHandler.builder().application(app).username("teddy").build();

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);
        when(applicationHandlerService.validateHandler(appId)).thenReturn(handler);

        var res = service.approveApplication(ApplicationMarriageApproveRequest.builder()
            .applicationId(appId)
            .approvedStatus(ApplicationConstant.ApprovedStatus.APPROVED)
            .build());

        assertEquals(appId, res.getApplicationId());
        assertEquals(ApplicationConstant.ApprovedStatus.APPROVED, res.getApprovedStatus());
        verify(workflowService).completeUserTask(appId, ApplicationConstant.ApprovedStatus.APPROVED, handler);
    }

    @Test
    void redownloadMarriageDocument_whenDone_returnsBytes() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder()
            .id(appId)
            .status(ApplicationConstant.Status.DONE)
            .processMode(ApplicationConstant.ProcessMode.WORKFLOW)
            .build();
        Marriage marriage = Marriage.builder().application(app).build();
        byte[] expected = new byte[]{1, 2, 3};

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);
        when(documentService.redownloadMarriageDocument(marriage)).thenReturn(expected);

        byte[] result = service.redownloadMarriageDocument(appId);
        assertArrayEquals(expected, result);
    }

    @Test
    void redownloadMarriageDocument_whenProcessedAndWorkflow_throwsBadRequest() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder()
            .id(appId)
            .status(ApplicationConstant.Status.PROCESSED)
            .processMode(ApplicationConstant.ProcessMode.WORKFLOW)
            .build();
        Marriage marriage = Marriage.builder().application(app).build();

        when(marriageService.findByApplicationId(appId)).thenReturn(marriage);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () -> service.redownloadMarriageDocument(appId));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
