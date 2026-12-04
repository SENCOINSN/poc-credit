package com.sid.gl.dto;

import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ScoringDecision;
import com.sid.gl.entities.ValidationLevel;

public record WorkflowStatusResponse(
        String applicationId,
        String reference,
        String workflowId,
        CreditStatus status,
        ValidationLevel currentValidationLevel,
        Integer score,
        ScoringDecision scoringDecision,
        String rejectionReason
) {
}
