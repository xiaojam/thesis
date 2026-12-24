package id.go.kemenag.spn.workflow;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarriageWorkflowInput {

    private UUID applicationId;
    private boolean cancelled;
    private boolean isMuslim;
    private boolean isSameVillage;
    private String brideDistrictCode;
    private String brideSubDistrictCode;
    private String groomDistrictCode;
    private String groomSubDistrictCode;
}
