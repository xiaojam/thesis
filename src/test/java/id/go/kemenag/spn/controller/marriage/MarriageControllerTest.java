package id.go.kemenag.spn.controller.marriage;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageApproveResponse;
import id.go.kemenag.spn.dto.application.response.ApplicationMarriageResponse;
import id.go.kemenag.spn.service.marriage.ApplicationMarriageService;
import id.go.kemenag.spn.service.marriage.MarriagePreserveService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = { MarriageController.class })
class MarriageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationMarriageService applicationMarriageService;

    @MockBean
    private MarriagePreserveService marriagePreserveService;

    @Test
    void findAllApplication_returnsList() throws Exception {
        UUID appId = UUID.randomUUID();
        when(applicationMarriageService.findAllApplicationBasedOnHandler())
            .thenReturn(List.of(ApplicationMarriageResponse.builder()
                .applicationId(appId)
                .status(ApplicationConstant.Status.PROCESSED)
                .build()));

        mockMvc.perform(get("/v1/marriage/application"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].application_id").value(appId.toString()))
            .andExpect(jsonPath("$.total_elements").value(1));
    }

    @Test
    void approveApplication_returnsApproved() throws Exception {
        UUID appId = UUID.randomUUID();
        when(applicationMarriageService.approveApplication(any()))
            .thenReturn(ApplicationMarriageApproveResponse.builder()
                .applicationId(appId)
                .approvedStatus(ApplicationConstant.ApprovedStatus.APPROVED)
                .build());

        String body = """
            {
              "application_id": "%s",
              "approved_status": "APPROVED"
            }
            """.formatted(appId);

        mockMvc.perform(put("/v1/marriage/application/approve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.approved_status").value("APPROVED"));
    }
}
