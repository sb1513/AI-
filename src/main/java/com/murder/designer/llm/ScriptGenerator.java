package com.murder.designer.llm;

import com.murder.designer.model.CharacterScript;
import com.murder.designer.model.GenerateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 角色个人剧本生成器。
 */
@Service
public class ScriptGenerator {

    private static final Logger log = LoggerFactory.getLogger(ScriptGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public ScriptGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public Map<String, CharacterScript> generate(GenerateRequest req, String charactersSummary, String timelineSummary, String truth) {
        log.info("正在生成角色个人剧本...");
        String json = client.chatForJson(promptFactory.scripts(req, charactersSummary, timelineSummary, truth), 0.85);
        Map<String, CharacterScript> scripts = support.parseMap(json, "scripts", CharacterScript.class);
        log.info("角色个人剧本生成完成，共 {} 份", scripts.size());
        return scripts;
    }
}