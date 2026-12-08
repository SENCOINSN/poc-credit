package com.sid.gl.dto;

import java.math.BigDecimal;
import java.util.List;

public record LoanSimulationRequest(
        BigDecimal amount,
        BigDecimal annualInterestRate,
        List<Integer> durationsMonths
) {
}
