package id.go.kemenag.spn.dto.application.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TimelineStepResponse {

    @JsonProperty("role")
    private String role;

    @JsonProperty("workplace_code")
    private String workplaceCode;

    @JsonProperty("handler_username")
    private String handlerUsername;

    @JsonProperty("assigned_at")
    private ZonedDateTime assignedAt;

    @JsonProperty("completed")
    private boolean completed;
}
