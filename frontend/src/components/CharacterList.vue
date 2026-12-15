<template>
  <section>
    <h4 class="dsh-section-title">🎭 角色列表</h4>
    <div class="char-grid">
      <div v-for="c in characters" :key="c.id" class="dsh-card char-card">
        <h5 class="char-card__header">
          <span class="dsh-badge" :class="badgeClass(c.roleType)">{{ roleLabel(c.roleType) }}</span>
          <span class="char-card__name">{{ c.name }}</span>
        </h5>
        <p class="char-card__sub">{{ c.age }}岁 / {{ c.gender }} / {{ c.occupation }}</p>
        <p><strong>外貌：</strong>{{ c.appearance }}</p>
        <p><strong>性格：</strong>{{ c.personality }}</p>
        <p><strong>背景：</strong>{{ c.background }}</p>
        <p><strong>秘密：</strong>{{ c.secretMission }}</p>
        <p v-if="c.relations?.length">
          <strong>关系：</strong>
          <span v-for="(r, i) in c.relations" :key="i">
            <span v-if="i > 0"> | </span>{{ r.target }}（{{ r.relation }}）
          </span>
        </p>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ROLE_TYPE_LABELS, type GameCharacter, type RoleType } from '../types'

defineProps<{ characters: GameCharacter[] }>()

function roleLabel(role: RoleType): string {
  return ROLE_TYPE_LABELS[role]
}

function badgeClass(role: RoleType): string {
  if (role === 'VICTIM') return 'dsh-badge--victim'
  if (role === 'MURDERER') return 'dsh-badge--murderer'
  return 'dsh-badge--normal'
}
</script>

<style scoped>
.char-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.char-card__header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.char-card__name {
  font-size: 1.05rem;
}

.char-card__sub {
  color: var(--dsw-text-tertiary);
  font-size: 0.85rem;
  margin-bottom: 8px;
}

.char-card p {
  font-size: 0.9rem;
  margin: 4px 0;
  color: var(--dsw-text-primary);
}

.char-card p strong {
  color: var(--dsw-text-secondary);
}

@media (max-width: 640px) {
  .char-grid {
    grid-template-columns: 1fr;
  }
}
</style>