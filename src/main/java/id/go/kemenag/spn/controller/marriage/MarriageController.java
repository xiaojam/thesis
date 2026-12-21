package id.go.kemenag.spn.controller.marriage;

import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageApproveRequest;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageUpdateRequest;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageApproveResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageUpdateResponse;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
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

    @Autowired
    public MarriageController(ApplicationMarriageService applicationMarriageService) {
        this.applicationMarriageService = applicationMarriageService;
    }

    @GetMapping("/application")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize(AuthConstant.ROLE_MARRIAGE_PROCESSOR)
    @Operation(summary = "get application", description = "get all application")
    List<ApplicationMarriageResponse> findAllApplication() {
        return applicationMarriageService.findAllApplicationBasedOnHandler();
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
}
