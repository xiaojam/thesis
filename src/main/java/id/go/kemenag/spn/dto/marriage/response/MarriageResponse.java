package id.go.kemenag.spn.dto.marriage.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.MarriageConstant;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MarriageResponse {

    @JsonProperty("datetime")
    private LocalDateTime datetime;

    @JsonProperty("dowry")
    private String dowry;

    @JsonProperty("province_code")
    private String provinceCode;

    @JsonProperty("province_name")
    private String provinceName;

    @JsonProperty("city_code")
    private String cityCode;

    @JsonProperty("city_name")
    private String cityName;

    @JsonProperty("district_code")
    private String districtCode;

    @JsonProperty("district_name")
    private String districtName;

    @JsonProperty("sub_district_code")
    private String subDistrictCode;

    @JsonProperty("sub_district_name")
    private String subDistrictName;

    @JsonProperty("address")
    private String address;

    @JsonProperty("rw")
    @Size(min = 3, max = 3)
    private String rw;

    @JsonProperty("rt")
    @Size(min = 3, max = 3)
    private String rt;

    @JsonProperty("zip_code")
    private String zipCode;

    @JsonProperty("location_type")
    private MarriageConstant.LocationType locationType;

    @JsonProperty("outside_kua")
    private boolean outsideKua;

    @JsonProperty("ntpn")
    private String ntpn;

    @JsonProperty("payment_status")
    private MarriageConstant.PaymentStatus paymentStatus;

    @JsonProperty("payment_verified_by")
    private String paymentVerifiedBy;

    @JsonProperty("payment_verified_at")
    private ZonedDateTime paymentVerifiedAt;

    @JsonProperty("payment_notes")
    private String paymentNotes;
}
