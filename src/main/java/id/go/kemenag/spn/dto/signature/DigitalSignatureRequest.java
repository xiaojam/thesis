package id.go.kemenag.spn.dto.signature;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DigitalSignatureRequest {

    @JsonProperty("signer_name")
    private String signerName;

    @JsonProperty("signer_identifier")
    private String signerIdentifier;

    @JsonProperty("signature_data")
    private String signatureData;

    @JsonProperty("consent_text")
    private String consentText;
}
