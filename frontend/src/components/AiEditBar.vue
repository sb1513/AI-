<template>
  <div class="ai-edit-bar" v-if="visible">
    <div class="ai-edit-input-row">
      <span class="ai-icon">🤖</span>
      <input
        v-model="instruction"
        type="text"
        class="dsh-edit-input ai-edit-input"
        :placeholder="placeholder"
        @keydown.enter="handleAiEdit"
        :disabled="loading"
      />
      <button class="btn-ai-edit" @click="handleAiEdit" :disabled="loading || !instruction.trim()">
        {{ loading ? '⏳ AI修改中...' : '✨ AI修改' }}
      </button>
      <button class="btn-ai-close" @click="close" :disabled="loading">✕</button>
    </div>
  </div>
  <div v-else class="ai-edit-trigger">
    <button class="btn-ai-trigger" @click="visible = true">🤖 AI定向修改</button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = withDefaults(defineProps<{
  placeholder?: string
  loading?: boolean
}>(), {
  placeholder: '输入修改指令，例如：把受害者的背景改成富商之女...',
  loading: false
})

const emit = defineEmits<{
  (e: 'aiEdit', instruction: string): void
}>()

const visible = ref(false)
const instruction = ref('')

function handleAiEdit() {
  if (!instruction.value.trim()) return
  emit('aiEdit', instruction.value.trim())
}

function close() {
  visible.value = false
  instruction.value = ''
}

defineExpose({ close })
</script>

<style scoped>
.ai-edit-bar {
  margin: 8px 0;
}
.ai-edit-input-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-icon {
  font-size: 1.1rem;
}
.ai-edit-input {
  flex: 1;
  border-color: var(--dsw-alias-state-done-primary) !important;
}
.ai-edit-input:focus {
  border-color: var(--dsw-alias-state-done-primary) !important;
  box-shadow: 0 0 0 2px rgba(167, 139, 250, 0.2);
}
.btn-ai-edit {
  padding: 6px 16px;
  background: linear-gradient(135deg, var(--dsw-alias-state-done-primary), var(--dsw-alias-state-business-primary));
  color: #fff;
  border: none;
  border-radius: var(--dsw-radius-sm);
  cursor: pointer;
  font-size: 0.82rem;
  white-space: nowrap;
  font-family: var(--dsw-font-sans);
}
.btn-ai-edit:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.btn-ai-close {
  padding: 4px 8px;
  background: var(--dsw-alias-bg-layer-3);
  color: var(--dsw-text-secondary);
  border: 1px solid var(--dsw-alias-border-l2);
  border-radius: var(--dsw-radius-xs);
  cursor: pointer;
  font-size: 0.82rem;
}
.btn-ai-close:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.ai-edit-trigger {
  margin: 4px 0;
}
.btn-ai-trigger {
  padding: 4px 14px;
  background: var(--dsw-alias-bg-layer-2);
  color: var(--dsw-alias-state-done-primary);
  border: 1px solid rgba(167, 139, 250, 0.3);
  border-radius: var(--dsh-radius-sm, 8px);
  cursor: pointer;
  font-size: 0.8rem;
  font-family: var(--dsw-font-sans);
  transition: all 0.15s;
}
.btn-ai-trigger:hover {
  background: var(--dsw-alias-bg-layer-3);
  border-color: var(--dsw-alias-state-done-primary);
}
</style>
