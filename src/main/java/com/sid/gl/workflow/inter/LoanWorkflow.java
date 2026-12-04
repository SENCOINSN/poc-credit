package com.sid.gl.workflow.inter;

import com.sid.gl.dto.CreditWorkFlowInput;
import com.sid.gl.dto.CreditWorkflowResult;
import com.sid.gl.dto.ValidationSignal;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface LoanWorkflow {

    @WorkflowMethod
    CreditWorkflowResult startLoanWorkflow(CreditWorkFlowInput input);

    @SignalMethod
    void kycDecision(ValidationSignal signal);

    @SignalMethod
    void documentsCompleted(String applicationId);

    @SignalMethod
    void advisorOverride(ValidationSignal signal);

    @SignalMethod
    void managerDecision(ValidationSignal signal);

    @SignalMethod
    void contractSigned(String applicationId);
}
