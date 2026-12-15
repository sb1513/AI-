package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 冗余线索检测器。
 * <p>
 * 策略：对所有线索卡内容进行 TF-IDF 词频向量化，两两比较余弦相似度。
 * 相似度过高的线索对标记为冗余。
 * </p>
 */
@Component
public class RedundancyChecker {

    private static final Logger log = LoggerFactory.getLogger(RedundancyChecker.class);
    private static final double REDUNDANCY_THRESHOLD = 0.7;

    public List<LogicIssue> check(List<ClueCard> clues) {
        List<LogicIssue> issues = new ArrayList<>();
        if (clues == null || clues.size() < 2) return issues;

        List<String> texts = clues.stream()
            .map(c -> (c.content() != null ? c.content() : "") + " " + (c.hint() != null ? c.hint() : ""))
            .collect(Collectors.toList());

        // 构建 IDF
        Map<String, Integer> df = new HashMap<>();
        for (String text : texts) {
            new HashSet<>(tokenize(text)).forEach(t -> df.merge(t, 1, Integer::sum));
        }
        int N = texts.size();
        Map<String, Double> idf = new HashMap<>();
        df.forEach((t, c) -> idf.put(t, Math.log((double) N / (1 + c))));

        // 两两比较
        for (int i = 0; i < texts.size(); i++) {
            Map<String, Double> vi = tfIdfVector(texts.get(i), idf);
            for (int j = i + 1; j < texts.size(); j++) {
                Map<String, Double> vj = tfIdfVector(texts.get(j), idf);
                double sim = cosineSimilarity(vi, vj);
                if (sim > REDUNDANCY_THRESHOLD) {
                    issues.add(new LogicIssue(
                        IssueType.REDUNDANT_CLUE,
                        Severity.WARNING,
                        clues.get(i).id() + " ↔ " + clues.get(j).id(),
                        String.format("线索 %s 与 %s 内容高度相似 (%.2f)，可能冗余",
                            clues.get(i).id(), clues.get(j).id(), sim),
                        "合并或差异化这两条线索"
                    ));
                }
            }
        }

        log.info("冗余检测完成，发现 {} 对冗余线索", issues.size());
        return issues;
    }

    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split("[\\s\\p{Punct}，。！？、；：\"\"''（）《》]+"))
            .map(String::trim)
            .filter(s -> s.length() >= 1)
            .collect(Collectors.toList());
    }

    private Map<String, Double> tfIdfVector(String text, Map<String, Double> idf) {
        Map<String, Double> vec = new HashMap<>();
        List<String> tokens = tokenize(text);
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
}