package id.go.kemenag.spn.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import id.go.kemenag.spn.config.custom.CustomUserDetails;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.DocumentConstant;
import id.go.kemenag.spn.constant.FormatterConstant;
import id.go.kemenag.spn.dto.document.marriage.*;
import id.go.kemenag.spn.dto.document.updatehistory.UpdateHistoryDto;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.UpdateHistory;
import id.go.kemenag.spn.entity.document.DocumentConfig;
import id.go.kemenag.spn.entity.document.DocumentTemplate;
import id.go.kemenag.spn.entity.document.GeneratedDocument;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.entity.master.Master;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.document.DocumentConfigRepository;
import id.go.kemenag.spn.repository.document.DocumentTemplateRepository;
import id.go.kemenag.spn.repository.document.GeneratedDocumentRepository;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.DocumentService;
import id.go.kemenag.spn.service.UpdateHistoryService;
import id.go.kemenag.spn.service.master.MasterService;
import id.go.kemenag.spn.util.CommonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.query.Param;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class DocumentServiceImpl implements DocumentService {

    @Autowired
    private TemplateEngine templateEngine;

    @Autowired
    private AuthService authService;

    @Autowired
    private MasterService masterService;

    @Autowired
    private DocumentConfigRepository documentConfigRepository;

    @Autowired
    private DocumentTemplateRepository documentTemplateRepository;

    @Autowired
    private GeneratedDocumentRepository generatedDocumentRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UpdateHistoryService updateHistoryService;

    private static final Locale INDONESIA = new Locale("id", "ID");

    @Override
    @Transactional
    public byte[] downloadMarriageDocument(
        Marriage marriage,
        CustomUserDetails user,
        DocumentConstant.BundleMarriageType bundleMarriageType
    ) {
        if (ApplicationConstant.Status.DONE.equals(marriage.getApplication().getStatus())) {
            byte[] fromSnapshot = this.tryRenderFromSnapshot(marriage);
            if (fromSnapshot != null) {
                return fromSnapshot;
            }
        }

        Set<String> alreadyAddedFiles = new HashSet<>();

        MarriageDocumentDto globalContext = this.buildMarriageContext(marriage, user);
        String workplaceCode = user != null ? user.getWorkplaceCode() : marriage.getBride().getSubDistrictCode();

        if (DocumentConstant.BundleMarriageType.COMPLETE.equals(bundleMarriageType)) {
            return this.processAllDocuments(marriage, globalContext, workplaceCode, alreadyAddedFiles);
        }

        var isBride = DocumentConstant.BundleMarriageType.BRIDE_ONLY.equals(bundleMarriageType);
        var isPreviousPartnerDeceased = isPreviousPartnerDeceased(marriage, isBride);

        List<DocumentConstant.DocumentType> documentTypes = this.getMarriageDocumentTypes(
            isPreviousPartnerDeceased,
            isBride
        );

        if (isBride) {
            return this.processBrideMarriageDocument(
                marriage,
                globalContext,
                documentTypes,
                workplaceCode,
                alreadyAddedFiles
            );
        }

        return this.processGroomMarriageDocument(
            marriage,
            globalContext,
            documentTypes,
            workplaceCode,
            alreadyAddedFiles
        );
    }

    @Override
    @Transactional
    public byte[] redownloadMarriageDocument(Marriage marriage) {
        byte[] fromSnapshot = this.tryRenderFromSnapshot(marriage);
        if (fromSnapshot != null) {
            return fromSnapshot;
        }
        return this.downloadMarriageDocument(marriage, null, DocumentConstant.BundleMarriageType.COMPLETE);
    }

    @Override
    @Transactional(readOnly = true)
    public String previewMarriageDocumentHtml(Marriage marriage) {
        MarriageDocumentDto globalContext = this.buildMarriageContext(marriage, null);
        List<DocumentConstant.DocumentType> types = new ArrayList<>();
        types.addAll(this.getMarriageDocumentTypes(isPreviousPartnerDeceased(marriage, false), false));
        types.addAll(this.getMarriageDocumentTypes(isPreviousPartnerDeceased(marriage, true), true));

        if (globalContext.getHistories() == null || globalContext.getHistories().isEmpty()) {
            types.removeIf(t -> t == DocumentConstant.DocumentType.UPDATE_HISTORY);
        }
        if (globalContext.getSignatures() == null || globalContext.getSignatures().isEmpty()) {
            types.removeIf(t -> t == DocumentConstant.DocumentType.DIGITAL_SIGNATURE);
        }

        Set<DocumentConstant.DocumentType> seen = new LinkedHashSet<>(types);
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"id\"><head><meta charset=\"UTF-8\"/>")
            .append("<title>Pratinjau Dokumen Nikah</title>")
            .append("<style>body{margin:0;padding:16px;background:#e2e8f0;font-family:'Times New Roman',serif;}")
            .append(".doc-sheet{background:#fff;max-width:210mm;margin:0 auto 20px;padding:18mm;box-shadow:0 4px 16px rgba(0,0,0,0.12);}")
            .append("@media print{body{background:#fff;padding:0;}.doc-sheet{box-shadow:none;margin:0;page-break-after:always;}}")
            .append("</style></head><body>");

        for (DocumentConstant.DocumentType docType : seen) {
            String templatePath = getFallbackTemplatePath(docType);
            if (templatePath == null) continue;
            Context ctx = new Context();
            ctx.setVariable("ctx", globalContext);
            String rendered = this.templateEngine.process(templatePath, ctx);
            String styleBlock = extractTagInner(rendered, "style");
            String bodyBlock = extractTagInner(rendered, "body");
            html.append("<div class=\"doc-sheet\">");
            if (!styleBlock.isEmpty()) {
                html.append("<style>").append(styleBlock).append("</style>");
            }
            html.append(bodyBlock.isEmpty() ? rendered : bodyBlock);
            html.append("</div>");
        }

        html.append("</body></html>");
        return html.toString();
    }

    private String extractTagInner(String html, String tag) {
        String open = "<" + tag;
        String close = "</" + tag + ">";
        int start = html.indexOf(open);
        if (start < 0) return "";
        int gt = html.indexOf(">", start);
        int end = html.indexOf(close, gt);
        if (gt < 0 || end < 0) return "";
        return html.substring(gt + 1, end);
    }

    private byte[] tryRenderFromSnapshot(Marriage marriage) {
        List<GeneratedDocument> existingDocs = this.generatedDocumentRepository
            .findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(marriage.getApplication().getId());

        if (existingDocs == null || existingDocs.isEmpty()) {
            return null;
        }

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        Set<String> added = new HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(byteArrayOutputStream)) {
            for (GeneratedDocument doc : existingDocs) {
                if (doc.getDataSnapshot() == null || doc.getDocumentTemplate() == null) {
                    continue;
                }
                MarriageDocumentDto snapshotDto = this.objectMapper.readValue(doc.getDataSnapshot(), MarriageDocumentDto.class);
                Context thymeleafContext = new Context();
                thymeleafContext.setVariable("ctx", snapshotDto);

                byte[] pdfBytes = generatePdfFromTemplate(doc.getDocumentTemplate().getFilePath(), thymeleafContext);
                String fileName = doc.getFilePath() != null
                    ? doc.getFilePath()
                    : generatePdfFilename(doc.getDocumentTemplate().getDocumentType(), marriage);
                if (!added.contains(fileName)) {
                    addFileToZip(zos, fileName, pdfBytes);
                    added.add(fileName);
                }
            }
        } catch (Exception e) {
            log.error("Gagal merender ulang dokumen dari snapshot untuk aplikasi {}: {}", marriage.getApplication().getId(), e.getMessage(), e);
            return null;
        }

        return added.isEmpty() ? null : byteArrayOutputStream.toByteArray();
    }

    private byte[] processAllDocuments(
        Marriage marriage,
        MarriageDocumentDto globalContext,
        String workplaceId,
        Set<String> alreadyAddedFiles
    ) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();

        try (ZipOutputStream zos = new ZipOutputStream(byteArrayOutputStream)) {

            var isPreviousPartnerDeceasedGroom = isPreviousPartnerDeceased(marriage, Boolean.FALSE);
            List<DocumentConstant.DocumentType> documentGroomTypes = this.getMarriageDocumentTypes(
                isPreviousPartnerDeceasedGroom,
                Boolean.FALSE
            );

            this.generateAndAddDocumentsToZip(
                zos,
                marriage,
                globalContext,
                documentGroomTypes,
                Boolean.FALSE,
                workplaceId,
                alreadyAddedFiles
            );

            var isPreviousPartnerDeceasedBride = isPreviousPartnerDeceased(marriage, Boolean.TRUE);
            List<DocumentConstant.DocumentType> documentBrideTypes = this.getMarriageDocumentTypes(
                isPreviousPartnerDeceasedBride,
                Boolean.TRUE
            );

            this.generateAndAddDocumentsToZip(
                zos,
                marriage,
                globalContext,
                documentBrideTypes,
                Boolean.TRUE,
                workplaceId,
                alreadyAddedFiles
            );

        } catch (Exception e) {
            log.error("Gagal membuat bundel dokumen lengkap untuk aplikasi {}: {}", marriage.getApplication().getId(), e.getMessage(), e);
            throw new BusinessErrorException(HttpStatus.UNPROCESSABLE_ENTITY, "Gagal membuat bundel dokumen");
        }

        return byteArrayOutputStream.toByteArray();
    }

    private boolean isPreviousPartnerDeceased(Marriage marriage, boolean isBride) {
        var bridePreviousPartner = marriage.getBride().getPreviousPartner();
        var groomPreviousPartner = marriage.getGroom().getPreviousPartner();

        return isBride ?
            (bridePreviousPartner != null &&
                (bridePreviousPartner.getDeathPlace() != null || bridePreviousPartner.getDeathDate() != null)
            )
            :
            (groomPreviousPartner != null &&
                (groomPreviousPartner.getDeathPlace() != null || groomPreviousPartner.getDeathDate() != null)
            );
    }

    private MarriageDocumentDto buildMarriageContext(Marriage marriage, CustomUserDetails user) {
        MarriageDocumentDto dto = new MarriageDocumentDto();
        var brideDto = this.processMarriageDocumentBrideDto(marriage, marriage.getBride().getPreviousPartner() != null ?
            CommonUtil.buildFullName(
                marriage.getBride().getPreviousPartner().getFirstName(),
                marriage.getBride().getPreviousPartner().getLastName(),
                marriage.getBride().getPreviousPartner().getAlias()
            ) : ""
        );
        var groomDto = this.processMarriageDocumentGroomDto(marriage, marriage.getGroom().getPreviousPartner() != null ?
            CommonUtil.buildFullName(
                marriage.getGroom().getPreviousPartner().getFirstName(),
                marriage.getGroom().getPreviousPartner().getLastName(),
                marriage.getGroom().getPreviousPartner().getAlias()
            ) : ""
        );
        
        var brideFatherDto = this.processMarriageDocumentBrideFatherDto(marriage);
        var brideMotherDto = this.processMarriageDocumentBrideMotherDto(marriage);
        var groomFatherDto = this.processMarriageDocumentGroomFatherDto(marriage);
        var groomMotherDto = this.processMarriageDocumentGroomMotherDto(marriage);
        var guardianDto = this.processMarriageDocumentGuardianDto(marriage);
        var marriageDataDto = this.processMarriageDocumentDataDto(marriage);
        var bridePreviousPartnerDto = this.processMarriageDocumentBridePreviousPartnerDto(marriage);
        var groomPreviousPartnerDto = this.processMarriageDocumentGroomPreviousPartnerDto(marriage);
        var brideDocumentDataDto = this.processBrideDocumentDataDto(marriage, user);
        var groomDocumentDataDto = this.processGroomDocumentDataDto(marriage, user);
        var histories = this.processHistoriesDto(marriage.getApplication().getId());
        
        dto.setBride(brideDto);
        dto.setGroom(groomDto);
        dto.setBrideFather(brideFatherDto);
        dto.setBrideMother(brideMotherDto);
        dto.setGroomFather(groomFatherDto);
        dto.setGroomMother(groomMotherDto);
        dto.setGuardian(guardianDto);
        dto.setMarriageData(marriageDataDto);
        dto.setBridePreviousPartner(bridePreviousPartnerDto);
        dto.setGroomPreviousPartner(groomPreviousPartnerDto);
        dto.setBrideDocumentData(brideDocumentDataDto);
        dto.setGroomDocumentData(groomDocumentDataDto);
        dto.setHistories(histories);
        dto.setSignatures(this.processSignaturesDto(marriage.getApplication().getId()));
        
        return dto;
    }

    @Autowired(required = false)
    private id.go.kemenag.spn.repository.marriage.DigitalSignatureRepository digitalSignatureRepository;

    private List<id.go.kemenag.spn.dto.signature.DigitalSignatureResponse> processSignaturesDto(UUID applicationId) {
        if (this.digitalSignatureRepository == null || applicationId == null) {
            return List.of();
        }
        var idLocale = new Locale("id", "ID");
        var fmt = java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy HH:mm", idLocale);
        return this.digitalSignatureRepository.findAllByApplicationIdAndDeletedFalseOrderBySignedAtAsc(applicationId)
            .stream()
            .map(s -> {
                String role = s.getSignerRole() != null ? s.getSignerRole() : "";
                String roleLabel = switch (role) {
                    case "APPLICANT_BRIDE" -> "Calon Pengantin Wanita";
                    case "APPLICANT_GROOM" -> "Calon Pengantin Pria";
                    case "APPLICANT_COUPLE" -> "Calon Pengantin";
                    case "BRIDE_FATHER" -> "Ayah Pengantin Wanita";
                    case "BRIDE_MOTHER" -> "Ibu Pengantin Wanita";
                    case "GROOM_FATHER" -> "Ayah Pengantin Pria";
                    case "GROOM_MOTHER" -> "Ibu Pengantin Pria";
                    case "BRIDE_PARENT" -> "Orang Tua Pengantin Wanita";
                    case "GROOM_PARENT" -> "Orang Tua Pengantin Pria";
                    case "PARENT_GUARDIAN" -> "Orang Tua / Wali";
                    case "GUARDIAN" -> "Wali Nikah";
                    case "REGISTRAR" -> "Petugas Desa / Kelurahan";
                    case "HEADMAN" -> "Kepala Desa / Lurah";
                    case "OFFICER" -> "Petugas KUA";
                    case "APPROVER" -> "Kepala KUA";
                    default -> role;
                };
                String sigType = switch (role) {
                    case "REGISTRAR", "OFFICER" -> "Paraf";
                    case "BRIDE_FATHER", "BRIDE_MOTHER", "GROOM_FATHER", "GROOM_MOTHER", "BRIDE_PARENT", "GROOM_PARENT", "PARENT_GUARDIAN" -> "Verifikasi Langsung";
                    default -> "Tanda Tangan";
                };
                String formattedDate = s.getSignedAt() != null ? s.getSignedAt().format(fmt) : "-";
                return id.go.kemenag.spn.dto.signature.DigitalSignatureResponse.builder()
                    .id(s.getId())
                    .applicationId(applicationId)
                    .signerName(s.getSignerName())
                    .signerRole(s.getSignerRole())
                    .roleLabel(roleLabel)
                    .signatureType(sigType)
                    .signerIdentifier(s.getSignerIdentifier())
                    .signatureData(s.getSignatureData())
                    .consentText(s.getConsentText())
                    .signedAt(s.getSignedAt())
                    .signedAtFormatted(formattedDate)
                    .build();
            })
            .toList();
    }

    private List<UpdateHistoryDto> processHistoriesDto(UUID applicationId) {
        List<UpdateHistoryDto> histories = new ArrayList<>();

        var updateHistories = this.updateHistoryService.findAllByApplicationId(applicationId);
        if (updateHistories == null || updateHistories.isEmpty()) {
            return histories;
        }

        updateHistories.forEach(
            u -> {
                UpdateHistoryDto dto = new UpdateHistoryDto();
                dto.setLabel(CommonUtil.normalizeDocumentLabel(u.getLabel()));
                dto.setOldValue(u.getOldValue());
                dto.setNewValue(u.getNewValue());
                dto.setTime(CommonUtil.normalizeZonedDateTime(u.getCreatedAt()));
                dto.setHandler(u.getUpdatedBy());

                histories.add(dto);
            }
        );

        return histories;
    }

    @Override
    @Transactional
    public DocumentConfig findByWorkplaceIdAndServiceType(String workplaceId, DocumentConstant.ServiceType serviceType) {
        return this.documentConfigRepository.findByWorkplace_CodeAndServiceTypeAndDeletedFalse(workplaceId, serviceType).orElse(null);
    }

    private byte[] processBrideMarriageDocument(
        Marriage marriage,
        MarriageDocumentDto globalContext,
        List<DocumentConstant.DocumentType> documentTypes,
        String userWorkplaceId,
        Set<String> alreadyAddedFiles
    ) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try(ZipOutputStream zos = new ZipOutputStream(byteArrayOutputStream)) {
            return this.generateZipBundleInternal(
                marriage,
                globalContext,
                documentTypes,
                Boolean.TRUE,
                userWorkplaceId,
                alreadyAddedFiles
            );
        } catch (Exception e) {
            throw new BusinessErrorException(HttpStatus.UNPROCESSABLE_ENTITY, "Failed to generate document");
        }
    }

    private byte[] processGroomMarriageDocument(
        Marriage marriage,
        MarriageDocumentDto globalContext,
        List<DocumentConstant.DocumentType> documentTypes,
        String userWorkplaceId,
        Set<String> alreadyAddedFiles
    ) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try(ZipOutputStream zos = new ZipOutputStream(byteArrayOutputStream)) {
            return this.generateZipBundleInternal(
                marriage,
                globalContext,
                documentTypes,
                Boolean.FALSE,
                userWorkplaceId,
                alreadyAddedFiles
            );
        } catch (Exception e) {
            throw new BusinessErrorException(HttpStatus.UNPROCESSABLE_ENTITY, "Failed to generate document");
        }
    }

    private MarriageDocumentBrideDto processMarriageDocumentBrideDto(Marriage marriage, String bridePreviousPartnerFullName) {
        MarriageDocumentBrideDto brideDto = new MarriageDocumentBrideDto();

        var bride = marriage.getBride();

        var brideFullName = CommonUtil.buildFullName(bride.getFirstName(), bride.getLastName(), bride.getAlias());

        var brideAddress = CommonUtil.buildFullAddress(
            bride.getAddress(),
            bride.getRt(),
            bride.getRw(),
            bride.getSubDistrictName(),
            bride.getDistrictName(),
            bride.getCityName(),
            bride.getProvinceName(),
            bride.getZipCode()
        );

        var brideBrithInfo = CommonUtil.buildBirthInfo(bride.getBirthPlace(), bride.getBirthDate());

        var previousPartner = bride.getPreviousPartner();
        String fatherName = "";
        if (previousPartner != null) {
            fatherName = previousPartner.getFatherName();
        }
        var previousPartnerFullName = CommonUtil.buildFullNameWithFatherName(
            bridePreviousPartnerFullName, fatherName, Boolean.TRUE
        );

        brideDto.setPreviousPartnerName(previousPartnerFullName);
        brideDto.setFullName(brideFullName);
        brideDto.setIdentityId(bride.getIdentityId());
        brideDto.setGender(CommonUtil.normalizeGender(bride.getGender()));
        brideDto.setBirth(brideBrithInfo);
        brideDto.setMaritalStatus(CommonUtil.normalizeMaritalStatus(bride.getMaritalStatus(), Boolean.FALSE));
        brideDto.setJob(bride.getJob());
        brideDto.setNationality(bride.getNationality());
        brideDto.setReligion(CommonUtil.normalizeReligion(bride.getReligion()));
        brideDto.setAddress(brideAddress);
        brideDto.setSignName(CommonUtil.simplifiedName(bride.getFirstName(), bride.getLastName()));

        return brideDto;
    }

    private MarriageDocumentGroomDto processMarriageDocumentGroomDto(Marriage marriage, String groomPreviousPartnerFullName) {
        MarriageDocumentGroomDto groomDto = new MarriageDocumentGroomDto();

        var groom = marriage.getGroom();

        var groomFullName = CommonUtil.buildFullName(groom.getFirstName(), groom.getLastName(), groom.getAlias());

        var groomAddress = CommonUtil.buildFullAddress(
            groom.getAddress(),
            groom.getRt(),
            groom.getRw(),
            groom.getSubDistrictName(),
            groom.getDistrictName(),
            groom.getCityName(),
            groom.getProvinceName(),
            groom.getZipCode()
        );

        var groomBrithInfo = CommonUtil.buildBirthInfo(groom.getBirthPlace(), groom.getBirthDate());

        var previousPartner = groom.getPreviousPartner();
        String fatherName = "";
        if (previousPartner != null) {
            fatherName = previousPartner.getFatherName();
        }

        var previousPartnerFullName = CommonUtil.buildFullNameWithFatherName(
            groomPreviousPartnerFullName, fatherName, Boolean.TRUE
        );

        groomDto.setPreviousPartnerName(previousPartnerFullName);
        groomDto.setFullName(groomFullName);
        groomDto.setIdentityId(groom.getIdentityId());
        groomDto.setGender(CommonUtil.normalizeGender(groom.getGender()));
        groomDto.setBirth(groomBrithInfo);
        groomDto.setMaritalStatus(CommonUtil.normalizeMaritalStatus(groom.getMaritalStatus(), Boolean.TRUE));
        groomDto.setJob(groom.getJob());
        groomDto.setNationality(groom.getNationality());
        groomDto.setReligion(CommonUtil.normalizeReligion(groom.getReligion()));
        groomDto.setAddress(groomAddress);
        groomDto.setSignName(CommonUtil.simplifiedName(groom.getFirstName(), groom.getLastName()));

        return groomDto;
    }

    private MarriageDocumentBrideFatherDto processMarriageDocumentBrideFatherDto(Marriage marriage) {
        MarriageDocumentBrideFatherDto brideFatherDto = new MarriageDocumentBrideFatherDto();

        var brideFather = marriage.getBride().getBrideFather();

        var brideFatherFullName = CommonUtil.buildFullName(brideFather.getFirstName(), brideFather.getLastName(), brideFather.getAlias());

        var brideFatherAddress = CommonUtil.buildFullAddress(
            brideFather.getAddress(),
            brideFather.getRt(),
            brideFather.getRw(),
            brideFather.getSubDistrictName(),
            brideFather.getDistrictName(),
            brideFather.getCityName(),
            brideFather.getProvinceName(),
            brideFather.getZipCode()
        );

        var brideFatherBrithInfo = CommonUtil.buildBirthInfo(brideFather.getBirthPlace(), brideFather.getBirthDate());

        brideFatherDto.setFullName(brideFatherFullName);
        brideFatherDto.setFatherName(brideFather.getFatherName());
        brideFatherDto.setIdentityId(brideFather.getIdentityId());
        brideFatherDto.setBirth(brideFatherBrithInfo);
        brideFatherDto.setJob(brideFather.getJob());
        brideFatherDto.setNationality(brideFather.getNationality());
        brideFatherDto.setReligion(CommonUtil.normalizeReligion(brideFather.getReligion()));
        brideFatherDto.setAddress(brideFatherAddress);
        brideFatherDto.setSignName(CommonUtil.simplifiedName(brideFather.getFirstName(), brideFather.getLastName()));

        return brideFatherDto;
    }

    private MarriageDocumentBrideMotherDto processMarriageDocumentBrideMotherDto(Marriage marriage) {
        MarriageDocumentBrideMotherDto brideMotherDto = new MarriageDocumentBrideMotherDto();

        var brideMother = marriage.getBride().getBrideMother();

        var brideMotherFullName = CommonUtil.buildFullName(brideMother.getFirstName(), brideMother.getLastName(), brideMother.getAlias());

        var brideMotherAddress = CommonUtil.buildFullAddress(
            brideMother.getAddress(),
            brideMother.getRt(),
            brideMother.getRw(),
            brideMother.getSubDistrictName(),
            brideMother.getDistrictName(),
            brideMother.getCityName(),
            brideMother.getProvinceName(),
            brideMother.getZipCode()
        );

        var brideMotherBrithInfo = CommonUtil.buildBirthInfo(brideMother.getBirthPlace(), brideMother.getBirthDate());

        brideMotherDto.setFullName(brideMotherFullName);
        brideMotherDto.setFatherName(brideMother.getFatherName());
        brideMotherDto.setIdentityId(brideMother.getIdentityId());
        brideMotherDto.setBirth(brideMotherBrithInfo);
        brideMotherDto.setJob(brideMother.getJob());
        brideMotherDto.setNationality(brideMother.getNationality());
        brideMotherDto.setReligion(CommonUtil.normalizeReligion(brideMother.getReligion()));
        brideMotherDto.setAddress(brideMotherAddress);
        brideMotherDto.setSignName(CommonUtil.simplifiedName(brideMother.getFirstName(), brideMother.getLastName()));

        return brideMotherDto;
    }

    private MarriageDocumentGroomFatherDto processMarriageDocumentGroomFatherDto(Marriage marriage) {
        MarriageDocumentGroomFatherDto groomFatherDto = new MarriageDocumentGroomFatherDto();

        var groomFather = marriage.getGroom().getGroomFather();

        var groomFatherFullName = CommonUtil.buildFullName(groomFather.getFirstName(), groomFather.getLastName(), groomFather.getAlias());

        var groomFatherAddress = CommonUtil.buildFullAddress(
            groomFather.getAddress(),
            groomFather.getRt(),
            groomFather.getRw(),
            groomFather.getSubDistrictName(),
            groomFather.getDistrictName(),
            groomFather.getCityName(),
            groomFather.getProvinceName(),
            groomFather.getZipCode()
        );

        var groomFatherBrithInfo = CommonUtil.buildBirthInfo(groomFather.getBirthPlace(), groomFather.getBirthDate());

        groomFatherDto.setFullName(groomFatherFullName);
        groomFatherDto.setFatherName(groomFather.getFatherName());
        groomFatherDto.setIdentityId(groomFather.getIdentityId());
        groomFatherDto.setBirth(groomFatherBrithInfo);
        groomFatherDto.setJob(groomFather.getJob());
        groomFatherDto.setNationality(groomFather.getNationality());
        groomFatherDto.setReligion(CommonUtil.normalizeReligion(groomFather.getReligion()));
        groomFatherDto.setAddress(groomFatherAddress);
        groomFatherDto.setSignName(CommonUtil.simplifiedName(groomFather.getFirstName(), groomFather.getLastName()));

        return groomFatherDto;
    }

    private MarriageDocumentGroomMotherDto processMarriageDocumentGroomMotherDto(Marriage marriage) {
        MarriageDocumentGroomMotherDto groomMotherDto = new MarriageDocumentGroomMotherDto();

        var groomMother = marriage.getGroom().getGroomMother();

        var groomMotherFullName = CommonUtil.buildFullName(groomMother.getFirstName(), groomMother.getLastName(), groomMother.getAlias());

        var groomMotherAddress = CommonUtil.buildFullAddress(
            groomMother.getAddress(),
            groomMother.getRt(),
            groomMother.getRw(),
            groomMother.getSubDistrictName(),
            groomMother.getDistrictName(),
            groomMother.getCityName(),
            groomMother.getProvinceName(),
            groomMother.getZipCode()
        );

        var groomMotherBrithInfo = CommonUtil.buildBirthInfo(groomMother.getBirthPlace(), groomMother.getBirthDate());

        groomMotherDto.setFullName(groomMotherFullName);
        groomMotherDto.setFatherName(groomMother.getFatherName());
        groomMotherDto.setIdentityId(groomMother.getIdentityId());
        groomMotherDto.setBirth(groomMotherBrithInfo);
        groomMotherDto.setJob(groomMother.getJob());
        groomMotherDto.setNationality(groomMother.getNationality());
        groomMotherDto.setReligion(CommonUtil.normalizeReligion(groomMother.getReligion()));
        groomMotherDto.setAddress(groomMotherAddress);
        groomMotherDto.setSignName(CommonUtil.simplifiedName(groomMother.getFirstName(), groomMother.getLastName()));

        return groomMotherDto;
    }

    private MarriageDocumentDataDto processMarriageDocumentDataDto(Marriage marriage) {
        MarriageDocumentDataDto marriageDataDto = new MarriageDocumentDataDto();

        var marriageAddress = CommonUtil.buildFullAddress(
            marriage.getAddress(),
            marriage.getRt(),
            marriage.getRw(),
            marriage.getSubDistrictName(),
            marriage.getDistrictName(),
            marriage.getCityName(),
            marriage.getProvinceName(),
            marriage.getZipCode()
        );

        marriageDataDto.setDate(CommonUtil.normalizeDateTime(marriage.getDatetime()));
        marriageDataDto.setDowry(marriage.getDowry());
        marriageDataDto.setPlace(marriageAddress);

        return marriageDataDto;
    }

    private MarriageDocumentGuardianDto processMarriageDocumentGuardianDto(Marriage marriage) {
        MarriageDocumentGuardianDto guardianDto = new MarriageDocumentGuardianDto();

        var guardian = marriage.getBride().getGuardian();

        var guardianFullName = CommonUtil.buildFullName(guardian.getFirstName(), guardian.getLastName(), guardian.getAlias());

        var guardianAddress = CommonUtil.buildFullAddress(
            guardian.getAddress(),
            guardian.getRt(),
            guardian.getRw(),
            guardian.getSubDistrictName(),
            guardian.getDistrictName(),
            guardian.getCityName(),
            guardian.getProvinceName(),
            guardian.getZipCode()
        );

        var guardianBrithInfo = CommonUtil.buildBirthInfo(guardian.getBirthPlace(), guardian.getBirthDate());

        guardianDto.setStatus(CommonUtil.normalizeGuardianStatus(guardian.getStatus()));
        guardianDto.setFullName(guardianFullName);
        guardianDto.setFatherName(guardian.getFatherName());
        guardianDto.setIdentityId(guardian.getIdentityId());
        guardianDto.setBirth(guardianBrithInfo);
        guardianDto.setJob(guardian.getJob());
        guardianDto.setNationality(guardian.getNationality());
        guardianDto.setReligion(CommonUtil.normalizeReligion(guardian.getReligion()));
        guardianDto.setAddress(guardianAddress);
        guardianDto.setReason(CommonUtil.getNormalizeReason(guardian.getStatus(), marriage.getBride().getBrideFather().isDeceased()));
        guardianDto.setRelationship(CommonUtil.getNormalizeGuardianType(guardian.getRelationship()));

        return guardianDto;
    }

    private MarriageDocumentBridePreviousPartnerDto processMarriageDocumentBridePreviousPartnerDto(Marriage marriage) {
        MarriageDocumentBridePreviousPartnerDto bridePreviousPartnerDto = new MarriageDocumentBridePreviousPartnerDto();

        var bridePreviousPartner = marriage.getBride().getPreviousPartner();

        if (bridePreviousPartner == null) {
            return bridePreviousPartnerDto;
        }

        var bridePreviousPartnerFullName = CommonUtil.buildFullName(
            bridePreviousPartner.getFirstName(),
            bridePreviousPartner.getLastName(),
            bridePreviousPartner.getAlias()
        );

        var bridePreviousPartnerAddress = CommonUtil.buildFullAddress(
            bridePreviousPartner.getAddress(),
            bridePreviousPartner.getRt(),
            bridePreviousPartner.getRw(),
            bridePreviousPartner.getSubDistrictName(),
            bridePreviousPartner.getDistrictName(),
            bridePreviousPartner.getCityName(),
            bridePreviousPartner.getProvinceName(),
            bridePreviousPartner.getZipCode()
        );

        var bridePreviousPartnerBrithInfo = CommonUtil.buildBirthInfo(bridePreviousPartner.getBirthPlace(), bridePreviousPartner.getBirthDate());

        bridePreviousPartnerDto.setFullName(bridePreviousPartnerFullName);
        bridePreviousPartnerDto.setIdentityId(bridePreviousPartner.getIdentityId());
        bridePreviousPartnerDto.setFatherName(bridePreviousPartner.getFatherName());
        bridePreviousPartnerDto.setBirth(bridePreviousPartnerBrithInfo);
        bridePreviousPartnerDto.setDeathDate(CommonUtil.normalizeDate(bridePreviousPartner.getDeathDate()));
        bridePreviousPartnerDto.setDeathPlace(bridePreviousPartner.getDeathPlace());
        bridePreviousPartnerDto.setJob(bridePreviousPartner.getJob());
        bridePreviousPartnerDto.setNationality(bridePreviousPartner.getNationality());
        bridePreviousPartnerDto.setReligion(CommonUtil.normalizeReligion(bridePreviousPartner.getReligion()));
        bridePreviousPartnerDto.setAddress(bridePreviousPartnerAddress);

        return bridePreviousPartnerDto;
    }

    private MarriageDocumentGroomPreviousPartnerDto processMarriageDocumentGroomPreviousPartnerDto(Marriage marriage) {
        MarriageDocumentGroomPreviousPartnerDto groomPreviousPartnerDto = new MarriageDocumentGroomPreviousPartnerDto();

        var groomPreviousPartner = marriage.getGroom().getPreviousPartner();

        if (groomPreviousPartner == null) {
            return groomPreviousPartnerDto;
        }

        var groomPreviousPartnerFullName = CommonUtil.buildFullName(
            groomPreviousPartner.getFirstName(),
            groomPreviousPartner.getLastName(),
            groomPreviousPartner.getAlias()
        );

        var groomPreviousPartnerAddress = CommonUtil.buildFullAddress(
            groomPreviousPartner.getAddress(),
            groomPreviousPartner.getRt(),
            groomPreviousPartner.getRw(),
            groomPreviousPartner.getSubDistrictName(),
            groomPreviousPartner.getDistrictName(),
            groomPreviousPartner.getCityName(),
            groomPreviousPartner.getProvinceName(),
            groomPreviousPartner.getZipCode()
        );

        var groomPreviousPartnerBrithInfo = CommonUtil.buildBirthInfo(groomPreviousPartner.getBirthPlace(), groomPreviousPartner.getBirthDate());

        groomPreviousPartnerDto.setFullName(groomPreviousPartnerFullName);
        groomPreviousPartnerDto.setIdentityId(groomPreviousPartner.getIdentityId());
        groomPreviousPartnerDto.setFatherName(groomPreviousPartner.getFatherName());
        groomPreviousPartnerDto.setBirth(groomPreviousPartnerBrithInfo);
        groomPreviousPartnerDto.setDeathDate(CommonUtil.normalizeDate(groomPreviousPartner.getDeathDate()));
        groomPreviousPartnerDto.setDeathPlace(groomPreviousPartner.getDeathPlace());
        groomPreviousPartnerDto.setJob(groomPreviousPartner.getJob());
        groomPreviousPartnerDto.setNationality(groomPreviousPartner.getNationality());
        groomPreviousPartnerDto.setReligion(CommonUtil.normalizeReligion(groomPreviousPartner.getReligion()));
        groomPreviousPartnerDto.setAddress(groomPreviousPartnerAddress);

        return groomPreviousPartnerDto;
    }

    private GroomDocumentDataDto processGroomDocumentDataDto(Marriage marriage, CustomUserDetails user) {
        GroomDocumentDataDto groomDocumentDataDto = new GroomDocumentDataDto();

        var groom = marriage.getGroom();

        var workplaceCode = user != null ? user.getWorkplaceCode() : groom.getSubDistrictCode();
        var data = this.masterService.findByGroupNameAndCode("WILAYAH", workplaceCode);

        if (data == null) {
            data = this.masterService.findByGroupNameAndCode(
                "WILAYAH",
                groom.getSubDistrictCode()
            );
        }

        if (data == null) {
            data = Master.builder().code(groom.getSubDistrictCode()).name(groom.getSubDistrictName()).build();
        }

        var documentConfig = this.findByWorkplaceIdAndServiceType(data.getCode(), DocumentConstant.ServiceType.MARRIAGE);
        var villageHeadName = documentConfig != null ? documentConfig.getHeadName() : "";
        var villageInfo = documentConfig != null ? documentConfig.getWorkplace().getName() : "";
        UUID configId = documentConfig != null ? documentConfig.getId() : null;

        // Since data use the same number for all documents, we use N1 to check existing number
        String existingNumber = this.findExistingDocumentNumberByApplication(
            marriage.getApplication().getId(),
            DocumentConstant.DocumentType.N1_GROOM,
            configId
        );
        String generatedNumber = StringUtils.hasText(existingNumber) ? existingNumber : this.generateNextDocumentNumber(documentConfig);

        groomDocumentDataDto.setDocumentNumber(generatedNumber);
        groomDocumentDataDto.setSubDistrictName(groom.getSubDistrictName());
        groomDocumentDataDto.setDistrictName(groom.getDistrictName());
        groomDocumentDataDto.setCityName(groom.getCityName());
        groomDocumentDataDto.setHeadVillageName(villageHeadName);
        groomDocumentDataDto.setCreatedDate(
            CommonUtil.buildSignatureInfo(villageInfo, LocalDate.now())
        );

        return groomDocumentDataDto;
    }

    private BrideDocumentDataDto processBrideDocumentDataDto(Marriage marriage, CustomUserDetails user) {
        BrideDocumentDataDto brideDocumentDataDto = new BrideDocumentDataDto();

        var bride = marriage.getBride();

        var workplaceCode = user != null ? user.getWorkplaceCode() : bride.getSubDistrictCode();
        var data = this.masterService.findByGroupNameAndCode("WILAYAH", workplaceCode);

        if (data == null) {
            data = this.masterService.findByGroupNameAndCode(
                "WILAYAH",
                bride.getSubDistrictCode()
            );
        }

        if (data == null) {
            data = Master.builder().code(bride.getSubDistrictCode()).name(bride.getSubDistrictName()).build();
        }

        var documentConfig = this.findByWorkplaceIdAndServiceType(data.getCode(), DocumentConstant.ServiceType.MARRIAGE);
        var villageHeadName = documentConfig != null ? documentConfig.getHeadName() : "";
        var villageInfo = documentConfig != null ? documentConfig.getWorkplace().getName() : "";
        var configId = documentConfig != null ? documentConfig.getId() : null;

        // Since data use the same number for all documents, we use N1 to check existing number
        String existingNumber = this.findExistingDocumentNumberByApplication(
            marriage.getApplication().getId(),
            DocumentConstant.DocumentType.N1_BRIDE,
            configId
        );
        String generatedNumber = StringUtils.hasText(existingNumber) ? existingNumber : this.generateNextDocumentNumber(documentConfig);

        brideDocumentDataDto.setDocumentNumber(generatedNumber);
        brideDocumentDataDto.setSubDistrictName(bride.getSubDistrictName());
        brideDocumentDataDto.setDistrictName(bride.getDistrictName());
        brideDocumentDataDto.setCityName(bride.getCityName());
        brideDocumentDataDto.setHeadVillageName(villageHeadName);
        brideDocumentDataDto.setCreatedDate(
            CommonUtil.buildSignatureInfo(villageInfo, LocalDate.now())
        );

        return brideDocumentDataDto;
    }

    private List<DocumentConstant.DocumentType> getMarriageDocumentTypes(
        Boolean isPreviousPartnerDeceased,
        Boolean isBride
    ) {
        List<DocumentConstant.DocumentType> documentTypes = new ArrayList<>();

        if (isBride) {
            if (isPreviousPartnerDeceased) {
                documentTypes.add(DocumentConstant.DocumentType.N6_BRIDE);
            }

            documentTypes.addAll(
                List.of(
                    DocumentConstant.DocumentType.N1_BRIDE,
                    DocumentConstant.DocumentType.N2_BRIDE,
                    DocumentConstant.DocumentType.N4_BRIDE,
                    DocumentConstant.DocumentType.N5_BRIDE,
                    DocumentConstant.DocumentType.WN,
                    DocumentConstant.DocumentType.UPDATE_HISTORY,
                    DocumentConstant.DocumentType.DIGITAL_SIGNATURE
                )
            );

            return documentTypes;
        }

        if (isPreviousPartnerDeceased) {
            documentTypes.add(DocumentConstant.DocumentType.N6_GROOM);
        }

        documentTypes.addAll(
            List.of(
                DocumentConstant.DocumentType.N1_GROOM,
                DocumentConstant.DocumentType.N2_GROOM,
                DocumentConstant.DocumentType.N4_GROOM,
                DocumentConstant.DocumentType.N5_GROOM,
                DocumentConstant.DocumentType.UPDATE_HISTORY,
                DocumentConstant.DocumentType.DIGITAL_SIGNATURE
            )
        );

        return documentTypes;
    }

    private DocumentTemplate findTemplateByType(DocumentConstant.DocumentType documentType, UUID configId) {
        return this.documentTemplateRepository.findByDocumentTypeAndConfig_IdAndDeletedFalse(documentType, configId).orElse(null);
    }

    private GeneratedDocument save(GeneratedDocument generatedDocument) {
        return this.generatedDocumentRepository.save(generatedDocument);
    }

    @Transactional
    private byte[] generateZipBundleInternal(
        Marriage marriage,
        MarriageDocumentDto globalContext,
        List<DocumentConstant.DocumentType> documentTypesToProcess,
        Boolean isBride,
        String userWorkplaceId,
        Set<String> alreadyAddedFiles
    ) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(byteArrayOutputStream)) {
            this.generateAndAddDocumentsToZip(
                zos,
                marriage,
                globalContext,
                documentTypesToProcess,
                isBride,
                userWorkplaceId,
                alreadyAddedFiles
            );
        }

        return byteArrayOutputStream.toByteArray();
    }

    @Transactional
    private void generateAndAddDocumentsToZip(
        ZipOutputStream zos,
        Marriage marriage,
        MarriageDocumentDto globalContext,
        List<DocumentConstant.DocumentType> documentTypesToProcess,
        Boolean isBride,
        String userWorkplaceId,
        Set<String> alreadyAddedFiles
    ) throws IOException {

        if (globalContext.getHistories().isEmpty()) {
            documentTypesToProcess.remove(DocumentConstant.DocumentType.UPDATE_HISTORY);
        }
        if (globalContext.getSignatures() == null || globalContext.getSignatures().isEmpty()) {
            documentTypesToProcess.remove(DocumentConstant.DocumentType.DIGITAL_SIGNATURE);
        }

        DocumentConfig config = this.findByWorkplaceIdAndServiceType(userWorkplaceId, DocumentConstant.ServiceType.MARRIAGE);
        UUID configId = (config != null && !config.isDeleted()) ? config.getId() : null;

        for (DocumentConstant.DocumentType docType : documentTypesToProcess) {
            log.info("Membuat tipe dokumen: {} untuk aplikasi {}", docType, marriage.getApplication().getId());

            var template = configId != null ? this.findTemplateByType(docType, configId) : null;
            String templatePath = template != null ? template.getFilePath() : getFallbackTemplatePath(docType);
            if (templatePath == null) {
                throw new BusinessErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Template tidak ditemukan untuk tipe dokumen: " + docType);
            }

            Context thymeleafContext = new Context();
            thymeleafContext.setVariable("ctx", globalContext);

            byte[] pdfBytes = generatePdfFromTemplate(templatePath, thymeleafContext);

            String pdfFileName = generatePdfFilename(docType, marriage);
            if (alreadyAddedFiles.contains(pdfFileName)) {
                log.warn("File {} sudah ada di ZIP, skip duplikasi.", pdfFileName);
                continue;
            }
            addFileToZip(zos, pdfFileName, pdfBytes);
            alreadyAddedFiles.add(pdfFileName);
            String documentNumber = isBride
                ? globalContext.getBrideDocumentData().getDocumentNumber()
                : globalContext.getGroomDocumentData().getDocumentNumber();

            if (template != null) {
                saveGeneratedDocumentMetadata(marriage.getApplication(), template, documentNumber, pdfFileName, globalContext, LocalDate.now());
            }
        }
    }

    private String getFallbackTemplatePath(DocumentConstant.DocumentType docType) {
        return switch (docType) {
            case N1_BRIDE -> "template-n1-bride";
            case N1_GROOM -> "template-n1-groom";
            case N2_BRIDE -> "template-n2-bride";
            case N2_GROOM -> "template-n2-groom";
            case N4_BRIDE -> "template-n4-bride";
            case N4_GROOM -> "template-n4-groom";
            case N5_BRIDE -> "template-n5-bride";
            case N5_GROOM -> "template-n5-groom";
            case N6_BRIDE -> "template-n6-bride";
            case N6_GROOM -> "template-n6-groom";
            case WN -> "template-wn-bride";
            case UPDATE_HISTORY -> "template-update-history";
            case DIGITAL_SIGNATURE -> "template-digital-signature";
            default -> null;
        };
    }

    private void addFileToZip(ZipOutputStream zos, String fileName, byte[] data) throws IOException {
        ZipEntry zipEntry = new ZipEntry(fileName);
        zos.putNextEntry(zipEntry);
        zos.write(data);
        zos.closeEntry();
    }

    private String generatePdfFilename(DocumentConstant.DocumentType docType, Marriage marriage) {
        String applicationNumber = "unknown";
        if (marriage.getApplication() != null && marriage.getApplication().getId() != null) {
            applicationNumber = CommonUtil.simplifyUUID(marriage.getApplication().getId());
        }

        var docName = docType.name() + "_app-" + applicationNumber + ".pdf";
        return docName.toUpperCase();
    }

    @Transactional
    private void saveGeneratedDocumentMetadata(
        Application application,
        DocumentTemplate template,
        String documentNumber,
        String generatedFilePath,
        MarriageDocumentDto dataUsed,
        LocalDate issueDate
    ) {
        try {
            GeneratedDocument generatedDoc = generatedDocumentRepository
                .findByApplicationIdAndDocumentTemplateIdAndDeletedFalse(application.getId(), template.getId())
                .stream()
                .findFirst()
                .orElse(new GeneratedDocument());

            String dataSnapshotJson = this.objectMapper.writeValueAsString(dataUsed);

            generatedDoc.setApplication(application);
            generatedDoc.setDocumentTemplate(template);
            generatedDoc.setDocumentNumber(documentNumber);
            generatedDoc.setFilePath(generatedFilePath);
            generatedDoc.setDataSnapshot(dataSnapshotJson);
            generatedDoc.setIssuedAt(issueDate.atStartOfDay());

            this.generatedDocumentRepository.save(generatedDoc);

            log.info("Saved/Updated metadata for generated document: {}", documentNumber);
        } catch (Exception e) {
            log.error("Failed to save metadata for generated document {}: {}", documentNumber, e.getMessage(), e);
        }
    }

    public String generateNextDocumentNumber(DocumentConfig config) {
        if (config == null || config.getId() == null) {
            log.warn("DocumentConfig is null or has no ID, cannot generate document number.");
            return "-";
        }

        DocumentConfig lockedConfig = this.findByIdWithLock(config.getId());
        if (lockedConfig == null) {
            log.warn("Locked DocumentConfig not found for ID: {}", config.getId());
            return "-";
        }

        Integer nextSequence = lockedConfig.getLastSequence() + 1;
        lockedConfig.setLastSequence(nextSequence);

        String format = lockedConfig.getNumberingFormat();
        LocalDate today = LocalDate.now();

        return format
            .replace("{{SEQ}}", String.valueOf(nextSequence))
            .replace("{{SEQ_3}}", String.format("%03d", nextSequence))
            .replace("{{SEQ_4}}", String.format("%04d", nextSequence))
            .replace("{{YYYY}}", String.valueOf(today.getYear()))
            .replace("{{YY}}", String.valueOf(today.getYear()).substring(2))
            .replace("{{MM}}", String.format("%02d", today.getMonthValue()))
            .replace("{{ROMAN_MONTH}}", CommonUtil.getRomanMonth(today.getMonthValue()));
    }

    private DocumentConfig save(DocumentConfig documentConfig) {
        return this.documentConfigRepository.save(documentConfig);
    }

    private DocumentConfig findByIdWithLock(UUID id) {
        return this.documentConfigRepository.findByIdWithLock(id).orElse(null);
    }

    private byte[] generatePdfFromTemplate(String templatePath, Context context) throws IOException {
        log.debug("Processing template: {}", templatePath);
        String processedHtml = templateEngine.process(templatePath, context);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(processedHtml, "classpath:/templates/");
            builder.toStream(outputStream);
            builder.run();
            log.debug("PDF generated successfully from template: {}", templatePath);
            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("Error converting HTML to PDF for template {}: {}", templatePath, e.getMessage());
            throw new IOException("PDF generation failed for template: " + templatePath, e);
        }
    }

    private String findExistingDocumentNumberByApplication(UUID applicationId, DocumentConstant.DocumentType docType, UUID configId) {
        DocumentTemplate template = this.findTemplateByType(docType, configId);
        if (template == null) return null;

        return this.generatedDocumentRepository.findByApplicationIdAndDocumentTemplateIdAndDeletedFalse(applicationId, template.getId())
            .map(GeneratedDocument::getDocumentNumber)
            .orElse(null);
    }

    private DocumentTemplate findTemplateByContext(
        DocumentConstant.DocumentType documentType,
        DocumentConstant.ServiceType serviceType,
        String workplaceCode
    ) {
        return this.documentTemplateRepository.findTemplateByContext(documentType, serviceType, workplaceCode).orElse(null);
    }
}
