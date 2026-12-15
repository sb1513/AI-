package com.murder.designer.llm;

import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.HostManual;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 主持人手册生成器。
 */
@Service
public class HostManualGenerator {

    private static final Logger log = LoggerFactory.getLogger(HostManualGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public HostManualGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public HostManual generate(GenerateRequest req, String timelineSummary, String truth) {
        log.info("正在生成主持人手册...");
        String json = client.chatForJson(promptFactory.hostManual(req, timelineSummary, truth), 0.7);
        HostManual manual = support.parseValue(json, "hostManual", HostManual.class);
        log.info("主持人手册生成完成");
        return manual;
    }
}