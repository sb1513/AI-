package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 结局分支。
 */
public record Ending(
    @JsonProperty("condition") String condition,
    @JsonProperty("narrative") String narrative
) {}
