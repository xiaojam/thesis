package id.go.kemenag.spn.dto.parentconsent;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ParentConsentApproveRequest {

    @JsonProperty("approve")
    @Builder.Default
    private boolean approve = true;

    @JsonProperty("notes")
    private String notes;
}
