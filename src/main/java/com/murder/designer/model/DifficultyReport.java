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
    @JsonProperty("recommendedPlayers") String recommendedPlayers,
    @JsonProperty("targetDifficulty") DifficultyLevel targetDifficulty,
    @JsonProperty("targetDeviation") String targetDeviation
) {
    /** 兼容旧调用方的全参工厂（无目标难度时使用）。 */
    public DifficultyReport(DifficultyLevel level, int stars, Map<String, Double> dimensionScores, String recommendedPlayers) {
        this(level, stars, dimensionScores, recommendedPlayers, null, null);
    }
}
