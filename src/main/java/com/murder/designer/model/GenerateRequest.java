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
    @JsonProperty("mode") GenerationMode mode
) {}