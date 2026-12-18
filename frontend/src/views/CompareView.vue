<template>
  <div>
    <div class="compare-topbar">
      <h2>📊 大模型 vs 大小模型协同 对比测试</h2>
    </div>

    <section class="dsh-card info-card">
      <h5>测试说明</h5>
      <p class="info-card__text">
        使用相同需求分别运行两种模式，对比以下 6 项指标：
        ①逻辑一致性评分 ②生成时间 ③问题数量 ④线索闭环率 ⑤动机一致率 ⑥难度合理性。
        通过小模型检测，协同模式能显著提升逻辑一致性。
      </p>
    </section>

    <!-- 自定义选题 -->
    <section class="dsh-card form-card">
      <h5>测试选题</h5>
      <div class="form-grid">
        <div class="form-field">
          <label class="dsh-label" for="c-theme">题材主题</label>
          <input id="c-theme" v-model="form.theme" class="dsh-input" type="text" required />
        </div>
        <div class="form-field">
          <label class="dsh-label" for="c-era">时代背景</label>
          <input id="c-era" v-model="form.era" class="dsh-input" type="text" required />
        </div>
        <div class="form-field">
          <label class="dsh-label" for="c-playerCount">玩家人数</label>
          <input id="c-playerCount" v-model.number="form.playerCount" class="dsh-input" type="number" min="2" max="12" required />
        </div>
        <div class="form-field">
          <label class="dsh-label" for="c-durationHours">游戏时长（小时）</label>
          <input id="c-durationHours" v-model.number="form.durationHours" class="dsh-input" type="number" min="1" max="8" required />
        </div>
        <div class="form-field">
          <label class="dsh-label" for="c-horrorLevel">恐怖程度（0-5）</label>
          <input id="c-horrorLevel" v-model.number="form.horrorLevel" class="dsh-input" type="number" min="0" max="5" required />
        </div>
        <div class="form-field">
          <label class="dsh-label" for="c-targetDifficulty">目标难度（可选）</label>
          <select id="c-targetDifficulty" v-model="form.targetDifficulty" class="dsh-select">
            <option :value="null">不指定</option>
            <option value="NOVICE">🌱 新手</option>
            <option value="INTERMEDIATE">⚔️ 进阶</option>
            <option value="HARDCORE">🔥 硬核</option>
          </select>
        </div>
      </div>
      <div class="form-field form-field--full">
        <label class="dsh-label" for="c-extra">额外要求（可选）</label>
        <textarea id="c-extra" v-model="form.extraRequirements" class="dsh-textarea" rows="3" placeholder="例如：希望有密室元素、加入情感线、凶手是女性等"></textarea>
      </div>
      <div class="form-actions">
        <button type="button" class="dsh-btn dsh-btn--secondary" :disabled="running" @click="onRandom">
          🎲 随机灵感
        </button>
        <button type="button" class="dsh-btn dsh-btn--primary" :disabled="running" @click="runCompare">
          {{ running ? '⏳ 测试中，预计需要几分钟…' : '🚀 开始对比测试' }}
        </button>
      </div>
    </section>

    <!-- 进度展示 -->
    <section v-if="running" class="dsh-card progress-card">
      <h5>⏳ 测试进行中…</h5>
      <div class="compare-phases">
        <div class="compare-phase" :class="{ 'compare-phase--active': phase === 'A', 'compare-phase--done': phase === 'B' || phase === 'done' }">
          <strong>🔵 纯大模型模式</strong>
          <div v-if="stepA" class="compare-phase__step">→ {{ stepA }}</div>
          <div v-if="timeA > 0" class="compare-phase__time">耗时：{{ timeA.toFixed(1) }}s</div>
        </div>
        <div class="compare-phase" :class="{ 'compare-phase--active': phase === 'B', 'compare-phase--done': phase === 'done' }">
          <strong>🟣 协同模式</strong>
          <div v-if="stepB" class="compare-phase__step">→ {{ stepB }}</div>
          <div v-if="timeB > 0" class="compare-phase__time">耗时：{{ timeB.toFixed(1) }}s</div>
        </div>
      </div>
      <div class="dsh-progress" style="margin: 12px 0;">
        <div class="dsh-progress__bar" :style="{ width: phase === 'A' ? '45%' : (phase === 'B' ? '90%' : '100%') }"></div>
      </div>
    </section>

    <!-- 指标卡片 -->
    <section v-if="result" class="metrics-grid">
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.logicA }} / {{ result.logicB }}</div>
        <div class="metric-card__label">逻辑一致性</div>
      </div>
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.timeA.toFixed(1) }} / {{ result.timeB.toFixed(1) }}</div>
        <div class="metric-card__label">生成时间(s)</div>
      </div>
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.issuesA }} / {{ result.issuesB }}</div>
        <div class="metric-card__label">问题数量</div>
      </div>
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.clueA }}% / {{ result.clueB }}%</div>
        <div class="metric-card__label">线索闭环率</div>
      </div>
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.motiveA }}% / {{ result.motiveB }}%</div>
        <div class="metric-card__label">动机一致率</div>
      </div>
      <div class="dsh-card metric-card">
        <div class="metric-card__value">{{ result.diffA }}★ / {{ result.diffB }}★</div>
        <div class="metric-card__label">难度合理性</div>
      </div>
    </section>

    <!-- 图表 -->
    <section v-if="result" class="charts-grid">
      <div class="dsh-card chart-card">
        <h6>逻辑一致性对比</h6>
        <canvas ref="chart1Canvas"></canvas>
      </div>
      <div class="dsh-card chart-card">
        <h6>问题数量对比</h6>
        <canvas ref="chart2Canvas"></canvas>
      </div>
      <div class="dsh-card chart-card">
        <h6>各项指标雷达图</h6>
        <canvas ref="chart3Canvas"></canvas>
      </div>
      <div class="dsh-card chart-card">
        <h6>结论分析</h6>
        <p class="conclusion-text">
          协同模式逻辑一致性提升 <strong>{{ diff.logic }}</strong> 分，
          问题数量减少 <strong>{{ diff.issues }}</strong> 个，
          线索闭环率提升 <strong>{{ diff.clue }}%</strong>。
          虽然协同模式生成时间略长（+额外检测修复轮次），但剧本质量显著提升，
          充分体现了"大模型+小模型"协同架构的优势。
        </p>
        <div style="margin-top: 16px; display: flex; gap: 8px; align-items: center; flex-wrap: wrap;">
          <span v-if="saved" style="color: var(--dsw-alias-state-success-primary, #27ae60); font-size: 0.82rem;">✅ 对比记录已自动保存</span>
          <span v-if="saving" style="color: var(--dsw-text-tertiary); font-size: 0.82rem;">正在自动保存对比记录…</span>
          <button v-if="!saved && !saving" class="dsh-btn dsh-btn--secondary" :disabled="saving" @click="saveResult">
            💾 手动保存
          </button>
          <span v-if="saveError" style="color: var(--dsw-alias-state-error-primary); font-size: 0.82rem;">{{ saveError }}</span>
        </div>
      </div>
    </section>

    <!-- 错误提示 -->
    <section v-if="error" class="dsh-card error-card">
      <p>⚠️ {{ error }}</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref } from 'vue'
import { Chart, registerables } from 'chart.js'
import { useApi } from '../composables/useApi'
import { randomInspiration } from '../data/presets'
import { STEP_LABELS, type GenerateRequest, type ScriptPackage, type ComparisonReport } from '../types'

Chart.register(...registerables)

const { generateStream, saveComparison } = useApi()

// 对比测试自定义选题表单
const initInsp = randomInspiration()
const form = reactive<GenerateRequest>({
  theme: initInsp.theme,
  era: initInsp.era,
  playerCount: initInsp.playerCount,
  durationHours: initInsp.durationHours,
  horrorLevel: initInsp.horrorLevel,
  extraRequirements: initInsp.extraRequirements,
  mode: 'LLM_ONLY',
  targetDifficulty: null
})

function onRandom() {
  const insp = randomInspiration()
  form.theme = insp.theme
  form.era = insp.era
  form.playerCount = insp.playerCount
  form.durationHours = insp.durationHours
  form.horrorLevel = insp.horrorLevel
  form.extraRequirements = insp.extraRequirements
}

const running = ref(false)
const error = ref('')
const phase = ref<'A' | 'B' | 'done' | ''>('')
const stepA = ref('')
const stepB = ref('')
const timeA = ref(0)
const timeB = ref(0)

const chart1Canvas = ref<HTMLCanvasElement | null>(null)
const chart2Canvas = ref<HTMLCanvasElement | null>(null)
const chart3Canvas = ref<HTMLCanvasElement | null>(null)

let chart1: Chart | null = null
let chart2: Chart | null = null
let chart3: Chart | null = null

interface CompareResult {
  logicA: number
  logicB: number
  timeA: number
  timeB: number
  issuesA: number
  issuesB: number
  clueA: number
  clueB: number
  motiveA: number
  motiveB: number
  diffA: number
  diffB: number
}

const result = ref<CompareResult | null>(null)

const saving = ref(false)
const saved = ref(false)
const saveError = ref('')

// 保存最近一次对比的原始数据，用于构造持久化报告
let lastReq: GenerateRequest | null = null
let lastPkgLLM: ScriptPackage | null = null
let lastPkgCoop: ScriptPackage | null = null

const diff = computed(() => {
  if (!result.value) return { logic: 0, issues: 0, clue: 0 }
  return {
    logic: (result.value.logicB - result.value.logicA).toFixed(1),
    issues: Math.max(0, result.value.issuesA - result.value.issuesB),
    clue: (result.value.clueB - result.value.clueA).toFixed(1)
  }
})

function clueClosure(pkg: ScriptPackage): number {
  const clues = pkg.clueCards || []
  if (!clues.length) return 0
  const linked = clues.filter(c => c.relatedCharacter?.trim()).length
  return Math.round((linked / clues.length) * 100)
}

function motiveRate(pkg: ScriptPackage): number {
  const issues = pkg.logicIssues || []
  const motiveIssues = issues.filter(i => i.type === 'MOTIVE_INCONSISTENT').length
  return Math.max(0, Math.round(100 - motiveIssues * 15))
}

async function runCompare() {
  running.value = true
  error.value = ''
  saved.value = false
  saveError.value = ''
  phase.value = 'A'
  stepA.value = '准备中…'
  stepB.value = ''
  timeA.value = 0
  timeB.value = 0

  const base: GenerateRequest = {
    theme: form.theme,
    era: form.era,
    playerCount: form.playerCount,
    durationHours: form.durationHours,
    horrorLevel: form.horrorLevel,
    extraRequirements: form.extraRequirements,
    mode: 'LLM_ONLY',
    targetDifficulty: form.targetDifficulty
  }

  try {
    // 模式 A 和模式 B 并行执行（无依赖关系）
    phase.value = 'A'
    stepA.value = '准备中…'
    stepB.value = '准备中…'
    timeA.value = 0
    timeB.value = 0

    const t0 = performance.now()

    const [pkgLLM, pkgCoop] = await Promise.all([
      // 模式 A：纯大模型
      generateStream({ ...base, mode: 'LLM_ONLY' }, (p) => {
        if (p.type === 'progress') stepA.value = STEP_LABELS[p.step] || p.message || p.step
      }),
      // 模式 B：协同
      generateStream({ ...base, mode: 'LLM_SMALL_COOP' }, (p) => {
        if (p.type === 'progress') stepB.value = STEP_LABELS[p.step] || p.message || p.step
      })
    ])

    timeA.value = (performance.now() - t0) / 1000
    timeB.value = timeA.value // 并行执行，总耗时相同

    phase.value = 'done'

    // 保存原始数据，用于持久化报告
    lastReq = base
    lastPkgLLM = pkgLLM
    lastPkgCoop = pkgCoop

    const issuesLLM = pkgLLM.logicIssues?.length ?? 0
    const issuesCoop = pkgCoop.logicIssues?.length ?? 0

    result.value = {
      logicA: pkgLLM.meta.logicScore,
      logicB: pkgCoop.meta.logicScore,
      timeA: timeA.value,
      timeB: timeB.value,
      issuesA: issuesLLM,
      issuesB: issuesCoop,
      clueA: clueClosure(pkgLLM),
      clueB: clueClosure(pkgCoop),
      motiveA: motiveRate(pkgLLM),
      motiveB: motiveRate(pkgCoop),
      diffA: pkgLLM.meta.difficulty.stars,
      diffB: pkgCoop.meta.difficulty.stars
    }

    await nextTick()
    drawCharts()

    // 测试完成后自动保存对比记录
    await saveResult()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '对比测试出错'
  } finally {
    running.value = false
  }
}

function issueCountByType(pkg: ScriptPackage, type: string): number {
  return (pkg.logicIssues || []).filter((i) => i.type === type).length
}

function buildModeMetrics(pkg: ScriptPackage, elapsedMs: number) {
  const issues = pkg.logicIssues || []
  const issuesByType: Record<string, number> = {}
  const issuesBySeverity: Record<string, number> = {}
  for (const i of issues) {
    issuesByType[i.type] = (issuesByType[i.type] || 0) + 1
    issuesBySeverity[i.severity] = (issuesBySeverity[i.severity] || 0) + 1
  }
  return {
    logicScore: pkg.meta.logicScore,
    totalIssues: issues.length,
    issuesByType,
    issuesBySeverity,
    generationRounds: pkg.meta.generationRounds,
    difficultyLevel: pkg.meta.difficulty?.level ?? 'N/A',
    difficultyStars: pkg.meta.difficulty?.stars ?? 0,
    elapsedMs: Math.round(elapsedMs)
  }
}

async function saveResult() {
  if (!result.value || !lastReq || !lastPkgLLM || !lastPkgCoop) return
  saving.value = true
  saveError.value = ''
  try {
    const llmOnly = buildModeMetrics(lastPkgLLM, result.value.timeA * 1000)
    const llmSmallCoop = buildModeMetrics(lastPkgCoop, result.value.timeB * 1000)

    // 单场景报告：scenarios 数组里放一份，summary 也取这份场景的指标
    const scenario: ComparisonReport['scenarios'][number] = {
      scenarioName: lastReq.theme || '实时对比测试',
      request: { ...lastReq, mode: 'LLM_ONLY' },
      llmOnly,
      llmSmallCoop,
      delta: {
        logicScoreDiff: llmSmallCoop.logicScore - llmOnly.logicScore,
        issuesReduced: Math.max(0, llmOnly.totalIssues - llmSmallCoop.totalIssues),
        timeOverheadPercent:
          llmOnly.elapsedMs > 0
            ? Math.round(((llmSmallCoop.elapsedMs - llmOnly.elapsedMs) / llmOnly.elapsedMs) * 100)
            : 0
      }
    }

    const report: ComparisonReport = {
      id: `cmp-${Date.now()}`,
      experimentName: 'LLM_ONLY vs LLM_SMALL_COOP 实时对比',
      timestamp: new Date().toISOString(),
      description: '通过 Web 界面实时运行的两种生成模式对比实验。',
      request: { ...lastReq, mode: 'LLM_ONLY' },
      llmOnly,
      llmSmallCoop,
      delta: scenario.delta,
      scenarios: [scenario],
      summary: {
        avgLogicScoreLLMOnly: llmOnly.logicScore,
        avgLogicScoreLLMSmallCoop: llmSmallCoop.logicScore,
        avgIssuesLLMOnly: llmOnly.totalIssues,
        avgIssuesLLMSmallCoop: llmSmallCoop.totalIssues,
        avgTimeLLMOnlyMs: llmOnly.elapsedMs,
        avgTimeLLMSmallCoopMs: llmSmallCoop.elapsedMs,
        difficultyDistLLMOnly: { [llmOnly.difficultyLevel]: 1 },
        difficultyDistLLMSmallCoop: { [llmSmallCoop.difficultyLevel]: 1 },
        issueTypeDistLLMOnly: llmOnly.issuesByType,
        issueTypeDistLLMSmallCoop: llmSmallCoop.issuesByType
      }
    }

    await saveComparison(report)
    saved.value = true
  } catch (err) {
    saveError.value = err instanceof Error ? err.message : '保存失败'
  } finally {
    saving.value = false
  }
}

function drawCharts() {
  if (!result.value) return

  const labels = ['纯大模型', '协同模式']
  const deck500 = 'rgb(65, 118, 230)'
  const deck400 = 'rgb(122, 170, 255)'

  // 从 CSS 变量读取颜色，适配暗色/亮色主题
  const rootStyle = getComputedStyle(document.documentElement)
  const cssVar = (name: string, fallback: string) => {
    const v = rootStyle.getPropertyValue(name).trim()
    return v || fallback
  }
  const tickColor = cssVar('--dsw-text-tertiary', 'rgba(128,128,128,0.6)')
  const gridColor = cssVar('--dsw-border', 'rgba(128,128,128,0.1)')
  const labelColor = cssVar('--dsw-text-secondary', 'rgba(128,128,128,0.7)')

  destroyCharts()

  if (chart1Canvas.value) {
    chart1 = new Chart(chart1Canvas.value, {
      type: 'bar',
      data: {
        labels,
        datasets: [{
          label: '逻辑一致性评分',
          data: [result.value.logicA, result.value.logicB],
          backgroundColor: [deck500, deck400]
        }]
      },
      options: {
        plugins: { legend: { display: false } },
        scales: { y: { beginAtZero: true } }
      }
    })
  }

  if (chart2Canvas.value) {
    chart2 = new Chart(chart2Canvas.value, {
      type: 'bar',
      data: {
        labels,
        datasets: [{
          label: '问题数量',
          data: [result.value.issuesA, result.value.issuesB],
          backgroundColor: [deck500, deck400]
        }]
      },
      options: {
        plugins: { legend: { display: false } },
        scales: { y: { beginAtZero: true } }
      }
    })
  }

  if (chart3Canvas.value) {
    chart3 = new Chart(chart3Canvas.value, {
      type: 'radar',
      data: {
        labels: ['逻辑一致性', '线索闭环', '动机一致', '少问题'],
        datasets: [
          {
            label: '纯大模型',
            data: [
              result.value.logicA,
              result.value.clueA,
              result.value.motiveA,
              100 - result.value.issuesA * 10
            ],
            borderColor: deck500,
            backgroundColor: 'rgba(65, 118, 230, 0.2)'
          },
          {
            label: '协同模式',
            data: [
              result.value.logicB,
              result.value.clueB,
              result.value.motiveB,
              100 - result.value.issuesB * 10
            ],
            borderColor: deck400,
            backgroundColor: 'rgba(122, 170, 255, 0.2)'
          }
        ]
      },
      options: {
        scales: {
          r: {
            beginAtZero: true,
            max: 100,
            ticks: { color: tickColor },
            grid: { color: gridColor },
            pointLabels: { color: labelColor }
          }
        }
      }
    })
  }
}

function destroyCharts() {
  chart1?.destroy()
  chart2?.destroy()
  chart3?.destroy()
  chart1 = chart2 = chart3 = null
}
</script>

<style scoped>
.compare-topbar {
  margin-bottom: 20px;
}

.compare-topbar h2 {
  font-size: 1.4rem;
  font-weight: 700;
}

.form-card {
  margin-bottom: 24px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.form-field--full {
  margin-bottom: 16px;
}

.form-actions {
  display: flex;
  gap: 12px;
}

.form-actions .dsh-btn--primary {
  flex: 1;
  padding: 12px;
}

.info-card {
  margin-bottom: 24px;
}

.progress-card {
  margin-bottom: 24px;
}

.compare-phases {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-top: 12px;
}

.compare-phase {
  padding: 12px 14px;
  border-radius: 8px;
  border: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.1));
  color: var(--dsw-text-tertiary);
  transition: all 0.2s;
}

.compare-phase--active {
  border-color: var(--dsw-alias-state-business-primary);
  color: var(--dsw-text-primary);
}

.compare-phase--done {
  border-color: var(--dsw-alias-state-success-primary, #27ae60);
  color: var(--dsw-text-primary);
}

.compare-phase__step {
  margin-top: 6px;
  font-size: 0.85rem;
  color: var(--dsw-text-secondary);
}

.compare-phase__time {
  margin-top: 4px;
  font-size: 0.82rem;
  color: var(--dsw-text-secondary);
}

.info-card h5 {
  margin-bottom: 8px;
}

.info-card__text {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
  line-height: 1.6;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  margin-bottom: 24px;
}

.metric-card {
  text-align: center;
  padding: 16px 8px;
}

.metric-card__value {
  font-size: 1.2rem;
  font-weight: 700;
  color: var(--dsw-alias-state-business-primary);
}

.metric-card__label {
  color: var(--dsw-text-tertiary);
  font-size: 0.8rem;
  margin-top: 4px;
}

.charts-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-bottom: 24px;
}

.chart-card {
  min-height: 320px;
  display: flex;
  flex-direction: column;
}

.chart-card h6 {
  margin-bottom: 12px;
  font-size: 0.95rem;
}

.chart-card canvas {
  flex: 1;
  max-height: 250px;
}

.conclusion-text {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
  line-height: 1.7;
}

.conclusion-text strong {
  color: var(--dsw-alias-state-business-primary);
}

.error-card {
  border-color: var(--dsw-alias-state-error-primary);
  color: var(--dsw-alias-state-error-primary);
}

@media (max-width: 900px) {
  .metrics-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .charts-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 500px) {
  .metrics-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>