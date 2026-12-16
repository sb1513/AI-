package com.murder.designer.llm;

import com.murder.designer.model.ClueCard;
import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.LogicIssue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 线索卡生成器。
 */
@Service
public class ClueGenerator {

    private static final Logger log = LoggerFactory.getLogger(ClueGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public ClueGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public List<ClueCard> generate(GenerateRequest req, String charactersSummary, String timelineSummary, String truth) {
        log.info("正在生成线索卡...");
        String json = client.chatForJson(promptFactory.clues(req, charactersSummary, timelineSummary, truth), 0.8);
        List<ClueCard> clues = support.parseList(json, "clueCards", ClueCard.class);
        log.info("线索卡生成完成，共 {} 张", clues.size());
        return clues;
    }

    /**
     * 修复模式：携带当前线索卡数据和问题列表，让大模型针对性修复。
     */
    public List<ClueCard> repair(GenerateRequest req, String charactersSummary, String timelineSummary,
                                 String truth, List<ClueCard> current, List<LogicIssue> issues) {
        log.info("正在修复线索卡（{} 个问题）...", issues.size());
        String json = client.chatForJson(
            promptFactory.repairClues(req, charactersSummary, timelineSummary, truth, current, issues), 0.7);
        List<ClueCard> clues = support.parseList(json, "clueCards", ClueCard.class);
        log.info("线索卡修复完成，共 {} 张", clues.size());
        return clues;
    }
}