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
public class PreserveLoginResponse {

    @JsonProperty("preserve_id")
    private UUID preserveId;

    @JsonProperty("preserve_code")
    private String preserveCode;

    @JsonProperty("process_mode")
    private ApplicationConstant.ProcessMode processMode;

    @JsonProperty("bride_name")
    private String brideName;

    @JsonProperty("bride_identity_id")
    private String brideIdentityId;

    @JsonProperty("groom_name")
    private String groomName;

    @JsonProperty("groom_identity_id")
    private String groomIdentityId;

    @JsonProperty("bride_sub_district_code")
    private String brideSubDistrictCode;

    @JsonProperty("groom_sub_district_code")
    private String groomSubDistrictCode;

    @JsonProperty("location_type")
    private String locationType;

    @JsonProperty("expires_at")
    private ZonedDateTime expiresAt;
}
