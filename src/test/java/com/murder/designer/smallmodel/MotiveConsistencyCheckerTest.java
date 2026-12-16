package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * MotiveConsistencyChecker 单元测试。
 * <p>
 * 策略：TF-IDF 余弦相似度 < 0.15 判定为动机不一致。
 * 正样本的动机用词与行为用词高度重叠；反例则完全不同。
 * </p>
 */
@DisplayName("人物动机一致性检测器")
class MotiveConsistencyCheckerTest {

    private final MotiveConsistencyChecker checker = new MotiveConsistencyChecker();

    @Test
    @DisplayName("正样本：动机与行为用词一致 → 无问题")
    void consistentMotiveHasNoIssues() {
        List<LogicIssue> issues = checker.check(
            TestDataFactory.motivatedCharacters(),
            TestDataFactory.motivatedTimeline(),
            TestDataFactory.motivatedTruth()
        );
        assertThat(issues).isEmpty();
    }

    @Test
    @DisplayName("反例：动机与行为用词完全不同 → 检测到 MOTIVE_INCONSISTENT")
    void inconsistentMotiveDetectsIssue() {
        List<LogicIssue> issues = checker.check(
            TestDataFactory.unmotivatedCharacters(),
            TestDataFactory.unmotivatedTimeline(),
            TestDataFactory.unmotivatedTruth()
        );

        assertThat(issues).isNotEmpty();
        assertThat(issues).allMatch(i -> i.type() == IssueType.MOTIVE_INCONSISTENT);
        assertThat(issues).allMatch(i -> i.severity() == Severity.WARNING);
    }

    @Nested
    @DisplayName("边界条件")
    class EdgeCases {

        @Test
        @DisplayName("空角色列表不抛异常")
        void emptyCharactersReturnsEmpty() {
            assertThat(checker.check(List.of(), List.of(), null)).isEmpty();
        }

        @Test
        @DisplayName("null 参数不抛异常")
        void nullArgumentsReturnsEmpty() {
            assertThat(checker.check(null, null, null)).isEmpty();
        }

        @Test
        @DisplayName("动机或行为文本为空时跳过该角色")
        void blankTextIsSkipped() {
            // 角色有背景但无时间线参与、真相为空 → actionText 为空 → 跳过
            GameCharacter ch = new GameCharacter("C1", "李明", 35, "男", "商人", "",
                "温和善良", "公益慈善", "", List.of(), RoleType.NORMAL);
            List<LogicIssue> issues = checker.check(List.of(ch), List.of(), "");
            assertThat(issues).isEmpty();
        }
    }
}