package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

/**
 * 完整剧本包。
 */
public record ScriptPackage(
    @JsonProperty("meta") Meta meta,
    @JsonProperty("characters") List<GameCharacter> characters,
    @JsonProperty("victim") GameCharacter victim,
    @JsonProperty("murderer") GameCharacter murderer,
    @JsonProperty("timeline") List<TimelineEvent> timeline,
    @JsonProperty("truth") String truth,
    @JsonProperty("clueCards") List<ClueCard> clueCards,
    @JsonProperty("characterScripts") Map<String, CharacterScript> characterScripts,
    @JsonProperty("hostManual") HostManual hostManual,
    @JsonProperty("endings") List<Ending> endings,
    @JsonProperty("logicIssues") List<LogicIssue> logicIssues
) {}
