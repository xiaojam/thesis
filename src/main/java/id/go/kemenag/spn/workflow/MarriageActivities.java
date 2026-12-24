package id.go.kemenag.spn.workflow;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.UUID;

@ActivityInterface
public interface MarriageActivities {

    @ActivityMethod
    void processMain(UUID applicationId, boolean cancelled);

    @ActivityMethod
    void setHandler(
        UUID applicationId,
        String role,
        String workplaceType,
        boolean secondProcess,
        String brideDistrictCode,
        String brideSubDistrictCode,
        String groomDistrictCode,
        String groomSubDistrictCode
    );

    @ActivityMethod
    void markCancelled(UUID applicationId);

    @ActivityMethod
    void markDone(UUID applicationId);
}
