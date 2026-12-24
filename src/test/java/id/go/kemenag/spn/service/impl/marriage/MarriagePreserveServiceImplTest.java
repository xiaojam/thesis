package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.config.custom.CustomUserDetails;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.dto.preserve.PreserveApproveRequest;
import id.go.kemenag.spn.dto.preserve.PreserveCreateRequest;
import id.go.kemenag.spn.dto.preserve.PreserveLoginRequest;
import id.go.kemenag.spn.entity.marriage.MarriagePreserve;
import id.go.kemenag.spn.entity.master.Master;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.marriage.MarriagePreserveRepository;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.TelegramService;
import id.go.kemenag.spn.service.master.MasterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarriagePreserveServiceImplTest {

    @Mock private MarriagePreserveRepository preserveRepository;
    @Mock private MasterService masterService;
    @Mock private AuthService authService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private TelegramService telegramService;

    @InjectMocks
    private MarriagePreserveServiceImpl service;

    @Test
    void createPreserve_rateLimitExceeded_throwsTooManyRequests() {
        PreserveCreateRequest req = PreserveCreateRequest.builder()
            .brideName("Siti")
            .brideIdentityId("3525154101990001")
            .groomName("Budi")
            .groomIdentityId("3507091203980001")
            .brideSubDistrictCode("35.25.15.2013")
            .groomSubDistrictCode("35.07.09.2014")
            .locationType(MarriageConstant.LocationType.BRIDE_HOME)
            .telegramContact("123456789")
            .build();

        when(preserveRepository.countByFirstVillageCodeAndCreatedAtAfterAndDeletedFalse(eq("35.07.09.2014"), any()))
            .thenReturn(2L);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () -> service.createPreserve(req));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
    }

    @Test
    void createPreserve_returnsBalaiDesaCoordinates() {
        PreserveCreateRequest req = PreserveCreateRequest.builder()
            .brideName("Siti")
            .brideIdentityId("3525154101990001")
            .groomName("Budi")
            .groomIdentityId("3507091203980001")
            .brideSubDistrictCode("35.25.15.2013")
            .groomSubDistrictCode("35.07.09.2014")
            .locationType(MarriageConstant.LocationType.GROOM_HOME)
            .telegramContact("123456789")
            .build();

        UUID id = UUID.randomUUID();
        when(preserveRepository.countByFirstVillageCodeAndCreatedAtAfterAndDeletedFalse(eq("35.25.15.2013"), any()))
            .thenReturn(0L);
        when(preserveRepository.save(any())).thenAnswer(inv -> {
            MarriagePreserve p = inv.getArgument(0);
            p.setId(id);
            return p;
        });
        when(masterService.findByGroupNameAndCode("WILAYAH", "35.25.15.2013"))
            .thenReturn(Master.builder()
                .name("Cangkir")
                .address("Balai Desa Cangkir")
                .latitude(-7.3592)
                .longitude(112.6175)
                .build());

        var res = service.createPreserve(req);
        assertEquals(id, res.getPreserveId());
        assertEquals("35.25.15.2013", res.getFirstVillageCode());
        assertEquals(-7.3592, res.getLatitude());
        assertEquals(112.6175, res.getLongitude());
    }

    @Test
    void approvePreserve_generates7DayCredentialsAndSendsTelegram() {
        UUID id = UUID.randomUUID();
        MarriagePreserve preserve = MarriagePreserve.builder()
            .id(id)
            .brideName("Siti")
            .groomName("Budi")
            .firstVillageCode("35.25.15.2013")
            .telegramContact("123456789")
            .status(MarriagePreserve.Status.PENDING_VISIT)
            .build();

        when(authService.getCurrentUser()).thenReturn(
            new CustomUserDetails("teddy", "pass", AuthConstant.Role.REGISTRAR, "35.25.15.2013", "Desa Cangkir")
        );
        when(preserveRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.of(preserve));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(preserveRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(telegramService.sendRegistrationCredentials(any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(true);

        var res = service.approvePreserve(id, PreserveApproveRequest.builder()
            .approve(true)
            .processMode(ApplicationConstant.ProcessMode.SINGLE)
            .build());

        assertEquals("APPROVED", res.getStatus());
        assertEquals(ApplicationConstant.ProcessMode.SINGLE, res.getProcessMode());
        assertNotNull(res.getTempUsername());
        assertNotNull(res.getTempPassword());
        assertTrue(res.isTelegramSent());
    }

    @Test
    void loginPreserve_expiredAfter7Days_throwsUnauthorized() {
        MarriagePreserve preserve = MarriagePreserve.builder()
            .id(UUID.randomUUID())
            .tempUsername("catin-123456")
            .tempPasswordHash("hashed")
            .status(MarriagePreserve.Status.APPROVED)
            .credentialsExpiresAt(ZonedDateTime.now().minusDays(1))
            .build();

        when(preserveRepository.findFirstByTempUsernameAndDeletedFalseOrderByCreatedAtDesc("catin-123456"))
            .thenReturn(Optional.of(preserve));
        when(passwordEncoder.matches("PASS1234", "hashed")).thenReturn(true);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () ->
            service.loginPreserve(new PreserveLoginRequest("catin-123456", "PASS1234"))
        );
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertEquals(MarriagePreserve.Status.EXPIRED, preserve.getStatus());
    }
}
