package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 游戏流程阶段。
 */
public record GamePhase(
    @JsonProperty("phase") String phase,
    @JsonProperty("duration") String duration,
    @JsonProperty("instructions") String instructions
) {}
