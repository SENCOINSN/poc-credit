package com.sid.gl.workflow.inter;

import com.sid.gl.dto.ValidationSignal;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface DecisionActivities {

    @ActivityMethod
    void notifyManagerDecision(String applicationId, String managerEmail);

    @ActivityMethod
    void recordManagerDecision(ValidationSignal signal);
}
