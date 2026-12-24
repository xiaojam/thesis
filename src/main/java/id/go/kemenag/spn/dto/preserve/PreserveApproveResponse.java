package id.go.kemenag.spn.dto.preserve;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.ApplicationConstant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreserveApproveResponse {

    @JsonProperty("preserve_id")
    private UUID preserveId;

    @JsonProperty("status")
    private String status;

    @JsonProperty("process_mode")
    private ApplicationConstant.ProcessMode processMode;

    @JsonProperty("temp_username")
    private String tempUsername;

    @JsonProperty("temp_password")
    private String tempPassword;

    @JsonProperty("credentials_expires_at")
    private ZonedDateTime credentialsExpiresAt;

    @JsonProperty("registration_url")
    private String registrationUrl;

    @JsonProperty("telegram_sent")
    private boolean telegramSent;
}
