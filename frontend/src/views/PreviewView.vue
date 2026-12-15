<template>
  <div v-if="pkg">
    <!-- 顶栏 -->
    <div class="preview-topbar">
      <h2 class="preview-topbar__title">{{ pkg.meta.title }}</h2>
      <div class="preview-topbar__actions">
        <router-link to="/" class="dsh-btn dsh-btn--ghost">← 返回</router-link>
        <a :href="getPdfUrl(pkg.meta.scriptId)" class="dsh-btn dsh-btn--primary" target="_blank">📄 导出 PDF</a>
      </div>
    </div>

    <!-- 元信息 -->
    <section class="dsh-card meta-card">
      <div class="meta-card__grid">
        <span class="meta-stat">🎯 题材：<strong>{{ pkg.meta.theme }}</strong></span>
        <span class="meta-stat">⏳ 时代：<strong>{{ pkg.meta.era }}</strong></span>
        <span class="meta-stat">👥 人数：<strong>{{ pkg.meta.playerCount }}</strong></span>
        <span class="meta-stat">🕐 时长：<strong>{{ pkg.meta.durationHours }}小时</strong></span>
        <span class="meta-stat">📊 难度：<strong>{{ difficultyLabel }}（{{ pkg.meta.difficulty.stars }}星）</strong></span>
        <span class="meta-stat">🧠 逻辑评分：<strong>{{ pkg.meta.logicScore }}</strong></span>
        <span class="meta-stat">🔄 模式：<strong>{{ modeLabel }}</strong></span>
      </div>
    </section>

    <CharacterList :characters="pkg.characters" />

    <section>
      <h4 class="dsh-section-title">🔍 案件真相</h4>
      <div class="dsh-card">
        <p class="pre-wrap">{{ pkg.truth }}</p>
      </div>
    </section>

    <TimelinePanel :events="pkg.timeline" />

    <ClueList :clues="pkg.clueCards" />

    <ScriptPanels :scripts="pkg.characterScripts" />

    <HostManualPanel :manual="pkg.hostManual" />

    <EndingsPanel :endings="pkg.endings" />

    <LogicIssuesPanel v-if="pkg.logicIssues?.length" :issues="pkg.logicIssues" />

    <DifficultyPanel :difficulty="pkg.meta.difficulty" />
  </div>

  <div v-else-if="loading" class="dsh-card empty-state">
    <p>⏳ 加载中…</p>
  </div>

  <div v-else class="dsh-card empty-state">
    <p>😕 未找到该剧本，可能缓存已失效。</p>
    <router-link to="/" class="dsh-btn dsh-btn--primary" style="margin-top: 16px;">返回首页</router-link>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useApi } from '../composables/useApi'
import {
  DIFFICULTY_LABELS,
  MODE_LABELS,
  type ScriptPackage
} from '../types'
import CharacterList from '../components/CharacterList.vue'
import TimelinePanel from '../components/TimelinePanel.vue'
import ClueList from '../components/ClueList.vue'
import ScriptPanels from '../components/ScriptPanels.vue'
import HostManualPanel from '../components/HostManualPanel.vue'
import EndingsPanel from '../components/EndingsPanel.vue'
import LogicIssuesPanel from '../components/LogicIssuesPanel.vue'
import DifficultyPanel from '../components/DifficultyPanel.vue'

const props = defineProps<{ id: string }>()

const { getPackage, getPdfUrl } = useApi()
const pkg = ref<ScriptPackage | null>(null)
const loading = ref(true)

const difficultyLabel = computed(() =>
  pkg.value ? DIFFICULTY_LABELS[pkg.value.meta.difficulty.level] : ''
)
const modeLabel = computed(() => (pkg.value ? MODE_LABELS[pkg.value.meta.mode] : ''))

onMounted(async () => {
  pkg.value = await getPackage(props.id)
  loading.value = false
})
</script>

<style scoped>
.preview-topbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.preview-topbar__title {
  font-size: 1.4rem;
  font-weight: 700;
}

.preview-topbar__actions {
  display: flex;
  gap: 8px;
}

.meta-card {
  margin-bottom: 8px;
}

.meta-card__grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
}

.meta-stat {
  font-size: 0.9rem;
  color: var(--dsw-text-secondary);
}

.meta-stat strong {
  color: var(--dsw-alias-state-business-primary);
  font-weight: 600;
}

.pre-wrap {
  white-space: pre-wrap;
  line-height: 1.8;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  max-width: 600px;
  margin: 40px auto;
  color: var(--dsw-text-secondary);
}
</style>