package com.sid.gl.workflow.inter;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface SignatureActivities {

    @ActivityMethod
    void notifyClientForSignature(String applicationId, String clientEmail);

    @ActivityMethod
    void createContractDocSignature(String applicationId);

    @ActivityMethod
    void markContracted(String applicationId);
}
