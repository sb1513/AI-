package com.murder.designer.llm;

import com.murder.designer.model.GenerateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 真相生成器。
 */
@Service
public class TruthGenerator {

    private static final Logger log = LoggerFactory.getLogger(TruthGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public TruthGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public String generate(GenerateRequest req, String charactersSummary) {
        log.info("正在生成真相...");
        String json = client.chatForJson(promptFactory.truth(req, charactersSummary), 0.8);
        String truth = support.parseValue(json, "truth", String.class);
        log.info("真相生成完成");
        return truth;
    }
}