package com.sid.gl.service;

import com.sid.gl.dto.AdvisorScoreRequest;
import com.sid.gl.dto.AdvisorScoreResponse;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ScoringDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.scoring.ScoringEngine;
import com.sid.gl.scoring.ScoringInput;
import com.sid.gl.scoring.ScoringResult;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Calcul de score à l'initiative de l'Advisor (aide à la décision, pas de rejet auto).
 */
@Service
public class AdvisorScoringService {

    private final CreditApplicationLookup lookup;
    private final CreditApplicationRepository repository;
    private final ScoringEngine scoringEngine;

    public AdvisorScoringService(
            CreditApplicationLookup lookup,
            CreditApplicationRepository repository,
            ScoringEngine scoringEngine
    ) {
        this.lookup = lookup;
        this.repository = repository;
        this.scoringEngine = scoringEngine;
    }

    @Transactional
    public AdvisorScoreResponse calculate(String reference, AdvisorScoreRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Corps de requête requis");
        }
        if (request.monthlyIncome() == null || request.monthlyIncome().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "monthlyIncome requis (> 0)");
        }

        CreditApplication app = lookup.requireByReference(reference);
        assertAdvisorStep(app);

        ScoringInput input = new ScoringInput(
                request.monthlyIncome(),
                request.monthlyDebt() != null ? request.monthlyDebt() : BigDecimal.ZERO,
                app.getAmount(),
                app.getDurationMonths(),
                app.getInterestRate(),
                request.employmentSeniorityMonths() != null ? request.employmentSeniorityMonths() : 0,
                request.age() != null ? request.age() : 0,
                request.existingClient(),
                request.guarantor()
        );

        ScoringResult result = scoringEngine.calculate(input);
        app.setMonthlyPayment(input.monthlyPayment());

        // Persiste le score comme aide ; la décision métier reste MANUELLE (Advisor).
        app.setScore(result.score());
        app.setScoringDecision(ScoringDecision.MANUAL_REVIEW);
        app.setCurrentValidationLevel(ValidationLevel.ADVISOR);
        if (app.getStatus() != CreditStatus.ACCEPTED_KYC
                && app.getStatus() != CreditStatus.AWAITING_DECISION) {
            app.setStatus(CreditStatus.ACCEPTED_KYC);
        }
        repository.save(app);

        return new AdvisorScoreResponse(
                app.getReference(),
                result.score(),
                result.decision(),
                result.triggeredRules(),
                result.details()
        );
    }

    private void assertAdvisorStep(CreditApplication app) {
        ValidationLevel level = app.getCurrentValidationLevel();
        CreditStatus status = app.getStatus();
        boolean ok = level == ValidationLevel.ADVISOR
                || status == CreditStatus.ACCEPTED_KYC;
        if (!ok) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le scoring Advisor n'est disponible qu'au niveau ADVISOR (statut: "
                            + status + ", niveau: " + level + ")"
            );
        }
    }
}
