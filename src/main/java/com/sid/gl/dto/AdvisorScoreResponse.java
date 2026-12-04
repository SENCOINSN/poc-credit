package com.sid.gl.dto;

import com.sid.gl.entities.ScoringDecision;
import java.util.List;
import java.util.Map;

/**
 * Résultat du calcul Advisor : suggestion uniquement, jamais un rejet auto appliqué.
 */
public record AdvisorScoreResponse(
        String reference,
        int score,
        ScoringDecision suggestedDecision,
        List<String> triggeredRules,
        Map<String, Double> details
) {
}
