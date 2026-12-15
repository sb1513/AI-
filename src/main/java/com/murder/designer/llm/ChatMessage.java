package com.murder.designer.llm;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * OpenAI 兼容的 chat message。
 */
public record ChatMessage(
    @JsonProperty("role") String role,
    @JsonProperty("content") String content
) {
    public static ChatMessage system(String content) { return new ChatMessage("system", content); }
    public static ChatMessage user(String content)   { return new ChatMessage("user", content); }
    public static ChatMessage assistant(String content) { return new ChatMessage("assistant", content); }
}