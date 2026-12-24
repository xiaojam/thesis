package id.go.kemenag.spn.service.marriage;

import id.go.kemenag.spn.dto.attachment.MarriageAttachmentResponse;
import id.go.kemenag.spn.entity.marriage.MarriageAttachment;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MarriageAttachmentService {

    MarriageAttachmentResponse uploadAttachment(UUID applicationId, String category, MultipartFile file);

    List<MarriageAttachmentResponse> listAttachments(UUID applicationId);

    MarriageAttachment getAttachment(UUID attachmentId);
}
