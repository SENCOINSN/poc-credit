package com.sid.gl.scoring;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scoring")
public class ScoringProperties {

    private int scaleMax = 1000;
    private Map<String, Double> weights = new HashMap<>();
    private Thresholds thresholds = new Thresholds();
    private List<Condition> conditions = new ArrayList<>();

    public int getScaleMax() {
        return scaleMax;
    }

    public void setScaleMax(int scaleMax) {
        this.scaleMax = scaleMax;
    }

    public Map<String, Double> getWeights() {
        return weights;
    }

    public void setWeights(Map<String, Double> weights) {
        this.weights = weights;
    }

    public Thresholds getThresholds() {
        return thresholds;
    }

    public void setThresholds(Thresholds thresholds) {
        this.thresholds = thresholds;
    }

    public List<Condition> getConditions() {
        return conditions;
    }

    public void setConditions(List<Condition> conditions) {
        this.conditions = conditions;
    }

    public static class Thresholds {
        private int autoRejectBelow = 400;
        private int autoApproveAbove = 700;

        public int getAutoRejectBelow() {
            return autoRejectBelow;
        }

        public void setAutoRejectBelow(int autoRejectBelow) {
            this.autoRejectBelow = autoRejectBelow;
        }

        public int getAutoApproveAbove() {
            return autoApproveAbove;
        }

        public void setAutoApproveAbove(int autoApproveAbove) {
            this.autoApproveAbove = autoApproveAbove;
        }
    }

    public static class Condition {
        private String code;
        /** Ex: debtToIncomeRatio > 0.45 | employmentSeniorityMonths < 6 | requestedAmount > 500000 */
        private String expression;
        private ScoringRuleEffect effect = ScoringRuleEffect.PENALTY;
        private int penalty;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getExpression() {
            return expression;
        }

        public void setExpression(String expression) {
            this.expression = expression;
        }

        public ScoringRuleEffect getEffect() {
            return effect;
        }

        public void setEffect(ScoringRuleEffect effect) {
            this.effect = effect;
        }

        public int getPenalty() {
            return penalty;
        }

        public void setPenalty(int penalty) {
            this.penalty = penalty;
        }
    }
}
