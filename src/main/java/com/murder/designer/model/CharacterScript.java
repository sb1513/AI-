package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 单个角色的个人剧本。
 */
public record CharacterScript(
    @JsonProperty("knownInfo") String knownInfo,
    @JsonProperty("secret") String secret,
    @JsonProperty("objectives") List<String> objectives,
    @JsonProperty("suggestedLines") List<String> suggestedLines,
    @JsonProperty("scriptText") String scriptText
) {}
