<template>
  <div>
    <div class="history-topbar">
      <h2>📚 历史剧本</h2>
      <p class="history-topbar__hint">所有生成过的剧本都会自动保存到这里，可随时查看与导出。</p>
    </div>

    <section v-if="error" class="dsh-card error-card">
      <p class="error-card__text">⚠️ {{ error }}</p>
    </section>

    <section class="dsh-card history-card">
      <p v-if="!history.length" class="history-card__empty">
        暂无已保存的剧本，去「创作工坊」生成一个吧。
      </p>
      <ul v-else class="history-list">
        <li v-for="item in history" :key="item.scriptId" class="history-item">
          <div class="history-item__info">
            <span class="history-item__title">{{ item.title }}</span>
            <span class="history-item__meta">
              {{ item.theme }} · {{ item.playerCount }}人 · {{ item.generatedAt }}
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useApi } from '../composables/useApi'
import type { Meta } from '../types'

const router = useRouter()
const { listScripts, deleteScript, getPdfUrl } = useApi()

const history = ref<Meta[]>([])
const error = ref('')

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

.history-item__actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.history-item__actions .dsh-btn {
  padding: 6px 14px;
  font-size: 0.85rem;
}

.dsh-btn--danger {
  background: transparent;
  color: var(--dsw-alias-state-error-primary, #c0392b);
  border: 1px solid var(--dsw-alias-state-error-primary, #c0392b);
}

.dsh-btn--ghost {
  background: transparent;
  border: 1px solid var(--dsw-border, rgba(0, 0, 0, 0.15));
  text-decoration: none;
}
</style>
