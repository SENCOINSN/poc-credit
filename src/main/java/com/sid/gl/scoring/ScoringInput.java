package com.sid.gl.scoring;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public record ScoringInput(
        BigDecimal monthlyIncome,
        BigDecimal monthlyDebt,
        BigDecimal requestedAmount,
        Integer durationMonths,
        BigDecimal annualInterestRate,
        Integer employmentSeniorityMonths,
        Integer age,
        boolean existingClient,
        boolean guarantor
) {

    public double debtToIncomeRatio() {
        if (monthlyIncome == null || monthlyIncome.signum() <= 0) {
            return 1.0;
        }
        return totalMonthlyDebt().divide(monthlyIncome, 4, RoundingMode.HALF_UP).doubleValue();
    }

    public BigDecimal monthlyPayment() {
        if (requestedAmount == null || requestedAmount.signum() <= 0
                || durationMonths == null || durationMonths <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal annualRate = annualInterestRate != null ? annualInterestRate : BigDecimal.ZERO;
        if (annualRate.signum() <= 0) {
            return requestedAmount.divide(BigDecimal.valueOf(durationMonths), 2, RoundingMode.HALF_UP);
        }
        BigDecimal monthlyRate = annualRate
                .divide(BigDecimal.valueOf(1200), MathContext.DECIMAL64);
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(durationMonths, MathContext.DECIMAL64);
        return requestedAmount.multiply(monthlyRate).multiply(factor)
                .divide(factor.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalMonthlyDebt() {
        BigDecimal existingDebt = monthlyDebt != null ? monthlyDebt : BigDecimal.ZERO;
        return existingDebt.add(monthlyPayment());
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
