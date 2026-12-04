package com.sid.gl.scoring;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Évalue des expressions simples paramétrables :
 * {@code field operator number} avec operators {@code > >= < <= ==}.
 */
public final class ConditionalRuleEvaluator {

    private static final Pattern EXPR = Pattern.compile(
            "([a-zA-Z]+)\\s*(>=|<=|>|<|==)\\s*([0-9]+(?:\\.[0-9]+)?)"
    );

    private ConditionalRuleEvaluator() {
    }

    public static boolean matches(ScoringProperties.Condition condition, ScoringInput input) {
        if (condition.getExpression() == null || condition.getExpression().isBlank()) {
            return false;
        }
        Matcher matcher = EXPR.matcher(condition.getExpression().trim());
        if (!matcher.matches()) {
            return false;
        }
        String field = matcher.group(1);
        String op = matcher.group(2);
        double expected = Double.parseDouble(matcher.group(3));
        Double actual = resolve(field, input);
        if (actual == null) {
            return false;
        }
        return switch (op) {
            case ">" -> actual > expected;
            case ">=" -> actual >= expected;
            case "<" -> actual < expected;
            case "<=" -> actual <= expected;
            case "==" -> Double.compare(actual, expected) == 0;
            default -> false;
        };
    }

    private static Double resolve(String field, ScoringInput input) {
        return switch (field.toLowerCase(Locale.ROOT)) {
            case "debttoincomeratio" -> input.debtToIncomeRatio();
            case "loantoincomeratio" -> input.loanToIncomeRatio();
            case "employmentsenioritymonths" ->
                    input.employmentSeniorityMonths() != null ? input.employmentSeniorityMonths().doubleValue() : null;
            case "age" -> input.age() != null ? input.age().doubleValue() : null;
            case "requestedamount" -> toDouble(input.requestedAmount());
            case "monthlyincome" -> toDouble(input.monthlyIncome());
            case "monthlydebt" -> toDouble(input.monthlyDebt());
            case "durationmonths" ->
                    input.durationMonths() != null ? input.durationMonths().doubleValue() : null;
            case "existingclient" -> input.existingClient() ? 1.0 : 0.0;
            case "guarantor" -> input.guarantor() ? 1.0 : 0.0;
            default -> null;
        };
    }

    private static Double toDouble(BigDecimal value) {
        return value != null ? value.doubleValue() : null;
    }
}
