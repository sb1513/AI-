package com.murder.designer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.murder.designer.model.DifficultyLevel;
import com.murder.designer.model.GenerateRequest;
import com.murder.designer.model.GenerationMode;
import com.murder.designer.model.ScriptPackage;
import com.murder.designer.service.OrchestratorService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * <h1>语料生成器</h1>
 * <p>
 * 调用真实大模型 API，在多种题材/人数/恐怖度组合下生成完整剧本包，
 * 保存为 JSON 文件供数据集分析和前端对比页使用。
 * </p>
 *
 * <h2>生成计划</h2>
 * 3 种题材 × 2 种人数 × 2 种模式 = 12 个剧本包（约 15-30 分钟）。
 * <p>
 * 所有脚本保存至 {@code data/corpus/} 目录，
 * 汇总索引写入 {@code data/corpus/index.json}。
 * </p>
 *
 * <h2>注意</h2>
 * <ul>
 *   <li>此测试依赖真实大模型 API（Kilo 免费网关），需网络连接。</li>
 *   <li>免费 API 可能有速率限制，默认每次请求间间隔 5 秒。</li>
 *   <li>如 API 不可用，测试将 FAIL；普通单元测试不依赖此测试。</li>
 * </ul>
 */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("语料生成器 —— 真实 LLM 生成剧本包")
@Tag("corpus")
class CorpusGeneratorTest {

    @Autowired
    private OrchestratorService orchestrator;

    private static final ObjectMapper MAPPER = new ObjectMapper()
        .registerModule(new JavaTimeModule());

    private static final String CORPUS_DIR = "data/corpus";
    private static final List<CorpusEntry> INDEX = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // 生成任务
    // ═══════════════════════════════════════════════════════════════

    /**
     * 生成 12 个剧本包的语料集。
     * 每个场景同时运行 LLM_ONLY 和 LLM_SMALL_COOP 两种模式。
     */
    @Test
    @Order(1)
    @DisplayName("生成完整语料集（12 个剧本包）")
    @Timeout(value = 1800) // 30 分钟超时
    void generateFullCorpus() throws Exception {
        ensureDir(CORPUS_DIR);

        String[][] combos = {
            // theme, players, duration, era, horror
            {"豪门恩怨", "6", "3", "民国", "3"},
            {"校园迷案", "5", "2", "现代", "2"},
            {"古宅魅影", "7", "4", "清朝", "5"},
        };

        int total = combos.length * 2; // 每题材 2 种模式
        int count = 0;

        for (String[] c : combos) {
            for (GenerationMode mode : GenerationMode.values()) {
                count++;
                String label = String.format("[%d/%d] %s × %s", count, total, c[0], mode);
                System.out.println("\n" + "=".repeat(60));
                System.out.println("  " + label);
                System.out.println("=".repeat(60));

                GenerateRequest req = new GenerateRequest(
                    c[0],
                    Integer.parseInt(c[1]),
                    Integer.parseInt(c[2]),
                    c[3],
                    Integer.parseInt(c[4]),
                    null,
                    mode
                );

                Instant start = Instant.now();
                ScriptPackage pkg = null;
                Exception error = null;

                try {
                    pkg = orchestrator.generate(req);
                } catch (Exception e) {
                    error = e;
                    System.err.println("  ❌ 生成失败: " + e.getMessage());
                }

                long elapsed = Duration.between(start, Instant.now()).toMillis();

                if (pkg != null) {
                    String filename = pkg.meta().scriptId() + ".json";
                    File outFile = new File(CORPUS_DIR, filename);
                    MAPPER.writerWithDefaultPrettyPrinter().writeValue(outFile, pkg);

                    CorpusEntry entry = new CorpusEntry(
                        pkg.meta().scriptId(),
                        pkg.meta().title(),
                        pkg.meta().theme(),
                        pkg.meta().era(),
                        pkg.meta().playerCount(),
                        pkg.meta().horrorLevel(),
                        pkg.meta().mode().name(),
                        pkg.meta().logicScore(),
                        pkg.characters() != null ? pkg.characters().size() : 0,
                        pkg.timeline() != null ? pkg.timeline().size() : 0,
                        pkg.clueCards() != null ? pkg.clueCards().size() : 0,
                        pkg.logicIssues() != null ? pkg.logicIssues().size() : 0,
                        pkg.meta().difficulty() != null ? pkg.meta().difficulty().level().name() : "N/A",
                        pkg.meta().generationRounds(),
                        elapsed,
                        pkg.meta().generatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                        filename
                    );
                    INDEX.add(entry);

                    System.out.printf("  ✅ 成功 | 剧本ID: %s | 角色: %d | 线索: %d | 问题: %d | 评分: %.1f | 耗时: %dms%n",
                        pkg.meta().scriptId(),
                        pkg.characters().size(),
                        pkg.clueCards().size(),
                        pkg.logicIssues().size(),
                        pkg.meta().logicScore(),
                        elapsed);
                } else {
                    INDEX.add(new CorpusEntry(
                        "FAIL-" + count, c[0], c[0], c[3],
                        Integer.parseInt(c[1]), Integer.parseInt(c[4]),
                        mode.name(), 0, 0, 0, 0, 0, "N/A", 0, elapsed,
                        "", ""
                    ));
                }

                // 免费 API 限速，间隔 5 秒
                if (count < total) {
                    System.out.println("  ⏳ 等待 5 秒（API 限速）…");
                    Thread.sleep(5000);
                }
            }
        }

        // 保存索引
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(
            new File(CORPUS_DIR, "index.json"), INDEX);

        // 打印统计
        System.out.println("\n" + "=".repeat(60));
        System.out.println("  语料生成完成");
        System.out.println("=".repeat(60));

        long successCount = INDEX.stream().filter(e -> !e.scriptId.startsWith("FAIL")).count();
        System.out.printf("  总计: %d, 成功: %d, 失败: %d%n",
            INDEX.size(), successCount, INDEX.size() - successCount);

        Map<GenerationMode, Double> avgScores = new LinkedHashMap<>();
        for (GenerationMode m : GenerationMode.values()) {
            double avg = INDEX.stream()
                .filter(e -> e.mode.equals(m.name()) && !e.scriptId.startsWith("FAIL"))
                .mapToDouble(e -> e.logicScore)
                .average().orElse(0);
            avgScores.put(m, avg);
        }
        System.out.printf("  平均逻辑评分 LLM_ONLY=%.1f, LLM_SMALL_COOP=%.1f%n",
            avgScores.getOrDefault(GenerationMode.LLM_ONLY, 0.0),
            avgScores.getOrDefault(GenerationMode.LLM_SMALL_COOP, 0.0));
        System.out.printf("  数据保存至: %s%n", new File(CORPUS_DIR).getAbsolutePath());
    }

    // ═══════════════════════════════════════════════════════════════
    // 简化版：单题材快速生成（用于调试）
    // ═══════════════════════════════════════════════════════════════

    @Test
    @Order(2)
    @DisplayName("快速生成：单题材双模式")
    @Timeout(value = 300)
    void quickGenerateSingleTheme() throws Exception {
        ensureDir(CORPUS_DIR);

        System.out.println("\n--- 快速生成：豪门恩怨 × LLM_SMALL_COOP ---");
        GenerateRequest req = new GenerateRequest("豪门恩怨", 6, 3, "民国", 3,
            null, GenerationMode.LLM_SMALL_COOP);
        ScriptPackage pkg = orchestrator.generate(req);

        assertThat(pkg).isNotNull();
        assertThat(pkg.characters()).isNotEmpty();
        assertThat(pkg.truth()).isNotBlank();
        assertThat(pkg.timeline()).isNotEmpty();
        assertThat(pkg.clueCards()).isNotEmpty();

        File outFile = new File(CORPUS_DIR, pkg.meta().scriptId() + ".json");
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(outFile, pkg);

        System.out.printf("✅ 生成成功: %s → %s%n", pkg.meta().title(), outFile.getAbsolutePath());
    }

    // ═══════════════════════════════════════════════════════════════
    // 工具方法
    // ═══════════════════════════════════════════════════════════════

    private static void ensureDir(String path) {
        File dir = new File(path);
        if (!dir.exists()) {
            dir.mkdirs();
            System.out.println("📁 创建目录: " + dir.getAbsolutePath());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // 数据 model
    // ═══════════════════════════════════════════════════════════════

    record CorpusEntry(
        String scriptId,
        String title,
        String theme,
        String era,
        int playerCount,
        int horrorLevel,
        String mode,
        double logicScore,
        int characterCount,
        int timelineCount,
        int clueCount,
        int issueCount,
        String difficultyLevel,
        int generationRounds,
        long elapsedMs,
        String generatedAt,
        String filename
    ) {}
}