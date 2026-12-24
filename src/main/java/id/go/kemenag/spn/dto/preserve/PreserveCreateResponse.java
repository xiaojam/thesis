package id.go.kemenag.spn.dto.preserve;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreserveCreateResponse {

    @JsonProperty("preserve_id")
    private UUID preserveId;

    @JsonProperty("preserve_code")
    private String preserveCode;

    @JsonProperty("status")
    private String status;

    @JsonProperty("first_village_code")
    private String firstVillageCode;

    @JsonProperty("village_name")
    private String villageName;

    @JsonProperty("village_address")
    private String villageAddress;

    @JsonProperty("latitude")
    private Double latitude;

    @JsonProperty("longitude")
    private Double longitude;

    @JsonProperty("message")
    private String message;
}
