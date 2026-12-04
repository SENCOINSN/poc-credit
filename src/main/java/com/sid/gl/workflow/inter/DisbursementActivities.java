package com.sid.gl.workflow.inter;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface DisbursementActivities {

    @ActivityMethod
    void notifyAndDisburseFunds(String applicationId, String clientEmail);

    @ActivityMethod
    void markReleased(String applicationId);
}
