package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 人物关系完整性检测器。
 * <p>
 * 检测角色关系图中是否存在孤立的角色（与其他人没有任何关系连接）。
 * </p>
 */
@Component
public class RelationChecker {

    private static final Logger log = LoggerFactory.getLogger(RelationChecker.class);

    public List<LogicIssue> check(List<GameCharacter> characters) {
        List<LogicIssue> issues = new ArrayList<>();
        if (characters == null || characters.size() < 2) return issues;

        Set<String> connected = new HashSet<>();
        for (GameCharacter c : characters) {
            if (c.relations() != null && !c.relations().isEmpty()) {
                connected.add(c.name());
                c.relations().forEach(r -> connected.add(r.target()));
            }
        }

        for (GameCharacter c : characters) {
            if (c.roleType() == RoleType.VICTIM) continue; // 受害者可以没有主动关系
            if (!connected.contains(c.name())) {
                issues.add(new LogicIssue(
                    IssueType.RELATION_INCOMPLETE,
                    Severity.WARNING,
                    c.name(),
                    "角色 " + c.name() + " 与其他角色没有任何关系连接",
                    "为该角色添加至少一条人物关系"
                ));
            }
        }

        log.info("关系完整性检测完成，发现 {} 个问题", issues.size());
        return issues;
    }
}
