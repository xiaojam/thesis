package id.go.kemenag.spn.service.impl;

import id.go.kemenag.spn.config.property.TemporalProperty;
import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.entity.ApplicationHandler;
import id.go.kemenag.spn.entity.marriage.Marriage;
import id.go.kemenag.spn.exception.BusinessErrorException;
import id.go.kemenag.spn.service.WorkflowService;
import id.go.kemenag.spn.workflow.MarriageWorkflow;
import id.go.kemenag.spn.workflow.MarriageWorkflowInput;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
public class WorkflowServiceImpl implements WorkflowService {

    @Autowired
    private WorkflowClient workflowClient;

    @Autowired
    private TemporalProperty temporalProperty;

    @Override
    public UUID invokeMarriageProcess(boolean cancelled, Marriage marriage, boolean isMuslim) {
        var application = marriage.getApplication();
        var applicationId = application.getId();
        var bride = marriage.getBride();
        var groom = marriage.getGroom();

        MarriageWorkflowInput input = MarriageWorkflowInput.builder()
            .applicationId(applicationId)
            .cancelled(cancelled)
            .isMuslim(isMuslim)
            .isSameVillage(bride.getDistrictCode().equals(groom.getDistrictCode()))
            .brideDistrictCode(bride.getDistrictCode())
            .brideSubDistrictCode(bride.getSubDistrictCode())
            .groomDistrictCode(groom.getDistrictCode())
            .groomSubDistrictCode(groom.getSubDistrictCode())
            .build();

        WorkflowOptions options = WorkflowOptions.newBuilder()
            .setWorkflowId(applicationId.toString())
            .setTaskQueue(temporalProperty.getTaskQueue())
            .build();

        MarriageWorkflow workflow = workflowClient.newWorkflowStub(MarriageWorkflow.class, options);
        WorkflowClient.start(workflow::execute, input);

        log.info("Started Temporal MarriageWorkflow for applicationId={}", applicationId);
        return applicationId;
    }

    @Override
    public void completeUserTask(UUID processId, ApplicationConstant.ApprovedStatus approvedStatus, ApplicationHandler handler) {
        if (processId == null) {
            throw new BusinessErrorException(HttpStatus.NOT_FOUND, "Workflow processId is missing for application");
        }

        try {
            MarriageWorkflow workflow = workflowClient.newWorkflowStub(MarriageWorkflow.class, processId.toString());
            workflow.submitApproval(approvedStatus.name());
            log.info(
                "Sent approval signal {} to Temporal workflowId={} by handler={}",
                approvedStatus,
                processId,
                handler.getUsername()
            );
        } catch (Exception e) {
            log.error("Failed to signal Temporal workflowId={}: {}", processId, e.getMessage(), e);
            throw new BusinessErrorException(
                HttpStatus.NOT_FOUND,
                "Failed to signal workflow for applicationId=" + handler.getApplication().getId()
            );
        }
    }
}
