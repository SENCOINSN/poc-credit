package com.sid.gl.workflow.impl;

import com.sid.gl.dto.CreditAppRequest;
import com.sid.gl.dto.CreditWorkFlowInput;
import com.sid.gl.dto.CreditWorkflowResult;
import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.workflow.inter.CreditApplicationActivities;
import com.sid.gl.workflow.inter.DecisionActivities;
import com.sid.gl.workflow.inter.DisbursementActivities;
import com.sid.gl.workflow.inter.KycActivities;
import com.sid.gl.workflow.inter.LoanWorkflow;
import com.sid.gl.workflow.inter.ScoringActivities;
import com.sid.gl.workflow.inter.SignatureActivities;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import java.time.Duration;

public class LoanWorkFlowImpl implements LoanWorkflow {

    private static final Duration HUMAN_TIMEOUT = Duration.ofDays(7);

    private final CreditApplicationActivities creditActivities;
    private final KycActivities kycActivities;
    private final ScoringActivities scoringActivities;
    private final DecisionActivities decisionActivities;
    private final SignatureActivities signatureActivities;
    private final DisbursementActivities disbursementActivities;

    private ValidationSignal kycSignal;
    private boolean documentsCompleted;
    private ValidationSignal advisorOverrideSignal;
    private ValidationSignal managerSignal;
    private boolean contractSigned;

    public LoanWorkFlowImpl() {
        ActivityOptions options = ActivityOptions.newBuilder()
                .setStartToCloseTimeout(Duration.ofMinutes(2))
                .setRetryOptions(RetryOptions.newBuilder()
                        .setMaximumAttempts(3)
                        .build())
                .build();

        this.creditActivities = Workflow.newActivityStub(CreditApplicationActivities.class, options);
        this.kycActivities = Workflow.newActivityStub(KycActivities.class, options);
        this.scoringActivities = Workflow.newActivityStub(ScoringActivities.class, options);
        this.decisionActivities = Workflow.newActivityStub(DecisionActivities.class, options);
        this.signatureActivities = Workflow.newActivityStub(SignatureActivities.class, options);
        this.disbursementActivities = Workflow.newActivityStub(DisbursementActivities.class, options);
    }

    @Override
    public CreditWorkflowResult startLoanWorkflow(CreditWorkFlowInput input) {
        String applicationId = input.applicationId();
        CreditAppRequest request = input.request();

        creditActivities.attachWorkflowId(applicationId, Workflow.getInfo().getWorkflowId());
        creditActivities.updateStatus(applicationId, CreditStatus.PENDING_KYC, null);

        // --- KYC ---
        while (true) {
            creditActivities.setCurrentValidationLevel(applicationId, ValidationLevel.KYC);
            creditActivities.updateStatus(applicationId, CreditStatus.PENDING_KYC, null);
            kycActivities.notifyKycReview(applicationId, request.kycEmail());

            kycSignal = null;
            boolean received = Workflow.await(HUMAN_TIMEOUT, () -> kycSignal != null);
            if (!received) {
                creditActivities.updateStatus(applicationId, CreditStatus.CANCELLED, "Timeout KYC");
                return CreditWorkflowResult.cancelled(applicationId, "Timeout KYC");
            }

            kycActivities.recordKycDecision(kycSignal);

            if (kycSignal.decision() == ValidationDecision.REJECTED) {
                return CreditWorkflowResult.rejectedKyc(applicationId, kycSignal.comment());
            }

            if (kycSignal.decision() == ValidationDecision.REQUEST_INFO) {
                kycActivities.notifyClientAdditionalInfo(
                        applicationId,
                        request.clientEmail(),
                        kycSignal.comment()
                );
                documentsCompleted = false;
                boolean docsOk = Workflow.await(HUMAN_TIMEOUT, () -> documentsCompleted);
                if (!docsOk) {
                    creditActivities.updateStatus(applicationId, CreditStatus.CANCELLED, "Timeout complément dossier");
                    return CreditWorkflowResult.cancelled(applicationId, "Timeout complément dossier");
                }
                continue;
            }

            if (kycSignal.decision() == ValidationDecision.APPROVED) {
                break;
            }
        }

        // --- Advisor : scoring manuel + décision humaine (pas de rejet auto) ---
        creditActivities.setCurrentValidationLevel(applicationId, ValidationLevel.ADVISOR);
        creditActivities.updateStatus(applicationId, CreditStatus.ACCEPTED_KYC, null);
        scoringActivities.notifyAdvisorReview(applicationId, request.advisorEmail());

        advisorOverrideSignal = null;
        boolean advisorOk = Workflow.await(HUMAN_TIMEOUT, () -> advisorOverrideSignal != null);
        if (!advisorOk) {
            creditActivities.updateStatus(applicationId, CreditStatus.CANCELLED, "Timeout décision Advisor");
            return CreditWorkflowResult.cancelled(applicationId, "Timeout décision Advisor");
        }

        scoringActivities.recordAdvisorDecision(advisorOverrideSignal);
        if (advisorOverrideSignal.decision() == ValidationDecision.REJECTED) {
            return CreditWorkflowResult.rejectedByScoring(
                    applicationId,
                    advisorOverrideSignal.comment()
            );
        }

        // --- Manager ---
        creditActivities.updateStatus(applicationId, CreditStatus.AWAITING_DECISION, null);
        creditActivities.setCurrentValidationLevel(applicationId, ValidationLevel.MANAGER);
        decisionActivities.notifyManagerDecision(applicationId, request.managerEmail());

        managerSignal = null;
        boolean managerOk = Workflow.await(HUMAN_TIMEOUT, () -> managerSignal != null);
        if (!managerOk) {
            creditActivities.updateStatus(applicationId, CreditStatus.CANCELLED, "Timeout décision manager");
            return CreditWorkflowResult.cancelled(applicationId, "Timeout décision manager");
        }

        decisionActivities.recordManagerDecision(managerSignal);
        if (managerSignal.decision() == ValidationDecision.REJECTED) {
            return CreditWorkflowResult.rejected(applicationId, managerSignal.comment());
        }

        // --- Signature ---
        signatureActivities.notifyClientForSignature(applicationId, request.clientEmail());
        signatureActivities.createContractDocSignature(applicationId);

        contractSigned = false;
        boolean signed = Workflow.await(HUMAN_TIMEOUT, () -> contractSigned);
        if (!signed) {
            creditActivities.updateStatus(applicationId, CreditStatus.CANCELLED, "Timeout signature contrat");
            return CreditWorkflowResult.cancelled(applicationId, "Timeout signature contrat");
        }
        signatureActivities.markContracted(applicationId);

        // --- Déblocage ---
        disbursementActivities.notifyAndDisburseFunds(applicationId, request.clientEmail());
        disbursementActivities.markReleased(applicationId);

        return CreditWorkflowResult.released(applicationId);
    }

    @Override
    public void kycDecision(ValidationSignal signal) {
        this.kycSignal = signal;
    }

    @Override
    public void documentsCompleted(String applicationId) {
        this.documentsCompleted = true;
    }

    @Override
    public void advisorOverride(ValidationSignal signal) {
        this.advisorOverrideSignal = signal;
    }

    @Override
    public void managerDecision(ValidationSignal signal) {
        this.managerSignal = signal;
    }

    @Override
    public void contractSigned(String applicationId) {
        this.contractSigned = true;
    }
}
