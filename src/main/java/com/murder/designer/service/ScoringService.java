package com.murder.designer.service;

import com.murder.designer.model.*;
import com.murder.designer.smallmodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 评分与逻辑检测服务：从 OrchestratorService 拆分而来。
 * <p>
 * 职责：
 * 1. 运行所有小模型检测器（时间线冲突、动机一致性、线索链、冗余、关系完整性）
 * 2. 问题过滤与打分（CRITICAL/WARNING/INFO 权重）
 * 3. 难度评分
 * 4. 用更新后的部件重建 ScriptPackage 并重新评分（rebuildWithScoring）
 * </p>
 */
@Service
public class ScoringService {

    private static final Logger log = LoggerFactory.getLogger(ScoringService.class);

    /** 仅 CRITICAL 级问题触发修复；WARNING 至少积累到此阈值才触发 */
    static final int MIN_WARNING_THRESHOLD = 3;

    private final TimelineConflictChecker timelineChecker;
    private final MotiveConsistencyChecker motiveChecker;
    private final ClueChainChecker clueChainChecker;
    private final RedundancyChecker redundancyChecker;
    private final RelationChecker relationChecker;
    private final DifficultyScorer difficultyScorer;

    public ScoringService(
        TimelineConflictChecker timelineChecker,
        MotiveConsistencyChecker motiveChecker,
        ClueChainChecker clueChainChecker,
        RedundancyChecker redundancyChecker,
        RelationChecker relationChecker,
        DifficultyScorer difficultyScorer
    ) {
        this.timelineChecker = timelineChecker;
        this.motiveChecker = motiveChecker;
        this.clueChainChecker = clueChainChecker;
        this.redundancyChecker = redundancyChecker;
        this.relationChecker = relationChecker;
        this.difficultyScorer = difficultyScorer;
    }

    // ───────────────── 小模型检测 ─────────────────

    /**
     * 运行所有小模型检测器，返回合并后的问题列表。
     */
    public List<LogicIssue> runSmallModelCheck(List<GameCharacter> characters, List<TimelineEvent> timeline,
                                                List<ClueCard> clues, String truth) {
        List<LogicIssue> issues = new ArrayList<>();
        issues.addAll(timelineChecker.check(timeline));
        issues.addAll(motiveChecker.check(characters, timeline, truth));
        issues.addAll(clueChainChecker.check(characters, clues, timeline, truth));
        issues.addAll(redundancyChecker.check(clues));
        issues.addAll(relationChecker.check(characters));
        return issues;
    }

    // ───────────────── 修复触发判断 ─────────────────

    /**
     * 是否有需要触发修复的问题：CRITICAL 必定触发；WARNING 至少积累 MIN_WARNING_THRESHOLD 条才触发。
     * INFO 级别从不触发。
     */
    public boolean hasActionableIssues(List<LogicIssue> allIssues) {
        long critical = allIssues.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
        long warning = allIssues.stream().filter(i -> i.severity() == Severity.WARNING).count();
        return critical > 0 || warning >= MIN_WARNING_THRESHOLD;
    }

    /** 过滤出可触发修复的问题（排除 INFO，并应用 WARNING 阈值规则） */
    public List<LogicIssue> filterActionable(List<LogicIssue> allIssues) {
        long critical = allIssues.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
        long warning = allIssues.stream().filter(i -> i.severity() == Severity.WARNING).count();
        List<LogicIssue> actionable = allIssues.stream()
            .filter(i -> i.severity() == Severity.CRITICAL)
            .collect(Collectors.toList());
        if (critical > 0 || warning >= MIN_WARNING_THRESHOLD) {
            allIssues.stream().filter(i -> i.severity() == Severity.WARNING).forEach(actionable::add);
        }
        return actionable;
    }

    /** 从可触发修复的问题中提取类型集合 */
    public Set<IssueType> getActionableTypes(List<LogicIssue> allIssues) {
        return filterActionable(allIssues).stream()
            .map(LogicIssue::type)
            .collect(Collectors.toSet());
    }

    /** 过滤出指定类型的问题 */
    public List<LogicIssue> filterByType(List<LogicIssue> all, IssueType... types) {
        Set<IssueType> typeSet = Set.of(types);
        return all.stream().filter(i -> typeSet.contains(i.type())).collect(Collectors.toList());
    }

    public List<LogicIssue> mergeIssues(List<LogicIssue> a, List<LogicIssue> b) {
        List<LogicIssue> merged = new ArrayList<>(a);
        merged.addAll(b);
        return merged;
    }

    /**
     * 对问题列表打分：CRITICAL = -20, WARNING = -5, INFO = -1。
     * 分数越高越好（0 = 没有问题）。
     */
    public int scoreIssues(List<LogicIssue> issues) {
        int score = 0;
        for (LogicIssue i : issues) {
            switch (i.severity()) {
                case CRITICAL -> score -= 20;
                case WARNING -> score -= 5;
                case INFO -> score -= 1;
            }
        }
        return score;
    }

    /**
     * 根据问题列表计算逻辑评分（0–100）。
     * 无问题 = 100；每条 CRITICAL 扣 20，每条 WARNING 扣 5，最低 0。
     */
    public double computeLogicScore(List<LogicIssue> allIssues) {
        if (allIssues.isEmpty()) return 100.0;
        int critical = (int) allIssues.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
        int warnCount = (int) allIssues.stream().filter(i -> i.severity() == Severity.WARNING).count();
        return Math.max(0, 100 - critical * 20 - warnCount * 5);
    }

    /** 难度评分的便捷委托 */
    public DifficultyReport scoreDifficulty(ScriptPackage rawPkg, DifficultyLevel targetDifficulty) {
        return difficultyScorer.score(rawPkg, targetDifficulty);
    }

    // ───────────────── 公共重建逻辑 ─────────────────

    /**
     * 用更新后的各部件重建 ScriptPackage，重新评分并组装最终包。
     * 传 null 的参数表示沿用 pkg 中原有值。
     */
    public ScriptPackage rebuildWithScoring(ScriptPackage pkg, ScriptPackage rawPkg,
                                              List<GameCharacter> characters, GameCharacter victim, GameCharacter murderer,
                                              List<TimelineEvent> timeline, String truth, List<ClueCard> clues,
                                              Map<String, CharacterScript> scripts, HostManual hostManual,
                                              List<Ending> endings, List<LogicIssue> allIssues, GenerateRequest req) {
        if (characters == null) characters = pkg.characters();
        if (victim == null) victim = pkg.victim();
        if (murderer == null) murderer = pkg.murderer();
        if (timeline == null) timeline = pkg.timeline();
        if (truth == null) truth = pkg.truth();
        if (clues == null) clues = pkg.clueCards();
        if (scripts == null) scripts = pkg.characterScripts();
        if (hostManual == null) hostManual = pkg.hostManual();
        if (endings == null) endings = pkg.endings();
        if (allIssues == null) allIssues = pkg.logicIssues();

        if (rawPkg == null) {
            rawPkg = new ScriptPackage(
                pkg.meta(), characters, victim, murderer, timeline, truth, clues,
                scripts, hostManual, endings, allIssues
            );
        }

        DifficultyReport difficulty = difficultyScorer.score(rawPkg, req.targetDifficulty());
        double logicScore = computeLogicScore(allIssues);

        Meta finalMeta = new Meta(pkg.meta().scriptId(), pkg.meta().title(), pkg.meta().theme(),
            pkg.meta().era(), pkg.meta().playerCount(), pkg.meta().durationHours(),
            pkg.meta().horrorLevel(), difficulty, LocalDateTime.now(), pkg.meta().mode(),
            logicScore, pkg.meta().generationRounds());

        return new ScriptPackage(finalMeta, characters, victim, murderer, timeline, truth, clues,
            scripts, hostManual, endings, allIssues);
    }
}
