package id.go.kemenag.spn.dto.application.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.ApplicationConstant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApplicationMarriageStatusResponse {

    @JsonProperty("application_id")
    private UUID applicationId;

    @JsonProperty("status")
    private String status;

    @JsonProperty("process_mode")
    private ApplicationConstant.ProcessMode processMode;

    @JsonProperty("is_muslim")
    private boolean muslim;

    @JsonProperty("groom_name")
    private String groomName;

    @JsonProperty("bride_name")
    private String brideName;

    @JsonProperty("marriage_datetime")
    private LocalDateTime marriageDatetime;

    @JsonProperty("can_cancel")
    private boolean canCancel;

    @JsonProperty("rafak_datetime")
    private ZonedDateTime rafakDatetime;

    @JsonProperty("rafak_location")
    private String rafakLocation;

    @JsonProperty("rafak_notes")
    private String rafakNotes;

    @JsonProperty("outside_kua")
    private boolean outsideKua;

    @JsonProperty("ntpn")
    private String ntpn;

    @JsonProperty("payment_status")
    private String paymentStatus;

    @JsonProperty("payment_notes")
    private String paymentNotes;

    @JsonProperty("rafak_status")
    private String rafakStatus;

    @JsonProperty("nikah_status")
    private String nikahStatus;

    @JsonProperty("timeline")
    private List<TimelineStepResponse> timeline;

    @JsonProperty("parent_consents")
    private List<id.go.kemenag.spn.dto.parentconsent.ParentConsentResponse> parentConsents;

    @JsonProperty("digital_signatures")
    private List<id.go.kemenag.spn.dto.signature.DigitalSignatureResponse> digitalSignatures;
}
