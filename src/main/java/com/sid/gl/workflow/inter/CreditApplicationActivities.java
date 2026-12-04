package com.sid.gl.workflow.inter;

import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationLevel;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface CreditApplicationActivities {

    @ActivityMethod
    void attachWorkflowId(String applicationId, String workflowId);

    @ActivityMethod
    void updateStatus(String applicationId, CreditStatus status, String rejectionReason);

    @ActivityMethod
    void setCurrentValidationLevel(String applicationId, ValidationLevel level);
}
