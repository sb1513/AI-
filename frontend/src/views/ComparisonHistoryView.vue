<template>
  <div>
    <div class="comparisons-topbar">
      <h2>📊 对比实验记录</h2>
      <p class="comparisons-topbar__hint">
        每次完成的双模式对比测试都会自动保存到这里，可随时回看历史结果、查看详情或删除。
      </p>
    </div>

    <section v-if="error" class="dsh-card error-card">
      <p class="error-card__text">⚠️ {{ error }}</p>
    </section>

    <!-- 列表 -->
    <section v-if="!selected" class="dsh-card comparisons-card">
      <p v-if="!reports.length" class="comparisons-card__empty">
        暂无对比记录，去「对比测试」页运行一次实验吧。
      </p>
      <ul v-else class="comparisons-list">
        <li v-for="r in reports" :key="r.id" class="comparisons-item">
          <div class="comparisons-item__info">
            <span class="comparisons-item__title">{{ r.experimentName }}</span>
            <span class="comparisons-item__meta">
              {{ formatTime(r.timestamp) }} ·
              平均评分 {{ fmt(r.summary.avgLogicScoreLLMOnly) }} → {{ fmt(r.summary.avgLogicScoreLLMSmallCoop) }}
            </span>
          </div>
          <div class="comparisons-item__actions">
            <button class="dsh-btn dsh-btn--primary" @click="openReport(r)">查看</button>
            <button class="dsh-btn dsh-btn--danger" @click="removeReport(r)">删除</button>
          </div>
        </li>
      </ul>
    </section>

    <!-- 详情 -->
    <section v-else class="dsh-card detail-card">
      <div class="detail-card__header">
        <button class="dsh-btn dsh-btn--ghost" @click="selected = null">← 返回列表</button>
        <h3>{{ selected.experimentName }}</h3>
        <span class="detail-card__time">{{ formatTime(selected.timestamp) }}</span>
      </div>

      <p class="detail-card__desc">{{ selected.description }}</p>

      <!-- 汇总指标 -->
      <div class="summary-grid">
        <div class="dsh-card metric-card">
          <div class="metric-card__value">
            {{ fmt(selected.summary.avgLogicScoreLLMOnly) }} → {{ fmt(selected.summary.avgLogicScoreLLMSmallCoop) }}
          </div>
          <div class="metric-card__label">平均逻辑评分</div>
        </div>
        <div class="dsh-card metric-card">
          <div class="metric-card__value">
            {{ fmt(selected.summary.avgIssuesLLMOnly) }} → {{ fmt(selected.summary.avgIssuesLLMSmallCoop) }}
          </div>
          <div class="metric-card__label">平均问题数</div>
        </div>
        <div class="dsh-card metric-card">
          <div class="metric-card__value">
            {{ fmt(selected.summary.avgTimeLLMOnlyMs) }} → {{ fmt(selected.summary.avgTimeLLMSmallCoopMs) }}ms
          </div>
          <div class="metric-card__label">平均耗时</div>
        </div>
      </div>

      <!-- 各场景明细表 -->
      <div class="scenario-table-wrap">
        <table class="scenario-table">
          <thead>
            <tr>
              <th>场景</th>
              <th>ONLY 评分</th>
              <th>COOP 评分</th>
              <th>提升</th>
              <th>ONLY 问题</th>
              <th>COOP 问题</th>
              <th>修复轮次</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in selected.scenarios" :key="s.scenarioName">
              <td class="scenario-table__name">{{ s.scenarioName }}</td>
              <td>{{ fmt(s.llmOnly.logicScore) }}</td>
              <td>{{ fmt(s.llmSmallCoop.logicScore) }}</td>
              <td :class="{ 'delta-pos': s.delta.logicScoreDiff > 0, 'delta-zero': s.delta.logicScoreDiff === 0 }">
                {{ s.delta.logicScoreDiff > 0 ? '+' : '' }}{{ fmt(s.delta.logicScoreDiff) }}
              </td>
              <td>{{ s.llmOnly.totalIssues }}</td>
              <td>{{ s.llmSmallCoop.totalIssues }}</td>
              <td>{{ s.llmSmallCoop.generationRounds }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useApi } from '../composables/useApi'
import type { ComparisonReport } from '../types'

const { listComparisons, deleteComparison } = useApi()

const reports = ref<ComparisonReport[]>([])
const selected = ref<ComparisonReport | null>(null)
const error = ref('')

function fmt(n: number): string {
  return Number.isInteger(n) ? String(n) : n.toFixed(1)
}

function formatTime(iso: string): string {
  if (!iso) return ''
  return iso.replace('T', ' ').slice(0, 19)
}

async function loadReports() {
  reports.value = await listComparisons()
}

function openReport(r: ComparisonReport) {
  selected.value = r
}

async function removeReport(r: ComparisonReport) {
  if (!window.confirm(`确定删除对比记录「${r.experimentName}」吗？`)) return
  const ok = await deleteComparison(r.id)
  if (ok) {
    reports.value = reports.value.filter((x) => x.id !== r.id)
  } else {
    error.value = '删除失败，请重试'
  }
}

onMounted(loadReports)
</script>

<style scoped>
.comparisons-topbar {
  margin-bottom: 20px;
}

.comparisons-topbar h2 {
  font-size: 1.4rem;
  font-weight: 700;
}

.comparisons-topbar__hint {
  margin-top: 6px;
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

.error-card {
  max-width: 900px;
  margin: 0 auto 20px;
  border-color: var(--dsw-alias-state-error-primary);
}

.error-card__text {
  color: var(--dsw-alias-state-error-primary);
}

.comparisons-card {
  max-width: 900px;
  margin: 0 auto;
}

.comparisons-card__empty {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

.comparisons-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.comparisons-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.06));
}

.comparisons-item:last-child {
  border-bottom: none;
}

.comparisons-item__info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.comparisons-item__title {
  font-weight: 600;
  color: var(--dsw-text-primary);
}

.comparisons-item__meta {
  color: var(--dsw-text-secondary);
  font-size: 0.82rem;
}

.comparisons-item__actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.comparisons-item__actions .dsh-btn {
  padding: 6px 14px;
  font-size: 0.85rem;
}

.dsh-btn--danger {
  background: transparent;
  color: var(--dsw-alias-state-error-primary, #c0392b);
  border: 1px solid var(--dsw-alias-state-error-primary, #c0392b);
}

.dsh-btn--ghost {
  background: transparent;
  border: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.15));
}

.detail-card {
  max-width: 900px;
  margin: 0 auto;
}

.detail-card__header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
}

.detail-card__header h3 {
  font-size: 1.15rem;
  font-weight: 700;
  flex: 1;
}

.detail-card__time {
  color: var(--dsw-text-secondary);
  font-size: 0.82rem;
}

.detail-card__desc {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
  margin-bottom: 20px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 24px;
}

.metric-card {
  text-align: center;
  padding: 16px 8px;
}

.metric-card__value {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--dsw-alias-state-business-primary);
}

.metric-card__label {
  color: var(--dsw-text-tertiary);
  font-size: 0.8rem;
  margin-top: 4px;
}

.scenario-table-wrap {
  overflow-x: auto;
}

.scenario-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.88rem;
}

.scenario-table th,
.scenario-table td {
  padding: 10px 12px;
  text-align: center;
  border-bottom: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.06));
}

.scenario-table th {
  color: var(--dsw-text-secondary);
  font-weight: 600;
  background: var(--dsw-alias-bg-layer-2);
}

.scenario-table__name {
  text-align: left !important;
  color: var(--dsw-text-primary);
  font-weight: 500;
}

.delta-pos {
  color: var(--dsw-alias-state-success-primary, #27ae60);
  font-weight: 600;
}

.delta-zero {
  color: var(--dsw-text-tertiary);
}

@media (max-width: 600px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
