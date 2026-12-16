package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * RedundancyChecker 单元测试。
 * <p>
 * 策略：TF-IDF 余弦相似度 > 0.7 的线索对标记为冗余。
 * </p>
 */
@DisplayName("冗余线索检测器")
class RedundancyCheckerTest {

    private final RedundancyChecker checker = new RedundancyChecker();

    @Test
    @DisplayName("正样本：多样线索不产生冗余标记")
    void distinctCluesNoRedundancy() {
        List<LogicIssue> issues = checker.check(TestDataFactory.distinctClues());
        assertThat(issues).isEmpty();
    }

    @Test
    @DisplayName("反例：高度相似线索对 → 检测到 REDUNDANT_CLUE")
    void redundantCluesDetected() {
        List<LogicIssue> issues = checker.check(TestDataFactory.redundantClues());

        assertThat(issues).isNotEmpty();
        assertThat(issues).allMatch(i -> i.type() == IssueType.REDUNDANT_CLUE);
        assertThat(issues).allMatch(i -> i.severity() == Severity.WARNING);
        // 前两条内容几乎相同，应被标记
        assertThat(issues).anyMatch(i -> i.location().contains("K1") && i.location().contains("K2"));
    }

    @Test
    @DisplayName("边界：空列表不抛异常")
    void emptyListReturnsEmpty() {
        assertThat(checker.check(List.of())).isEmpty();
    }

    @Test
    @DisplayName("边界：null 输入不抛异常")
    void nullInputReturnsEmpty() {
        assertThat(checker.check(null)).isEmpty();
    }
}