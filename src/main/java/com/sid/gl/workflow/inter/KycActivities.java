package com.sid.gl.workflow.inter;

import com.sid.gl.dto.ValidationSignal;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface KycActivities {

    @ActivityMethod
    void notifyKycReview(String applicationId, String kycEmail);

    @ActivityMethod
    void recordKycDecision(ValidationSignal signal);

    @ActivityMethod
    void notifyClientAdditionalInfo(String applicationId, String clientEmail, String comment);
}
