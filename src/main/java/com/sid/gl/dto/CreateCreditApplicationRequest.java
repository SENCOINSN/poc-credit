package com.sid.gl.dto;

import com.sid.gl.entities.CreditType;
import java.math.BigDecimal;

/**
 * Corps HTTP pour créer une demande (brouillon ou soumission).
 * Identification client par email. La reference est générée côté serveur.
 */
public record CreateCreditApplicationRequest(
        String clientEmail,
        CreditType creditType,
        BigDecimal amount,
        Integer durationMonths,
        String purpose,
        BigDecimal interestRate,
        /** Champs optionnels pour le scoring / notifications workflow. */
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebt,
        Integer employmentSeniorityMonths,
        Integer age,
        Boolean existingClient,
        Boolean guarantor,
        String kycEmail,
        String advisorEmail,
        String managerEmail
) {
}
