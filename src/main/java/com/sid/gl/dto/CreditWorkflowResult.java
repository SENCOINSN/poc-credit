package com.sid.gl.dto;

import com.sid.gl.entities.CreditStatus;

public record CreditWorkflowResult(
        String applicationId,
        CreditStatus status,
        String reason,
        String message
) {

    public static CreditWorkflowResult approved(String applicationId) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.ACCEPTED,
                null,
                "Credit application approved successfully"
        );
    }

    public static CreditWorkflowResult released(String applicationId) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.RELEASED,
                null,
                "Funds disbursed — workflow completed"
        );
    }

    public static CreditWorkflowResult rejected(String applicationId, String reason) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.REJECTED,
                reason,
                "Credit application rejected"
        );
    }

    public static CreditWorkflowResult rejectedKyc(String applicationId, String reason) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.REJECTED_KYC,
                reason,
                "Credit application rejected at KYC"
        );
    }

    public static CreditWorkflowResult rejectedByScoring(String applicationId, String reason) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.REJECTED,
                reason,
                "Credit application rejected by scoring engine"
        );
    }

    public static CreditWorkflowResult pending(String applicationId) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.PENDING,
                null,
                "Credit application is pending"
        );
    }

    public static CreditWorkflowResult pendingAdditionalInfo(String applicationId) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.PENDING_ADDITIONAL_INFORMATION,
                null,
                "Credit application is pending additional information"
        );
    }

    public static CreditWorkflowResult cancelled(String applicationId, String reason) {
        return new CreditWorkflowResult(
                applicationId,
                CreditStatus.CANCELLED,
                reason,
                "Credit application cancelled"
        );
    }
}
