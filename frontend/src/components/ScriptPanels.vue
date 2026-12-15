<template>
  <section>
    <h4 class="dsh-section-title">📜 角色个人剧本</h4>
    <div v-for="(script, name) in scripts" :key="name" class="dsh-card script-card">
      <h5 class="script-card__title">{{ name }}</h5>
      <p><strong>已知信息：</strong>{{ script.knownInfo }}</p>
      <p><strong>隐藏秘密：</strong>{{ script.secret }}</p>
      <p v-if="script.objectives?.length">
        <strong>任务目标：</strong>
        <span v-for="(obj, i) in script.objectives" :key="i" class="dsh-badge dsh-badge--normal" style="margin-right: 6px;">{{ obj }}</span>
      </p>
      <p v-if="script.suggestedLines?.length">
        <strong>建议台词：</strong>
        <span v-for="(line, i) in script.suggestedLines" :key="i" class="dsh-badge dsh-badge--normal" style="margin-right: 6px;">{{ line }}</span>
      </p>
      <p><strong>剧本正文：</strong></p>
      <p class="script-card__text">{{ script.scriptText }}</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { CharacterScript } from '../types'

defineProps<{ scripts: Record<string, CharacterScript> }>()
</script>

<style scoped>
.script-card {
  margin-bottom: 12px;
}

.script-card__title {
  font-size: 1.05rem;
  margin-bottom: 8px;
  color: var(--dsw-alias-state-business-primary);
}

.script-card p {
  font-size: 0.9rem;
  margin: 4px 0;
}

.script-card p strong {
  color: var(--dsw-text-secondary);
}

.script-card__text {
  white-space: pre-wrap;
  line-height: 1.8;
}
</style>