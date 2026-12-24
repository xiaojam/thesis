package id.go.kemenag.spn.workflow.impl;

import id.go.kemenag.spn.constant.ActivityIdConstant;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.constant.AuthConstant;
import id.go.kemenag.spn.workflow.MarriageActivities;
import id.go.kemenag.spn.workflow.MarriageWorkflow;
import id.go.kemenag.spn.workflow.MarriageWorkflowInput;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Queue;

public class MarriageWorkflowImpl implements MarriageWorkflow {

    private final MarriageActivities activities = Workflow.newActivityStub(
        MarriageActivities.class,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(2))
            .setRetryOptions(RetryOptions.newBuilder()
                .setMaximumAttempts(3)
                .build())
            .build()
    );

    private final Queue<String> approvalSignals = new ArrayDeque<>();
    private String currentStep = "INIT";

    @Override
    public void execute(MarriageWorkflowInput input) {
        activities.processMain(input.getApplicationId(), input.isCancelled());

        if (input.isCancelled()) {
            currentStep = "CANCELLED";
            activities.markCancelled(input.getApplicationId());
            return;
        }

        // Step 1: Village 1 Registrar (initial handler already set upon creation)
        if (!waitForApproval(ActivityIdConstant.ACTIVITY_VILLAGE_1_REGISTRAR)) {
            activities.markCancelled(input.getApplicationId());
            return;
        }

        // Step 2: Village 1 Headman
        assignHandler(input, AuthConstant.Role.HEADMAN, ApplicationConstant.WorkplaceType.VILLAGE, false);
        if (!waitForApproval(ActivityIdConstant.ACTIVITY_VILLAGE_1_HEADMAN)) {
            activities.markCancelled(input.getApplicationId());
            return;
        }

        // Step 3: Religious Affairs 1 (only if Muslim and different villages)
        if (input.isMuslim() && !input.isSameVillage()) {
            assignHandler(input, AuthConstant.Role.OFFICER, ApplicationConstant.WorkplaceType.OFFICE, false);
            if (!waitForApproval(ActivityIdConstant.ACTIVITY_RELIGIOUS_AFFAIRS_1_OFFICER)) {
                activities.markCancelled(input.getApplicationId());
                return;
            }

            assignHandler(input, AuthConstant.Role.APPROVER, ApplicationConstant.WorkplaceType.OFFICE, false);
            if (!waitForApproval(ActivityIdConstant.ACTIVITY_RELIGIOUS_AFFAIRS_1_APPROVER)) {
                activities.markCancelled(input.getApplicationId());
                return;
            }
        }

        // Step 4: Village 2 Registrar
        assignHandler(input, AuthConstant.Role.REGISTRAR, ApplicationConstant.WorkplaceType.VILLAGE, true);
        if (!waitForApproval(ActivityIdConstant.ACTIVITY_VILLAGE_2_REGISTRAR)) {
            activities.markCancelled(input.getApplicationId());
            return;
        }

        // Step 5: Village 2 Headman
        assignHandler(input, AuthConstant.Role.HEADMAN, ApplicationConstant.WorkplaceType.VILLAGE, true);
        if (!waitForApproval(ActivityIdConstant.ACTIVITY_VILLAGE_2_HEADMAN)) {
            activities.markCancelled(input.getApplicationId());
            return;
        }

        // Step 6: Religious Affairs 2 (only if Muslim)
        if (input.isMuslim()) {
            assignHandler(input, AuthConstant.Role.OFFICER, ApplicationConstant.WorkplaceType.OFFICE, true);
            if (!waitForApproval(ActivityIdConstant.ACTIVITY_RELIGIOUS_AFFAIRS_2_OFFICER)) {
                activities.markCancelled(input.getApplicationId());
                return;
            }

            assignHandler(input, AuthConstant.Role.APPROVER, ApplicationConstant.WorkplaceType.OFFICE, true);
            if (!waitForApproval(ActivityIdConstant.ACTIVITY_RELIGIOUS_AFFAIRS_2_APPROVER)) {
                activities.markCancelled(input.getApplicationId());
                return;
            }
        }

        currentStep = "DONE";
        activities.markDone(input.getApplicationId());
    }

    @Override
    public void submitApproval(String approvedStatus) {
        this.approvalSignals.add(approvedStatus);
    }

    @Override
    public String getCurrentStep() {
        return currentStep;
    }

    private void assignHandler(
        MarriageWorkflowInput input,
        AuthConstant.Role role,
        ApplicationConstant.WorkplaceType workplaceType,
        boolean secondProcess
    ) {
        activities.setHandler(
            input.getApplicationId(),
            role.name(),
            workplaceType.name(),
            secondProcess,
            input.getBrideDistrictCode(),
            input.getBrideSubDistrictCode(),
            input.getGroomDistrictCode(),
            input.getGroomSubDistrictCode()
        );
    }

    private boolean waitForApproval(String stepName) {
        currentStep = stepName;
        Workflow.await(() -> !approvalSignals.isEmpty());
        String status = approvalSignals.poll();
        return ApplicationConstant.ApprovedStatus.APPROVED.name().equalsIgnoreCase(status);
    }
}
