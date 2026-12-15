<template>
  <section>
    <h4 class="dsh-section-title">🏁 结局分支</h4>
    <div class="endings-grid">
      <div v-for="(en, i) in endings" :key="i" class="dsh-card ending-card">
        <h6 class="ending-card__condition">{{ en.condition }}</h6>
        <p class="ending-card__narrative">{{ en.narrative }}</p>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { Ending } from '../types'

defineProps<{ endings: Ending[] }>()
</script>

<style scoped>
.endings-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.ending-card__condition {
  color: var(--dsw-alias-state-business-primary);
  margin-bottom: 6px;
  font-size: 0.95rem;
}

.ending-card__narrative {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

@media (max-width: 640px) {
  .endings-grid {
    grid-template-columns: 1fr;
  }
}
</style>