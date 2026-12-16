package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * ClueChainChecker 单元测试。
 * <p>
 * 策略：将角色、线索、时间线事件建模为有向图，用 JGraphT 检测连通性。
 * 孤岛节点（小连通分量，size ≤ 2）标记为 ORPHAN_CLUE。
 * </p>
 */
@DisplayName("线索链闭环检测器")
class ClueChainCheckerTest {

    private final ClueChainChecker checker = new ClueChainChecker();

    @Test
    @DisplayName("正样本：线索与角色/时间线连通 → 无孤立节点")
    void connectedClueChainHasNoOrphans() {
        List<LogicIssue> issues = checker.check(
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.distinctClues(),
            TestDataFactory.wellOrderedTimeline(),
            "王芳毒杀了李明"
        );
        // 所有线索都有 relatedCharacter，所有角色都有关系/时间线连接
        assertThat(issues).isEmpty();
    }

    @Test
    @DisplayName("反例：无关联角色的孤立线索 → 检测到 ORPHAN_CLUE")
    void orphanCluesDetected() {
        List<LogicIssue> issues = checker.check(
            List.of(), // 无角色
            TestDataFactory.orphanClues(), // 两条无关联角色的线索
            List.of(), // 无时间线
            null
        );

        assertThat(issues).isNotEmpty();
        assertThat(issues).anyMatch(i -> i.type() == IssueType.ORPHAN_CLUE);
    }

    @Nested
    @DisplayName("边界条件")
    class EdgeCases {

        @Test
        @DisplayName("空线索列表不抛异常")
        void emptyCluesReturnsEmpty() {
            assertThat(checker.check(List.of(), List.of(), List.of(), null)).isEmpty();
        }

        @Test
        @DisplayName("null 参数不抛异常")
        void nullArgumentsReturnsEmpty() {
            assertThat(checker.check(null, null, null, null)).isEmpty();
        }

        @Test
        @DisplayName("单一线索不会崩溃")
        void singleClueNoCrash() {
            ClueCard single = new ClueCard("K1", 1, ClueType.PHYSICAL, "办公室", "咖啡杯",
                true, null, "hint");
            assertThat(checker.check(List.of(), List.of(single), List.of(), null)).isEmpty();
        }
    }
}