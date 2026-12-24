package id.go.kemenag.spn.dto.parentconsent;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class ParentConsentResponse {

    @JsonProperty("id")
    private UUID id;

    @JsonProperty("application_id")
    private UUID applicationId;

    @JsonProperty("party")
    private String party;

    @JsonProperty("child_name")
    private String childName;

    @JsonProperty("child_identity_id")
    private String childIdentityId;

    @JsonProperty("child_age")
    private Integer childAge;

    @JsonProperty("parent_name")
    private String parentName;

    @JsonProperty("village_code")
    private String villageCode;

    @JsonProperty("village_name")
    private String villageName;

    @JsonProperty("status")
    private String status;

    @JsonProperty("notes")
    private String notes;

    @JsonProperty("approved_by")
    private String approvedBy;

    @JsonProperty("approved_at")
    private ZonedDateTime approvedAt;
}
