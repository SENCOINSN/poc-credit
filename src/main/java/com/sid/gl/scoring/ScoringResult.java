package com.sid.gl.scoring;

import com.sid.gl.entities.ScoringDecision;
import java.util.List;
import java.util.Map;

public record ScoringResult(
        int score,
        ScoringDecision decision,
        List<String> triggeredRules,
        Map<String, Double> details
) {
}
