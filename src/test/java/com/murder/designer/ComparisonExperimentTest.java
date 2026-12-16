package com.murder.designer;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.murder.designer.llm.*;
import com.murder.designer.model.*;
import com.murder.designer.service.OrchestratorService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * <h1>LLM_ONLY vs LLM_SMALL_COOP 对比实验</h1>
 * <p>
 * 用程序化正例/反例数据集，在 Mock LLM 条件下离线运行 A/B 对比实验，
 * 收集逻辑评分、问题检出数、修复轮次、耗时、难度分布等指标，
 * 输出结构化 JSON 对比报告。
 * </p>
 *
 * <h2>实验场景</h2>
 * <ol>
 *   <li>良好剧本（基线）— 无已知问题，测试两种模式在理想输入下的行为</li>
 *   <li>时间线矛盾 — 倒序/共现冲突，测试协同模式修复能力</li>
 *   <li>冗余线索 — 高度相似的线索对，测试去重修复</li>
 *   <li>孤立线索 — 线索未关联角色，测试线索链闭环修复</li>
 *   <li>动机不一致 — 角色性格与行为不符，测试动机一致性修复</li>
 * </ol>
 */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("LLM_ONLY vs LLM_SMALL_COOP 对比实验")
class ComparisonExperimentTest {

    @Autowired
    private OrchestratorService orchestrator;

    @MockBean
    private CharacterGenerator characterGen;
    @MockBean
    private TruthGenerator truthGen;
    @MockBean
    private TimelineGenerator timelineGen;
    @MockBean
    private ClueGenerator clueGen;
    @MockBean
    private ScriptGenerator scriptGen;
    @MockBean
    private EndingGenerator endingGen;
    @MockBean
    private HostManualGenerator hostManualGen;

    private static final ObjectMapper MAPPER = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);

    /** 累积所有场景的实验结果 */
    private static final List<ScenarioResult> ALL_RESULTS = new ArrayList<>();
    private static final String REPORT_PATH = "target/comparison-report.json";

    // ═══════════════════════════════════════════════════════════════
    // 场景定义
    // ═══════════════════════════════════════════════════════════════

    @Test
    @Order(1)
    @DisplayName("场景1：良好剧本（基线对照）")
    void scenario1WellFormed() {
        ScenarioResult result = runScenario(
            "良好剧本（基线对照）",
            new GenerateRequest("豪门恩怨", 6, 3, "民国", 3, null, null),
            // 角色/时间线/线索/真相都是良好数据
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。",
            // COOP 修复后的数据（与初始相同，因为已经是良好数据）
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。"
        );
        ALL_RESULTS.add(result);
    }

    @Test
    @Order(2)
    @DisplayName("场景2：时间线矛盾（倒序 + 共现冲突）")
    void scenario2TimelineConflict() {
        // 时间线倒序 + 共现冲突
        List<TimelineEvent> badTimeline = new ArrayList<>();
        badTimeline.addAll(TestDataFactory.reversedOrderTimeline());
        badTimeline.addAll(TestDataFactory.cooccurrenceConflictTimeline());

        ScenarioResult result = runScenario(
            "时间线矛盾",
            new GenerateRequest("豪门恩怨", 6, 3, "民国", 3, null, null),
            TestDataFactory.wellFormedCharacters(),
            badTimeline,
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。",
            // COOP 修复：使用良好时间线和线索
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。"
        );
        ALL_RESULTS.add(result);
    }

    @Test
    @Order(3)
    @DisplayName("场景3：冗余线索（高度相似线索对）")
    void scenario3RedundantClues() {
        ScenarioResult result = runScenario(
            "冗余线索",
            new GenerateRequest("豪门恩怨", 6, 3, "民国", 3, null, null),
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.redundantClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。",
            // COOP 修复：使用良好线索
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。"
        );
        ALL_RESULTS.add(result);
    }

    @Test
    @Order(4)
    @DisplayName("场景4：孤立线索（线索未关联角色）")
    void scenario4OrphanClues() {
        // 孤立线索场景使用 charactersWithIsolated（含孤立角色）
        ScenarioResult result = runScenario(
            "孤立线索",
            new GenerateRequest("豪门恩怨", 6, 3, "民国", 3, null, null),
            TestDataFactory.charactersWithIsolated(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.orphanClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。",
            // COOP 修复
            TestDataFactory.wellFormedCharacters(),
            TestDataFactory.wellOrderedTimeline(),
            TestDataFactory.distinctClues(),
            "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。"
        );
        ALL_RESULTS.add(result);
    }

    @Test
    @Order(5)
    @DisplayName("场景5：动机不一致（性格与行为不符）")
    void scenario5MotiveInconsistency() {
        ScenarioResult result = runScenario(
            "动机不一致",
            new GenerateRequest("豪门恩怨", 6, 3, "民国", 3, null, null),
            TestDataFactory.unmotivatedCharacters(),
            TestDataFactory.unmotivatedTimeline(),
            TestDataFactory.distinctClues(),
            TestDataFactory.unmotivatedTruth(),
            // COOP 修复：使用动机一致数据
            TestDataFactory.motivatedCharacters(),
            TestDataFactory.motivatedTimeline(),
            TestDataFactory.distinctClues(),
            TestDataFactory.motivatedTruth()
        );
        ALL_RESULTS.add(result);
    }

    @Test
    @Order(6)
    @DisplayName("场景6：复杂剧本（8人 18条线索）")
    void scenario6Complex() {
        ScriptPackage complex = TestDataFactory.complexPackage();
        ScenarioResult result = runScenario(
            "复杂剧本（8人 18条线索）",
            new GenerateRequest("民国豪门", 8, 4, "民国", 5, "加入家族恩怨与商业阴谋", null),
            complex.characters(), complex.timeline(), complex.clueCards(), complex.truth(),
            complex.characters(), complex.timeline(), complex.clueCards(), complex.truth()
        );
        ALL_RESULTS.add(result);
    }

    // ═══════════════════════════════════════════════════════════════
    // 汇总报告
    // ═══════════════════════════════════════════════════════════════

    @Test
    @Order(99)
    @DisplayName("输出对比实验汇总报告")
    void generateReport() throws Exception {
        ExperimentReport report = new ExperimentReport(
            "LLM_ONLY vs LLM_SMALL_COOP 对比实验",
            LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            "通过程序化正例/反例数据集，在 Mock LLM 条件下离线对比两种生成模式的逻辑质量与修复能力。",
            ALL_RESULTS,
            buildSummary()
        );

        // 确保 target 目录存在
        new File("target").mkdirs();
        MAPPER.writeValue(new File(REPORT_PATH), report);

        System.out.println("\n" + "=".repeat(80));
        System.out.println("          LLM_ONLY vs LLM_SMALL_COOP 对比实验报告");
        System.out.println("=".repeat(80));

        // 表格头
        System.out.printf("%-20s | %10s | %10s | %8s | %7s | %10s | %10s%n",
            "场景", "ONLY评分", "COOP评分", "ONLY问题", "修复轮", "ONLY耗时ms", "COOP耗时ms");
        System.out.println("-".repeat(80));

        for (ScenarioResult r : ALL_RESULTS) {
            System.out.printf("%-20s | %10.1f | %10.1f | %8d | %7d | %10d | %10d%n",
                truncate(r.scenarioName, 20),
                r.llmOnly.logicScore,
                r.llmSmallCoop.logicScore,
                r.llmOnly.totalIssues,
                r.llmSmallCoop.generationRounds,
                r.llmOnly.elapsedMs,
                r.llmSmallCoop.elapsedMs);
        }

        System.out.println("-".repeat(80));

        ExperimentSummary s = buildSummary();
        System.out.printf("%-20s | %10.1f | %10.1f | %8.1f | %7s | %10.0f | %10.0f%n",
            "平均",
            s.avgLogicScoreLLMOnly, s.avgLogicScoreLLMSmallCoop,
            s.avgIssuesLLMOnly, "-",
            s.avgTimeLLMOnlyMs, s.avgTimeLLMSmallCoopMs);

        System.out.println("\n汇总：");
        System.out.printf("  逻辑评分提升：%.1f → %.1f (+%.1f)%n",
            s.avgLogicScoreLLMOnly, s.avgLogicScoreLLMSmallCoop,
            s.avgLogicScoreLLMSmallCoop - s.avgLogicScoreLLMOnly);
        System.out.printf("  平均问题数减少：%.1f → %.1f (%.0f%%)%n",
            s.avgIssuesLLMOnly, s.avgIssuesLLMSmallCoop,
            s.avgIssuesLLMOnly > 0
                ? (s.avgIssuesLLMOnly - s.avgIssuesLLMSmallCoop) / s.avgIssuesLLMOnly * 100
                : 0);
        System.out.printf("  平均耗时增加：%.0f → %.0f ms (+%.0f%%)%n",
            s.avgTimeLLMOnlyMs, s.avgTimeLLMSmallCoopMs,
            s.avgTimeLLMOnlyMs > 0
                ? (s.avgTimeLLMSmallCoopMs - s.avgTimeLLMOnlyMs) / s.avgTimeLLMOnlyMs * 100
                : 0);
        System.out.printf("  难度分布（ONLY）：%s%n", s.difficultyDistLLMOnly);
        System.out.printf("  难度分布（COOP）：%s%n", s.difficultyDistLLMSmallCoop);
        System.out.printf("  问题类型分布（ONLY）：%s%n", s.issueTypeDistLLMOnly);
        System.out.printf("  问题类型分布（COOP）：%s%n", s.issueTypeDistLLMSmallCoop);
        System.out.println("\n报告已保存至：" + new File(REPORT_PATH).getAbsolutePath());
        System.out.println("=".repeat(80) + "\n");
    }

    // ═══════════════════════════════════════════════════════════════
    // 实验运行核心方法
    // ═══════════════════════════════════════════════════════════════

    /**
     * 对单个场景运行 LLM_ONLY 和 LLM_SMALL_COOP 两种模式并收集结果。
     *
     * @param scenarioName      场景名称
     * @param req               请求参数（mode 会被覆盖）
     * @param initChars         初始角色数据
     * @param initTimeline      初始时间线
     * @param initClues         初始线索卡
     * @param initTruth         初始真相
     * @param fixedChars        COOP 修复后角色（第二轮 Mock 返回）
     * @param fixedTimeline     COOP 修复后时间线
     * @param fixedClues        COOP 修复后线索卡
     * @param fixedTruth        COOP 修复后真相
     */
    private ScenarioResult runScenario(
        String scenarioName,
        GenerateRequest req,
        List<GameCharacter> initChars, List<TimelineEvent> initTimeline,
        List<ClueCard> initClues, String initTruth,
        List<GameCharacter> fixedChars, List<TimelineEvent> fixedTimeline,
        List<ClueCard> fixedClues, String fixedTruth
    ) {
        // ── LLM_ONLY 模式 ──
        resetMocks();
        stubGeneratorsForSingleRun(initChars, initTimeline, initClues, initTruth);

        GenerateRequest reqOnly = new GenerateRequest(req.theme(), req.playerCount(),
            req.durationHours(), req.era(), req.horrorLevel(),
            req.extraRequirements(), GenerationMode.LLM_ONLY);

        long t0 = System.currentTimeMillis();
        ScriptPackage pkgOnly = orchestrator.generate(reqOnly);
        long t1 = System.currentTimeMillis();

        ModeMetrics llmOnly = collectMetrics(pkgOnly, t1 - t0);

        // ── LLM_SMALL_COOP 模式 ──
        resetMocks();
        stubGeneratorsForCoop(initChars, initTimeline, initClues, initTruth,
            fixedChars, fixedTimeline, fixedClues, fixedTruth);

        GenerateRequest reqCoop = new GenerateRequest(req.theme(), req.playerCount(),
            req.durationHours(), req.era(), req.horrorLevel(),
            req.extraRequirements(), GenerationMode.LLM_SMALL_COOP);

        long t2 = System.currentTimeMillis();
        ScriptPackage pkgCoop = orchestrator.generate(reqCoop);
        long t3 = System.currentTimeMillis();

        ModeMetrics llmSmallCoop = collectMetrics(pkgCoop, t3 - t2);

        // ── 计算 Delta ──
        ScenarioDelta delta = new ScenarioDelta(
            llmSmallCoop.logicScore - llmOnly.logicScore,
            llmOnly.totalIssues - llmSmallCoop.totalIssues,
            llmOnly.elapsedMs > 0
                ? Math.round((llmSmallCoop.elapsedMs - llmOnly.elapsedMs) * 100.0 / llmOnly.elapsedMs)
                : 0
        );

        return new ScenarioResult(scenarioName, req, llmOnly, llmSmallCoop, delta);
    }

    private void resetMocks() {
        reset(characterGen, truthGen, timelineGen, clueGen, scriptGen, endingGen, hostManualGen);
    }

    /** 为单次 LLM_ONLY 运行注入 Mock */
    private void stubGeneratorsForSingleRun(List<GameCharacter> chars, List<TimelineEvent> tl,
                                             List<ClueCard> clues, String truth) {
        when(characterGen.generate(any())).thenReturn(chars);
        when(truthGen.generate(any(), anyString())).thenReturn(truth);
        when(timelineGen.generate(any(), anyString(), anyString())).thenReturn(tl);
        when(clueGen.generate(any(), anyString(), anyString(), anyString())).thenReturn(clues);
        when(scriptGen.generate(any(), anyString(), anyString(), anyString()))
            .thenReturn(stubScripts(chars));
        when(endingGen.generate(any(), anyString()))
            .thenReturn(stubEndings());
        when(hostManualGen.generate(any(), anyString(), anyString()))
            .thenReturn(stubManual());
    }

    /**
     * 为 COOP 模式注入 Mock：首次调用返回有问题的数据，后续调用返回修复后的数据。
     * 这样协同模式的修复循环才能真正"修复"问题。
     */
    private void stubGeneratorsForCoop(
        List<GameCharacter> initChars, List<TimelineEvent> initTimeline,
        List<ClueCard> initClues, String initTruth,
        List<GameCharacter> fixedChars, List<TimelineEvent> fixedTimeline,
        List<ClueCard> fixedClues, String fixedTruth
    ) {
        // 角色：首次返回 init，修复轮（动机/关系问题）返回 fixed
        when(characterGen.generate(any()))
            .thenReturn(initChars)
            .thenReturn(fixedChars)
            .thenReturn(fixedChars)
            .thenReturn(fixedChars);

        // 真相：首次返回 init，修复轮返回 fixed
        when(truthGen.generate(any(), anyString()))
            .thenReturn(initTruth)
            .thenReturn(fixedTruth)
            .thenReturn(fixedTruth)
            .thenReturn(fixedTruth);

        // 剧本/结局/手册 只调用一次（角色重生成后仍复用初始 stub）
        when(scriptGen.generate(any(), anyString(), anyString(), anyString()))
            .thenReturn(stubScripts(initChars))
            .thenReturn(stubScripts(fixedChars));
        when(endingGen.generate(any(), anyString())).thenReturn(stubEndings());
        when(hostManualGen.generate(any(), anyString(), anyString())).thenReturn(stubManual());

        // 时间线：首次返回 init，修复轮返回 fixed
        when(timelineGen.generate(any(), anyString(), anyString()))
            .thenReturn(initTimeline)
            .thenReturn(fixedTimeline)
            .thenReturn(fixedTimeline)
            .thenReturn(fixedTimeline);

        // 线索卡：首次返回 init，修复轮返回 fixed
        when(clueGen.generate(any(), anyString(), anyString(), anyString()))
            .thenReturn(initClues)
            .thenReturn(fixedClues)
            .thenReturn(fixedClues)
            .thenReturn(fixedClues);

        // repair() 方法：修复模式返回 fixed 数据
        when(characterGen.repair(any(), anyList(), anyList())).thenReturn(fixedChars);
        when(timelineGen.repair(any(), anyString(), anyString(), anyList(), anyList())).thenReturn(fixedTimeline);
        when(clueGen.repair(any(), anyString(), anyString(), anyString(), anyList(), anyList())).thenReturn(fixedClues);
    }

    private Map<String, CharacterScript> stubScripts(List<GameCharacter> chars) {
        Map<String, CharacterScript> scripts = new LinkedHashMap<>();
        for (GameCharacter ch : chars) {
            scripts.put(ch.name(), new CharacterScript(
                "你是" + ch.name() + "，身份是" + ch.occupation(),
                ch.secretMission() != null ? ch.secretMission() : "无",
                List.of("找出真凶"),
                List.of("经典台词"),
                "你的个人剧本正文……"
            ));
        }
        return scripts;
    }

    private List<Ending> stubEndings() {
        return List.of(
            new Ending("真凶伏法", "凶手被绳之以法，正义得到伸张"),
            new Ending("真凶逃脱", "凶手成功逃脱，逍遥法外")
        );
    }

    private HostManual stubManual() {
        return new HostManual(
            List.of(new GamePhase("开场", "10分钟", "分发角色卡，阅读个人剧本")),
            List.of("关键线索：咖啡杯上的毒药残留"),
            List.of("提示：注意时间线"),
            "最终投票环节"
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // 指标收集
    // ═══════════════════════════════════════════════════════════════

    private ModeMetrics collectMetrics(ScriptPackage pkg, long elapsedMs) {
        int totalIssues = pkg.logicIssues().size();

        Map<String, Integer> issuesByType = pkg.logicIssues().stream()
            .collect(Collectors.groupingBy(
                i -> i.type().name(),
                LinkedHashMap::new,
                Collectors.summingInt(i -> 1)
            ));

        Map<String, Integer> issuesBySeverity = pkg.logicIssues().stream()
            .collect(Collectors.groupingBy(
                i -> i.severity().name(),
                LinkedHashMap::new,
                Collectors.summingInt(i -> 1)
            ));

        return new ModeMetrics(
            pkg.meta().logicScore(),
            totalIssues,
            issuesByType,
            issuesBySeverity,
            pkg.meta().generationRounds(),
            pkg.meta().difficulty() != null ? pkg.meta().difficulty().level().name() : "N/A",
            pkg.meta().difficulty() != null ? pkg.meta().difficulty().stars() : 0,
            elapsedMs
        );
    }

    private ExperimentSummary buildSummary() {
        double avgLogicLLMOnly = ALL_RESULTS.stream().mapToDouble(r -> r.llmOnly.logicScore).average().orElse(0);
        double avgLogicCoop = ALL_RESULTS.stream().mapToDouble(r -> r.llmSmallCoop.logicScore).average().orElse(0);
        double avgIssuesLLMOnly = ALL_RESULTS.stream().mapToDouble(r -> r.llmOnly.totalIssues).average().orElse(0);
        double avgIssuesCoop = ALL_RESULTS.stream().mapToDouble(r -> r.llmSmallCoop.totalIssues).average().orElse(0);
        double avgTimeOnly = ALL_RESULTS.stream().mapToDouble(r -> r.llmOnly.elapsedMs).average().orElse(0);
        double avgTimeCoop = ALL_RESULTS.stream().mapToDouble(r -> r.llmSmallCoop.elapsedMs).average().orElse(0);

        // 难度分布
        Map<String, Long> diffOnly = ALL_RESULTS.stream()
            .collect(Collectors.groupingBy(r -> r.llmOnly.difficultyLevel, Collectors.counting()));
        Map<String, Long> diffCoop = ALL_RESULTS.stream()
            .collect(Collectors.groupingBy(r -> r.llmSmallCoop.difficultyLevel, Collectors.counting()));

        // 问题类型分布（合并所有场景）
        Map<String, Integer> typeOnly = mergeCounts(ALL_RESULTS.stream().map(r -> r.llmOnly.issuesByType));
        Map<String, Integer> typeCoop = mergeCounts(ALL_RESULTS.stream().map(r -> r.llmSmallCoop.issuesByType));

        return new ExperimentSummary(
            avgLogicLLMOnly, avgLogicCoop,
            avgIssuesLLMOnly, avgIssuesCoop,
            avgTimeOnly, avgTimeCoop,
            diffOnly, diffCoop,
            typeOnly, typeCoop
        );
    }

    @SafeVarargs
    private static Map<String, Integer> mergeCounts(java.util.stream.Stream<Map<String, Integer>>... streams) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (java.util.stream.Stream<Map<String, Integer>> s : streams) {
            s.forEach(map -> map.forEach((k, v) -> result.merge(k, v, Integer::sum)));
        }
        return result;
    }

    private static String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 1) + "…";
    }

    // ═══════════════════════════════════════════════════════════════
    // 报告数据结构
    // ═══════════════════════════════════════════════════════════════

    record ModeMetrics(
        @JsonProperty double logicScore,
        @JsonProperty int totalIssues,
        @JsonProperty Map<String, Integer> issuesByType,
        @JsonProperty Map<String, Integer> issuesBySeverity,
        @JsonProperty int generationRounds,
        @JsonProperty String difficultyLevel,
        @JsonProperty int difficultyStars,
        @JsonProperty long elapsedMs
    ) {}

    record ScenarioDelta(
        @JsonProperty double logicScoreDiff,
        @JsonProperty int issuesReduced,
        @JsonProperty long timeOverheadPercent
    ) {}

    record ScenarioResult(
        @JsonProperty String scenarioName,
        @JsonProperty GenerateRequest request,
        @JsonProperty ModeMetrics llmOnly,
        @JsonProperty ModeMetrics llmSmallCoop,
        @JsonProperty ScenarioDelta delta
    ) {}

    record ExperimentSummary(
        @JsonProperty double avgLogicScoreLLMOnly,
        @JsonProperty double avgLogicScoreLLMSmallCoop,
        @JsonProperty double avgIssuesLLMOnly,
        @JsonProperty double avgIssuesLLMSmallCoop,
        @JsonProperty double avgTimeLLMOnlyMs,
        @JsonProperty double avgTimeLLMSmallCoopMs,
        @JsonProperty Map<String, Long> difficultyDistLLMOnly,
        @JsonProperty Map<String, Long> difficultyDistLLMSmallCoop,
        @JsonProperty Map<String, Integer> issueTypeDistLLMOnly,
        @JsonProperty Map<String, Integer> issueTypeDistLLMSmallCoop
    ) {}

    record ExperimentReport(
        @JsonProperty String experimentName,
        @JsonProperty String timestamp,
        @JsonProperty String description,
        @JsonProperty List<ScenarioResult> scenarios,
        @JsonProperty ExperimentSummary summary
    ) {}
}