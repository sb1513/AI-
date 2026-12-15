package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 逻辑检测综合报告。
 */
public record LogicReport(
    @JsonProperty("issues") List<LogicIssue> issues,
    @JsonProperty("totalIssues") int totalIssues,
    @JsonProperty("critical") int critical,
    @JsonProperty("warnings") int warnings,
    @JsonProperty("info") int info,
    @JsonProperty("logicScore") double logicScore
) {}
