<template>
  <section>
    <h4 class="dsh-section-title">📊 难度评分详情</h4>
    <div class="dsh-card">
      <p v-if="difficulty.recommendedPlayers" class="diff-recommend">
        推荐人数：{{ difficulty.recommendedPlayers }}
      </p>

      <!-- 目标难度偏差 -->
      <div v-if="difficulty.targetDifficulty && difficulty.targetDeviation" class="diff-deviation">
        <div class="diff-deviation__header">
          <span class="diff-deviation__target">目标难度：{{ difficultyLabel(difficulty.targetDifficulty) }}</span>
          <span class="diff-deviation__actual">实际难度：{{ difficultyLabel(difficulty.level) }}</span>
        </div>
        <p class="diff-deviation__text"
           :class="isMatch ? 'diff-deviation__text--match' : 'diff-deviation__text--mismatch'">
          {{ difficulty.targetDeviation }}
        </p>
      </div>

      <div v-for="(score, key) in difficulty.dimensionScores" :key="key" class="diff-row">
        <span class="diff-row__label">{{ dimensionLabel(key) }}</span>
        <div class="dsh-progress diff-row__bar">
          <div class="dsh-progress__bar" :style="{ width: Math.min(score, 100) + '%' }"></div>
        </div>
        <span class="diff-row__score">{{ score.toFixed(1) }}</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { DIFFICULTY_LABELS, DIMENSION_LABELS, type DifficultyReport, type DifficultyLevel } from '../types'

const props = defineProps<{ difficulty: DifficultyReport }>()

function dimensionLabel(key: string): string {
  return DIMENSION_LABELS[key] ?? key
}

function difficultyLabel(level: DifficultyLevel): string {
  return DIFFICULTY_LABELS[level] ?? level
}

const isMatch = computed(() => {
  if (!props.difficulty.targetDifficulty) return true
  return props.difficulty.targetDifficulty === props.difficulty.level
})
</script>

<style scoped>
.diff-recommend {
  color: var(--dsw-text-secondary);
  margin-bottom: 12px;
  font-size: 0.9rem;
}

.diff-deviation {
  background: var(--dsw-alias-state-bg-base, var(--dsw-alias-bg-layer-2));
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border: 1px solid var(--dsw-alias-state-border-base, var(--dsw-border, rgba(0, 0, 0, 0.08)));
}

.diff-deviation__header {
  display: flex;
  gap: 24px;
  margin-bottom: 8px;
  font-size: 0.9rem;
  font-weight: 600;
}

.diff-deviation__target {
  color: var(--dsw-alias-state-business-primary);
}

.diff-deviation__actual {
  color: var(--dsw-text-primary);
}

.diff-deviation__text {
  font-size: 0.85rem;
  line-height: 1.6;
  margin: 0;
}

.diff-deviation__text--match {
  color: var(--dsw-alias-state-success-primary, #27ae60);
}

.diff-deviation__text--mismatch {
  color: var(--dsw-alias-state-warning-primary, #e67e22);
}

.diff-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 10px 0;
}

.diff-row__label {
  width: 140px;
  font-size: 0.85rem;
  color: var(--dsw-text-secondary);
  flex-shrink: 0;
}

.diff-row__bar {
  flex: 1;
  max-width: 320px;
}

.diff-row__score {
  font-size: 0.85rem;
  color: var(--dsw-alias-state-business-primary);
  font-weight: 600;
  width: 40px;
}
</style>