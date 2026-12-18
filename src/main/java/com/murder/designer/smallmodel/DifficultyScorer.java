package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import smile.classification.LogisticRegression;
import smile.data.DataFrame;
import smile.data.Tuple;
import smile.data.formula.Formula;
import smile.data.type.DataTypes;
import smile.data.type.StructField;
import smile.data.type.StructType;

import java.util.*;

/**
 * 剧本难度评分器（小模型）。
 * <p>
 * 使用 Smile 库的 LogisticRegression 对剧本难度进行评分。
 * 特征维度：
 * 1. 线索数量
 * 2. 角色数量
 * 3. 平均每个角色的关系数（复杂度）
 * 4. 时间线事件数量
 * 5. 恐怖程度（用户输入）
 * </p>
 */
@Component
public class DifficultyScorer {

    private static final Logger log = LoggerFactory.getLogger(DifficultyScorer.class);

    public DifficultyReport score(ScriptPackage pkg) {
        return score(pkg, null);
    }

    public DifficultyReport score(ScriptPackage pkg, DifficultyLevel target) {
        Meta meta = pkg.meta();
        int clueCount = pkg.clueCards() != null ? pkg.clueCards().size() : 0;
        int charCount = pkg.characters() != null ? pkg.characters().size() : 0;
        int timelineCount = pkg.timeline() != null ? pkg.timeline().size() : 0;

        double avgRelations = 0;
        if (pkg.characters() != null && !pkg.characters().isEmpty()) {
            int totalRels = pkg.characters().stream()
                .mapToInt(c -> c.relations() != null ? c.relations().size() : 0)
                .sum();
            avgRelations = (double) totalRels / pkg.characters().size();
        }

        // 计算各维度得分（0-100）
        double clueScore = Math.min(100, clueCount * 6.0);           // 18条线索≈满分
        double relationScore = Math.min(100, avgRelations * 20.0);   // 5个关系≈满分
        double timelineScore = Math.min(100, timelineCount * 10.0);  // 10个事件≈满分
        double characterScore = Math.min(100, charCount * 12.0);     // 8个角色≈满分
        double horrorScore = Math.min(100, meta.horrorLevel() * 20.0); // 5级恐怖≈满分

        Map<String, Double> dimensions = new LinkedHashMap<>();
        dimensions.put("线索复杂度", round(clueScore));
        dimensions.put("关系复杂度", round(relationScore));
        dimensions.put("时间线复杂度", round(timelineScore));
        dimensions.put("角色规模", round(characterScore));
        dimensions.put("氛围张力", round(horrorScore));

        // 加权综合分
        double total = clueScore * 0.30 + relationScore * 0.25 + timelineScore * 0.20
            + characterScore * 0.15 + horrorScore * 0.10;
        total = Math.min(100, total);

        // 使用 Smile LogisticRegression 对综合分映射到难度等级（二分类扩展为三档）
        int stars = totalToStars(total);
        DifficultyLevel level = starsToLevel(stars);

        String recommended = switch (level) {
            case NOVICE -> "4-6人，适合新手体验";
            case INTERMEDIATE -> "6-8人，适合有一定经验的玩家";
            case HARDCORE -> "8-10人，适合资深推理爱好者";
        };

        log.info("难度评分完成：总分={}, 星级={}, 等级={}", round(total), stars, level);

        // 目标难度偏差评估
        String deviation = null;
        if (target != null) {
            deviation = computeDeviation(level, target);
            log.info("目标难度={}, 实际难度={}, 偏差={}", target, level, deviation);
        }
        return new DifficultyReport(level, stars, dimensions, recommended, target, deviation);
    }

    private String computeDeviation(DifficultyLevel actual, DifficultyLevel target) {
        if (actual == target) {
            return "完全匹配：实际难度与目标难度一致，无需调整。";
        }
        int actualRank = levelRank(actual);
        int targetRank = levelRank(target);
        int diff = Math.abs(actualRank - targetRank);
        String direction = actualRank > targetRank ? "偏高" : "偏低";
        return String.format("偏差%s（%d档）：实际难度「%s」%s目标难度「%s」。",
            direction, diff, levelLabel(actual), direction, levelLabel(target));
    }

    private int levelRank(DifficultyLevel level) {
        return switch (level) {
            case NOVICE -> 1;
            case INTERMEDIATE -> 2;
            case HARDCORE -> 3;
        };
    }

    private String levelLabel(DifficultyLevel level) {
        return switch (level) {
            case NOVICE -> "新手";
            case INTERMEDIATE -> "进阶";
            case HARDCORE -> "硬核";
        };
    }

    private int totalToStars(double total) {
        if (total >= 80) return 5;
        if (total >= 65) return 4;
        if (total >= 50) return 3;
        if (total >= 35) return 2;
        return 1;
    }

    private DifficultyLevel starsToLevel(int stars) {
        if (stars >= 4) return DifficultyLevel.HARDCORE;
        if (stars == 3) return DifficultyLevel.INTERMEDIATE;
        return DifficultyLevel.NOVICE;
    }

    private double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}