package com.sid.gl.scoring;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record ScoringInput(
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebt,
        BigDecimal requestedAmount,
        Integer durationMonths,
        Integer employmentSeniorityMonths,
        Integer age,
        boolean existingClient,
        boolean guarantor
) {

    public double debtToIncomeRatio() {
        if (monthlyIncome == null || monthlyIncome.signum() <= 0) {
            return 1.0;
        }
        BigDecimal debt = monthlyDebt != null ? monthlyDebt : BigDecimal.ZERO;
        return debt.divide(monthlyIncome, 4, RoundingMode.HALF_UP).doubleValue();
    }

    public double loanToIncomeRatio() {
        if (monthlyIncome == null || monthlyIncome.signum() <= 0) {
            return 10.0;
        }
        BigDecimal amount = requestedAmount != null ? requestedAmount : BigDecimal.ZERO;
        BigDecimal annual = monthlyIncome.multiply(BigDecimal.valueOf(12));
        return amount.divide(annual, 4, RoundingMode.HALF_UP).doubleValue();
    }
}
