<template>
  <section>
    <div class="dsh-section-header">
      <h4 class="dsh-section-title">🕐 时间线</h4>
      <div class="dsh-section-actions" v-if="editable">
        <button v-if="!editMode" class="dsh-btn-edit" @click="startEdit">✏️ 编辑</button>
        <template v-else>
          <button class="dsh-btn-add-sm" @click="addEvent">➕ 添加事件</button>
          <button class="dsh-btn-save" @click="saveAll" :disabled="saving">💾 保存</button>
          <button class="dsh-btn-cancel" @click="cancelEdit" :disabled="saving">取消</button>
        </template>
      </div>
    </div>

    <AiEditBar v-if="editable" :loading="aiLoading" placeholder="输入修改指令，例如：在20:30增加一个密室发现事件..."
                @ai-edit="handleAiEdit" />

    <div class="dsh-card">
      <div class="timeline">
        <div v-for="(e, i) in displayEvents" :key="i" class="timeline__item">
          <template v-if="editMode">
            <div class="dsh-edit-field">
              <label>时间</label>
              <div class="dsh-edit-list-row">
                <input v-model="e.time" class="dsh-edit-input edit-tl-time" placeholder="如 20:30" />
                <button class="dsh-btn-del-sm" @click="removeEvent(i)">✕</button>
              </div>
            </div>
            <div class="dsh-edit-field">
              <label>事件描述</label>
              <textarea v-model="e.event" class="dsh-edit-textarea" placeholder="事件描述" rows="2"></textarea>
            </div>
            <div class="dsh-edit-field">
              <label>涉及角色</label>
              <input v-model="involvedText[i]" class="dsh-edit-input" placeholder="逗号分隔，如：张三, 李四" />
            </div>
          </template>
          <template v-else>
            <span class="timeline__time">{{ e.time }}</span>
            <span class="timeline__event">{{ e.event }}</span>
            <small class="timeline__involved">涉及：{{ (e.involved || []).join('、') }}</small>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { TimelineEvent, GenerateRequest } from '../types'
import AiEditBar from './AiEditBar.vue'

const props = withDefaults(defineProps<{
  events: TimelineEvent[]
  editable?: boolean
  scriptId?: string
  request?: GenerateRequest | null
  saving?: boolean
  aiLoading?: boolean
}>(), {
  editable: false,
  saving: false,
  aiLoading: false
})

const emit = defineEmits<{
  (e: 'save', events: TimelineEvent[]): void
  (e: 'aiEdit', instruction: string): void
}>()

const editMode = ref(false)
const localEvents = ref<TimelineEvent[]>([])
const involvedText = ref<string[]>([])

const displayEvents = computed(() => editMode.value ? localEvents.value : props.events)

function startEdit() {
  localEvents.value = JSON.parse(JSON.stringify(props.events))
  involvedText.value = localEvents.value.map(e => (e.involved || []).join(', '))
  editMode.value = true
}

function cancelEdit() {
  editMode.value = false
  localEvents.value = []
  involvedText.value = []
}

function addEvent() {
  localEvents.value.push({ time: '', event: '', involved: [] })
  involvedText.value.push('')
}

function removeEvent(idx: number) {
  localEvents.value.splice(idx, 1)
  involvedText.value.splice(idx, 1)
}

function saveAll() {
  const result = localEvents.value.map((e, i) => ({
    ...e,
    involved: (involvedText.value[i] || '').split(/[,，]/).map(s => s.trim()).filter(Boolean)
  }))
  emit('save', result)
  editMode.value = false
}

function handleAiEdit(instruction: string) {
  emit('aiEdit', instruction)
}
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
  gap: 4px;
}
.timeline__time {
  font-weight: 700;
  color: var(--dsw-alias-state-business-primary);
  font-size: 0.95rem;
}
.timeline__event {
  font-size: 0.88rem;
  color: var(--dsw-text-primary);
}
.timeline__involved {
  color: var(--dsw-text-tertiary);
  font-size: 0.8rem;
}

.edit-tl-time { width: 120px; }
</style>
