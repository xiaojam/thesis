package id.go.kemenag.spn.dto.preserve;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.MarriageConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreserveCreateRequest {

    @NotBlank
    @JsonProperty("bride_name")
    private String brideName;

    @NotBlank
    @Size(min = 16, max = 16)
    @JsonProperty("bride_identity_id")
    private String brideIdentityId;

    @NotBlank
    @JsonProperty("groom_name")
    private String groomName;

    @NotBlank
    @Size(min = 16, max = 16)
    @JsonProperty("groom_identity_id")
    private String groomIdentityId;

    @NotBlank
    @JsonProperty("bride_sub_district_code")
    private String brideSubDistrictCode;

    @NotBlank
    @JsonProperty("groom_sub_district_code")
    private String groomSubDistrictCode;

    @NotNull
    @JsonProperty("location_type")
    private MarriageConstant.LocationType locationType;

    @NotBlank
    @JsonProperty("telegram_contact")
    private String telegramContact;
}
