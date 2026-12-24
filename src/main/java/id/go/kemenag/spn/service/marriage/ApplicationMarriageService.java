package id.go.kemenag.spn.service.marriage;

import id.go.kemenag.spn.dto.application.request.*;
import id.go.kemenag.spn.dto.application.response.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

public interface ApplicationMarriageService {

    ApplicationCreateResponse createMarriage(ApplicationMarriageCreateRequest request);

    ApplicationCreateResponse createSingleMarriage(ApplicationMarriageCreateRequest request);

    ApplicationMarriageStatusResponse checkMarriageStatus(ApplicationMarriageRequest request);

    List<ApplicationMarriageResponse> findAllApplication();

    ApplicationMarriageResponse findApplicationById(UUID applicationId);

    List<ApplicationMarriageResponse> findAllApplicationBasedOnHandler();

    ApplicationMarriageResponse findApplicationByIdBasedOnHandler(UUID applicationId);

    ApplicationMarriageApproveResponse approveApplication(ApplicationMarriageApproveRequest request);

    ApplicationMarriageUpdateResponse updateApplicationById(UUID applicationId, ApplicationMarriageUpdateRequest request);

    byte[] downloadMarriageDocument(UUID applicationId);

    byte[] redownloadMarriageDocument(UUID applicationId);

    default String previewMarriageDocumentHtml(UUID applicationId) {
        return "<html><body><p>Preview tidak tersedia.</p></body></html>";
    }

    ApplicationMarriageStatusResponse scheduleRafak(UUID applicationId, RafakScheduleRequest request);

    ApplicationMarriageStatusResponse cancelBeforeWedding(UUID applicationId);

    default List<id.go.kemenag.spn.dto.signature.DigitalSignatureResponse> listSignatures(UUID applicationId) {
        return List.of();
    }

    default id.go.kemenag.spn.dto.base.PageResponse<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> listParentConsentsForCurrentHandler(int page, int size) {
        return id.go.kemenag.spn.dto.base.PageResponse.<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse>builder()
            .content(List.of()).page(0).size(size).totalElements(0).totalPages(0).build();
    }

    default id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse approveParentConsent(
        UUID consentId,
        id.go.kemenag.spn.dto.parentconsent.ParentConsentApproveRequest request
    ) {
        return null;
    }

    default ApplicationMarriageStatusResponse submitPaymentProof(
        UUID applicationId,
        String ntpn,
        org.springframework.web.multipart.MultipartFile file
    ) {
        return null;
    }

    default ApplicationMarriageResponse approvePayment(
        UUID applicationId,
        id.go.kemenag.spn.dto.marriage.request.PaymentApproveRequest request
    ) {
        return null;
    }

    default ApplicationMarriageStatusResponse cancelByFinalKuaApprover(
        UUID applicationId,
        String reason
    ) {
        return null;
    }
}
