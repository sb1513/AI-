<template>
  <section>
    <div class="clue-header-bar">
      <h4 class="dsh-section-title">🃏 线索卡</h4>
      <div v-if="editable" class="clue-edit-actions">
        <button class="dsh-btn dsh-btn--secondary clue-btn" :disabled="saving" @click="startAdd">
          ➕ 添加线索
        </button>
        <button class="dsh-btn dsh-btn--secondary clue-btn" :disabled="saving" @click="toggleEdit">
          {{ editMode ? '✅ 完成编辑' : '✏️ 编辑模式' }}
        </button>
        <button v-if="editMode" class="dsh-btn dsh-btn--secondary clue-btn" :disabled="saving" @click="saveAll">
          {{ saving ? '⏳ 保存中…' : '💾 保存修改' }}
        </button>
      </div>
    </div>
    <div class="clue-grid">
      <div v-for="(k, idx) in localClues" :key="k.id || 'new-' + idx" class="dsh-clue" :class="{ 'clue--editing': editMode }">
        <h6 class="clue__header">
          <span v-if="!editMode" class="clue__id">{{ k.id }}</span>
          <input v-else v-model="k.id" class="clue-edit-input clue-edit-input--id" placeholder="ID" />
          <small v-if="!editMode" class="clue__meta">第{{ k.round }}轮 · {{ k.isPublic ? '公开' : '非公开' }} · {{ clueTypeLabel(k.type) }}</small>
          <div v-else class="clue-edit-meta">
            <select v-model="k.round" class="clue-edit-select">
              <option :value="1">第1轮</option>
              <option :value="2">第2轮</option>
              <option :value="3">第3轮</option>
            </select>
            <select v-model="k.type" class="clue-edit-select">
              <option value="PHYSICAL">物证</option>
              <option value="WITNESS">人证</option>
            </select>
            <label class="clue-edit-check">
              <input type="checkbox" v-model="k.isPublic" /> 公开
            </label>
          </div>
        </h6>
        <p v-if="!editMode" class="clue__content">{{ k.content }}</p>
        <textarea v-else v-model="k.content" class="clue-edit-textarea" rows="3" placeholder="线索内容"></textarea>
        <small v-if="!editMode" class="clue__loc">📍{{ k.location }} | 👤{{ k.relatedCharacter }}</small>
        <div v-else class="clue-edit-loc">
          <input v-model="k.location" class="clue-edit-input" placeholder="📍地点" />
          <input v-model="k.relatedCharacter" class="clue-edit-input" placeholder="👤关联角色" />
        </div>
        <br v-if="!editMode" />
        <small v-if="!editMode" class="clue__hint">💡 {{ k.hint }}</small>
        <input v-else v-model="k.hint" class="clue-edit-input" placeholder="💡提示" />
        <div v-if="editMode" class="clue-delete-bar">
          <button class="clue-delete-btn" @click="removeClue(idx)">🗑️ 删除</button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { CLUE_TYPE_LABELS, type ClueCard, type ClueType, type GenerateRequest, type ScriptPackage } from '../types'
import { useApi } from '../composables/useApi'

const props = defineProps<{
  clues: ClueCard[]
  editable?: boolean
  scriptId?: string
  request?: GenerateRequest | null
}>()

const emit = defineEmits<{ updated: [pkg: ScriptPackage] }>()

const { updateClues } = useApi()
const editMode = ref(false)
const saving = ref(false)
const localClues = ref<ClueCard[]>([])

// 同步外部 clues 到本地可编辑副本
watch(() => props.clues, (newClues) => {
  localClues.value = newClues.map(c => ({ ...c }))
}, { immediate: true, deep: true })

function clueTypeLabel(type: ClueType): string {
  return CLUE_TYPE_LABELS[type]
}

function toggleEdit() {
  editMode.value = !editMode.value
  if (!editMode.value) {
    // 退出编辑模式时恢复原始数据
    localClues.value = props.clues.map(c => ({ ...c }))
  }
}

function startAdd() {
  editMode.value = true
  localClues.value.push({
    id: 'CLUE-' + String(localClues.value.length + 1).padStart(3, '0'),
    round: 1,
    type: 'PHYSICAL',
    location: '',
    content: '',
    isPublic: false,
    relatedCharacter: '',
    hint: ''
  })
}

function removeClue(idx: number) {
  localClues.value.splice(idx, 1)
}

async function saveAll() {
  if (!props.scriptId) return
  saving.value = true
  try {
    const updated = await updateClues(props.scriptId, localClues.value, props.request || undefined)
    if (updated) {
      editMode.value = false
      emit('updated', updated)
    }
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.clue-header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.clue-edit-actions {
  display: flex;
  gap: 8px;
}

.clue-btn {
  font-size: 0.8rem;
  padding: 6px 14px;
}

.clue-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.clue--editing {
  border: 2px dashed var(--dsw-alias-state-business-primary, #3498db) !important;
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

.clue-edit-meta {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
}

.clue-edit-select {
  font-size: 0.78rem;
  padding: 2px 6px;
  border-radius: 4px;
  border: 1px solid var(--dsw-alias-border-l2);
  background-color: var(--dsw-alias-bg-base);
  color: var(--dsw-text-primary);
}

.clue-edit-check {
  font-size: 0.78rem;
  display: flex;
  align-items: center;
  gap: 2px;
}

.clue-edit-input {
  width: 100%;
  font-size: 0.8rem;
  padding: 4px 8px;
  border-radius: 4px;
  border: 1px solid var(--dsw-alias-border-l2);
  background-color: var(--dsw-alias-bg-base);
  color: var(--dsw-text-primary);
  margin-bottom: 4px;
}

.clue-edit-input--id {
  width: 80px;
  font-weight: 700;
}

.clue-edit-textarea {
  width: 100%;
  font-size: 0.85rem;
  padding: 6px 8px;
  border-radius: 4px;
  border: 1px solid var(--dsw-alias-border-l2);
  background-color: var(--dsw-alias-bg-base);
  color: var(--dsw-text-primary);
  resize: vertical;
  margin: 4px 0;
}

.clue-edit-loc {
  display: flex;
  gap: 6px;
  margin-bottom: 4px;
}

.clue-edit-loc .clue-edit-input {
  flex: 1;
  margin-bottom: 0;
}

.clue-delete-bar {
  margin-top: 8px;
  text-align: right;
}

.clue-delete-btn {
  background: none;
  border: none;
  color: var(--dsw-alias-state-error-primary, #e74c3c);
  cursor: pointer;
  font-size: 0.78rem;
  padding: 2px 6px;
}

.clue-delete-btn:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .clue-grid {
    grid-template-columns: 1fr;
  }
}
</style>
