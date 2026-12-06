package com.sid.gl.dto;

import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.CreditType;
import com.sid.gl.entities.ScoringDecision;
import com.sid.gl.entities.ValidationLevel;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditApplicationSummaryResponse(
        Long id,
        String reference,
        Long clientId,
        String clientName,
        String clientEmail,
        CreditType creditType,
        BigDecimal amount,
        Integer durationMonths,
        BigDecimal interestRate,
        BigDecimal monthlyPayment,
        CreditStatus status,
        ValidationLevel currentValidationLevel,
        Integer score,
        ScoringDecision scoringDecision,
        String workflowId,
        LocalDateTime submittedAt,
        LocalDateTime createdAt,
        int documentsCount
) {
    public static CreditApplicationSummaryResponse from(CreditApplication app) {
        String clientName = app.getClient() != null
                ? (app.getClient().getFirstName() + " " + app.getClient().getLastName()).trim()
                : null;
        return new CreditApplicationSummaryResponse(
                app.getId(),
                app.getReference(),
                app.getClient() != null ? app.getClient().getId() : null,
                clientName,
                app.getClient() != null ? app.getClient().getEmail() : null,
                app.getCreditType(),
                app.getAmount(),
                app.getDurationMonths(),
                app.getInterestRate(),
                app.getMonthlyPayment(),
                app.getStatus(),
                app.getCurrentValidationLevel(),
                app.getScore(),
                app.getScoringDecision(),
                app.getWorkflowId(),
                app.getSubmittedAt(),
                app.getCreatedAt(),
                app.getDocuments() != null ? app.getDocuments().size() : 0
        );
    }
}
