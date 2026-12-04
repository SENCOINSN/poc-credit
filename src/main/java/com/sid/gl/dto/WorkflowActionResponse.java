package com.sid.gl.dto;

public record WorkflowActionResponse(
        String applicationId,
        String workflowId,
        String action,
        String message
) {
    public static WorkflowActionResponse of(
            String applicationId,
            String workflowId,
            String action,
            String message
    ) {
        return new WorkflowActionResponse(applicationId, workflowId, action, message);
    }
}
