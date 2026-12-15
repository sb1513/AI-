<template>
  <section>
    <h4 class="dsh-section-title">📊 难度评分详情</h4>
    <div class="dsh-card">
      <p v-if="difficulty.recommendedPlayers" class="diff-recommend">
        推荐人数：{{ difficulty.recommendedPlayers }}
      </p>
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
import { DIMENSION_LABELS, type DifficultyReport } from '../types'

defineProps<{ difficulty: DifficultyReport }>()

function dimensionLabel(key: string): string {
  return DIMENSION_LABELS[key] ?? key
}
</script>

<style scoped>
.diff-recommend {
  color: var(--dsw-text-secondary);
  margin-bottom: 12px;
  font-size: 0.9rem;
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