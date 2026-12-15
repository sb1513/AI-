package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/**
 * 剧本包元信息。
 */
public record Meta(
    @JsonProperty("scriptId") String scriptId,
    @JsonProperty("title") String title,
    @JsonProperty("theme") String theme,
    @JsonProperty("era") String era,
    @JsonProperty("playerCount") int playerCount,
    @JsonProperty("durationHours") int durationHours,
    @JsonProperty("horrorLevel") int horrorLevel,
    @JsonProperty("difficulty") DifficultyReport difficulty,
    @JsonProperty("generatedAt") LocalDateTime generatedAt,
    @JsonProperty("mode") GenerationMode mode,
    @JsonProperty("logicScore") double logicScore,
    @JsonProperty("generationRounds") int generationRounds
) {}
