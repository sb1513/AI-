package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 双模式对比实验报告，持久化到 data/comparisons/ 目录。
 */
public record ComparisonReport(
    @JsonProperty("id") String id,
    @JsonProperty("experimentName") String experimentName,
    @JsonProperty("timestamp") LocalDateTime timestamp,
    @JsonProperty("description") String description,
    @JsonProperty("request") GenerateRequest request,
    @JsonProperty("llmOnly") ModeMetrics llmOnly,
    @JsonProperty("llmSmallCoop") ModeMetrics llmSmallCoop,
    @JsonProperty("delta") ScenarioDelta delta,
    @JsonProperty("scenarios") List<ComparisonReport.ScenarioResult> scenarios,
    @JsonProperty("summary") ComparisonReport.ExperimentSummary summary
) {

    public record ModeMetrics(
        @JsonProperty double logicScore,
        @JsonProperty int totalIssues,
        @JsonProperty Map<String, Integer> issuesByType,
        @JsonProperty Map<String, Integer> issuesBySeverity,
        @JsonProperty int generationRounds,
        @JsonProperty String difficultyLevel,
        @JsonProperty int difficultyStars,
        @JsonProperty long elapsedMs
    ) {}

    public record ScenarioDelta(
        @JsonProperty double logicScoreDiff,
        @JsonProperty int issuesReduced,
        @JsonProperty long timeOverheadPercent
    ) {}

    public record ScenarioResult(
        @JsonProperty String scenarioName,
        @JsonProperty GenerateRequest request,
        @JsonProperty ModeMetrics llmOnly,
        @JsonProperty ModeMetrics llmSmallCoop,
        @JsonProperty ScenarioDelta delta
    ) {}

    public record ExperimentSummary(
        @JsonProperty double avgLogicScoreLLMOnly,
        @JsonProperty double avgLogicScoreLLMSmallCoop,
        @JsonProperty double avgIssuesLLMOnly,
        @JsonProperty double avgIssuesLLMSmallCoop,
        @JsonProperty double avgTimeLLMOnlyMs,
        @JsonProperty double avgTimeLLMSmallCoopMs,
        @JsonProperty Map<String, Long> difficultyDistLLMOnly,
        @JsonProperty Map<String, Long> difficultyDistLLMSmallCoop,
        @JsonProperty Map<String, Integer> issueTypeDistLLMOnly,
        @JsonProperty Map<String, Integer> issueTypeDistLLMSmallCoop
    ) {}
}