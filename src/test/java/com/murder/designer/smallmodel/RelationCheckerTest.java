package com.murder.designer.smallmodel;

import com.murder.designer.TestDataFactory;
import com.murder.designer.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * RelationChecker 单元测试。
 * <p>
 * 策略：检测没有关系连接的角色（受害者除外）标记为 RELATION_INCOMPLETE。
 * </p>
 */
@DisplayName("人物关系完整性检测器")
class RelationCheckerTest {

    private final RelationChecker checker = new RelationChecker();

    @Test
    @DisplayName("正样本：所有角色都有关系连接 → 无问题")
    void wellFormedRelationsHaveNoIssues() {
        List<LogicIssue> issues = checker.check(TestDataFactory.wellFormedCharacters());
        assertThat(issues).isEmpty();
    }

    @Test
    @DisplayName("反例：孤立角色（无任何关系）→ 检测到 RELATION_INCOMPLETE")
    void isolatedCharacterDetected() {
        List<LogicIssue> issues = checker.check(TestDataFactory.charactersWithIsolated());

        assertThat(issues).isNotEmpty();
        assertThat(issues).allMatch(i -> i.type() == IssueType.RELATION_INCOMPLETE);
        assertThat(issues).anyMatch(i -> i.location().equals("刘洋"));
    }

    @Test
    @DisplayName("受害者可以没有主动关系，不报错")
    void victimWithoutRelationsIsAllowed() {
        GameCharacter victim = new GameCharacter("C1", "李明", 35, "男", "商人", "", "", "", "",
            List.of(), RoleType.VICTIM);
        GameCharacter normal = new GameCharacter("C2", "王芳", 32, "女", "妻子", "", "", "", "",
            List.of(new Relation("李明", "夫妻", "")), RoleType.MURDERER);

        // 受害者无关系但被王芳的关系连接，正常角色也有关系
        assertThat(checker.check(List.of(victim, normal))).isEmpty();
    }

    @Test
    @DisplayName("边界：少于两个角色不抛异常")
    void fewerThanTwoCharactersReturnsEmpty() {
        GameCharacter single = new GameCharacter("C1", "李明", 35, "男", "商人", "", "", "", "",
            List.of(), RoleType.NORMAL);
        assertThat(checker.check(List.of(single))).isEmpty();
        assertThat(checker.check(List.of())).isEmpty();
        assertThat(checker.check(null)).isEmpty();
    }
}