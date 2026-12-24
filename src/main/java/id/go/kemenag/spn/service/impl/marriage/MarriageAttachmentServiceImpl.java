package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.dto.attachment.MarriageAttachmentResponse;
import id.go.kemenag.spn.entity.marriage.MarriageAttachment;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.marriage.MarriageAttachmentRepository;
import id.go.kemenag.spn.service.ApplicationService;
import id.go.kemenag.spn.service.marriage.MarriageAttachmentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class MarriageAttachmentServiceImpl implements MarriageAttachmentService {

    @Autowired
    private MarriageAttachmentRepository marriageAttachmentRepository;

    @Autowired
    private ApplicationService applicationService;

    private static final long MAX_FOTO_BYTES = 200L * 1024L; // 200 KB
    private static final long MAX_KTP_BYTES = 300L * 1024L;  // 300 KB
    private static final long MAX_DOC_BYTES = 1024L * 1024L; // 1 MB

    @Override
    public MarriageAttachmentResponse uploadAttachment(UUID applicationId, String category, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessErrorException(HttpStatus.BAD_REQUEST, "File berkas tidak boleh kosong.");
        }

        String safeCategory = (category == null || category.isBlank()) ? "OTHER" : category.trim().toUpperCase();
        long maxBytes = MAX_DOC_BYTES;
        String maxLabel = "1 MB";
        if (safeCategory.startsWith("PAS_FOTO")) {
            maxBytes = MAX_FOTO_BYTES;
            maxLabel = "200 KB";
        } else if (safeCategory.startsWith("KTP")) {
            maxBytes = MAX_KTP_BYTES;
            maxLabel = "300 KB";
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessErrorException(
                HttpStatus.BAD_REQUEST,
                "Ukuran file untuk " + safeCategory + " melebihi batas maksimal " + maxLabel + "."
            );
        }

        var application = this.applicationService.findById(applicationId);
        if (application == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Pengajuan tidak ditemukan.");
        }

        try {
            String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "berkas";
            String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

            MarriageAttachment attachment = MarriageAttachment.builder()
                .application(application)
                .category(safeCategory)
                .fileName(fileName)
                .contentType(contentType)
                .fileSize(file.getSize())
                .fileData(file.getBytes())
                .build();

            MarriageAttachment saved = this.marriageAttachmentRepository.save(attachment);
            return toResponse(saved);
        } catch (IOException e) {
            log.error("Gagal membaca file upload untuk aplikasi {}: {}", applicationId, e.getMessage());
            throw new BusinessErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan berkas upload.");
        }
    }

    @Override
    public List<MarriageAttachmentResponse> listAttachments(UUID applicationId) {
        return this.marriageAttachmentRepository
            .findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(applicationId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Override
    public MarriageAttachment getAttachment(UUID attachmentId) {
        return this.marriageAttachmentRepository.findByIdAndDeletedFalse(attachmentId)
            .orElseThrow(() -> new BusinessErrorException(HttpStatus.NOT_FOUND, "Berkas tidak ditemukan."));
    }

    private MarriageAttachmentResponse toResponse(MarriageAttachment entity) {
        return MarriageAttachmentResponse.builder()
            .id(entity.getId())
            .applicationId(entity.getApplication().getId())
            .category(entity.getCategory())
            .fileName(entity.getFileName())
            .contentType(entity.getContentType())
            .fileSize(entity.getFileSize())
            .createdAt(entity.getCreatedAt())
            .build();
    }
}
