package com.sid.gl.service;

import com.sid.gl.dto.CreditAppRequest;
import com.sid.gl.dto.CreditWorkFlowInput;
import com.sid.gl.dto.StartWorkflowRequest;
import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.dto.WorkflowActionResponse;
import com.sid.gl.dto.WorkflowDecisionRequest;
import com.sid.gl.dto.WorkflowStatusResponse;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.security.ConnectedUser;
import com.sid.gl.security.ConnectedUserProvider;
import com.sid.gl.workflow.inter.LoanWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Service centralisant les interactions API ↔ Temporal pour le process crédit.
 * La clé API est la reference métier (ex. CR-2026-000001).
 */
@Service
public class LoanWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(LoanWorkflowService.class);

    private final WorkflowClient workflowClient;
    private final CreditApplicationRepository creditApplicationRepository;
    private final CreditApplicationLookup lookup;
    private final ConnectedUserProvider connectedUserProvider;
    private final String taskQueue;

    public LoanWorkflowService(
            WorkflowClient workflowClient,
            CreditApplicationRepository creditApplicationRepository,
            CreditApplicationLookup lookup,
            ConnectedUserProvider connectedUserProvider,
            @Value("${workflow.task-queue:LOAN_TASK_QUEUE}") String taskQueue
    ) {
        this.workflowClient = workflowClient;
        this.creditApplicationRepository = creditApplicationRepository;
        this.lookup = lookup;
        this.connectedUserProvider = connectedUserProvider;
        this.taskQueue = taskQueue;
    }

    @Transactional
    public WorkflowActionResponse startWorkflow(String reference, StartWorkflowRequest request) {
        CreditApplication application = lookup.requireByReference(reference);
        if (application.getWorkflowId() != null && !application.getWorkflowId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un workflow est déjà démarré pour cette demande: " + application.getWorkflowId()
            );
        }
        if (request == null || request.request() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CreditAppRequest requis");
        }

        String businessRef = application.getReference();
        String workflowId = "loan-" + businessRef;
        CreditAppRequest creditAppRequest = request.request();
        CreditWorkFlowInput input = new CreditWorkFlowInput(businessRef, creditAppRequest);

        LoanWorkflow stub = workflowClient.newWorkflowStub(
                LoanWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(taskQueue)
                        .setWorkflowId(workflowId)
                        .build()
        );

        WorkflowClient.start(stub::startLoanWorkflow, input);

        application.setWorkflowId(workflowId);
        creditApplicationRepository.save(application);

        log.info("Workflow démarré reference={} workflowId={}", businessRef, workflowId);
        return WorkflowActionResponse.of(
                businessRef,
                workflowId,
                "START",
                "Workflow Temporal démarré"
        );
    }

    public WorkflowActionResponse submitKycDecision(String reference, WorkflowDecisionRequest request) {
        String businessRef = resolveReference(reference);
        ValidationSignal signal = toSignal(businessRef, requireDecision(request), request.comment());
        workflowStub(businessRef).kycDecision(signal);
        return WorkflowActionResponse.of(businessRef, requireWorkflowId(businessRef), "KYC_DECISION",
                "Décision KYC signalée: " + signal.decision());
    }

    public WorkflowActionResponse completeDocuments(String reference) {
        String businessRef = resolveReference(reference);
        workflowStub(businessRef).documentsCompleted(businessRef);
        return WorkflowActionResponse.of(businessRef, requireWorkflowId(businessRef), "DOCUMENTS_COMPLETED",
                "Complément de dossier signalé");
    }

    public WorkflowActionResponse submitAdvisorDecision(String reference, WorkflowDecisionRequest request) {
        String businessRef = resolveReference(reference);
        ValidationDecision decision = requireDecision(request);
        if (decision != ValidationDecision.APPROVED && decision != ValidationDecision.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "L'Advisor doit APPROVED ou REJECTED"
            );
        }
        if (decision == ValidationDecision.REJECTED
                && (request.comment() == null || request.comment().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Motif de rejet obligatoire pour l'Advisor"
            );
        }
        CreditApplication application = lookup.requireByReference(businessRef);
        ValidationSignal signal = toSignal(
                businessRef,
                decision,
                request.comment(),
                application.getScore()
        );
        workflowStub(businessRef).advisorOverride(signal);
        return WorkflowActionResponse.of(businessRef, requireWorkflowId(businessRef), "ADVISOR_DECISION",
                "Décision advisor signalée: " + signal.decision());
    }

    public WorkflowActionResponse submitManagerDecision(String reference, WorkflowDecisionRequest request) {
        String businessRef = resolveReference(reference);
        ValidationSignal signal = toSignal(businessRef, requireDecision(request), request.comment());
        if (signal.decision() != ValidationDecision.APPROVED
                && signal.decision() != ValidationDecision.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le manager doit APPROVED ou REJECTED"
            );
        }
        workflowStub(businessRef).managerDecision(signal);
        return WorkflowActionResponse.of(businessRef, requireWorkflowId(businessRef), "MANAGER_DECISION",
                "Décision manager signalée: " + signal.decision());
    }

    public WorkflowActionResponse reject(String reference, WorkflowDecisionRequest request) {
        String businessRef = resolveReference(reference);
        CreditApplication application = lookup.requireByReference(businessRef);
        if (application.getCurrentValidationLevel() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucun niveau de validation actif");
        }
        String comment = request != null ? request.comment() : null;
        if (application.getCurrentValidationLevel() == com.sid.gl.entities.ValidationLevel.ADVISOR
                && (comment == null || comment.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Motif de rejet obligatoire pour l'Advisor"
            );
        }
        ValidationDecision decision = ValidationDecision.REJECTED;
        Integer score = application.getCurrentValidationLevel()
                == com.sid.gl.entities.ValidationLevel.ADVISOR
                ? application.getScore()
                : null;
        ValidationSignal signal = toSignal(businessRef, decision, comment, score);

        LoanWorkflow stub = workflowStub(businessRef);
        switch (application.getCurrentValidationLevel()) {
            case KYC -> stub.kycDecision(signal);
            case ADVISOR -> stub.advisorOverride(signal);
            case MANAGER -> stub.managerDecision(signal);
        }
        return WorkflowActionResponse.of(businessRef, application.getWorkflowId(), "REJECT",
                "Rejet signalé au niveau " + application.getCurrentValidationLevel());
    }

    public WorkflowActionResponse markContractSigned(String reference) {
        String businessRef = resolveReference(reference);
        workflowStub(businessRef).contractSigned(businessRef);
        return WorkflowActionResponse.of(businessRef, requireWorkflowId(businessRef), "CONTRACT_SIGNED",
                "Signature contrat signalée");
    }

    @Transactional(readOnly = true)
    public WorkflowStatusResponse getStatus(String reference) {
        CreditApplication application = lookup.requireByReference(reference);
        return new WorkflowStatusResponse(
                application.getReference(),
                application.getReference(),
                application.getWorkflowId(),
                application.getStatus(),
                application.getCurrentValidationLevel(),
                application.getScore(),
                application.getScoringDecision(),
                application.getRejectionReason()
        );
    }

    private LoanWorkflow workflowStub(String reference) {
        String workflowId = requireWorkflowId(reference);
        return workflowClient.newWorkflowStub(LoanWorkflow.class, workflowId);
    }

    private String requireWorkflowId(String reference) {
        CreditApplication application = lookup.requireByReference(reference);
        if (application.getWorkflowId() == null || application.getWorkflowId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Aucun workflow associé à la demande " + reference
            );
        }
        return application.getWorkflowId();
    }

    private String resolveReference(String reference) {
        return lookup.requireByReference(reference).getReference();
    }

    private ValidationDecision requireDecision(WorkflowDecisionRequest request) {
        if (request == null || request.decision() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "decision requise");
        }
        return request.decision();
    }

    private ValidationSignal toSignal(
            String reference,
            ValidationDecision decision,
            String comment
    ) {
        return toSignal(reference, decision, comment, null);
    }

    private ValidationSignal toSignal(
            String reference,
            ValidationDecision decision,
            String comment,
            Integer score
    ) {
        ConnectedUser user = connectedUserProvider.current().orElse(null);
        String userId = user != null ? user.subject() : "system";
        String userName = user != null ? user.traceLabel() : "system";
        return new ValidationSignal(reference, decision, userId, userName, comment, score);
    }
}
