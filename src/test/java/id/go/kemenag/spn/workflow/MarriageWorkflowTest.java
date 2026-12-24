package id.go.kemenag.spn.workflow;

import id.go.kemenag.spn.constant.ApplicationConstant;
import id.go.kemenag.spn.workflow.impl.MarriageWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MarriageWorkflowTest {

    private static final String TASK_QUEUE = "MARRIAGE_TEST_QUEUE";

    private TestWorkflowEnvironment testEnv;
    private WorkflowClient client;
    private MarriageActivities activitiesMock;

    public static class TestActivities implements MarriageActivities {
        private final MarriageActivities delegate;

        public TestActivities(MarriageActivities delegate) {
            this.delegate = delegate;
        }

        @Override
        public void processMain(UUID applicationId, boolean cancelled) {
            delegate.processMain(applicationId, cancelled);
        }

        @Override
        public void setHandler(
            UUID applicationId,
            String role,
            String workplaceType,
            boolean secondProcess,
            String brideDistrictCode,
            String brideSubDistrictCode,
            String groomDistrictCode,
            String groomSubDistrictCode
        ) {
            delegate.setHandler(
                applicationId,
                role,
                workplaceType,
                secondProcess,
                brideDistrictCode,
                brideSubDistrictCode,
                groomDistrictCode,
                groomSubDistrictCode
            );
        }

        @Override
        public void markCancelled(UUID applicationId) {
            delegate.markCancelled(applicationId);
        }

        @Override
        public void markDone(UUID applicationId) {
            delegate.markDone(applicationId);
        }
    }

    @BeforeEach
    void setUp() {
        testEnv = TestWorkflowEnvironment.newInstance();
        Worker worker = testEnv.newWorker(TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(MarriageWorkflowImpl.class);

        activitiesMock = Mockito.mock(MarriageActivities.class);
        worker.registerActivitiesImplementations(new TestActivities(activitiesMock));

        client = testEnv.getWorkflowClient();
        testEnv.start();
    }

    @AfterEach
    void tearDown() {
        testEnv.close();
    }

    @Test
    void testMuslimDifferentVillageFullApprovalFlow() {
        UUID appId = UUID.randomUUID();
        MarriageWorkflowInput input = MarriageWorkflowInput.builder()
            .applicationId(appId)
            .cancelled(false)
            .isMuslim(true)
            .isSameVillage(false)
            .brideDistrictCode("35.25.15")
            .brideSubDistrictCode("35.25.15.2013")
            .groomDistrictCode("35.07.09")
            .groomSubDistrictCode("35.07.09.2014")
            .build();

        MarriageWorkflow workflow = client.newWorkflowStub(
            MarriageWorkflow.class,
            WorkflowOptions.newBuilder()
                .setWorkflowId(appId.toString())
                .setTaskQueue(TASK_QUEUE)
                .build()
        );

        WorkflowClient.start(workflow::execute, input);

        for (int i = 0; i < 8; i++) {
            workflow.submitApproval(ApplicationConstant.ApprovedStatus.APPROVED.name());
        }

        client.newUntypedWorkflowStub(appId.toString()).getResult(Void.class);

        verify(activitiesMock).processMain(appId, false);
        verify(activitiesMock, times(7)).setHandler(
            eq(appId), anyString(), anyString(), anyBoolean(),
            anyString(), anyString(), anyString(), anyString()
        );
        verify(activitiesMock).markDone(appId);
        verify(activitiesMock, never()).markCancelled(appId);
    }

    @Test
    void testNonMuslimFlowSkipsReligiousAffairs() {
        UUID appId = UUID.randomUUID();
        MarriageWorkflowInput input = MarriageWorkflowInput.builder()
            .applicationId(appId)
            .cancelled(false)
            .isMuslim(false)
            .isSameVillage(false)
            .brideDistrictCode("35.25.15")
            .brideSubDistrictCode("35.25.15.2013")
            .groomDistrictCode("35.07.09")
            .groomSubDistrictCode("35.07.09.2014")
            .build();

        MarriageWorkflow workflow = client.newWorkflowStub(
            MarriageWorkflow.class,
            WorkflowOptions.newBuilder()
                .setWorkflowId(appId.toString())
                .setTaskQueue(TASK_QUEUE)
                .build()
        );

        WorkflowClient.start(workflow::execute, input);

        for (int i = 0; i < 4; i++) {
            workflow.submitApproval(ApplicationConstant.ApprovedStatus.APPROVED.name());
        }

        client.newUntypedWorkflowStub(appId.toString()).getResult(Void.class);

        verify(activitiesMock).processMain(appId, false);
        verify(activitiesMock, times(3)).setHandler(
            eq(appId), anyString(), anyString(), anyBoolean(),
            anyString(), anyString(), anyString(), anyString()
        );
        verify(activitiesMock).markDone(appId);
        verify(activitiesMock, never()).markCancelled(appId);
    }

    @Test
    void testCancelledAtHeadman() {
        UUID appId = UUID.randomUUID();
        MarriageWorkflowInput input = MarriageWorkflowInput.builder()
            .applicationId(appId)
            .cancelled(false)
            .isMuslim(true)
            .isSameVillage(true)
            .brideDistrictCode("35.25.15")
            .brideSubDistrictCode("35.25.15.2013")
            .groomDistrictCode("35.25.15")
            .groomSubDistrictCode("35.25.15.2010")
            .build();

        MarriageWorkflow workflow = client.newWorkflowStub(
            MarriageWorkflow.class,
            WorkflowOptions.newBuilder()
                .setWorkflowId(appId.toString())
                .setTaskQueue(TASK_QUEUE)
                .build()
        );

        WorkflowClient.start(workflow::execute, input);

        workflow.submitApproval(ApplicationConstant.ApprovedStatus.APPROVED.name());
        workflow.submitApproval(ApplicationConstant.ApprovedStatus.CANCELLED.name());

        client.newUntypedWorkflowStub(appId.toString()).getResult(Void.class);

        verify(activitiesMock).markCancelled(appId);
        verify(activitiesMock, never()).markDone(appId);
    }
}
