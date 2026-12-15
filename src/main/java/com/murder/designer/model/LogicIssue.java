package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 逻辑检测发现的问题。
 */
public record LogicIssue(
    @JsonProperty("type") IssueType type,
    @JsonProperty("severity") Severity severity,
    @JsonProperty("location") String location,
    @JsonProperty("description") String description,
    @JsonProperty("suggestion") String suggestion
) {}
