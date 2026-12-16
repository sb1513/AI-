package com.murder.designer.llm;

import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.LogicIssue;
import com.murder.designer.model.TimelineEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 时间线生成器。
 */
@Service
public class TimelineGenerator {

    private static final Logger log = LoggerFactory.getLogger(TimelineGenerator.class);
    private final DeepSeekClient client;
    private final PromptFactory promptFactory;
    private final GeneratorSupport support;

    public TimelineGenerator(DeepSeekClient client, PromptFactory promptFactory, GeneratorSupport support) {
        this.client = client;
        this.promptFactory = promptFactory;
        this.support = support;
    }

    public List<TimelineEvent> generate(GenerateRequest req, String charactersSummary, String truth) {
        log.info("正在生成时间线...");
        String json = client.chatForJson(promptFactory.timeline(req, charactersSummary, truth), 0.8);
        List<TimelineEvent> timeline = support.parseList(json, "timeline", TimelineEvent.class);
        log.info("时间线生成完成，共 {} 条", timeline.size());
        return timeline;
    }

    /**
     * 修复模式：携带当前时间线数据和问题列表，让大模型针对性修复。
     */
    public List<TimelineEvent> repair(GenerateRequest req, String charactersSummary, String truth,
                                      List<TimelineEvent> current, List<LogicIssue> issues) {
        log.info("正在修复时间线（{} 个问题）...", issues.size());
        String json = client.chatForJson(
            promptFactory.repairTimeline(req, charactersSummary, truth, current, issues), 0.7);
        List<TimelineEvent> timeline = support.parseList(json, "timeline", TimelineEvent.class);
        log.info("时间线修复完成，共 {} 条", timeline.size());
        return timeline;
    }
}