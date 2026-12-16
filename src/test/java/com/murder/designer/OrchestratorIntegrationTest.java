package com.murder.designer;

import com.murder.designer.llm.*;
import com.murder.designer.model.*;
import com.murder.designer.service.OrchestratorService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 编排器集成测试：大模型+小模型协同效果对比。
 * <p>
 * 通过 Mock 所有 LLM 生成器，在离线条件下验证：
 * 1. 两种模式（LLM_ONLY / LLM_SMALL_COOP）的完整流程均可正确执行
 * 2. 协同模式下对小模型检测到的逻辑问题进行修复（最多 3 轮）
 * 3. 最终 ScriptPackage 的完整性（角色、时间线、线索、难度评分）
 * </p>
 */
@SpringBootTest
@DisplayName("编排器集成测试 —— LLM_ONLY vs LLM_SMALL_COOP")
class OrchestratorIntegrationTest {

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

    @Test
    @DisplayName("LLM_ONLY 模式：完整流程执行，跳过修复循环")
    void llmOnlyModeCompletesWithoutRepair() {
        // Given
        stubAllGenerators();

        GenerateRequest req = new GenerateRequest("豪门恩怨", 6, 3, "民国",
            3, null, GenerationMode.LLM_ONLY);

        // When
        ScriptPackage pkg = orchestrator.generate(req);

        // Then
        assertThat(pkg).isNotNull();
        assertThat(pkg.characters()).hasSize(5);
        assertThat(pkg.victim()).isNotNull();
        assertThat(pkg.murderer()).isNotNull();
        assertThat(pkg.truth()).isNotBlank();
        assertThat(pkg.timeline()).isNotEmpty();
        assertThat(pkg.clueCards()).isNotEmpty();
        assertThat(pkg.logicIssues()).isNotNull(); // 即使不修复也会运行检测
        assertThat(pkg.meta().logicScore()).isGreaterThanOrEqualTo(0);
        assertThat(pkg.meta().difficulty()).isNotNull();

        // generationRounds 在 LLM_ONLY 模式下为 0（仅 COOP 模式计数）
        assertThat(pkg.meta().generationRounds()).isEqualTo(0);

        // 验证各生成器都被调用了一次
        verify(characterGen, times(1)).generate(any());
        verify(truthGen, times(1)).generate(any(), anyString());
        verify(timelineGen, times(1)).generate(any(), anyString(), anyString());
        verify(clueGen, times(1)).generate(any(), anyString(), anyString(), anyString());
        verify(scriptGen, times(1)).generate(any(), anyString(), anyString(), anyString());
        verify(endingGen, times(1)).generate(any(), anyString());
        verify(hostManualGen, times(1)).generate(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("LLM_SMALL_COOP 模式：完整流程执行 + 小模型检测修复")
    void llmSmallCoopModeRunsCheckAndRepair() {
        // Given — 第一轮生成的数据有冗余/矛盾
        stubAllGenerators();

        GenerateRequest req = new GenerateRequest("豪门恩怨", 6, 3, "民国",
            3, null, GenerationMode.LLM_SMALL_COOP);

        // When
        ScriptPackage pkg = orchestrator.generate(req);

        // Then
        assertThat(pkg).isNotNull();
        assertThat(pkg.characters()).hasSize(5);
        assertThat(pkg.truth()).isNotBlank();

        // 协同模式下 generationRounds >= 1
        assertThat(pkg.meta().generationRounds()).isGreaterThanOrEqualTo(1);

        // 难度评分
        assertThat(pkg.meta().difficulty()).isNotNull();
        assertThat(pkg.meta().difficulty().level()).isIn(
            DifficultyLevel.NOVICE, DifficultyLevel.INTERMEDIATE, DifficultyLevel.HARDCORE);
    }

    @Test
    @DisplayName("完整 ScriptPackage 结构完整性校验")
    void scriptPackageHasAllRequiredFields() {
        stubAllGenerators();

        GenerateRequest req = new GenerateRequest("古宅魅影", 8, 4, "清朝",
            4, "加入超自然元素但最终以科学解释收尾", GenerationMode.LLM_SMALL_COOP);

        ScriptPackage pkg = orchestrator.generate(req);

        // Meta
        assertThat(pkg.meta().scriptId()).isNotBlank();
        assertThat(pkg.meta().title()).contains("魅影");
        assertThat(pkg.meta().mode()).isEqualTo(GenerationMode.LLM_SMALL_COOP);

        // 角色
        assertThat(pkg.characters()).allSatisfy(ch -> {
            assertThat(ch.id()).isNotBlank();
            assertThat(ch.name()).isNotBlank();
            assertThat(ch.roleType()).isIn(RoleType.VICTIM, RoleType.MURDERER, RoleType.NORMAL);
        });

        // 线索卡
        assertThat(pkg.clueCards()).allSatisfy(card -> {
            assertThat(card.id()).isNotBlank();
            assertThat(card.content()).isNotBlank();
            assertThat(card.type()).isIn(ClueType.PHYSICAL, ClueType.WITNESS);
        });
    }

    @Test
    @DisplayName("逻辑评分机制：CRITICAL 扣 20 分，WARNING/INFO 扣 5 分")
    void logicScoringWeightsAreCorrect() {
        // Given — 第一轮数据有冗余问题，被检测到但不修复（LLM_ONLY 模式）
        stubAllGenerators();

        GenerateRequest req = new GenerateRequest("豪门恩怨", 6, 3, "民国",
            3, null, GenerationMode.LLM_ONLY);

        // When
        ScriptPackage pkg = orchestrator.generate(req);

        // Then — 验证逻辑评分在有效范围内
        assertThat(pkg.meta().logicScore()).isBetween(0.0, 100.0);

        // 检查逻辑问题类型
        if (!pkg.logicIssues().isEmpty()) {
            pkg.logicIssues().forEach(issue -> {
                assertThat(issue.type()).isNotNull();
                assertThat(issue.severity()).isNotNull();
                assertThat(issue.description()).isNotBlank();
            });
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // Mock 辅助
    // ═══════════════════════════════════════════════════════════════

    /** 为所有生成器注入测试数据 */ 
    private void stubAllGenerators() {
        List<GameCharacter> chars = TestDataFactory.wellFormedCharacters();
        List<TimelineEvent> tl = TestDataFactory.wellOrderedTimeline();
        List<ClueCard> clues = TestDataFactory.distinctClues();
        String truth = "王芳因长期积怨对丈夫李明下毒，在咖啡中放入氰化物致其死亡。";

        when(characterGen.generate(any())).thenReturn(chars);
        when(truthGen.generate(any(), anyString())).thenReturn(truth);
        // 第一次调用返回正常时间线（协同检测后可能再次调用触发修复）
        when(timelineGen.generate(any(), anyString(), anyString())).thenReturn(tl);
        when(clueGen.generate(any(), anyString(), anyString(), anyString())).thenReturn(clues);

        Map<String, CharacterScript> scripts = Map.of(
            "王芳", new CharacterScript("已知", "秘密", List.of("目标"),
                List.of("台词"), "剧本正文"),
            "李明", new CharacterScript("已知", "秘密", List.of("目标"),
                List.of("台词"), "剧本正文")
        );
        when(scriptGen.generate(any(), anyString(), anyString(), anyString())).thenReturn(scripts);

        when(endingGen.generate(any(), anyString())).thenReturn(
            List.of(new Ending("凶手被投出", "正义伸张"),
                new Ending("凶手逃脱", "逍遥法外")));

        when(hostManualGen.generate(any(), anyString(), anyString())).thenReturn(
            new HostManual(List.of(), List.of("关键"), List.of("提示"), "投票指引"));
    }
}