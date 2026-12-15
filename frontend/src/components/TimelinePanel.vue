<template>
  <section>
    <h4 class="dsh-section-title">🕐 时间线</h4>
    <div class="dsh-card">
      <div class="timeline">
        <div v-for="(e, i) in events" :key="i" class="timeline__item">
          <span class="timeline__time">{{ e.time }}</span>
          <span class="timeline__event">{{ e.event }}</span>
          <small class="timeline__involved">涉及：{{ (e.involved || []).join('、') }}</small>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { TimelineEvent } from '../types'

defineProps<{ events: TimelineEvent[] }>()
</script>

<style scoped>
.timeline {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.timeline__item {
  background-color: var(--dsw-alias-bg-layer-2);
  border: 1px solid var(--dsw-alias-border-l2);
  border-radius: var(--dsw-radius-sm);
  padding: 12px;
  flex: 1 1 240px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.timeline__time {
  font-weight: 700;
  color: var(--dsw-alias-state-business-primary);
}

.timeline__event {
  font-size: 0.9rem;
}

.timeline__involved {
  color: var(--dsw-text-tertiary);
  font-size: 0.8rem;
}
</style>