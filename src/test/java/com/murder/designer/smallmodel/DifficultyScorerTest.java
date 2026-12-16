package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * DifficultyScorer 单元测试。
 * <p>
 * 验证五维评分（线索/关系/时间线/角色/氛围）的加权综合分能正确映射到星级与难度等级。
 * </p>
 */
@DisplayName("剧本难度评分器")
class DifficultyScorerTest {

    private final DifficultyScorer scorer = new DifficultyScorer();

    @Test
    @DisplayName("低复杂度剧本 → NOVICE 难度")
    void simplePackageIsNovice() {
        DifficultyReport report = scorer.score(TestDataFactory.wellFormedPackage());
        assertThat(report.level()).isEqualTo(DifficultyLevel.NOVICE);
    }

    @Test
    @DisplayName("高复杂度剧本 → HARDCORE 难度且 5 星")
    void complexPackageIsHardcore() {
        DifficultyReport report = scorer.score(TestDataFactory.complexPackage());
        assertThat(report.level()).isEqualTo(DifficultyLevel.HARDCORE);
        assertThat(report.stars()).isEqualTo(5);
    }

    @Test
    @DisplayName("评分报告包含全部五个维度且值在 0-100 之间")
    void reportContainsFiveDimensions() {
        DifficultyReport report = scorer.score(TestDataFactory.wellFormedPackage());
        Map<String, Double> dimensions = report.dimensionScores();

        assertThat(dimensions).containsKeys(
            "线索复杂度", "关系复杂度", "时间线复杂度", "角色规模", "氛围张力");
        assertThat(dimensions.values()).allMatch(v -> v >= 0.0 && v <= 100.0);
    }

    @Test
    @DisplayName("推荐人数文案与难度等级匹配")
    void recommendedPlayersMatchesLevel() {
        DifficultyReport novice = scorer.score(TestDataFactory.wellFormedPackage());
        DifficultyReport hardcore = scorer.score(TestDataFactory.complexPackage());

        assertThat(novice.recommendedPlayers()).contains("新手");
        assertThat(hardcore.recommendedPlayers()).contains("资深");
    }

    @Test
    @DisplayName("边界：空剧本不抛异常并返回最低难度")
    void emptyPackageReturnsLowestDifficulty() {
        Meta meta = new Meta("empty", "空", "无", "现代", 0, 0, 0,
            null, LocalDateTime.now(), GenerationMode.LLM_ONLY, 0, 0);
        ScriptPackage empty = new ScriptPackage(meta, List.of(), null, null,
            List.of(), null, List.of(), Map.of(), null, List.of(), List.of());

        DifficultyReport report = scorer.score(empty);
        assertThat(report.stars()).isEqualTo(1);
        assertThat(report.level()).isEqualTo(DifficultyLevel.NOVICE);
    }
}