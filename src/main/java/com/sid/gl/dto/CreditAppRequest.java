package com.sid.gl.dto;

import java.math.BigDecimal;

/**
 * Données métier nécessaires au démarrage du workflow et au scoring.
 */
public record CreditAppRequest(
        Long clientId,
        String clientEmail,
        String clientName,
        String kycEmail,
        String advisorEmail,
        String managerEmail,
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebt,
        Integer employmentSeniorityMonths,
        Integer age,
        boolean existingClient,
        boolean guarantor
) {
}
