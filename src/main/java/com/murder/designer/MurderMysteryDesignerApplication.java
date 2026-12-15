package com.murder.designer;

import com.murder.designer.config.DeepSeekProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * AI剧本杀智能设计系统 —— 应用入口。
 */
@SpringBootApplication
@EnableConfigurationProperties(DeepSeekProperties.class)
public class MurderMysteryDesignerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MurderMysteryDesignerApplication.class, args);
    }
}