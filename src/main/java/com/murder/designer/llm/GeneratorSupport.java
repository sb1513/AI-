package com.murder.designer.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 生成器公共支撑：负责把大模型返回的 JSON 解析为领域对象，以及把对象序列化为可回填提示词的摘要文本。
 */
@Component
public class GeneratorSupport {

    private final ObjectMapper objectMapper;

    public GeneratorSupport(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 从 JSON 响应中解析指定字段的数组为 List&lt;T&gt;。
     */
    public <T> List<T> parseList(String json, String field, Class<T> elementType) {
        try {
            JsonNode node = objectMapper.readTree(json).get(field);
            if (node == null || !node.isArray()) {
                throw new IllegalArgumentException("字段 " + field + " 缺失或不是数组: " + json);
            }
            return objectMapper.readValue(node.toString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, elementType));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("解析 JSON 数组字段 " + field + " 失败", e);
        }
    }

    /**
     * 从 JSON 响应中解析指定字段为单个对象。
     */
    public <T> T parseValue(String json, String field, Class<T> type) {
        try {
            JsonNode node = objectMapper.readTree(json).get(field);
            if (node == null) {
                throw new IllegalArgumentException("字段 " + field + " 缺失: " + json);
            }
            return objectMapper.treeToValue(node, type);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("解析 JSON 字段 " + field + " 失败", e);
        }
    }

    /**
     * 从 JSON 响应中解析指定字段为 Map&lt;String, T&gt;（用于角色名 -> 个人剧本）。
     */
    public <T> Map<String, T> parseMap(String json, String field, Class<T> valueType) {
        try {
            JsonNode node = objectMapper.readTree(json).get(field);
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("字段 " + field + " 缺失或不是对象: " + json);
            }
            return objectMapper.readValue(node.toString(),
                objectMapper.getTypeFactory().constructMapType(Map.class, String.class, valueType));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("解析 JSON 对象字段 " + field + " 失败", e);
        }
    }

    /**
     * 把任意对象序列化为紧凑 JSON 摘要，用于回填提示词。
     */
    public String summarize(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return String.valueOf(obj);
        }
    }
}