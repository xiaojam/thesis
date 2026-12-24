package id.go.kemenag.spn.dto.application.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RafakScheduleRequest {

    @NotNull
    @JsonProperty("rafak_datetime")
    private ZonedDateTime rafakDatetime;

    @NotBlank
    @JsonProperty("rafak_location")
    private String rafakLocation;

    @JsonProperty("rafak_notes")
    private String rafakNotes;
}
