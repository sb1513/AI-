package com.murder.designer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 时间线事件。
 */
public record TimelineEvent(
    @JsonProperty("time") String time,
    @JsonProperty("event") String event,
    @JsonProperty("involved") List<String> involved
) {}
