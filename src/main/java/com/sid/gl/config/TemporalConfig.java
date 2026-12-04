package com.sid.gl.config;

import com.sid.gl.workflow.impl.LoanWorkFlowImpl;
import com.sid.gl.workflow.impl.activities.CreditApplicationActivitiesImpl;
import com.sid.gl.workflow.impl.activities.DecisionActivitiesImpl;
import com.sid.gl.workflow.impl.activities.DisbursementActivitiesImpl;
import com.sid.gl.workflow.impl.activities.KycActivitiesImpl;
import com.sid.gl.workflow.impl.activities.NotificationActivitiesImpl;
import com.sid.gl.workflow.impl.activities.ScoringActivitiesImpl;
import com.sid.gl.workflow.impl.activities.SignatureActivitiesImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TemporalConfig {

    @Bean(destroyMethod = "shutdown")
    public WorkflowServiceStubs workflowServiceStubs(
            @Value("${temporal.target:127.0.0.1:7233}") String target) {
        return WorkflowServiceStubs.newServiceStubs(
                WorkflowServiceStubsOptions.newBuilder()
                        .setTarget(target)
                        .build());
    }

    @Bean
    public WorkflowClient workflowClient(
            WorkflowServiceStubs workflowServiceStubs,
            @Value("${temporal.namespace:default}") String namespace) {
        return WorkflowClient.newInstance(
                workflowServiceStubs,
                WorkflowClientOptions.newBuilder()
                        .setNamespace(namespace)
                        .build());
    }

    @Bean(destroyMethod = "shutdown")
    public WorkerFactory workerFactory(
            WorkflowClient workflowClient,
            @Value("${workflow.task-queue:LOAN_TASK_QUEUE}") String taskQueue,
            CreditApplicationActivitiesImpl creditApplicationActivities,
            KycActivitiesImpl kycActivities,
            ScoringActivitiesImpl scoringActivities,
            DecisionActivitiesImpl decisionActivities,
            SignatureActivitiesImpl signatureActivities,
            DisbursementActivitiesImpl disbursementActivities,
            NotificationActivitiesImpl notificationActivities
    ) {
        WorkerFactory factory = WorkerFactory.newInstance(workflowClient);
        Worker worker = factory.newWorker(taskQueue);

        worker.registerWorkflowImplementationTypes(LoanWorkFlowImpl.class);
        worker.registerActivitiesImplementations(
                creditApplicationActivities,
                kycActivities,
                scoringActivities,
                decisionActivities,
                signatureActivities,
                disbursementActivities,
                notificationActivities
        );

        factory.start();
        return factory;
    }
}
