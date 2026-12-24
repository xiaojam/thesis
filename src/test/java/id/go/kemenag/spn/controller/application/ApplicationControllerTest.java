package id.go.kemenag.spn.controller.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.dto.application.response.ApplicationCreateResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageStatusResponse;
import id.go.kemenag.spn.dto.attachment.MarriageAttachmentResponse;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
import id.go.kemenag.spn.service.marriage.MarriageAttachmentService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = { ApplicationController.class })
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ApplicationMarriageService applicationMarriageService;

    @MockBean
    private MarriageAttachmentService marriageAttachmentService;

    @MockBean
    private MarriagePreserveService marriagePreserveService;

    @Test
    void checkMarriageStatus_returnsOkWithApplicationId() throws Exception {
        UUID appId = UUID.randomUUID();
        when(applicationMarriageService.checkMarriageStatus(any()))
            .thenReturn(ApplicationMarriageStatusResponse.builder()
                .applicationId(appId)
                .status("DONE")
                .brideName("Siti Aisyah")
                .groomName("Budi Santoso")
                .build());

        mockMvc.perform(get("/v1/application/marriage/status")
                .param("brideIdentityId", "3525154101990001")
                .param("groomIdentityId", "3507091203980001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.application_id").value(appId.toString()))
            .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void createSingleMarriage_returnsCreated() throws Exception {
        UUID appId = UUID.randomUUID();
        when(applicationMarriageService.createSingleMarriage(any()))
            .thenReturn(ApplicationCreateResponse.builder()
                .applicationId(appId)
                .status(ApplicationConstant.Status.DONE)
                .build());

        String body = """
            {
              "bride": {"first_name": "Siti"},
              "bride_father": {"first_name": "Ahmad"},
              "bride_mother": {"first_name": "Fatimah"},
              "groom": {"first_name": "Budi"},
              "groom_father": {"first_name": "Slamet"},
              "groom_mother": {"first_name": "Sri"},
              "guardian": {"first_name": "Ahmad"}
            }
            """;

        mockMvc.perform(post("/v1/application/marriage/single")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.application_id").value(appId.toString()))
            .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void redownloadMarriageDocument_returnsZipBytes() throws Exception {
        UUID appId = UUID.randomUUID();
        when(applicationMarriageService.redownloadMarriageDocument(appId))
            .thenReturn(new byte[]{80, 75, 3, 4});

        mockMvc.perform(get("/v1/application/marriage/{applicationId}/document", appId))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", "attachment; filename=marriage_document_" + appId + ".zip"));
    }

    @Test
    void uploadAndListAttachments_returnsExpected() throws Exception {
        UUID appId = UUID.randomUUID();
        UUID attId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile("file", "ktp.jpg", "image/jpeg", new byte[]{1, 2, 3});

        when(marriageAttachmentService.uploadAttachment(eq(appId), eq("KTP_BRIDE"), any()))
            .thenReturn(MarriageAttachmentResponse.builder()
                .id(attId).applicationId(appId).category("KTP_BRIDE").fileName("ktp.jpg").build());
        when(marriageAttachmentService.listAttachments(appId))
            .thenReturn(List.of(MarriageAttachmentResponse.builder()
                .id(attId).applicationId(appId).category("KTP_BRIDE").fileName("ktp.jpg").build()));

        mockMvc.perform(multipart("/v1/application/marriage/{applicationId}/attachments", appId)
                .file(file)
                .param("category", "KTP_BRIDE"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.category").value("KTP_BRIDE"));

        mockMvc.perform(get("/v1/application/marriage/{applicationId}/attachments", appId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].file_name").value("ktp.jpg"));
    }
}
