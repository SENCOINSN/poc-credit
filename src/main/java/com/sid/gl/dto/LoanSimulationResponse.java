package com.sid.gl.dto;

import java.math.BigDecimal;
import java.util.List;

public record LoanSimulationResponse(
        BigDecimal amount,
        BigDecimal annualInterestRate,
        List<Scenario> scenarios
) {
    public record Scenario(
            int months,
            BigDecimal monthlyPayment,
            BigDecimal totalInterest,
            BigDecimal totalRepayment
    ) {
    }
}
