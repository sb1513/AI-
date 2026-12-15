package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 线索卡。
 */
public record ClueCard(
    @JsonProperty("id") String id,
    @JsonProperty("round") int round,
    @JsonProperty("type") ClueType type,
    @JsonProperty("location") String location,
    @JsonProperty("content") String content,
    @JsonProperty("isPublic") boolean isPublic,
    @JsonProperty("relatedCharacter") String relatedCharacter,
    @JsonProperty("hint") String hint
) {}
