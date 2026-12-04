package com.sid.gl.dto;

import com.sid.gl.entities.ValidationDecision;

/**
 * Corps HTTP pour une décision humaine sur le workflow.
 */
public record WorkflowDecisionRequest(
        ValidationDecision decision,
        String comment
) {
}
