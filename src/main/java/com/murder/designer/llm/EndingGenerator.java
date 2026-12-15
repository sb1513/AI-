package com.murder.designer.llm;

import com.murder.designer.model.Ending;
import com.murder.designer.model.GenerateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 结局生成器。
 */
@Service
public class EndingGenerator {

    private static final Logger log = LoggerFactory.getLogger(EndingGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public EndingGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public List<Ending> generate(GenerateRequest req, String truth) {
        log.info("正在生成结局...");
        String json = client.chatForJson(promptFactory.endings(req, truth), 0.8);
        List<Ending> endings = support.parseList(json, "endings", Ending.class);
        log.info("结局生成完成，共 {} 个分支", endings.size());
        return endings;
    }
}