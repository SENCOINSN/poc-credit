package com.sid.gl.scoring;

import com.sid.gl.entities.ScoringDecision;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Moteur de scoring bancaire générique :
 * score = Σ(weight × normalize(input)) − pénalités, puis seuils / forçages.
 */
@Service
public class WeightedScoringEngine implements ScoringEngine {

    private final ScoringProperties properties;

    public WeightedScoringEngine(ScoringProperties properties) {
        this.properties = properties;
    }

    @Override
    public ScoringResult calculate(ScoringInput input) {
        List<String> triggered = new ArrayList<>();
        Map<String, Double> details = new LinkedHashMap<>();

        details.put("debtToIncomeRatio", input.debtToIncomeRatio());
        details.put("loanToIncomeRatio", input.loanToIncomeRatio());
        details.put("monthlyPayment", input.monthlyPayment().doubleValue());
        details.put("totalMonthlyDebt", input.totalMonthlyDebt().doubleValue());

        // 1) Conditions REJECT bloquantes
        for (ScoringProperties.Condition condition : properties.getConditions()) {
            if (condition.getEffect() == ScoringRuleEffect.REJECT
                    && ConditionalRuleEvaluator.matches(condition, input)) {
                triggered.add(condition.getCode());
                return new ScoringResult(0, ScoringDecision.REJECTED, triggered, details);
            }
        }

        // 2) Formule pondérée
        double weighted = 0.0;
        double totalWeight = 0.0;

        weighted += contribute("debt-to-income", invertNormalize(input.debtToIncomeRatio(), 0.1, 0.6), details);
        totalWeight += weightOf("debt-to-income");

        weighted += contribute("loan-to-income", invertNormalize(input.loanToIncomeRatio(), 0.5, 5.0), details);
        totalWeight += weightOf("loan-to-income");

        weighted += contribute(
                "employment-seniority",
                normalize(nullSafe(input.employmentSeniorityMonths()), 0, 60),
                details
        );
        totalWeight += weightOf("employment-seniority");

        weighted += contribute("existing-client", input.existingClient() ? 1.0 : 0.0, details);
        totalWeight += weightOf("existing-client");

        weighted += contribute("guarantor", input.guarantor() ? 1.0 : 0.0, details);
        totalWeight += weightOf("guarantor");

        double normalized = totalWeight > 0 ? weighted / totalWeight : 0.0;
        int score = (int) Math.round(normalized * properties.getScaleMax());

        // 3) Pénalités
        boolean forceManual = false;
        for (ScoringProperties.Condition condition : properties.getConditions()) {
            if (!ConditionalRuleEvaluator.matches(condition, input)) {
                continue;
            }
            triggered.add(condition.getCode());
            if (condition.getEffect() == ScoringRuleEffect.PENALTY) {
                score -= condition.getPenalty();
            } else if (condition.getEffect() == ScoringRuleEffect.FORCE_MANUAL_REVIEW) {
                forceManual = true;
            }
        }
        score = Math.max(0, Math.min(properties.getScaleMax(), score));
        details.put("finalScore", (double) score);

        // 4) Décision
        ScoringDecision decision;
        if (forceManual) {
            decision = ScoringDecision.MANUAL_REVIEW;
        } else if (score < properties.getThresholds().getAutoRejectBelow()) {
            decision = ScoringDecision.REJECTED;
        } else if (score > properties.getThresholds().getAutoApproveAbove()) {
            decision = ScoringDecision.APPROVED;
        } else {
            decision = ScoringDecision.MANUAL_REVIEW;
        }

        return new ScoringResult(score, decision, List.copyOf(triggered), Map.copyOf(details));
    }

    private double contribute(String key, double normalizedValue, Map<String, Double> details) {
        double weight = weightOf(key);
        double contribution = weight * clamp01(normalizedValue);
        details.put(key, contribution);
        return contribution;
    }

    private double weightOf(String key) {
        return properties.getWeights().getOrDefault(key, 0.0);
    }

    private static double normalize(double value, double min, double max) {
        if (max <= min) {
            return 0.0;
        }
        return clamp01((value - min) / (max - min));
    }

    /** Plus le ratio est bas, meilleur est le score. */
    private static double invertNormalize(double value, double best, double worst) {
        if (value <= best) {
            return 1.0;
        }
        if (value >= worst) {
            return 0.0;
        }
        return clamp01(1.0 - ((value - best) / (worst - best)));
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static double nullSafe(Integer value) {
        return value != null ? value : 0;
    }
}
