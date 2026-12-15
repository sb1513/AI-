package com.murder.designer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * RestClient 配置，Spring Boot 3.2+ 推荐替代 RestTemplate。
 * 当 apiKey 为空时跳过 Authorization header，以兼容免登录免费端点。
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient restClient(DeepSeekProperties props) {
        var builder = RestClient.builder()
            .baseUrl(props.getBaseUrl())
            .defaultHeader("Content-Type", "application/json")
            .defaultHeader("User-Agent", "MurderMysteryDesigner/1.0");
        if (props.getApiKey() != null && !props.getApiKey().isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + props.getApiKey());
        }
        return builder.build();
    }
}
