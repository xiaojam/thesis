package id.go.kemenag.spn.dto.marriage.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentApproveRequest {

    @Builder.Default
    @JsonProperty("approve")
    private boolean approve = true;

    @JsonProperty("notes")
    private String notes;
}
