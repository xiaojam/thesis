package id.go.kemenag.spn.controller.marriage;

import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageApproveRequest;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageUpdateRequest;
import id.go.kemenag.spn.dto.application.request.RafakScheduleRequest;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageApproveResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageStatusResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageUpdateResponse;
import id.go.kemenag.spn.dto.base.PageResponse;
import id.go.kemenag.spn.dto.preserve.PreserveApproveRequest;
import id.go.kemenag.spn.dto.preserve.PreserveApproveResponse;
import id.go.kemenag.spn.dto.preserve.PreserveItemResponse;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/v1/marriage")
@Tag(name = "Marriage", description = "Marriage API")
public class MarriageController {

    final ApplicationMarriageService applicationMarriageService;
    final MarriagePreserveService marriagePreserveService;

    @Autowired
    public MarriageController(
        ApplicationMarriageService applicationMarriageService,
        MarriagePreserveService marriagePreserveService
    ) {
        this.applicationMarriageService = applicationMarriageService;
        this.marriagePreserveService = marriagePreserveService;
    }

    @GetMapping("/application")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "get application", description = "get paginated applications for current handler")
    PageResponse<ApplicationMarriageResponse> findAllApplication(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        List<ApplicationMarriageResponse> all = applicationMarriageService.findAllApplicationBasedOnHandler();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, size);
        int fromIndex = Math.min(safePage * safeSize, all.size());
        int toIndex = Math.min(fromIndex + safeSize, all.size());
        int totalPages = (int) Math.ceil((double) all.size() / safeSize);

        return PageResponse.<ApplicationMarriageResponse>builder()
            .content(all.subList(fromIndex, toIndex))
            .page(safePage)
            .size(safeSize)
            .totalElements(all.size())
            .totalPages(totalPages)
            .build();
    }

    @GetMapping("/preserve")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_REGISTRAR)
    @Operation(summary = "list preserve requests", description = "get paginated pre-entry preserve requests for current village registrar")
    PageResponse<PreserveItemResponse> listPreserves(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return this.marriagePreserveService.listPreservesForCurrentHandler(page, size);
    }

    @PutMapping("/preserve/{preserveId}/approve")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_REGISTRAR)
    @Operation(summary = "approve or reject preserve", description = "approve pre-entry visit, choose WORKFLOW or SINGLE mode, generate 7-day couple credentials and send Telegram")
    PreserveApproveResponse approvePreserve(
        @PathVariable UUID preserveId,
        @RequestBody(required = false) PreserveApproveRequest request
    ) {
        return this.marriagePreserveService.approvePreserve(
            preserveId,
            request != null ? request : new PreserveApproveRequest()
        );
    }

    @GetMapping("/{applicationId}/application")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "get application", description = "get application by Id")
    ApplicationMarriageResponse findApplicationById(@PathVariable UUID applicationId) {
        return this.applicationMarriageService.findApplicationByIdBasedOnHandler(applicationId);
    }

    @PutMapping("/{applicationId}/application")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "update application", description = "update application by id")
    ApplicationMarriageUpdateResponse updateApplicationById(
        @PathVariable UUID applicationId,
        @RequestBody @Valid ApplicationMarriageUpdateRequest request
    ) {
        return this.applicationMarriageService.updateApplicationById(applicationId, request);
    }

    @PutMapping("/application/approve")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "approve application", description = "approve application")
    ApplicationMarriageApproveResponse approveApplication(@RequestBody @Valid ApplicationMarriageApproveRequest request) {
        return this.applicationMarriageService.approveApplication(request);
    }

    @GetMapping("/download/document/{applicationId}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_HEADMAN)
    @Operation(summary = "download document", description = "download marriage document")
    ResponseEntity<byte[]> downloadMarriageDocument(@PathVariable UUID applicationId) {
        byte[] document = this.applicationMarriageService.downloadMarriageDocument(applicationId);
        return ResponseEntity
            .ok()
            .header("Content-Disposition", "attachment; filename=marriage_document_" + applicationId + ".zip")
            .body(document);
    }

    @PutMapping("/{applicationId}/rafak")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "schedule rafak", description = "schedule Rafak examination for completed workflow application and notify via Telegram")
    ApplicationMarriageStatusResponse scheduleRafak(
        @PathVariable UUID applicationId,
        @RequestBody @Valid RafakScheduleRequest request
    ) {
        return this.applicationMarriageService.scheduleRafak(applicationId, request);
    }

    @PutMapping("/{applicationId}/payment/approve")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "approve or reject outside-KUA PNBP payment", description = "verify NTPN and payment proof for outside-KUA marriage")
    ApplicationMarriageResponse approvePayment(
        @PathVariable UUID applicationId,
        @RequestBody(required = false) id.go.kemenag.spn.dto.marriage.request.PaymentApproveRequest request
    ) {
        return this.applicationMarriageService.approvePayment(
            applicationId,
            request != null ? request : new id.go.kemenag.spn.dto.marriage.request.PaymentApproveRequest()
        );
    }

    @PutMapping("/{applicationId}/cancel")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_APPROVER)
    @Operation(summary = "cancel marriage by final KUA head", description = "allow final KUA head (APPROVER) to cancel marriage application if cancelled")
    ApplicationMarriageStatusResponse cancelByFinalKuaApprover(
        @PathVariable UUID applicationId,
        @RequestParam(value = "reason", required = false) String reason
    ) {
        return this.applicationMarriageService.cancelByFinalKuaApprover(applicationId, reason);
    }

    @GetMapping("/parent-consent")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_REGISTRAR)
    @Operation(summary = "list parent consents (<21)", description = "list under-21 parent visit consent requests for current village")
    PageResponse<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> listParentConsents(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return this.applicationMarriageService.listParentConsentsForCurrentHandler(page, size);
    }

    @PutMapping("/parent-consent/{consentId}/approve")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_REGISTRAR)
    @Operation(summary = "approve or reject parent consent (<21)", description = "approve or reject parent visit verification for under-21 applicant")
    id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse approveParentConsent(
        @PathVariable UUID consentId,
        @RequestBody(required = false) id.go.kemenag.spn.dto.parentconsent.ParentConsentApproveRequest request
    ) {
        return this.applicationMarriageService.approveParentConsent(
            consentId,
            request != null ? request : new id.go.kemenag.spn.dto.parentconsent.ParentConsentApproveRequest()
        );
    }
}
