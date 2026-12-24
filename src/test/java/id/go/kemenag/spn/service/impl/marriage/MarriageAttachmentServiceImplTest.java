package id.go.kemenag.spn.service.impl.marriage;

import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.marriage.MarriageAttachment;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.repository.marriage.MarriageAttachmentRepository;
import id.go.kemenag.spn.service.ApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarriageAttachmentServiceImplTest {

    @Mock private MarriageAttachmentRepository repository;
    @Mock private ApplicationService applicationService;

    @InjectMocks
    private MarriageAttachmentServiceImpl service;

    @Test
    void uploadAttachment_success() {
        UUID appId = UUID.randomUUID();
        UUID attId = UUID.randomUUID();
        Application app = Application.builder().id(appId).build();
        MockMultipartFile file = new MockMultipartFile("file", "ktp.jpg", "image/jpeg", new byte[]{10, 20, 30});

        when(applicationService.findById(appId)).thenReturn(app);
        when(repository.save(any(MarriageAttachment.class))).thenAnswer(inv -> {
            MarriageAttachment a = inv.getArgument(0);
            a.setId(attId);
            return a;
        });

        var res = service.uploadAttachment(appId, "ktp_bride", file);
        assertEquals(attId, res.getId());
        assertEquals("KTP_BRIDE", res.getCategory());
        assertEquals("ktp.jpg", res.getFileName());
        assertEquals(3L, res.getFileSize());
    }

    @Test
    void uploadAttachment_emptyFile_throwsBadRequest() {
        UUID appId = UUID.randomUUID();
        MockMultipartFile empty = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);

        BusinessErrorException ex = assertThrows(BusinessErrorException.class,
            () -> service.uploadAttachment(appId, "KTP_BRIDE", empty));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void listAttachments_returnsList() {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder().id(appId).build();
        MarriageAttachment att = MarriageAttachment.builder()
            .id(UUID.randomUUID())
            .application(app)
            .category("KK_BRIDE")
            .fileName("kk.pdf")
            .contentType("application/pdf")
            .fileSize(1024L)
            .fileData(new byte[]{1})
            .build();

        when(repository.findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(appId)).thenReturn(List.of(att));

        var list = service.listAttachments(appId);
        assertEquals(1, list.size());
        assertEquals("KK_BRIDE", list.get(0).getCategory());
    }

    @Test
    void getAttachment_notFound_throwsNotFound() {
        UUID attId = UUID.randomUUID();
        when(repository.findByIdAndDeletedFalse(attId)).thenReturn(Optional.empty());

        BusinessErrorException ex = assertThrows(BusinessErrorException.class, () -> service.getAttachment(attId));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
