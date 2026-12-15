<template>
  <section>
    <h4 class="dsh-section-title">🃏 线索卡</h4>
    <div class="clue-grid">
      <div v-for="k in clues" :key="k.id" class="dsh-clue">
        <h6 class="clue__header">
          <span class="clue__id">{{ k.id }}</span>
          <small class="clue__meta">第{{ k.round }}轮 · {{ k.isPublic ? '公开' : '非公开' }} · {{ clueTypeLabel(k.type) }}</small>
        </h6>
        <p class="clue__content">{{ k.content }}</p>
        <small class="clue__loc">📍{{ k.location }} | 👤{{ k.relatedCharacter }}</small>
        <br />
        <small class="clue__hint">💡 {{ k.hint }}</small>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { CLUE_TYPE_LABELS, type ClueCard, type ClueType } from '../types'

defineProps<{ clues: ClueCard[] }>()

function clueTypeLabel(type: ClueType): string {
  return CLUE_TYPE_LABELS[type]
}
</script>

<style scoped>
.clue-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.clue__header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.clue__id {
  font-weight: 700;
  color: var(--dsw-alias-state-business-primary);
}

.clue__meta {
  color: var(--dsw-text-tertiary);
  font-size: 0.78rem;
}

.clue__content {
  font-size: 0.9rem;
  margin: 4px 0;
}

.clue__loc {
  color: var(--dsw-text-tertiary);
  font-size: 0.8rem;
}

.clue__hint {
  color: var(--dsw-alias-state-done-primary);
  font-size: 0.8rem;
}

@media (max-width: 768px) {
  .clue-grid {
    grid-template-columns: 1fr;
  }
}
</style>