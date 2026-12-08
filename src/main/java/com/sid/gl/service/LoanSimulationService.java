package com.sid.gl.service;

import com.sid.gl.dto.LoanSimulationRequest;
import com.sid.gl.dto.LoanSimulationResponse;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoanSimulationService {

    private static final int MAX_SCENARIOS = 20;
    private static final int MAX_DURATION_MONTHS = 360;

    public LoanSimulationResponse simulate(LoanSimulationRequest request) {
        if (request == null || request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être supérieur à zéro");
        }
        BigDecimal annualRate = request.annualInterestRate() != null
                ? request.annualInterestRate()
                : BigDecimal.ZERO;
        if (annualRate.signum() < 0 || annualRate.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le taux annuel doit être compris entre 0 et 100 %");
        }
        if (request.durationsMonths() == null || request.durationsMonths().isEmpty()
                || request.durationsMonths().size() > MAX_SCENARIOS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fournissez entre 1 et 20 durées à simuler");
        }

        var scenarios = new ArrayList<LoanSimulationResponse.Scenario>();
        for (Integer months : request.durationsMonths()) {
            if (months == null || months < 1 || months > MAX_DURATION_MONTHS) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Chaque durée doit être comprise entre 1 et 360 mois"
                );
            }
            scenarios.add(calculate(request.amount(), annualRate, months));
        }
        return new LoanSimulationResponse(request.amount(), annualRate, scenarios);
    }

    private LoanSimulationResponse.Scenario calculate(BigDecimal principal, BigDecimal annualRate, int months) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(1200), MathContext.DECIMAL64);
        BigDecimal payment;
        if (monthlyRate.signum() == 0) {
            payment = principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(months, MathContext.DECIMAL64);
            payment = principal.multiply(monthlyRate).multiply(factor)
                    .divide(factor.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
        }
        BigDecimal totalRepayment = payment.multiply(BigDecimal.valueOf(months)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalInterest = totalRepayment.subtract(principal).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        return new LoanSimulationResponse.Scenario(months, payment, totalInterest, totalRepayment);
    }
}
