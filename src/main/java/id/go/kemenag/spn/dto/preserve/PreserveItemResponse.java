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
public class PreserveItemResponse {

    @JsonProperty("preserve_id")
    private UUID preserveId;

    @JsonProperty("preserve_code")
    private String preserveCode;

    @JsonProperty("bride_name")
    private String brideName;

    @JsonProperty("bride_identity_id")
    private String brideIdentityId;

    @JsonProperty("groom_name")
    private String groomName;

    @JsonProperty("groom_identity_id")
    private String groomIdentityId;

    @JsonProperty("first_village_code")
    private String firstVillageCode;

    @JsonProperty("location_type")
    private String locationType;

    @JsonProperty("telegram_contact")
    private String telegramContact;

    @JsonProperty("status")
    private String status;

    @JsonProperty("process_mode")
    private ApplicationConstant.ProcessMode processMode;

    @JsonProperty("temp_username")
    private String tempUsername;

    @JsonProperty("credentials_expires_at")
    private ZonedDateTime credentialsExpiresAt;

    @JsonProperty("created_at")
    private ZonedDateTime createdAt;
}
