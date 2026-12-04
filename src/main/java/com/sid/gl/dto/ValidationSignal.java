package com.sid.gl.dto;

import com.sid.gl.entities.ValidationDecision;

/**
 * Signal Temporal porté par une décision humaine (KYC / advisor / manager).
 */
public record ValidationSignal(
        String applicationId,
        ValidationDecision decision,
        String validatorUserId,
        String validatorName,
        String comment,
        Integer score
) {
    public static ValidationSignal of(
            String applicationId,
            ValidationDecision decision,
            String validatorUserId,
            String validatorName,
            String comment
    ) {
        return new ValidationSignal(applicationId, decision, validatorUserId, validatorName, comment, null);
    }
}
