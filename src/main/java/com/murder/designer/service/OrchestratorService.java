package com.murder.designer.service;

import com.murder.designer.llm.*;
import com.murder.designer.model.*;
import com.murder.designer.smallmodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 编排服务：协调大模型（DeepSeek）生成与小模型（逻辑检测+评分）协同工作。
 * <p>
 * 流程：
 * 1. 大模型依次生成：角色 → 真相 → 时间线 → 线索卡 → 个人剧本 → 结局 → 主持人手册
 * 2. 协同模式下，小模型检测 → 若发现问题 → 回传大模型修复 → 再检测（最多 3 轮）
 * 3. 难度评分
 * 4. 组装完整 ScriptPackage
 * </p>
 */
@Service
public class OrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorService.class);
    private static final int MAX_REPAIR_ROUNDS = 3;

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
        return generate(req, null);
    }

    /**
     * 执行完整的剧本生成流程，并通过 Consumer 实时反馈进度。
     *
     * @param req      用户需求
     * @param progress 进度回调（可为 null）
     * @return 完整剧本包
     */
    public ScriptPackage generate(GenerateRequest req, Consumer<GenerationProgress> progress) {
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

        // ──── Step 2: 生成真相 ────
        if (progress != null) progress.accept(GenerationProgress.progress("truth", "正在生成案件真相…"));
        String truth = truthGen.generate(req, charSummary);

        // ──── Step 3: 生成时间线 ────
        if (progress != null) progress.accept(GenerationProgress.progress("timeline", "正在生成案件时间线…"));
        List<TimelineEvent> timeline = timelineGen.generate(req, charSummary, truth);

        // ──── Step 4: 生成线索卡 ────
        String tlSummary = support.summarize(timeline);
        if (progress != null) progress.accept(GenerationProgress.progress("clues", "正在生成线索卡…"));
        List<ClueCard> clues = clueGen.generate(req, charSummary, tlSummary, truth);

        // ──── Step 5: 生成个人剧本 ────
        if (progress != null) progress.accept(GenerationProgress.progress("scripts", "正在生成角色个人剧本…"));
        Map<String, CharacterScript> scripts = scriptGen.generate(req, charSummary, tlSummary, truth);

        // ──── Step 6: 生成结局 ────
        if (progress != null) progress.accept(GenerationProgress.progress("endings", "正在生成结局分支…"));
        List<Ending> endings = endingGen.generate(req, truth);

        // ──── Step 7: 生成主持人手册 ────
        if (progress != null) progress.accept(GenerationProgress.progress("manual", "正在生成主持人手册…"));
        HostManual hostManual = hostManualGen.generate(req, tlSummary, truth);

        // ──── Step 8: 小模型检测（协同模式） ────
        if (progress != null) progress.accept(GenerationProgress.progress("check", "正在进行小模型逻辑检测…"));
        if (mode == GenerationMode.LLM_SMALL_COOP) {
            rounds = 1;
            allIssues = runSmallModelCheck(characters, timeline, clues, truth);

            // 修复循环
            int repairRound = 0;
            while (!allIssues.isEmpty() && repairRound < MAX_REPAIR_ROUNDS) {
                repairRound++;
                log.info("修复轮次 {}/{}，发现 {} 个问题", repairRound, MAX_REPAIR_ROUNDS, allIssues.size());
                rounds++;
                if (progress != null) progress.accept(GenerationProgress.progress("repair", "发现 " + allIssues.size() + " 个问题，正在修复（第 " + repairRound + " 轮）…"));

                // 把问题反馈给大模型进行修复（重新生成受影响的模块）
                // 简化策略：只重新生成时间线和线索卡（最常见的矛盾来源）
                timeline = timelineGen.generate(req, charSummary, truth);
                clues = clueGen.generate(req, charSummary, support.summarize(timeline), truth);

                allIssues = runSmallModelCheck(characters, timeline, clues, truth);
            }

            if (!allIssues.isEmpty()) {
                log.warn("修复轮次已用完，仍有 {} 个未解决问题", allIssues.size());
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
        double logicScore = allIssues.isEmpty() ? 100.0
            : Math.max(0, 100 - critical * 20 - (allIssues.size() - critical) * 5);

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
}
