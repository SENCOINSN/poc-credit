package com.sid.gl.dto;

import java.math.BigDecimal;

/**
 * Paramètres saisis par l'Advisor pour calculer le score (sans décision automatique).
 * Montant / durée sont lus depuis la CreditApplication.
 */
public record AdvisorScoreRequest(
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebt,
        Integer employmentSeniorityMonths,
        Integer age,
        boolean existingClient,
        boolean guarantor
) {
}
