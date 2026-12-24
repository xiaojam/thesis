package id.go.kemenag.spn.dto.preserve;

import com.fasterxml.jackson.annotation.JsonProperty;
import id.go.kemenag.spn.constant.ApplicationConstant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreserveApproveRequest {

    @JsonProperty("process_mode")
    private ApplicationConstant.ProcessMode processMode;

    @JsonProperty("approve")
    @Builder.Default
    private boolean approve = true;
}
