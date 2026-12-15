package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 两个角色之间的关系。
 */
public record Relation(
    @JsonProperty("target") String target,
    @JsonProperty("relation") String relation,
    @JsonProperty("detail") String detail
) {}
