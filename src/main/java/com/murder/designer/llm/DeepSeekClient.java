package com.murder.designer.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.murder.designer.config.DeepSeekProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek Chat API 客户端。
 * <p>
 * 使用 OpenAI 兼容接口，通过 Spring RestClient 调用。
 * 内置指数退避自动重试。支持普通文本对话和 JSON 结构化输出。
 * </p>
 */
@Service
public class DeepSeekClient {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekClient.class);

    private final RestClient restClient;
    private final DeepSeekProperties props;
    private final ObjectMapper objectMapper;

    public DeepSeekClient(RestClient restClient, DeepSeekProperties props, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.props = props;
        this.objectMapper = objectMapper;
    }

    /**
     * 发送聊天请求，返回大模型文本响应。
     *
     * @param messages    对话消息列表
     * @param temperature 采样温度
     * @return 大模型响应文本
     */
    public String chat(List<ChatMessage> messages, double temperature) {
        return chatInternal(messages, temperature, false);
    }

    /**
     * 发送聊天请求并要求 JSON 结构化输出，返回原始 JSON 字符串。
     *
     * @param messages    对话消息列表
     * @param temperature 采样温度
     * @return 大模型返回的 JSON 字符串（自动去除 markdown 代码块标记）
     */
    public String chatForJson(List<ChatMessage> messages, double temperature) {
        return chatInternal(messages, temperature, true);
    }

    /**
     * 发送聊天请求并要求 JSON 结构化输出，直接反序列化为目标类型。
     *
     * @param messages     对话消息列表
     * @param temperature  采样温度
     * @param responseType 目标 Java 类型
     * @param <T>          目标类型
     * @return 反序列化后的 Java 对象
     */
    public <T> T chatStructured(List<ChatMessage> messages, double temperature, Class<T> responseType) {
        String json = chatForJson(messages, temperature);
        try {
            return objectMapper.readValue(json, responseType);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse LLM response as {}: raw={}", responseType.getSimpleName(), json, e);
            throw new RuntimeException("大模型返回的结构化 JSON 解析失败，请重试", e);
        }
    }

    // ───────────────── 内部实现 ─────────────────

    private String chatInternal(List<ChatMessage> messages, double temperature, boolean jsonMode) {
        Map<String, Object> body = buildRequestBody(messages, temperature, jsonMode);
        Exception lastEx = null;

        for (int attempt = 1; attempt <= props.getMaxRetries(); attempt++) {
            try {
                String response = restClient.post()
                    .uri("/chat/completions")
                    .body(body)
                    .retrieve()
                    .body(String.class);
                return extractContent(response);
            } catch (RestClientException e) {
                lastEx = e;
                log.warn("DeepSeek API 调用失败（第 {}/{} 次）: {}", attempt, props.getMaxRetries(), e.getMessage());
                if (attempt < props.getMaxRetries()) {
                    sleep((1L << (attempt - 1)) * 1000L); // 1s, 2s, 4s 指数退避
                }
            }
        }

        throw new RuntimeException("DeepSeek API 调用失败，已重试 " + props.getMaxRetries() + " 次", lastEx);
    }

    private Map<String, Object> buildRequestBody(List<ChatMessage> messages, double temperature, boolean jsonMode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getModel());
        body.put("messages", messages);
        body.put("temperature", temperature > 0 ? temperature : props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        // 关闭推理（免费推理模型默认开启 thinking，会耗尽 max_tokens 导致 content 为空）
        body.put("reasoning", Map.of("enabled", false));
        if (jsonMode && props.isJsonMode()) {
            body.put("response_format", Map.of("type", "json_object"));
        }
        return body;
    }

    private String extractContent(String responseJson) {
        try {
            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.isEmpty()) {
                throw new RuntimeException("API 响应中无 choices 字段");
            }
            JsonNode choice0 = choices.get(0);
            JsonNode message = choice0.get("message");
            String finishReason = choice0.has("finish_reason") ? choice0.get("finish_reason").asText() : null;

            String content = null;
            if (message != null && message.has("content") && !message.get("content").isNull()) {
                content = message.get("content").asText();
            }
            // 部分 reasoning 模型把答案放在 reasoning/reasoning_content 字段，content 为 null
            if ((content == null || content.isBlank()) && message != null) {
                for (String key : new String[]{"reasoning", "reasoning_content"}) {
                    JsonNode r = message.get(key);
                    if (r != null && !r.isNull() && !r.asText().isBlank()) {
                        content = r.asText();
                        break;
                    }
                }
            }
            if (content == null || content.isBlank()) {
                log.warn("模型返回 content 为空，完整响应: {}", responseJson);
                throw new RuntimeException("模型未返回有效内容（content 为空），可能是推理模型未开启正文输出");
            }
            // 去掉可能包裹的 markdown 代码块标记 ```json ... ```
            content = content.trim();
            content = stripMarkdownFence(content);
            // 如果返回的不是纯 JSON（有些免费模型会先解释再输出 JSON），提取 JSON 片段
            if (!content.startsWith("{") && !content.startsWith("[")) {
                content = extractJsonBlock(content);
            }
            // 验证 JSON 合法性；如果被截断（finish_reason=length），尝试修复
            try {
                objectMapper.readTree(content);
            } catch (JsonProcessingException parseEx) {
                if ("length".equals(finishReason)) {
                    log.warn("模型输出因 max_tokens 限制被截断，尝试修复 JSON");
                    content = repairTruncatedJson(content);
                    objectMapper.readTree(content); // 验证修复结果
                } else {
                    throw parseEx;
                }
            }
            return content;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("API 响应 JSON 解析失败: " + responseJson, e);
        }
    }

    /**
     * 去掉 markdown 代码块标记。
     */
    private String stripMarkdownFence(String s) {
        if (s.startsWith("```")) {
            s = s.replaceFirst("```(?:json)?\\r?\\n?", "");
            s = s.replaceFirst("\\r?\\n?```$", "");
        }
        return s.trim();
    }

    /**
     * 从混合文本（解释 + JSON）中提取首个 JSON 对象或数组片段。
     * 免费模型有时不遵守"只输出 JSON"的要求，会在前面加上解释文字。
     */
    private String extractJsonBlock(String text) {
        // 先尝试找 ```json ... ``` 包裹的代码块
        int fenceStart = text.indexOf("```json");
        if (fenceStart >= 0) {
            int blockStart = text.indexOf('\n', fenceStart);
            int blockEnd = text.indexOf("\n```", blockStart > 0 ? blockStart : fenceStart);
            if (blockStart > 0 && blockEnd > blockStart) {
                return text.substring(blockStart + 1, blockEnd).trim();
            }
        }
        // 找 ``` ... ```（无语言标识）
        int altFence = text.indexOf("```");
        if (altFence >= 0) {
            int blockStart = text.indexOf('\n', altFence);
            int blockEnd = text.indexOf("\n```", blockStart > 0 ? blockStart : altFence);
            if (blockStart > 0 && blockEnd > blockStart) {
                String candidate = text.substring(blockStart + 1, blockEnd).trim();
                if (candidate.startsWith("{") || candidate.startsWith("[")) {
                    return candidate;
                }
            }
        }
        // 找第一个 { 或 [ 到最后一个 } 或 ]
        int openBrace = text.indexOf('{');
        int openBracket = text.indexOf('[');
        int start = openBrace;
        if (start < 0 || (openBracket >= 0 && openBracket < start)) {
            start = openBracket;
        }
        if (start < 0) {
            throw new RuntimeException("模型返回内容中找不到 JSON 对象或数组：" + text);
        }
        char closeChar = text.charAt(start) == '[' ? ']' : '}';
        int end = text.lastIndexOf(closeChar);
        if (end <= start) {
            throw new RuntimeException("模型返回内容中 JSON 不完整：" + text);
        }
        return text.substring(start, end + 1).trim();
    }

    /**
     * 修复被 max_tokens 截断的 JSON：补全未闭合的字符串、数组、对象。
     * <p>
     * 多阶段修复策略：
     * 1. 扫描括号/字符串状态
     * 2. 若截断在字符串中间，先闭合字符串
     * 3. 闭合后检查是否产生了悬空键（如 `"key":` 或 `"key":,`），尝试移除不完整的尾元素
     * 4. 逐层补全未闭合的 ] 和 }
     * 5. 最终用 Jackson 验证，若仍失败则尝试截断到最后一个完整元素
     * </p>
     */
    private String repairTruncatedJson(String s) {
        // 第一轮：基本修复（闭合字符串 + 补全括号）
        String repaired = repairTruncatedJsonBasic(s);

        // 验证第一轮修复结果
        try {
            objectMapper.readTree(repaired);
            return repaired;
        } catch (JsonProcessingException ignored) {
            // 继续尝试更激进的修复
        }

        // 第二轮：处理悬空键和不完整尾元素
        String repaired2 = repairDanglingElements(repaired);
        try {
            objectMapper.readTree(repaired2);
            return repaired2;
        } catch (JsonProcessingException ignored) {
            // 继续尝试
        }

        // 第三轮：截断到最后一个完整的闭合括号
        String repaired3 = truncateToLastCompleteElement(s);
        if (repaired3 != null && !repaired3.equals(repaired2)) {
            try {
                objectMapper.readTree(repaired3);
                return repaired3;
            } catch (JsonProcessingException ignored) {
                // 放弃，返回第一轮结果
            }
        }

        log.warn("JSON 修复最终未能通过验证，返回最佳尝试结果");
        return repaired;
    }

    /**
     * 基本修复：闭合未完字符串 + 补全括号深度。
     */
    private String repairTruncatedJsonBasic(String s) {
        StringBuilder sb = new StringBuilder(s);
        boolean inString = false;
        boolean escaped = false;
        int braceDepth = 0;
        int bracketDepth = 0;

        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\' && inString) {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
            } else if (!inString) {
                if (c == '{') braceDepth++;
                else if (c == '}') braceDepth--;
                else if (c == '[') bracketDepth++;
                else if (c == ']') bracketDepth--;
            }
        }

        // 如果卡在字符串中间，闭合它
        if (inString) {
            sb.append('"');
        }
        // 闭合未完的数组
        while (bracketDepth > 0) {
            sb.append(']');
            bracketDepth--;
        }
        // 闭合未完的对象
        while (braceDepth > 0) {
            sb.append('}');
            braceDepth--;
        }
        return sb.toString();
    }

    /**
     * 修复悬空元素：移除对象中不完整的尾键值对（如 `"key":` 或 `"key":,` 或 `"key":` 后跟 `}`）。
     */
    private String repairDanglingElements(String s) {
        String result = s;
        // 移除末尾的 `"key":` 后跟 } 或 ] 的悬空键
        // 模式 1: ,"key":}  →  }
        result = result.replaceAll(",\\s*\"[^\"]*\"\\s*:\\s*\\}", "}");
        // 模式 2: ,"key":]  →  ]
        result = result.replaceAll(",\\s*\"[^\"]*\"\\s*:\\s*\\]", "]");
        // 模式 3: "key":,  →  "key":null,
        result = result.replaceAll(":\\s*,", ":null,");
        // 模式 4: "key":}  (无逗号前缀) → }
        result = result.replaceAll("\"[^\"]*\"\\s*:\\s*\\}", "}");
        // 模式 5: "key":]  (无逗号前缀) → ]
        result = result.replaceAll("\"[^\"]*\"\\s*:\\s*\\]", "]");
        // 模式 6: 末尾的悬空逗号后跟闭合括号 → 移除逗号
        result = result.replaceAll(",\\s*\\}", "}");
        result = result.replaceAll(",\\s*\\]", "]");
        return result;
    }

    /**
     * 截断到最后一个看起来完整的元素位置（最后一个 } 或 ] 后面的位置），
     * 然后补全剩余的括号深度。
     */
    private String truncateToLastCompleteElement(String s) {
        // 找到最后一个 } 或 ] 的位置
        int lastClose = Math.max(s.lastIndexOf('}'), s.lastIndexOf(']'));
        if (lastClose <= 0) return null;
        String truncated = s.substring(0, lastClose + 1);
        // 补全剩余深度
        return repairTruncatedJsonBasic(truncated);
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}