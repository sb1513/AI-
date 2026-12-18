<template>
  <div>
    <div class="history-topbar">
      <h2>📚 历史剧本</h2>
      <p class="history-topbar__hint">所有生成过的剧本都会自动保存到这里，可随时查看与导出。</p>
    </div>

    <!-- 搜索与筛选 -->
    <section class="dsh-card history-toolbar">
      <input
        v-model="searchText"
        class="dsh-input history-toolbar__search"
        type="text"
        placeholder="搜索标题或题材…"
      />
      <select v-model="filterDifficulty" class="dsh-select history-toolbar__filter">
        <option value="">全部难度</option>
        <option value="NOVICE">🌱 新手</option>
+        <option value="INTERMEDIATE">⚔️ 进阶</option>
        <option value="HARDCORE">🔥 硬核</option>
      </select>
      <select v-model="filterMode" class="dsh-select history-toolbar__filter">
        <option value="">全部模式</option>
        <option value="LLM_ONLY">纯大模型</option>
        <option value="LLM_SMALL_COOP">大模型+小模型协同</option>
      </select>
      <span class="history-toolbar__count">共 {{ filtered.length }} 条</span>
    </section>

    <section v-if="error" class="dsh-card error-card">
      <p class="error-card__text">⚠️ {{ error }}</p>
    </section>

    <section class="dsh-card history-card">
      <p v-if="!history.length" class="history-card__empty">
        暂无已保存的剧本，去「创作工坊」生成一个吧。
      </p>
      <p v-else-if="!filtered.length" class="history-card__empty">
        没有匹配的剧本，试试调整搜索或筛选条件。
      </p>
      <ul v-else class="history-list">
        <li v-for="item in filtered" :key="item.scriptId" class="history-item">
          <div class="history-item__info">
            <span class="history-item__title">{{ item.title }}</span>
            <span class="history-item__meta">
              {{ item.theme }} · {{ item.playerCount }}人 · {{ item.generatedAt }}
              <span v-if="item.difficulty" class="history-item__diff">· {{ diffLabel(item.difficulty.level) }}</span>
            </span>
          </div>
          <div class="history-item__actions">
            <button class="dsh-btn dsh-btn--primary" @click="openScript(item.scriptId)">查看</button>
            <a class="dsh-btn dsh-btn--ghost" :href="getPdfUrl(item.scriptId)" target="_blank">PDF</a>
            <button class="dsh-btn dsh-btn--danger" @click="removeScript(item)">删除</button>
          </div>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useApi } from '../composables/useApi'
import { DIFFICULTY_LABELS, type Meta, type DifficultyLevel } from '../types'

const router = useRouter()
const { listScripts, deleteScript, getPdfUrl } = useApi()

const history = ref<Meta[]>([])
const error = ref('')
const searchText = ref('')
const filterDifficulty = ref('')
const filterMode = ref('')

function diffLabel(level: DifficultyLevel): string {
  return DIFFICULTY_LABELS[level] ?? level
}

const filtered = computed(() => {
  const q = searchText.value.trim().toLowerCase()
  return history.value.filter((item) => {
    if (q && !item.title.toLowerCase().includes(q) && !item.theme.toLowerCase().includes(q)) return false
    if (filterDifficulty.value && item.difficulty?.level !== filterDifficulty.value) return false
    if (filterMode.value && item.mode !== filterMode.value) return false
    return true
  })
})

async function loadHistory() {
  history.value = await listScripts()
}

function openScript(id: string) {
  router.push({ name: 'preview', params: { id } })
}

async function removeScript(item: Meta) {
  if (!window.confirm(`确定删除剧本「${item.title}」吗？`)) return
  const ok = await deleteScript(item.scriptId)
  if (ok) {
    history.value = history.value.filter((h) => h.scriptId !== item.scriptId)
  } else {
    error.value = '删除失败，请重试'
  }
}

onMounted(loadHistory)
</script>

<style scoped>
.history-topbar {
  margin-bottom: 20px;
}

.history-topbar h2 {
  font-size: 1.4rem;
  font-weight: 700;
}

.history-topbar__hint {
  margin-top: 6px;
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

.history-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  padding: 12px 16px;
  flex-wrap: wrap;
}

.history-toolbar__search {
  flex: 1;
  min-width: 180px;
}

.history-toolbar__filter {
  width: auto;
  min-width: 120px;
}

.history-toolbar__count {
  color: var(--dsw-text-tertiary);
  font-size: 0.82rem;
  white-space: nowrap;
}

.error-card {
  max-width: 820px;
  margin: 0 auto 20px;
  border-color: var(--dsw-alias-state-error-primary);
}

.error-card__text {
  color: var(--dsw-alias-state-error-primary);
}

.history-card {
  max-width: 820px;
  margin: 0 auto;
}

.history-card__empty {
  color: var(--dsw-text-secondary);
  font-size: 0.9rem;
}

.history-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.history-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.06));
}

.history-item:last-child {
  border-bottom: none;
}

.history-item__info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.history-item__title {
  font-weight: 600;
  color: var(--dsw-text-primary);
}

.history-item__meta {
  color: var(--dsw-text-secondary);
  font-size: 0.82rem;
}

.history-item__diff {
  margin-left: 4px;
  color: var(--dsw-alias-state-business-primary);
}

.history-item__actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.history-item__actions .dsh-btn {
  padding: 6px 14px;
  font-size: 0.85rem;
}

.history-item__actions .dsh-btn--ghost {
  text-decoration: none;
}
</style>
