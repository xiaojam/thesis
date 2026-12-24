package id.go.kemenag.spn.dto.signature;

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
public class DigitalSignatureResponse {

    @JsonProperty("id")
    private UUID id;

    @JsonProperty("application_id")
    private UUID applicationId;

    @JsonProperty("signer_name")
    private String signerName;

    @JsonProperty("signer_role")
    private String signerRole;

    @JsonProperty("signer_identifier")
    private String signerIdentifier;

    @JsonProperty("signature_data")
    private String signatureData;

    @JsonProperty("consent_text")
    private String consentText;

    @JsonProperty("signed_at")
    private ZonedDateTime signedAt;

    @JsonProperty("role_label")
    private String roleLabel;

    @JsonProperty("signature_type")
    private String signatureType;

    @JsonProperty("signed_at_formatted")
    private String signedAtFormatted;
}
