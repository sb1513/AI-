package com.murder.designer.service;

import com.murder.designer.llm.*;
import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 剧本编辑服务：从 OrchestratorService 拆分而来。
 * <p>
 * 职责：手动编辑各模块（增删改）、单模块重新生成、AI 定向修改。
 * 所有编辑操作完成后均通过 {@link ScoringService} 重新检测和评分。
 * </p>
 */
@Service
public class ScriptEditService {

    private static final Logger log = LoggerFactory.getLogger(ScriptEditService.class);

    private final CharacterGenerator characterGen;
    private final TruthGenerator truthGen;
    private final TimelineGenerator timelineGen;
    private final ClueGenerator clueGen;
    private final ScriptGenerator scriptGen;
    private final EndingGenerator endingGen;
    private final HostManualGenerator hostManualGen;
    private final GeneratorSupport support;
    private final DeepSeekClient deepSeekClient;
    private final PromptFactory promptFactory;
    private final ScoringService scoring;

    public ScriptEditService(
        CharacterGenerator characterGen,
        TruthGenerator truthGen,
        TimelineGenerator timelineGen,
        ClueGenerator clueGen,
        ScriptGenerator scriptGen,
        EndingGenerator endingGen,
        HostManualGenerator hostManualGen,
        GeneratorSupport support,
        DeepSeekClient deepSeekClient,
        PromptFactory promptFactory,
        ScoringService scoring
    ) {
        this.characterGen = characterGen;
        this.truthGen = truthGen;
        this.timelineGen = timelineGen;
        this.clueGen = clueGen;
        this.scriptGen = scriptGen;
        this.endingGen = endingGen;
        this.hostManualGen = hostManualGen;
        this.support = support;
        this.deepSeekClient = deepSeekClient;
        this.promptFactory = promptFactory;
        this.scoring = scoring;
    }

    // ───────────────── 单模块重新生成 ─────────────────

    /**
     * 重新生成剧本的某个模块（角色/线索/时间线/个人剧本/结局/主持人手册），
     * 保持其余部分不变，并重新执行小模型检测和难度评分。
     *
     * @param pkg    原始剧本包
     * @param module 模块名称：characters / clues / timeline / scripts / endings / manual
     * @param req    原始请求（用于 LLM 上下文）
     * @return 更新后的完整剧本包
     */
    public ScriptPackage regenerateModule(ScriptPackage pkg, String module, GenerateRequest req) {
        log.info("========== 单模块重新生成: {} ==========", module);

        List<GameCharacter> characters = pkg.characters();
        String truth = pkg.truth();
        List<TimelineEvent> timeline = pkg.timeline();
        List<ClueCard> clues = pkg.clueCards();
        Map<String, CharacterScript> scripts = pkg.characterScripts();
        List<Ending> endings = pkg.endings();
        HostManual hostManual = pkg.hostManual();

        String charSummary = support.summarize(characters);
        String tlSummary = support.summarize(timeline);

        switch (module) {
            case "characters" -> {
                characters = characterGen.generate(req);
                charSummary = support.summarize(characters);
                truth = truthGen.generate(req, charSummary);
            }
            case "clues" -> {
                clues = clueGen.generate(req, charSummary, tlSummary, truth);
            }
            case "timeline" -> {
                timeline = timelineGen.generate(req, charSummary, truth);
                tlSummary = support.summarize(timeline);
            }
            case "scripts" -> {
                scripts = scriptGen.generate(req, charSummary, tlSummary, truth);
            }
            case "endings" -> {
                endings = endingGen.generate(req, truth);
            }
            case "manual" -> {
                hostManual = hostManualGen.generate(req, tlSummary, truth);
            }
            default -> throw new IllegalArgumentException("不支持的模块: " + module);
        }

        // 重新检测
        List<LogicIssue> allIssues = scoring.runSmallModelCheck(characters, timeline, clues, truth);

        // 重新构建 Meta
        GameCharacter victim = characters.stream()
            .filter(c -> c.roleType() == RoleType.VICTIM)
            .findFirst().orElse(null);
        GameCharacter murderer = characters.stream()
            .filter(c -> c.roleType() == RoleType.MURDERER)
            .findFirst().orElse(null);

        ScriptPackage rawPkg = new ScriptPackage(
            pkg.meta(), characters, victim, murderer, timeline, truth, clues,
            scripts, hostManual, endings, allIssues
        );

        DifficultyReport difficulty = scoring.scoreDifficulty(rawPkg, req.targetDifficulty());
        double logicScore = scoring.computeLogicScore(allIssues);

        Meta finalMeta = new Meta(pkg.meta().scriptId(), pkg.meta().title(), pkg.meta().theme(),
            pkg.meta().era(), pkg.meta().playerCount(), pkg.meta().durationHours(),
            pkg.meta().horrorLevel(), difficulty, java.time.LocalDateTime.now(), pkg.meta().mode(),
            logicScore, pkg.meta().generationRounds());

        return new ScriptPackage(finalMeta, characters, victim, murderer, timeline, truth, clues,
            scripts, hostManual, endings, allIssues);
    }

    /**
     * 更新剧本中的线索卡列表（增删改），并重新检测和评分。
     */
    public ScriptPackage updateClues(ScriptPackage pkg, List<ClueCard> newClues, GenerateRequest req) {
        log.info("========== 更新线索卡: {}→{} ==========", pkg.clueCards().size(), newClues.size());

        List<LogicIssue> allIssues = scoring.runSmallModelCheck(pkg.characters(), pkg.timeline(), newClues, pkg.truth());

        ScriptPackage rawPkg = new ScriptPackage(
            pkg.meta(), pkg.characters(), pkg.victim(), pkg.murderer(), pkg.timeline(),
            pkg.truth(), newClues, pkg.characterScripts(), pkg.hostManual(), pkg.endings(), allIssues
        );

        return scoring.rebuildWithScoring(pkg, rawPkg, null, null, null,
            pkg.timeline(), pkg.truth(), newClues, pkg.characterScripts(),
            pkg.hostManual(), pkg.endings(), allIssues, req);
    }

    // ───────────────── 全模块手动编辑 ─────────────────

    /**
     * 更新剧本中的角色列表（增删改），并重新检测和评分。
     */
    public ScriptPackage updateCharacters(ScriptPackage pkg, List<GameCharacter> newCharacters, GenerateRequest req) {
        log.info("========== 更新角色: {}→{} ==========", pkg.characters().size(), newCharacters.size());

        GameCharacter victim = newCharacters.stream()
            .filter(c -> c.roleType() == RoleType.VICTIM).findFirst().orElse(null);
        GameCharacter murderer = newCharacters.stream()
            .filter(c -> c.roleType() == RoleType.MURDERER).findFirst().orElse(null);

        List<LogicIssue> allIssues = scoring.runSmallModelCheck(newCharacters, pkg.timeline(), pkg.clueCards(), pkg.truth());

        ScriptPackage rawPkg = new ScriptPackage(
            pkg.meta(), newCharacters, victim, murderer, pkg.timeline(),
            pkg.truth(), pkg.clueCards(), pkg.characterScripts(), pkg.hostManual(), pkg.endings(), allIssues
        );

        return scoring.rebuildWithScoring(pkg, rawPkg, newCharacters, victim, murderer,
            pkg.timeline(), pkg.truth(), pkg.clueCards(), pkg.characterScripts(),
            pkg.hostManual(), pkg.endings(), allIssues, req);
    }

    /**
     * 更新剧本中的时间线（增删改），并重新检测和评分。
     */
    public ScriptPackage updateTimeline(ScriptPackage pkg, List<TimelineEvent> newTimeline, GenerateRequest req) {
        log.info("========== 更新时间线: {}→{} ==========", pkg.timeline().size(), newTimeline.size());

        List<LogicIssue> allIssues = scoring.runSmallModelCheck(pkg.characters(), newTimeline, pkg.clueCards(), pkg.truth());

        return scoring.rebuildWithScoring(pkg, null, null, null, null,
            newTimeline, pkg.truth(), pkg.clueCards(), pkg.characterScripts(),
            pkg.hostManual(), pkg.endings(), allIssues, req);
    }

    /**
     * 更新剧本中的角色个人剧本（增删改），并重新评分。
     */
    public ScriptPackage updateScripts(ScriptPackage pkg, Map<String, CharacterScript> newScripts, GenerateRequest req) {
        log.info("========== 更新个人剧本: {}→{} ==========", pkg.characterScripts().size(), newScripts.size());

        List<LogicIssue> allIssues = pkg.logicIssues();

        return scoring.rebuildWithScoring(pkg, null, null, null, null,
            pkg.timeline(), pkg.truth(), pkg.clueCards(), newScripts,
            pkg.hostManual(), pkg.endings(), allIssues, req);
    }

    /**
     * 更新剧本中的结局分支（增删改），并重新评分。
     */
    public ScriptPackage updateEndings(ScriptPackage pkg, List<Ending> newEndings, GenerateRequest req) {
        log.info("========== 更新结局分支: {}→{} ==========", pkg.endings().size(), newEndings.size());

        List<LogicIssue> allIssues = pkg.logicIssues();

        return scoring.rebuildWithScoring(pkg, null, null, null, null,
            pkg.timeline(), pkg.truth(), pkg.clueCards(), pkg.characterScripts(),
            pkg.hostManual(), newEndings, allIssues, req);
    }

    /**
     * 更新剧本中的主持人手册，并重新评分。
     */
    public ScriptPackage updateHostManual(ScriptPackage pkg, HostManual newManual, GenerateRequest req) {
        log.info("========== 更新主持人手册 ==========");

        List<LogicIssue> allIssues = pkg.logicIssues();

        return scoring.rebuildWithScoring(pkg, null, null, null, null,
            pkg.timeline(), pkg.truth(), pkg.clueCards(), pkg.characterScripts(),
            newManual, pkg.endings(), allIssues, req);
    }

    /**
     * 更新剧本中的真相文本，并重新检测和评分。
     */
    public ScriptPackage updateTruth(ScriptPackage pkg, String newTruth, GenerateRequest req) {
        log.info("========== 更新案件真相 ==========");

        List<LogicIssue> allIssues = scoring.runSmallModelCheck(pkg.characters(), pkg.timeline(), pkg.clueCards(), newTruth);

        return scoring.rebuildWithScoring(pkg, null, null, null, null,
            pkg.timeline(), newTruth, pkg.clueCards(), pkg.characterScripts(),
            pkg.hostManual(), pkg.endings(), allIssues, req);
    }

    // ───────────────── AI 定向修改 ─────────────────

    /**
     * AI 定向修改某个模块：用户给出自然语言指令，AI 据此修改指定模块内容。
     *
     * @param pkg        原始剧本包
     * @param module     模块名称：characters / timeline / clues / scripts / endings / manual / truth
     * @param instruction 用户的修改指令（自然语言）
     * @param req        原始请求
     * @return 更新后的完整剧本包
     */
    public ScriptPackage aiEditModule(ScriptPackage pkg, String module, String instruction, GenerateRequest req) {
        log.info("========== AI 定向修改模块: {} ==========", module);
        log.info("修改指令: {}", instruction);

        String currentDataJson;
        String contextJson;

        switch (module) {
            case "characters" -> {
                currentDataJson = support.summarize(pkg.characters());
                contextJson = "{\"timeline\":" + support.summarize(pkg.timeline())
                    + ",\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "timeline" -> {
                currentDataJson = support.summarize(pkg.timeline());
                contextJson = "{\"characters\":" + support.summarize(pkg.characters())
                    + ",\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "clues" -> {
                currentDataJson = support.summarize(pkg.clueCards());
                contextJson = "{\"characters\":" + support.summarize(pkg.characters())
                    + ",\"timeline\":" + support.summarize(pkg.timeline())
                    + ",\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "scripts" -> {
                currentDataJson = support.summarize(pkg.characterScripts());
                contextJson = "{\"characters\":" + support.summarize(pkg.characters())
                    + ",\"timeline\":" + support.summarize(pkg.timeline())
                    + ",\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "endings" -> {
                currentDataJson = support.summarize(pkg.endings());
                contextJson = "{\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "manual" -> {
                currentDataJson = support.summarize(pkg.hostManual());
                contextJson = "{\"timeline\":" + support.summarize(pkg.timeline())
                    + ",\"truth\":" + support.summarize(pkg.truth()) + "}";
            }
            case "truth" -> {
                currentDataJson = "{\"truth\":" + support.summarize(pkg.truth()) + "}";
                contextJson = "{\"characters\":" + support.summarize(pkg.characters())
                    + ",\"timeline\":" + support.summarize(pkg.timeline()) + "}";
            }
            default -> throw new IllegalArgumentException("不支持的模块: " + module);
        }

        String aiResponse = deepSeekClient.chatForJson(
            promptFactory.aiEditModule(req, module, instruction, currentDataJson, contextJson), 0.7);

        switch (module) {
            case "characters" -> {
                List<GameCharacter> newChars = support.parseList(aiResponse, "characters", GameCharacter.class);
                return updateCharacters(pkg, newChars, req);
            }
            case "timeline" -> {
                List<TimelineEvent> newTl = support.parseList(aiResponse, "timeline", TimelineEvent.class);
                return updateTimeline(pkg, newTl, req);
            }
            case "clues" -> {
                List<ClueCard> newClues = support.parseList(aiResponse, "clueCards", ClueCard.class);
                return updateClues(pkg, newClues, req);
            }
            case "scripts" -> {
                Map<String, CharacterScript> newScripts = support.parseMap(aiResponse, "scripts", CharacterScript.class);
                return updateScripts(pkg, newScripts, req);
            }
            case "endings" -> {
                List<Ending> newEndings = support.parseList(aiResponse, "endings", Ending.class);
                return updateEndings(pkg, newEndings, req);
            }
            case "manual" -> {
                HostManual newManual = support.parseValue(aiResponse, "hostManual", HostManual.class);
                return updateHostManual(pkg, newManual, req);
            }
            case "truth" -> {
                String newTruth = support.parseValue(aiResponse, "truth", String.class);
                return updateTruth(pkg, newTruth, req);
            }
            default -> throw new IllegalArgumentException("不支持的模块: " + module);
        }
    }
}
