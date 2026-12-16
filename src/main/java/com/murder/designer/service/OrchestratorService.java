package com.murder.designer.service;

import com.murder.designer.llm.*;
import com.murder.designer.model.*;
import com.murder.designer.smallmodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 编排服务：协调大模型（DeepSeek）生成与小模型（逻辑检测+评分）协同工作。
 * <p>
 * 流程：
 * 1. 大模型依次生成：角色 → 真相 → 时间线 → 线索卡 → 个人剧本 → 结局 → 主持人手册
 * 2. 协同模式下，小模型检测 → 若发现 CRITICAL 问题 → 回传大模型针对性修复 → 再检测（最多 3 轮）
 * 3. 保留每次修复的最佳版本，修复后反而变差则回退
 * 4. 难度评分
 * 5. 组装完整 ScriptPackage
 * </p>
 */
@Service
public class OrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorService.class);
    private static final int MAX_REPAIR_ROUNDS = 3;

    /** 仅 CRITICAL 级问题触发修复；WARNING 至少积累到此阈值才触发 */
    private static final int MIN_WARNING_THRESHOLD = 3;

    private final CharacterGenerator characterGen;
    private final TruthGenerator truthGen;
    private final TimelineGenerator timelineGen;
    private final ClueGenerator clueGen;
    private final ScriptGenerator scriptGen;
    private final EndingGenerator endingGen;
    private final HostManualGenerator hostManualGen;
    private final GeneratorSupport support;

    // 小模型检测器
    private final TimelineConflictChecker timelineChecker;
    private final MotiveConsistencyChecker motiveChecker;
    private final ClueChainChecker clueChainChecker;
    private final RedundancyChecker redundancyChecker;
    private final RelationChecker relationChecker;
    private final DifficultyScorer difficultyScorer;

    public OrchestratorService(
        CharacterGenerator characterGen,
        TruthGenerator truthGen,
        TimelineGenerator timelineGen,
        ClueGenerator clueGen,
        ScriptGenerator scriptGen,
        EndingGenerator endingGen,
        HostManualGenerator hostManualGen,
        GeneratorSupport support,
        TimelineConflictChecker timelineChecker,
        MotiveConsistencyChecker motiveChecker,
        ClueChainChecker clueChainChecker,
        RedundancyChecker redundancyChecker,
        RelationChecker relationChecker,
        DifficultyScorer difficultyScorer
    ) {
        this.characterGen = characterGen;
        this.truthGen = truthGen;
        this.timelineGen = timelineGen;
        this.clueGen = clueGen;
        this.scriptGen = scriptGen;
        this.endingGen = endingGen;
        this.hostManualGen = hostManualGen;
        this.support = support;
        this.timelineChecker = timelineChecker;
        this.motiveChecker = motiveChecker;
        this.clueChainChecker = clueChainChecker;
        this.redundancyChecker = redundancyChecker;
        this.relationChecker = relationChecker;
        this.difficultyScorer = difficultyScorer;
    }

    /**
     * 执行完整的剧本生成流程。
     *
     * @param req 用户需求
     * @return 完整剧本包
     */
    public ScriptPackage generate(GenerateRequest req) {
        return generate(req, null, null);
    }

    /**
     * 执行完整的剧本生成流程，并通过 Consumer 实时反馈进度。
     *
     * @param req      用户需求
     * @param progress 进度回调（可为 null）
     * @return 完整剧本包
     */
    public ScriptPackage generate(GenerateRequest req, Consumer<GenerationProgress> progress) {
        return generate(req, progress, null);
    }

    /**
     * 执行完整的剧本生成流程，支持中途取消。
     *
     * @param req        用户需求
     * @param progress   进度回调（可为 null）
     * @param cancelFlag 取消标志（可为 null）；置 true 后将在下一步骤前中止并抛出 {@link GenerationCancelledException}
     * @return 完整剧本包
     */
    public ScriptPackage generate(GenerateRequest req, Consumer<GenerationProgress> progress, AtomicBoolean cancelFlag) {
        GenerationMode mode = req.mode() != null ? req.mode() : GenerationMode.LLM_SMALL_COOP;
        int rounds = 0;
        List<LogicIssue> allIssues = new ArrayList<>();

        log.info("========== 开始生成剧本 ==========");
        log.info("题材：{}，人数：{}，时代：{}，模式：{}", req.theme(), req.playerCount(), req.era(), mode);
        if (progress != null) progress.accept(GenerationProgress.progress("start", "开始生成剧本，模式：" + mode));

        // ──── Step 1: 生成角色 ────
        if (progress != null) progress.accept(GenerationProgress.progress("characters", "正在生成角色设定…"));
        List<GameCharacter> characters = characterGen.generate(req);
        String charSummary = support.summarize(characters);
        checkCancelled(cancelFlag);

        // ──── Step 2: 生成真相 ────
        if (progress != null) progress.accept(GenerationProgress.progress("truth", "正在生成案件真相…"));
        String truth = truthGen.generate(req, charSummary);
        checkCancelled(cancelFlag);

        // ──── Step 3: 生成时间线 ────
        if (progress != null) progress.accept(GenerationProgress.progress("timeline", "正在生成案件时间线…"));
        List<TimelineEvent> timeline = timelineGen.generate(req, charSummary, truth);
        checkCancelled(cancelFlag);

        // ──── Step 4: 生成线索卡 ────
        String tlSummary = support.summarize(timeline);
        if (progress != null) progress.accept(GenerationProgress.progress("clues", "正在生成线索卡…"));
        List<ClueCard> clues = clueGen.generate(req, charSummary, tlSummary, truth);
        checkCancelled(cancelFlag);

        // ──── Step 5: 生成个人剧本 ────
        if (progress != null) progress.accept(GenerationProgress.progress("scripts", "正在生成角色个人剧本…"));
        Map<String, CharacterScript> scripts = scriptGen.generate(req, charSummary, tlSummary, truth);
        checkCancelled(cancelFlag);

        // ──── Step 6: 生成结局 ────
        if (progress != null) progress.accept(GenerationProgress.progress("endings", "正在生成结局分支…"));
        List<Ending> endings = endingGen.generate(req, truth);
        checkCancelled(cancelFlag);

        // ──── Step 7: 生成主持人手册 ────
        if (progress != null) progress.accept(GenerationProgress.progress("manual", "正在生成主持人手册…"));
        HostManual hostManual = hostManualGen.generate(req, tlSummary, truth);
        checkCancelled(cancelFlag);

        // ──── Step 8: 小模型检测 + 智能修复循环（协同模式）───
        if (progress != null) progress.accept(GenerationProgress.progress("check", "正在进行小模型逻辑检测…"));
        checkCancelled(cancelFlag);
        if (mode == GenerationMode.LLM_SMALL_COOP) {
            rounds = 1;
            allIssues = runSmallModelCheck(characters, timeline, clues, truth);

            // ── 质量跟踪：始终记住最佳版本 ──
            List<GameCharacter> bestCharacters = copyCharacters(characters);
            String bestCharSummary = charSummary;
            String bestTruth = truth;
            List<TimelineEvent> bestTimeline = copyTimeline(timeline);
            String bestTlSummary = tlSummary;
            List<ClueCard> bestClues = copyClues(clues);
            List<LogicIssue> bestIssues = filterActionable(allIssues);
            int bestScore = scoreIssues(bestIssues);

            int repairRound = 0;
            while (hasActionableIssues(allIssues) && repairRound < MAX_REPAIR_ROUNDS) {
                checkCancelled(cancelFlag);
                repairRound++;
                Set<IssueType> actionableTypes = getActionableTypes(allIssues);
                log.info("修复轮次 {}/{}，可修复问题类型：{}", repairRound, MAX_REPAIR_ROUNDS, actionableTypes);
                rounds++;

                boolean needRegenChars = actionableTypes.contains(IssueType.MOTIVE_INCONSISTENT)
                    || actionableTypes.contains(IssueType.RELATION_INCOMPLETE);
                boolean needRegenTimeline = actionableTypes.contains(IssueType.TIMELINE_CONFLICT)
                    || actionableTypes.contains(IssueType.MOTIVE_INCONSISTENT);
                boolean needRegenClues = actionableTypes.contains(IssueType.ORPHAN_CLUE)
                    || actionableTypes.contains(IssueType.REDUNDANT_CLUE);

                if (progress != null) {
                    List<String> regenParts = new ArrayList<>();
                    if (needRegenChars) regenParts.add("角色");
                    if (needRegenTimeline) regenParts.add("时间线");
                    if (needRegenClues) regenParts.add("线索卡");
                    progress.accept(GenerationProgress.progress("repair",
                        "发现 " + allIssues.size() + " 个问题，正在利用小模型反馈重生成 "
                            + String.join("、", regenParts) + "（第 " + repairRound + " 轮）…"));
                }

                // ── 使用 repair() 方法（带当前数据 + 问题清单）进行针对性修复 ──
                List<LogicIssue> charIssues = filterByType(allIssues,
                    IssueType.MOTIVE_INCONSISTENT, IssueType.RELATION_INCOMPLETE);
                List<LogicIssue> timelineIssues = filterByType(allIssues,
                    IssueType.TIMELINE_CONFLICT, IssueType.MOTIVE_INCONSISTENT);
                List<LogicIssue> clueIssues = filterByType(allIssues,
                    IssueType.ORPHAN_CLUE, IssueType.REDUNDANT_CLUE);

                if (needRegenChars) {
                    checkCancelled(cancelFlag);
                    characters = characterGen.repair(req, characters, charIssues);
                    charSummary = support.summarize(characters);
                    truth = truthGen.generate(req, charSummary);
                }

                if (needRegenTimeline) {
                    checkCancelled(cancelFlag);
                    timeline = timelineGen.repair(req, charSummary, truth, timeline,
                        mergeIssues(timelineIssues, charIssues));
                }

                if (needRegenClues) {
                    checkCancelled(cancelFlag);
                    String newTlSummary = support.summarize(timeline);
                    clues = clueGen.repair(req, charSummary, newTlSummary, truth, clues, clueIssues);
                }

                // 重新检测
                allIssues = runSmallModelCheck(characters, timeline, clues, truth);
                String recheckTlSummary = support.summarize(timeline);

                // ── 质量比较：保留最佳版本 ──
                List<LogicIssue> actionableNow = filterActionable(allIssues);
                int currentScore = scoreIssues(actionableNow);
                if (currentScore > bestScore) {
                    log.info("修复成功，问题评分从 {} 提升到 {}，更新最佳版本", bestScore, currentScore);
                    bestCharacters = copyCharacters(characters);
                    bestCharSummary = charSummary;
                    bestTruth = truth;
                    bestTimeline = copyTimeline(timeline);
                    bestTlSummary = recheckTlSummary;
                    bestClues = copyClues(clues);
                    bestIssues = actionableNow;
                    bestScore = currentScore;
                } else if (currentScore < bestScore) {
                    log.warn("修复后退化（评分 {} → {}），将回退到最佳版本并终止修复", bestScore, currentScore);
                    // 回退到最佳版本
                    characters = copyCharacters(bestCharacters);
                    charSummary = bestCharSummary;
                    truth = bestTruth;
                    timeline = copyTimeline(bestTimeline);
                    clues = copyClues(bestClues);
                    allIssues = bestIssues;
                    tlSummary = bestTlSummary;
                    break;
                } else {
                    // 持平：更新引用（因为 charSummary/tlSummary 可能变化），但保留更早版本为好
                    log.info("修复后持平（评分 {}），保留更早版本", currentScore);
                    characters = copyCharacters(bestCharacters);
                    charSummary = bestCharSummary;
                    truth = bestTruth;
                    timeline = copyTimeline(bestTimeline);
                    clues = copyClues(bestClues);
                    allIssues = bestIssues;
                    tlSummary = bestTlSummary;
                    break;
                }
            }

            // 确保使用最佳版本
            characters = bestCharacters;
            charSummary = bestCharSummary;
            truth = bestTruth;
            timeline = bestTimeline;
            tlSummary = bestTlSummary;
            clues = bestClues;
            allIssues = bestIssues;

            if (!allIssues.isEmpty()) {
                log.info("修复结束，剩余 {} 个未解决问题（均为 WARNING 或已用尽修复轮次）", allIssues.size());
            }
        } else {
            // 纯大模型模式：也运行检测，但仅记录不修复
            allIssues = runSmallModelCheck(characters, timeline, clues, truth);
        }

        // ──── Step 9: 识别受害者与凶手 ────
        GameCharacter victim = characters.stream()
            .filter(c -> c.roleType() == RoleType.VICTIM)
            .findFirst().orElse(null);
        GameCharacter murderer = characters.stream()
            .filter(c -> c.roleType() == RoleType.MURDERER)
            .findFirst().orElse(null);

        // ──── Step 10: 构建 ScriptPackage ────
        String scriptId = UUID.randomUUID().toString().substring(0, 8);
        ScriptPackage rawPkg = new ScriptPackage(
            new Meta(scriptId, req.theme() + "之谜", req.theme(), req.era(),
                req.playerCount(), req.durationHours(), req.horrorLevel(),
                null, LocalDateTime.now(), mode, 0, rounds),
            characters, victim, murderer, timeline, truth, clues,
            scripts, hostManual, endings, allIssues
        );

        // ──── Step 11: 难度评分 ────
        if (progress != null) progress.accept(GenerationProgress.progress("score", "正在进行难度评分…"));
        DifficultyReport difficulty = difficultyScorer.score(rawPkg);
        int critical = (int) allIssues.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
        int warnCount = (int) allIssues.stream().filter(i -> i.severity() == Severity.WARNING).count();
        double logicScore = allIssues.isEmpty() ? 100.0
            : Math.max(0, 100 - critical * 20 - warnCount * 5);

        Meta finalMeta = new Meta(scriptId, rawPkg.meta().title(), req.theme(), req.era(),
            req.playerCount(), req.durationHours(), req.horrorLevel(),
            difficulty, LocalDateTime.now(), mode, logicScore, rounds);

        log.info("========== 剧本生成完成 ==========");
        log.info("逻辑评分：{}，难度：{}，生成轮次：{}", logicScore, difficulty.level(), rounds);

        ScriptPackage finalPkg = new ScriptPackage(finalMeta, characters, victim, murderer, timeline, truth, clues,
            scripts, hostManual, endings, allIssues);
        if (progress != null) progress.accept(GenerationProgress.done(finalPkg));
        return finalPkg;
    }

    /**
     * 运行所有小模型检测器，返回合并后的问题列表。
     */
    private List<LogicIssue> runSmallModelCheck(List<GameCharacter> characters, List<TimelineEvent> timeline,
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
    private boolean hasActionableIssues(List<LogicIssue> allIssues) {
        long critical = allIssues.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
        long warning = allIssues.stream().filter(i -> i.severity() == Severity.WARNING).count();
        return critical > 0 || warning >= MIN_WARNING_THRESHOLD;
    }

    /** 过滤出可触发修复的问题（排除 INFO，并应用 WARNING 阈值规则） */
    private List<LogicIssue> filterActionable(List<LogicIssue> allIssues) {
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
    private Set<IssueType> getActionableTypes(List<LogicIssue> allIssues) {
        return filterActionable(allIssues).stream()
            .map(LogicIssue::type)
            .collect(Collectors.toSet());
    }

    /** 过滤出指定类型的问题 */
    private List<LogicIssue> filterByType(List<LogicIssue> all, IssueType... types) {
        Set<IssueType> typeSet = Set.of(types);
        return all.stream().filter(i -> typeSet.contains(i.type())).collect(Collectors.toList());
    }

    private List<LogicIssue> mergeIssues(List<LogicIssue> a, List<LogicIssue> b) {
        List<LogicIssue> merged = new ArrayList<>(a);
        merged.addAll(b);
        return merged;
    }

    /**
     * 对问题列表打分：CRITICAL = -20, WARNING = -5, INFO = -1。
     * 分数越高越好（0 = 没有问题）。
     */
    private int scoreIssues(List<LogicIssue> issues) {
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

    // ───────────────── 深拷贝工具（避免引用污染） ─────────────────

    private List<GameCharacter> copyCharacters(List<GameCharacter> src) {
        List<GameCharacter> copy = new ArrayList<>();
        for (GameCharacter c : src) {
            List<Relation> relCopy = c.relations() == null ? List.of()
                : c.relations().stream()
                    .map(r -> new Relation(r.target(), r.relation(), r.detail()))
                    .toList();
            copy.add(new GameCharacter(c.id(), c.name(), c.age(), c.gender(), c.occupation(),
                c.appearance(), c.personality(), c.background(), c.secretMission(),
                relCopy, c.roleType()));
        }
        return copy;
    }

    private List<TimelineEvent> copyTimeline(List<TimelineEvent> src) {
        List<TimelineEvent> copy = new ArrayList<>();
        for (TimelineEvent e : src) {
            List<String> involved = e.involved() == null ? List.of() : new ArrayList<>(e.involved());
            copy.add(new TimelineEvent(e.time(), e.event(), involved));
        }
        return copy;
    }

    private List<ClueCard> copyClues(List<ClueCard> src) {
        List<ClueCard> copy = new ArrayList<>();
        for (ClueCard c : src) {
            copy.add(new ClueCard(c.id(), c.round(), c.type(), c.location(),
                c.content(), c.isPublic(), c.relatedCharacter(), c.hint()));
        }
        return copy;
    }

    /** 若取消标志已置位，抛出中断异常以中止生成。 */
    private void checkCancelled(AtomicBoolean cancelFlag) {
        if (cancelFlag != null && cancelFlag.get()) {
            throw new GenerationCancelledException();
        }
    }
}