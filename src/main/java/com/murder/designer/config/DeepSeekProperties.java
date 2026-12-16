package com.murder.designer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DeepSeek API 配置属性，绑定 application.yml 中 deepseek 前缀。
 * 同时兼容 OpenAI 协议的免费端点（如 Pollinations、Kilo）。
 */
@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekProperties {

    /** API 密钥，建议通过环境变量 DEEPSEEK_API_KEY 注入；免费端点可设为空或不传 */
    private String apiKey;

    /** API 基础 URL */
    private String baseUrl = "https://api.deepseek.com";

    /** 模型名称 */
    private String model = "deepseek-chat";

    /** 最大输出 token 数 */
    private int maxTokens = 4096;

    /** 采样温度 */
    private double temperature = 0.8;

    /** API 调用失败最大重试次数 */
    private int maxRetries = 3;

    /** 建立连接超时（秒），避免免费网关挂起时无限等待 */
    private int connectTimeoutSeconds = 15;

    /** 读取响应超时（秒），max_tokens 较大时生成耗时长，需放宽 */
    private int readTimeoutSeconds = 120;

    /** 是否启用 JSON 结构化输出（response_format=json_object），免费端点通常不支持，需设为 false */
    private boolean jsonMode = true;

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }

    public int getConnectTimeoutSeconds() { return connectTimeoutSeconds; }
    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) { this.connectTimeoutSeconds = connectTimeoutSeconds; }

    public int getReadTimeoutSeconds() { return readTimeoutSeconds; }
    public void setReadTimeoutSeconds(int readTimeoutSeconds) { this.readTimeoutSeconds = readTimeoutSeconds; }

    public boolean isJsonMode() { return jsonMode; }
    public void setJsonMode(boolean jsonMode) { this.jsonMode = jsonMode; }
}
