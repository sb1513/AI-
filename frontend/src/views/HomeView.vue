<template>
  <div>
    <section class="hero">
      <h1 class="hero__title">AI 剧本杀智能设计系统</h1>
      <p class="hero__subtitle">大模型 DeepSeek 生成 · 小模型逻辑检测与难度评分 · 协同调优</p>
    </section>

    <section class="dsh-card form-card">
      <h2 class="form-card__title">📝 创作需求配置</h2>
      <form @submit.prevent="onSubmit">
        <div class="form-grid">
          <div class="form-field">
            <label class="dsh-label" for="theme">题材主题</label>
            <input id="theme" v-model="form.theme" class="dsh-input" type="text" required />
          </div>
          <div class="form-field">
            <label class="dsh-label" for="era">时代背景</label>
            <input id="era" v-model="form.era" class="dsh-input" type="text" required />
          </div>
          <div class="form-field">
            <label class="dsh-label" for="playerCount">玩家人数</label>
            <input id="playerCount" v-model.number="form.playerCount" class="dsh-input" type="number" min="2" max="12" required />
          </div>
          <div class="form-field">
            <label class="dsh-label" for="durationHours">游戏时长（小时）</label>
            <input id="durationHours" v-model.number="form.durationHours" class="dsh-input" type="number" min="1" max="8" required />
          </div>
          <div class="form-field">
            <label class="dsh-label" for="horrorLevel">恐怖程度（0-5）</label>
            <input id="horrorLevel" v-model.number="form.horrorLevel" class="dsh-input" type="number" min="0" max="5" required />
          </div>
          <div class="form-field">
            <label class="dsh-label" for="mode">生成模式</label>
            <select id="mode" v-model="form.mode" class="dsh-select">
              <option value="LLM_SMALL_COOP">🤝 大模型 + 小模型协同（检测+修复）</option>
              <option value="LLM_ONLY">⚡ 纯大模型生成（用于对比测试）</option>
            </select>
          </div>
          <div class="form-field">
            <label class="dsh-label" for="targetDifficulty">目标难度（可选）</label>
            <select id="targetDifficulty" v-model="form.targetDifficulty" class="dsh-select">
              <option :value="null">不指定（自动评估）</option>
              <option value="NOVICE">🌱 新手</option>
              <option value="INTERMEDIATE">⚔️ 进阶</option>
              <option value="HARDCORE">🔥 硬核</option>
            </select>
          </div>
        </div>

        <div class="form-field form-field--full">
          <label class="dsh-label" for="extra">额外要求（可选）</label>
          <textarea id="extra" v-model="form.extraRequirements" class="dsh-textarea" rows="3" placeholder="例如：希望有密室元素、加入情感线、凶手是女性等"></textarea>
        </div>

        <div class="form-actions">
          <button type="button" class="dsh-btn dsh-btn--secondary" :disabled="store.running" @click="onRandom">
            🎲 随机灵感
          </button>
          <button type="submit" class="dsh-btn dsh-btn--primary" :disabled="store.running">
            {{ store.running ? '⏳ 生成中…' : '🎭 开始生成剧本' }}
          </button>
        </div>
      </form>
    </section>

    <!-- 进度面板：独立于组件生命周期，切换页面不中断 -->
    <section v-if="store.running" class="dsh-card progress-card">
      <h3>⏳ 生成中…</h3>
      <div class="dsh-progress" style="margin: 12px 0;">
        <div class="dsh-progress__bar" :style="{ width: store.progress + '%' }"></div>
      </div>
      <p class="progress-card__text">{{ store.progressText }}</p>
      <ul class="progress-steps">
        <li v-for="(s, i) in store.steps" :key="i" class="progress-step" :class="{ 'progress-step--done': s.done, 'progress-step--active': i === store.currentStep }">
          <span class="progress-step__dot">{{ s.done ? '✓' : (i === store.currentStep ? '●' : '○') }}</span>
          <span class="progress-step__label">{{ s.label }}</span>
          <span v-if="s.detail" class="progress-step__detail">{{ s.detail }}</span>
        </li>
      </ul>
      <div class="progress-actions">
        <button type="button" class="dsh-btn dsh-btn--danger" @click="onStop">
          ⏹ 停止生成
        </button>
      </div>
    </section>

    <section v-if="store.error" class="dsh-card error-card">
      <p class="error-card__text">⚠️ {{ store.error }}</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useGenerationStore } from '../stores/generationStore'
import { randomInspiration } from '../data/presets'
import type { GenerateRequest } from '../types'

const router = useRouter()
const { state: store, startGeneration, stopGeneration, clearError } = useGenerationStore()

// 每次进入页面自动随机一个灵感，而非固定"民国豪门恩怨"
const initInsp = randomInspiration()
const form = reactive<GenerateRequest>({
  theme: initInsp.theme,
  era: initInsp.era,
  playerCount: initInsp.playerCount,
  durationHours: initInsp.durationHours,
  horrorLevel: initInsp.horrorLevel,
  extraRequirements: initInsp.extraRequirements,
  mode: 'LLM_SMALL_COOP',
  targetDifficulty: null
})

// 重新进入页面时清掉旧的错误提示（保留进行中的进度）
clearError()

async function onSubmit() {
  await startGeneration({ ...form }, (pkg) => {
    // 仅当用户仍停留在本页时才自动跳转，避免打断用户在其它页面的操作
    if (pkg.meta?.scriptId && router.currentRoute.value.name === 'home') {
      router.push({ name: 'preview', params: { id: pkg.meta.scriptId } })
    }
  })
}

function onStop() {
  stopGeneration()
}

function onRandom() {
  const insp = randomInspiration()
  form.theme = insp.theme
  form.era = insp.era
  form.playerCount = insp.playerCount
  form.durationHours = insp.durationHours
  form.horrorLevel = insp.horrorLevel
  form.extraRequirements = insp.extraRequirements
}
</script>

<style scoped>
.hero {
  text-align: center;
  padding: 24px 0 28px;
}

.hero__title {
  font-weight: 700;
  letter-spacing: 2px;
  font-size: 1.9rem;
  color: var(--dsw-text-primary);
}

.hero__subtitle {
  color: var(--dsw-text-secondary);
  margin-top: 8px;
  font-size: 0.95rem;
}

.form-card {
  max-width: 820px;
  margin: 0 auto;
}

.form-card__title {
  font-size: 1.15rem;
  margin-bottom: 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-field--full {
  margin-top: 16px;
}

.form-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
}

.form-actions .dsh-btn--primary {
  flex: 1;
  padding: 14px;
  font-size: 1.05rem;
}

.form-actions .dsh-btn--secondary {
  padding: 14px 24px;
  font-size: 1rem;
}

.progress-card {
  max-width: 820px;
  margin: 20px auto 0;
}

.progress-card__text {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

.progress-steps {
  list-style: none;
  padding: 0;
  margin: 16px 0 0;
}

.progress-step {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  color: var(--dsw-text-tertiary);
  font-size: 0.85rem;
  transition: color 0.2s;
}

.progress-step__dot {
  width: 18px;
  text-align: center;
  flex-shrink: 0;
}

.progress-step--done {
  color: var(--dsw-alias-state-success-primary, #27ae60);
}

.progress-step--active {
  color: var(--dsw-alias-state-business-primary);
  font-weight: 600;
}

.progress-step__label {
  flex-shrink: 0;
}

.progress-step__detail {
  color: var(--dsw-text-secondary);
  font-size: 0.8rem;
}

.error-card {
  max-width: 820px;
  margin: 20px auto 0;
  border-color: var(--dsw-alias-state-error-primary);
}

.error-card__text {
  color: var(--dsw-alias-state-error-primary);
}

.progress-actions {
  margin-top: 16px;
  text-align: center;
}

.progress-actions .dsh-btn--danger {
  padding: 14px 32px;
  font-size: 1rem;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>