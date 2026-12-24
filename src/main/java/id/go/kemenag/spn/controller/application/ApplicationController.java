package id.go.kemenag.spn.controller.application;

import id.go.kemenag.spn.dto.application.request.ApplicationMarriageCreateRequest;
import id.go.kemenag.spn.dto.application.request.ApplicationMarriageRequest;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageStatusResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationCreateResponse;
import id.go.kemenag.spn.dto.attachment.MarriageAttachmentResponse;
import id.go.kemenag.spn.dto.preserve.PreserveCreateRequest;
import id.go.kemenag.spn.dto.preserve.PreserveCreateResponse;
import id.go.kemenag.spn.dto.preserve.PreserveLoginRequest;
import id.go.kemenag.spn.dto.preserve.PreserveLoginResponse;
import id.go.kemenag.spn.entity.marriage.MarriageAttachment;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
import id.go.kemenag.spn.service.marriage.MarriageAttachmentService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/v1/application")
@Tag(name = "Application", description = "Application API")
public class ApplicationController {

    final ApplicationMarriageService applicationMarriageService;
    final MarriageAttachmentService marriageAttachmentService;
    final MarriagePreserveService marriagePreserveService;

    @Autowired
    public ApplicationController(
        ApplicationMarriageService applicationMarriageService,
        MarriageAttachmentService marriageAttachmentService,
        MarriagePreserveService marriagePreserveService
    ) {
        this.applicationMarriageService = applicationMarriageService;
        this.marriageAttachmentService = marriageAttachmentService;
        this.marriagePreserveService = marriagePreserveService;
    }

    @PostMapping(value = "/marriage/preserve", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "create marriage preserve (pre-entry)", description = "pre-entry marriage registration with rate limit 2 per 5 min per village")
    PreserveCreateResponse createPreserve(@RequestBody @Valid PreserveCreateRequest request) {
        return this.marriagePreserveService.createPreserve(request);
    }

    @PostMapping(value = "/marriage/preserve/login", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "login with 7-day couple credentials", description = "verify temporary couple username and password issued after village approval")
    PreserveLoginResponse loginPreserve(@RequestBody @Valid PreserveLoginRequest request) {
        return this.marriagePreserveService.loginPreserve(request);
    }

    @PostMapping(value = "/marriage", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "create marriage application", description = "create a new marriage application")
    ApplicationCreateResponse createMarriage(@RequestBody @Valid ApplicationMarriageCreateRequest request) {
        return this.applicationMarriageService.createMarriage(request);
    }

    @PostMapping(value = "/marriage/single", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "create single/local marriage application", description = "create marriage application in standalone single-service mode without workflow dependencies")
    ApplicationCreateResponse createSingleMarriage(@RequestBody @Valid ApplicationMarriageCreateRequest request) {
        return this.applicationMarriageService.createSingleMarriage(request);
    }

    @GetMapping(value = "/marriage/status", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "get application status", description = "get application status by bride and groom identity id")
    ApplicationMarriageStatusResponse checkMarriageStatus(
        @RequestParam String brideIdentityId,
        @RequestParam String groomIdentityId
    ) {
        ApplicationMarriageRequest request = ApplicationMarriageRequest.builder()
            .brideIdentityId(brideIdentityId)
            .groomIdentityId(groomIdentityId)
            .build();
        return this.applicationMarriageService.checkMarriageStatus(request);
    }

    @PostMapping(value = "/marriage/status", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "get application status", description = "get application status by bride and groom identity id")
    ApplicationMarriageStatusResponse checkMarriageStatusPost(@RequestBody @Valid ApplicationMarriageRequest request) {
        return this.applicationMarriageService.checkMarriageStatus(request);
    }

    @GetMapping(value = "/marriage/{applicationId}/document")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "redownload marriage document", description = "redownload marriage document bundle by applicationId when DONE or in SINGLE mode")
    ResponseEntity<byte[]> redownloadMarriageDocument(@PathVariable UUID applicationId) {
        byte[] document = this.applicationMarriageService.redownloadMarriageDocument(applicationId);
        return ResponseEntity
            .ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=marriage_document_" + applicationId + ".zip")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(document);
    }

    @GetMapping(value = "/marriage/{applicationId}/document/preview", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "preview marriage document HTML", description = "render HTML document bundle in memory for live preview and browser print")
    ResponseEntity<String> previewMarriageDocument(@PathVariable UUID applicationId) {
        String html = this.applicationMarriageService.previewMarriageDocumentHtml(applicationId);
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }

    @PostMapping(value = "/marriage/{applicationId}/cancel", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "cancel marriage application before wedding day", description = "cancel application before marriage datetime")
    ApplicationMarriageStatusResponse cancelBeforeWedding(@PathVariable UUID applicationId) {
        return this.applicationMarriageService.cancelBeforeWedding(applicationId);
    }

    @PostMapping(value = "/marriage/{applicationId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "upload marriage attachment", description = "upload supporting document such as KTP, KK, Ijazah, Pas Foto")
    MarriageAttachmentResponse uploadAttachment(
        @PathVariable UUID applicationId,
        @RequestParam("category") String category,
        @RequestParam("file") MultipartFile file
    ) {
        return this.marriageAttachmentService.uploadAttachment(applicationId, category, file);
    }

    @GetMapping(value = "/marriage/{applicationId}/attachments", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "list marriage attachments", description = "list uploaded supporting documents for an application")
    List<MarriageAttachmentResponse> listAttachments(@PathVariable UUID applicationId) {
        return this.marriageAttachmentService.listAttachments(applicationId);
    }

    @GetMapping(value = "/marriage/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "view/download marriage attachment", description = "get raw file bytes for preview or download")
    ResponseEntity<byte[]> getAttachment(@PathVariable UUID attachmentId) {
        MarriageAttachment attachment = this.marriageAttachmentService.getAttachment(attachmentId);
        return ResponseEntity
            .ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.getFileName() + "\"")
            .contentType(MediaType.parseMediaType(attachment.getContentType()))
            .body(attachment.getFileData());
    }

    @PostMapping(value = "/marriage/{applicationId}/payment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "submit outside-KUA PNBP payment & NTPN", description = "upload payment proof and submit NTPN code for outside-KUA marriage")
    ApplicationMarriageStatusResponse submitPaymentProof(
        @PathVariable UUID applicationId,
        @RequestParam("ntpn") String ntpn,
        @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        return this.applicationMarriageService.submitPaymentProof(applicationId, ntpn, file);
    }

    @GetMapping(value = "/marriage/{applicationId}/signatures", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("@apiKeyChecker.isValid()")
    @Operation(summary = "list digital signatures", description = "list digital signature history for an application")
    List<id.go.kemenag.spn.dto.signature.DigitalSignatureResponse> listSignatures(@PathVariable UUID applicationId) {
        return this.applicationMarriageService.listSignatures(applicationId);
    }
}
