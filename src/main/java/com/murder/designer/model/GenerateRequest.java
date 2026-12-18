package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 用户输入的需求参数。
 */
public record GenerateRequest(
    @JsonProperty("theme") String theme,
    @JsonProperty("playerCount") int playerCount,
    @JsonProperty("durationHours") int durationHours,
    @JsonProperty("era") String era,
    @JsonProperty("horrorLevel") int horrorLevel,
    @JsonProperty("extraRequirements") String extraRequirements,
    @JsonProperty("mode") GenerationMode mode,
    @JsonProperty("targetDifficulty") DifficultyLevel targetDifficulty
) {
    /** 向后兼容的 7 参数构造器（targetDifficulty 默认 null） */
    public GenerateRequest(String theme, int playerCount, int durationHours, String era,
                           int horrorLevel, String extraRequirements, GenerationMode mode) {
        this(theme, playerCount, durationHours, era, horrorLevel, extraRequirements, mode, null);
    }
}
