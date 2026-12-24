package id.go.kemenag.spn.service.impl;

import id.go.kemenag.spn.config.custom.CustomUserDetails;
import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.constant.MarriageConstant;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageCreateRequest;
import id.go.kemenag.spn.dto.bride.request.BrideCreateRequest;
import id.go.kemenag.spn.dto.groom.request.GroomCreateRequest;
import id.go.kemenag.spn.dto.marriage.request.MarriageCreateRequest;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.ApplicationHandler;
import id.go.kemenag.spn.entity.UserDetail;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.ApplicationHandlerRepository;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationHandlerServiceImplTest {

    @Mock private ApplicationHandlerRepository applicationHandlerRepository;
    @Mock private UserService userService;
    @Mock private AuthService authService;

    @InjectMocks
    private ApplicationHandlerServiceImpl service;

    @Test
    void setInitialMarriageHandler_brideHome_assignsGroomVillageRegistrar() {
        Application app = Application.builder().id(UUID.randomUUID()).build();
        ApplicationMarriageCreateRequest req = ApplicationMarriageCreateRequest.builder()
            .bride(BrideCreateRequest.builder().subDistrictCode("35.25.15.2013").build())
            .groom(GroomCreateRequest.builder().subDistrictCode("35.07.09.2014").build())
            .marriage(MarriageCreateRequest.builder().locationType(MarriageConstant.LocationType.BRIDE_HOME).build())
            .build();

        when(userService.findByWorkplaceCodeAndRole("35.07.09.2014", AuthConstant.Role.REGISTRAR))
            .thenReturn(UserDetail.builder().username("tanujaya").workplaceCode("35.07.09.2014").build());
        when(applicationHandlerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Boolean cancelled = service.setInitialMarriageHandler(app, req);
        assertFalse(cancelled);
        verify(applicationHandlerRepository).save(argThat(h ->
            "tanujaya".equals(h.getUsername()) && "35.07.09.2014".equals(h.getWorkplaceCode())
        ));
    }

    @Test
    void setInitialMarriageHandler_otherLocation_assignsGroomVillageRegistrar() {
        Application app = Application.builder().id(UUID.randomUUID()).build();
        ApplicationMarriageCreateRequest req = ApplicationMarriageCreateRequest.builder()
            .marriage(MarriageCreateRequest.builder().locationType(MarriageConstant.LocationType.OTHER).build())
            .groom(GroomCreateRequest.builder().subDistrictCode("35.07.09.2014").build())
            .build();

        when(userService.findByWorkplaceCodeAndRole("35.07.09.2014", AuthConstant.Role.REGISTRAR))
            .thenReturn(UserDetail.builder().username("tanujaya").workplaceCode("35.07.09.2014").build());
        when(applicationHandlerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Boolean cancelled = service.setInitialMarriageHandler(app, req);
        assertFalse(cancelled);
        verify(applicationHandlerRepository).save(argThat(h ->
            "tanujaya".equals(h.getUsername()) && "35.07.09.2014".equals(h.getWorkplaceCode())
        ));
    }

    @Test
    void validateHandler_matchingRoleAndWorkplace_returnsLastHandler() {
        UUID appId = UUID.randomUUID();
        CustomUserDetails user = new CustomUserDetails(
            "teddy", "pass", AuthConstant.Role.REGISTRAR, "35.25.15.2013", "Desa Cangkir"
        );
        ApplicationHandler h1 = ApplicationHandler.builder()
            .role(AuthConstant.Role.REGISTRAR).workplaceCode("35.25.15.2013").username("teddy").build();
        h1.setCreatedAt(ZonedDateTime.now());

        when(authService.getCurrentUser()).thenReturn(user);
        when(applicationHandlerRepository.findAllByApplicationIdAndDeletedFalse(appId)).thenReturn(List.of(h1));

        var result = service.validateHandler(appId);
        assertEquals("teddy", result.getUsername());
    }

    @Test
    void validateHandler_wrongRole_throwsForbidden() {
        UUID appId = UUID.randomUUID();
        CustomUserDetails user = new CustomUserDetails(
            "alisha", "pass", AuthConstant.Role.HEADMAN, "35.25.15.2013", "Desa Cangkir"
        );
        ApplicationHandler h1 = ApplicationHandler.builder()
            .role(AuthConstant.Role.REGISTRAR).workplaceCode("35.25.15.2013").username("teddy").build();
        h1.setCreatedAt(ZonedDateTime.now());

        when(authService.getCurrentUser()).thenReturn(user);
        when(applicationHandlerRepository.findAllByApplicationIdAndDeletedFalse(appId)).thenReturn(List.of(h1));

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () -> service.validateHandler(appId));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
