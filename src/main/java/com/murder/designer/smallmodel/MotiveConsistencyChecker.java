package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 人物动机一致性检测器。
 * <p>
 * 策略：通过 TF-IDF 词频向量计算角色背景/性格与行为（时间线中参与的事件）之间的余弦相似度，
 * 若某个角色的动机与行为相似度过低则判定为动机不一致。
 * 这模拟了 Sentence-BERT 的语义相似度检测思路，使用轻量级 Java 实现。
 * </p>
 */
@Component
public class MotiveConsistencyChecker {

    private static final Logger log = LoggerFactory.getLogger(MotiveConsistencyChecker.class);
    private static final double SIMILARITY_THRESHOLD = 0.15; // 低于此阈值认为动机不一致

    public List<LogicIssue> check(List<GameCharacter> characters, List<TimelineEvent> timeline, String truth) {
        List<LogicIssue> issues = new ArrayList<>();
        if (characters == null || characters.isEmpty()) return issues;

        // 构建全局 IDF
        Map<String, Double> idf = buildIdf(characters, timeline, truth);

        for (GameCharacter ch : characters) {
            // 角色个人属性文本（动机来源）
            String motiveText = buildMotiveText(ch);
            // 角色参与的行为文本（时间线 + 真相）
            String actionText = buildActionText(ch, timeline, truth);

            if (motiveText.isBlank() || actionText.isBlank()) continue;

            double similarity = cosineSimilarity(
                tfIdfVector(motiveText, idf),
                tfIdfVector(actionText, idf)
            );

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

    // ── TF-IDF 工具 ──

    private Map<String, Double> buildIdf(List<GameCharacter> characters, List<TimelineEvent> timeline, String truth) {
        int totalDocs = 0;
        Map<String, Integer> df = new HashMap<>();

        for (GameCharacter c : characters) {
            Set<String> terms = tokenize(buildMotiveText(c));
            terms.forEach(t -> df.merge(t, 1, Integer::sum));
            totalDocs++;
        }
        for (TimelineEvent e : timeline) {
            Set<String> terms = tokenize(e.event());
            terms.forEach(t -> df.merge(t, 1, Integer::sum));
            totalDocs++;
        }
        if (truth != null) {
            Set<String> terms = tokenize(truth);
            terms.forEach(t -> df.merge(t, 1, Integer::sum));
            totalDocs++;
        }

        if (totalDocs == 0) return Map.of();
        int N = totalDocs;
        Map<String, Double> idf = new HashMap<>();
        df.forEach((term, count) -> idf.put(term, Math.log((double) N / (1 + count))));
        return idf;
    }

    private Map<String, Double> tfIdfVector(String text, Map<String, Double> idf) {
        Map<String, Double> vec = new HashMap<>();
        List<String> tokens = tokenizeList(text);
        if (tokens.isEmpty()) return vec;

        int total = tokens.size();
        Map<String, Integer> tf = new HashMap<>();
        tokens.forEach(t -> tf.merge(t, 1, Integer::sum));

        tf.forEach((term, count) -> {
            double tfVal = (double) count / total;
            double idfVal = idf.getOrDefault(term, 0.0);
            vec.put(term, tfVal * idfVal);
        });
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

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Set.of();
        return Set.copyOf(tokenizeList(text));
    }

    private List<String> tokenizeList(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split("[\\s\\p{Punct}，。！？、；：\"\"''（）《》]+"))
            .map(String::trim)
            .filter(s -> s.length() >= 1)
            .collect(Collectors.toList());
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
