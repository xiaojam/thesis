package id.go.kemenag.spn.workflow;

import io.temporal.workflow.QueryMethod;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface MarriageWorkflow {

    @WorkflowMethod
    void execute(MarriageWorkflowInput input);

    @SignalMethod
    void submitApproval(String approvedStatus);

    @QueryMethod
    String getCurrentStep();
}
