package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 主持人手册。
 */
public record HostManual(
    @JsonProperty("gameFlow") List<GamePhase> gameFlow,
    @JsonProperty("keyMoments") List<String> keyMoments,
    @JsonProperty("backupHints") List<String> backupHints,
    @JsonProperty("votingGuide") String votingGuide
) {}
