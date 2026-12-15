package com.murder.designer.llm;

import com.murder.designer.model.GameCharacter;
import com.murder.designer.model.GenerateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色生成器。
 */
@Service
public class CharacterGenerator {

    private static final Logger log = LoggerFactory.getLogger(CharacterGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public CharacterGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public List<GameCharacter> generate(GenerateRequest req) {
        log.info("正在生成角色...");
        String json = client.chatForJson(promptFactory.characters(req), 0.9);
        List<GameCharacter> characters = support.parseList(json, "characters", GameCharacter.class);
        log.info("角色生成完成，共 {} 人", characters.size());
        return characters;
    }
}
