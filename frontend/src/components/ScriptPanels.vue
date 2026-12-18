<template>
  <section>
    <div class="dsh-section-header">
      <h4 class="dsh-section-title">📜 角色个人剧本</h4>
      <div class="dsh-section-actions" v-if="editable">
        <button v-if="!editMode" class="dsh-btn-edit" @click="startEdit">✏️ 编辑</button>
        <template v-else>
          <button class="dsh-btn-save" @click="saveAll" :disabled="saving">💾 保存</button>
          <button class="dsh-btn-cancel" @click="cancelEdit" :disabled="saving">取消</button>
        </template>
      </div>
    </div>

    <AiEditBar v-if="editable" :loading="aiLoading" placeholder="输入修改指令，例如：给张三增加一个复仇动机，修改李四的台词..."
                @ai-edit="handleAiEdit" />

    <div v-for="(script, name) in displayScripts" :key="name" class="dsh-card script-card">
      <h5 class="script-card__title">{{ name }}</h5>
      <template v-if="editMode">
        <div class="dsh-edit-field">
          <label>已知信息</label>
          <textarea v-model="script.knownInfo" class="dsh-edit-textarea" rows="2"></textarea>
        </div>
        <div class="dsh-edit-field">
          <label>隐藏秘密</label>
          <textarea v-model="script.secret" class="dsh-edit-textarea" rows="2"></textarea>
        </div>
        <div class="dsh-edit-field">
          <label>任务目标</label>
          <div v-for="(obj, oi) in script.objectives" :key="oi" class="dsh-edit-list-row">
            <input v-model="script.objectives![oi]" class="dsh-edit-input" placeholder="目标内容" />
            <button class="dsh-btn-del-sm" @click="script.objectives!.splice(oi, 1)">✕</button>
          </div>
          <button class="dsh-btn-add-sm" @click="script.objectives!.push('')">➕ 添加目标</button>
        </div>
        <div class="dsh-edit-field">
          <label>建议台词</label>
          <div v-for="(line, li) in script.suggestedLines" :key="li" class="dsh-edit-list-row">
            <input v-model="script.suggestedLines![li]" class="dsh-edit-input" placeholder="台词内容" />
            <button class="dsh-btn-del-sm" @click="script.suggestedLines!.splice(li, 1)">✕</button>
          </div>
          <button class="dsh-btn-add-sm" @click="script.suggestedLines!.push('')">➕ 添加台词</button>
        </div>
        <div class="dsh-edit-field">
          <label>剧本正文</label>
          <textarea v-model="script.scriptText" class="dsh-edit-textarea" rows="8"></textarea>
        </div>
      </template>
      <template v-else>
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
      </template>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { CharacterScript, GenerateRequest } from '../types'
import AiEditBar from './AiEditBar.vue'

const props = withDefaults(defineProps<{
  scripts: Record<string, CharacterScript>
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
  (e: 'save', scripts: Record<string, CharacterScript>): void
  (e: 'aiEdit', instruction: string): void
}>()

const editMode = ref(false)
const localScripts = ref<Record<string, CharacterScript>>({})

const displayScripts = computed(() => editMode.value ? localScripts.value : props.scripts)

function startEdit() {
  localScripts.value = JSON.parse(JSON.stringify(props.scripts))
  editMode.value = true
}

function cancelEdit() {
  editMode.value = false
  localScripts.value = {}
}

function saveAll() {
  emit('save', localScripts.value)
  editMode.value = false
}

function handleAiEdit(instruction: string) {
  emit('aiEdit', instruction)
}
</script>

<style scoped>
.script-card { margin-bottom: 12px; }
.script-card__title {
  font-size: 1.05rem;
  margin-bottom: 8px;
  color: var(--dsw-alias-state-business-primary);
}
.script-card p {
  font-size: 0.88rem;
  margin: 4px 0;
  color: var(--dsw-text-primary);
}
.script-card p strong { color: var(--dsw-text-secondary); }
.script-card__text {
  white-space: pre-wrap;
  line-height: 1.8;
  color: var(--dsw-text-primary);
}
</style>
