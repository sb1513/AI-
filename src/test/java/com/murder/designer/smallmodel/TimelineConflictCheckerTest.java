package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * TimelineConflictChecker 单元测试。
 * <p>
 * 覆盖三个策略：
 * 1) 时间排序一致性（CRITICAL）
 * 2) 同一角色同时出现在两个互斥事件中（WARNING）
 * 3) 空/null 边界
 * </p>
 */
@DisplayName("时间线矛盾检测器")
class TimelineConflictCheckerTest {

    private final TimelineConflictChecker checker = new TimelineConflictChecker();

    @Nested
    @DisplayName("时间排序一致性")
    class TimeOrdering {

        @Test
        @DisplayName("正样本：时间递增序列应无问题")
        void wellOrderedTimelineHasNoIssues() {
            List<LogicIssue> issues = checker.check(TestDataFactory.wellOrderedTimeline());
            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("反例：时间倒序序列应检测到 CRITICAL 矛盾")
        void reversedTimelineDetectsConflict() {
            List<LogicIssue> issues = checker.check(TestDataFactory.reversedOrderTimeline());

            assertThat(issues).isNotEmpty();
            assertThat(issues).anyMatch(i -> i.severity() == Severity.CRITICAL);
            // 10:00 在 09:00 之后，应该被检测出来
            assertThat(issues).anyMatch(i -> i.description().contains("10:00") && i.description().contains("09:00"));
        }
    }

    @Nested
    @DisplayName("角色共现物理性")
    class CharacterCooccurrence {

        @Test
        @DisplayName("正样本：不同时间或不同角色无共现矛盾")
        void distinctCharactersNoConflict() {
            List<TimelineEvent> timeline = List.of(
                new TimelineEvent("09:00", "事件A", List.of("李明")),
                new TimelineEvent("10:00", "事件B", List.of("张伟"))
            );
            assertThat(checker.check(timeline)).isEmpty();
        }

        @Test
        @DisplayName("反例：同一角色同时出现在两个事件中")
        void sameCharacterInTwoConcurrentEvents() {
            List<LogicIssue> issues = checker.check(TestDataFactory.cooccurrenceConflictTimeline());

            assertThat(issues).isNotEmpty();
            // "李明" 在 09:00 同时出现在两个事件中
            assertThat(issues).anyMatch(i -> i.severity() == Severity.WARNING
                && i.description().contains("李明")
                && i.description().contains("09:00"));
        }
    }

    @Nested
    @DisplayName("边界条件")
    class EdgeCases {

        @Test
        @DisplayName("空列表不抛异常")
        void emptyTimelineReturnsEmpty() {
            assertThat(checker.check(List.of())).isEmpty();
        }

        @Test
        @DisplayName("null 输入不抛异常")
        void nullTimelineReturnsEmpty() {
            assertThat(checker.check(null)).isEmpty();
        }

        @Test
        @DisplayName("单条时间线不抛异常")
        void singleEventReturnsEmpty() {
            List<TimelineEvent> single = List.of(
                new TimelineEvent("10:00", "唯一事件", List.of("李明"))
            );
            assertThat(checker.check(single)).isEmpty();
        }
    }
}