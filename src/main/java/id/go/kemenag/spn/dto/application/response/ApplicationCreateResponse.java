package id.go.kemenag.spn.dto.application.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.ApplicationConstant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApplicationCreateResponse {

    @JsonProperty("application_id")
    private UUID applicationId;

    @JsonProperty("application_code")
    private String applicationCode;

    @JsonProperty("preserve_code")
    private String preserveCode;

    @JsonProperty("process_id")
    private UUID processId;

    @JsonProperty("status")
    private ApplicationConstant.Status status;

    @JsonProperty("application_number")
    private String applicationNumber;

    @JsonProperty("parent_consents")
    private java.util.List<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> parentConsents;
}
