package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 剧本角色。命名为 GameCharacter 以避免与 java.lang.Character 冲突。
 */
public record GameCharacter(
    @JsonProperty("id") String id,
    @JsonProperty("name") String name,
    @JsonProperty("age") int age,
    @JsonProperty("gender") String gender,
    @JsonProperty("occupation") String occupation,
    @JsonProperty("appearance") String appearance,
    @JsonProperty("personality") String personality,
    @JsonProperty("background") String background,
    @JsonProperty("secretMission") String secretMission,
    @JsonProperty("relations") List<Relation> relations,
    @JsonProperty("roleType") RoleType roleType
) {}