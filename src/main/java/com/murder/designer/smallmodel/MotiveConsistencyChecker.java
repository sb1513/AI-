package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 人物动机一致性检测器。
 * <p>
 * 策略：将角色背景/性格与行为（时间线中参与的事件 + 真相）分词后向量化，计算两者的余弦相似度。
 * 若某个角色的动机与行为相似度过低则判定为动机不一致。
 * 这模拟了 Sentence-BERT 的语义相似度检测思路，使用轻量级 Java 实现。
 * </p>
 * <p>
 * 说明：同一剧本内的两两比较只有 2~5 篇文档，IDF 在此尺度下无统计意义，且会把
 * 「同时出现在动机与行为中的词」权重压到 0，反而抹掉了最关键的共现信号。
 * 因此这里直接采用词频（TF）余弦相似度，配合中文 bigram 分词。
 * </p>
 */
@Component
public class MotiveConsistencyChecker {

    private static final Logger log = LoggerFactory.getLogger(MotiveConsistencyChecker.class);
    private static final double SIMILARITY_THRESHOLD = 0.15; // 低于此阈值认为动机不一致

    public List<LogicIssue> check(List<GameCharacter> characters, List<TimelineEvent> timeline, String truth) {
        List<LogicIssue> issues = new ArrayList<>();
        if (characters == null || characters.isEmpty()) return issues;

        for (GameCharacter ch : characters) {
            // 角色个人属性文本（动机来源）
            String motiveText = buildMotiveText(ch);
            // 角色参与的行为文本（时间线 + 真相）
            String actionText = buildActionText(ch, timeline, truth);

            if (motiveText.isBlank() || actionText.isBlank()) continue;

            double similarity = cosineSimilarity(tfVector(motiveText), tfVector(actionText));

            if (similarity < SIMILARITY_THRESHOLD) {
                issues.add(new LogicIssue(
                    IssueType.MOTIVE_INCONSISTENT,
                    Severity.WARNING,
                    ch.name(),
                    String.format("角色 %s 的动机与行为相似度仅 %.2f，可能不一致", ch.name(), similarity),
                    "检查" + ch.name() + "的背景设定与行为是否匹配，调整秘密任务或时间线中的参与"
                ));
            }
        }

        log.info("动机一致性检测完成，发现 {} 个问题", issues.size());
        return issues;
    }

    // ── 词频向量工具 ──

    private Map<String, Double> tfVector(String text) {
        Map<String, Double> vec = new HashMap<>();
        List<String> tokens = tokenize(text);
        if (tokens.isEmpty()) return vec;

        int total = tokens.size();
        Map<String, Integer> tf = new HashMap<>();
        tokens.forEach(t -> tf.merge(t, 1, Integer::sum));

        tf.forEach((term, count) -> vec.put(term, (double) count / total));
        return vec;
    }

    private double cosineSimilarity(Map<String, Double> a, Map<String, Double> b) {
        Set<String> keys = new HashSet<>(a.keySet());
        keys.addAll(b.keySet());
        double dot = 0, normA = 0, normB = 0;
        for (String k : keys) {
            double va = a.getOrDefault(k, 0.0);
            double vb = b.getOrDefault(k, 0.0);
            dot += va * vb;
            normA += va * va;
            normB += vb * vb;
        }
        if (normA == 0 || normB == 0) return 0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private List<String> tokenize(String text) {
        return TextTokenizer.tokenize(text);
    }

    private String buildMotiveText(GameCharacter ch) {
        return String.join(" ", ch.personality() != null ? ch.personality() : "",
            ch.background() != null ? ch.background() : "",
            ch.secretMission() != null ? ch.secretMission() : "");
    }

    private String buildActionText(GameCharacter ch, List<TimelineEvent> timeline, String truth) {
        StringBuilder sb = new StringBuilder();
        if (timeline != null) {
            for (TimelineEvent e : timeline) {
                if (e.involved() != null && e.involved().contains(ch.name())) {
                    sb.append(e.event()).append(" ");
                }
            }
        }
        if (truth != null) sb.append(truth);
        return sb.toString();
    }
}
