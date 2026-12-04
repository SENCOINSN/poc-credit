package com.sid.gl.workflow.inter;

import com.sid.gl.dto.ValidationSignal;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

@ActivityInterface
public interface ScoringActivities {

    /** Notifie l'Advisor qu'une revue manuelle (scoring + décision) est requise. */
    @ActivityMethod
    void notifyAdvisorReview(String applicationId, String advisorEmail);

    /** Enregistre la décision humaine Advisor (accept / reject + motif). */
    @ActivityMethod
    void recordAdvisorDecision(ValidationSignal signal);
}
