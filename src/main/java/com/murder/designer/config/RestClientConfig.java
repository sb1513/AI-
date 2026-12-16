package com.murder.designer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * RestClient 配置，Spring Boot 3.2+ 推荐替代 RestTemplate。
 * 当 apiKey 为空时跳过 Authorization header，以兼容免登录免费端点。
 * 使用 JDK 自带 HttpClient（java.net.http）作为传输层，支持连接/读取超时分别设置。
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient restClient(DeepSeekProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(props.getConnectTimeoutSeconds()))
            .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(props.getReadTimeoutSeconds()));

        var builder = RestClient.builder()
            .baseUrl(props.getBaseUrl())
            .requestFactory(factory)
            .defaultHeader("Content-Type", "application/json")
            .defaultHeader("User-Agent", "MurderMysteryDesigner/1.0");
        if (props.getApiKey() != null && !props.getApiKey().isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + props.getApiKey());
        }
        return builder.build();
    }
}
