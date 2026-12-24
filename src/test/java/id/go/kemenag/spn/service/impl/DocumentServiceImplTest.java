package id.go.kemenag.spn.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.DocumentConstant;
import id.go.kemenag.spn.dto.document.marriage.MarriageDocumentDto;
import id.go.kemenag.spn.entity.Application;
import id.go.kemenag.spn.entity.document.DocumentTemplate;
import id.go.kemenag.spn.entity.document.GeneratedDocument;
import id.go.kemenag.spn.entity.marriage.Bride;
import id.go.kemenag.spn.entity.marriage.Groom;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.repository.document.DocumentConfigRepository;
import id.go.kemenag.spn.repository.document.DocumentTemplateRepository;
import id.go.kemenag.spn.repository.document.GeneratedDocumentRepository;
import id.go.kemenag.spn.service.AuthService;
import id.go.kemenag.spn.service.UpdateHistoryService;
import id.go.kemenag.spn.service.master.MasterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceImplTest {

    @Spy private SpringTemplateEngine templateEngine = createTestTemplateEngine();
    @Mock private AuthService authService;
    @Mock private MasterService masterService;
    @Mock private DocumentConfigRepository documentConfigRepository;
    @Mock private DocumentTemplateRepository documentTemplateRepository;
    @Mock private GeneratedDocumentRepository generatedDocumentRepository;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();
    @Mock private UpdateHistoryService updateHistoryService;

    @InjectMocks
    private DocumentServiceImpl service;

    private static SpringTemplateEngine createTestTemplateEngine() {
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(new StringTemplateResolver());
        return engine;
    }

    @Test
    void redownloadMarriageDocument_usesSavedJsonSnapshotWithoutHtmlInDb() throws Exception {
        UUID appId = UUID.randomUUID();
        Application app = Application.builder().id(appId).status(ApplicationConstant.Status.DONE).build();
        Marriage marriage = Marriage.builder()
            .application(app)
            .bride(Bride.builder().subDistrictCode("35.25.15.2013").build())
            .groom(Groom.builder().subDistrictCode("35.07.09.2014").build())
            .build();

        MarriageDocumentDto snapshot = new MarriageDocumentDto();
        String jsonSnapshot = objectMapper.writeValueAsString(snapshot);

        DocumentTemplate template = DocumentTemplate.builder()
            .id(UUID.randomUUID())
            .documentType(DocumentConstant.DocumentType.N1_BRIDE)
            .filePath("<html><body><h1>N1</h1></body></html>")
            .build();

        GeneratedDocument generatedDoc = GeneratedDocument.builder()
            .id(UUID.randomUUID())
            .application(app)
            .documentTemplate(template)
            .documentNumber("474.2/001/2026")
            .filePath("N1_BRIDE_APP-12345.PDF")
            .dataSnapshot(jsonSnapshot)
            .build();

        when(generatedDocumentRepository.findAllByApplicationIdAndDeletedFalseOrderByCreatedAtAsc(appId))
            .thenReturn(List.of(generatedDoc));

        byte[] zipBytes = service.redownloadMarriageDocument(marriage);

        assertNotNull(zipBytes);
        assertTrue(zipBytes.length > 0);
        verify(generatedDocumentRepository, never()).save(any());
    }
}
