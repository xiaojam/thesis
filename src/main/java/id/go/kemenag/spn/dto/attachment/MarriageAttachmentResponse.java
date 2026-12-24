package id.go.kemenag.spn.dto.attachment;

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
public class MarriageAttachmentResponse {

    @JsonProperty("id")
    private UUID id;

    @JsonProperty("application_id")
    private UUID applicationId;

    @JsonProperty("category")
    private String category;

    @JsonProperty("file_name")
    private String fileName;

    @JsonProperty("content_type")
    private String contentType;

    @JsonProperty("file_size")
    private Long fileSize;

    @JsonProperty("created_at")
    private ZonedDateTime createdAt;
}
