package id.go.kemenag.spn.config;

import id.go.kemenag.spn.config.property.TemporalProperty;
import id.go.kemenag.spn.workflow.impl.MarriageActivitiesImpl;
import id.go.kemenag.spn.workflow.impl.MarriageWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class TemporalConfig {

    @Bean(destroyMethod = "shutdown")
    public WorkflowServiceStubs workflowServiceStubs(TemporalProperty temporalProperty) {
        return WorkflowServiceStubs.newServiceStubs(
            WorkflowServiceStubsOptions.newBuilder()
                .setTarget(temporalProperty.getTarget())
                .build()
        );
    }

    @Bean
    public WorkflowClient workflowClient(
        WorkflowServiceStubs workflowServiceStubs,
        TemporalProperty temporalProperty
    ) {
        return WorkflowClient.newInstance(
            workflowServiceStubs,
            WorkflowClientOptions.newBuilder()
                .setNamespace(temporalProperty.getNamespace())
                .build()
        );
    }

    @Bean
    @ConditionalOnProperty(name = "temporal.worker-enabled", havingValue = "true", matchIfMissing = true)
    public WorkerFactory workerFactory(
        WorkflowClient workflowClient,
        TemporalProperty temporalProperty,
        MarriageActivitiesImpl marriageActivities
    ) {
        WorkerFactory factory = WorkerFactory.newInstance(workflowClient);
        Worker worker = factory.newWorker(temporalProperty.getTaskQueue());
        worker.registerWorkflowImplementationTypes(MarriageWorkflowImpl.class);
        worker.registerActivitiesImplementations(marriageActivities);
        return factory;
    }

    @Bean
    @ConditionalOnProperty(name = "temporal.worker-enabled", havingValue = "true", matchIfMissing = true)
    public SmartLifecycle temporalWorkerLifecycle(WorkerFactory workerFactory) {
        return new SmartLifecycle() {
            private volatile boolean running = false;

            @Override
            public void start() {
                try {
                    workerFactory.start();
                    running = true;
                    log.info("Temporal WorkerFactory started successfully.");
                } catch (Exception e) {
                    log.warn("Could not start Temporal WorkerFactory: {}", e.getMessage());
                }
            }

            @Override
            public void stop() {
                workerFactory.shutdown();
                running = false;
                log.info("Temporal WorkerFactory shut down.");
            }

            @Override
            public boolean isRunning() {
                return running;
            }
        };
    }
}
