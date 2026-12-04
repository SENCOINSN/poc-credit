package com.sid.gl.dto;

/**
 * Corps HTTP pour démarrer le workflow Temporal d'une demande.
 */
public record StartWorkflowRequest(
        CreditAppRequest request
) {
}
