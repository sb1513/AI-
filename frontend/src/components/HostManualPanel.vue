<template>
  <section>
    <h4 class="dsh-section-title">🎙️ 主持人手册</h4>
    <div class="dsh-card">
      <div v-if="manual">
        <div v-for="(p, i) in manual.gameFlow" :key="i" class="host-phase">
          <strong class="host-phase__name">{{ p.phase }}</strong>
          <span class="host-phase__dur">（{{ p.duration }}）</span>：
          <span>{{ p.instructions }}</span>
        </div>
        <hr class="host-divider" />
        <p><strong>关键时刻：</strong>{{ (manual.keyMoments || []).join('、') }}</p>
        <p><strong>备用提示：</strong>{{ (manual.backupHints || []).join('、') }}</p>
        <p><strong>投票指引：</strong>{{ manual.votingGuide }}</p>
      </div>
      <p v-else>暂无主持人手册</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { HostManual } from '../types'

defineProps<{ manual: HostManual | null }>()
</script>

<style scoped>
.host-phase {
  margin-bottom: 8px;
  font-size: 0.9rem;
}

.host-phase__name {
  color: var(--dsw-alias-state-business-primary);
}

.host-phase__dur {
  color: var(--dsw-text-tertiary);
}

.host-divider {
  border: none;
  border-top: 1px solid var(--dsw-alias-border-l1);
  margin: 16px 0;
}

.dsh-card p {
  font-size: 0.9rem;
  margin: 4px 0;
}

.dsh-card p strong {
  color: var(--dsw-text-secondary);
}
</style>