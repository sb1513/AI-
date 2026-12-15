package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * 难度评分报告。
 */
public record DifficultyReport(
    @JsonProperty("level") DifficultyLevel level,
    @JsonProperty("stars") int stars,
    @JsonProperty("dimensionScores") Map<String, Double> dimensionScores,
    @JsonProperty("recommendedPlayers") String recommendedPlayers
) {}
