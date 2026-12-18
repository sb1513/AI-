<template>
  <section>
    <div class="dsh-section-header">
      <h4 class="dsh-section-title">🏁 结局分支</h4>
      <div class="dsh-section-actions" v-if="editable">
        <button v-if="!editMode" class="dsh-btn-edit" @click="startEdit">✏️ 编辑</button>
        <template v-else>
          <button class="dsh-btn-add-sm" @click="addEnding">➕ 添加结局</button>
          <button class="dsh-btn-save" @click="saveAll" :disabled="saving">💾 保存</button>
          <button class="dsh-btn-cancel" @click="cancelEdit" :disabled="saving">取消</button>
        </template>
      </div>
    </div>

    <AiEditBar v-if="editable" :loading="aiLoading" placeholder="输入修改指令，例如：增加一个凶手自首的结局分支..."
                @ai-edit="handleAiEdit" />

    <div class="endings-grid">
      <div v-for="(en, i) in displayEndings" :key="i" class="dsh-card ending-card">
        <template v-if="editMode">
          <div class="dsh-edit-field">
            <label>触发条件</label>
            <div class="dsh-edit-list-row">
              <input v-model="en.condition" class="dsh-edit-input edit-ending-cond" placeholder="如：玩家正确指认凶手" />
              <button class="dsh-btn-del-sm" @click="removeEnding(i)">✕</button>
            </div>
          </div>
          <div class="dsh-edit-field">
            <label>结局叙事</label>
            <textarea v-model="en.narrative" class="dsh-edit-textarea" placeholder="结局叙事" rows="4"></textarea>
          </div>
        </template>
        <template v-else>
          <h6 class="ending-card__condition">{{ en.condition }}</h6>
          <p class="ending-card__narrative">{{ en.narrative }}</p>
        </template>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { Ending, GenerateRequest } from '../types'
import AiEditBar from './AiEditBar.vue'

const props = withDefaults(defineProps<{
  endings: Ending[]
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
  (e: 'save', endings: Ending[]): void
  (e: 'aiEdit', instruction: string): void
}>()

const editMode = ref(false)
const localEndings = ref<Ending[]>([])

const displayEndings = computed(() => editMode.value ? localEndings.value : props.endings)

function startEdit() {
  localEndings.value = JSON.parse(JSON.stringify(props.endings))
  editMode.value = true
}

function cancelEdit() {
  editMode.value = false
  localEndings.value = []
}

function addEnding() {
  localEndings.value.push({ condition: '', narrative: '' })
}

function removeEnding(idx: number) {
  localEndings.value.splice(idx, 1)
}

function saveAll() {
  emit('save', localEndings.value)
  editMode.value = false
}

function handleAiEdit(instruction: string) {
  emit('aiEdit', instruction)
}
</script>

<style scoped>
.endings-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.ending-card__condition {
  color: var(--dsw-alias-state-business-primary);
  margin-bottom: 6px;
  font-size: 0.95rem;
}
.ending-card__narrative {
  color: var(--dsw-text-secondary);
  font-size: 0.88rem;
  line-height: 1.6;
}
.edit-ending-cond { flex: 1; }

@media (max-width: 640px) {
  .endings-grid { grid-template-columns: 1fr; }
}
</style>
