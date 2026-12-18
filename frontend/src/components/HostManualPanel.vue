<template>
  <section>
    <div class="dsh-section-header">
      <h4 class="dsh-section-title">🎙️ 主持人手册</h4>
      <div class="dsh-section-actions" v-if="editable">
        <button v-if="!editMode" class="dsh-btn-edit" @click="startEdit">✏️ 编辑</button>
        <template v-else>
          <button class="dsh-btn-save" @click="saveAll" :disabled="saving">💾 保存</button>
          <button class="dsh-btn-cancel" @click="cancelEdit" :disabled="saving">取消</button>
        </template>
      </div>
    </div>

    <AiEditBar v-if="editable" :loading="aiLoading" placeholder="输入修改指令，例如：增加第三轮的主持指引，补充卡关提示..."
                @ai-edit="handleAiEdit" />

    <div class="dsh-card">
      <div v-if="displayManual">
        <!-- 游戏流程 -->
        <div class="dsh-edit-field">
          <label>游戏流程</label>
          <template v-if="editMode">
            <div v-for="(p, i) in displayManual.gameFlow" :key="i" class="edit-phase-row">
              <div class="dsh-edit-list-row edit-phase-top">
                <input v-model="p.phase" class="dsh-edit-input edit-phase-name" placeholder="阶段名" />
                <input v-model="p.duration" class="dsh-edit-input edit-phase-dur" placeholder="时长" />
                <button class="dsh-btn-del-sm" @click="displayManual.gameFlow.splice(i, 1)">✕</button>
              </div>
              <textarea v-model="p.instructions" class="dsh-edit-textarea edit-phase-inst" placeholder="主持指引" rows="2"></textarea>
            </div>
            <button class="dsh-btn-add-sm" @click="displayManual.gameFlow.push({ phase: '', duration: '', instructions: '' })">➕ 添加阶段</button>
          </template>
          <template v-else>
            <div v-for="(p, i) in displayManual.gameFlow" :key="i" class="host-phase">
              <strong class="host-phase__name">{{ p.phase }}</strong>
              <span class="host-phase__dur">（{{ p.duration }}）</span>：
              <span>{{ p.instructions }}</span>
            </div>
          </template>
        </div>

        <hr class="host-divider" />

        <!-- 关键时刻 -->
        <div class="dsh-edit-field">
          <label>关键时刻</label>
          <template v-if="editMode">
            <div v-for="(km, i) in displayManual.keyMoments" :key="i" class="dsh-edit-list-row">
              <input v-model="displayManual.keyMoments[i]" class="dsh-edit-input" placeholder="关键时刻" />
              <button class="dsh-btn-del-sm" @click="displayManual.keyMoments.splice(i, 1)">✕</button>
            </div>
            <button class="dsh-btn-add-sm" @click="displayManual.keyMoments.push('')">➕ 添加</button>
          </template>
          <template v-else>
            <p>{{ (displayManual.keyMoments || []).join('、') }}</p>
          </template>
        </div>

        <!-- 备用提示 -->
        <div class="dsh-edit-field">
          <label>备用提示</label>
          <template v-if="editMode">
            <div v-for="(bh, i) in displayManual.backupHints" :key="i" class="dsh-edit-list-row">
              <input v-model="displayManual.backupHints[i]" class="dsh-edit-input" placeholder="备用提示" />
              <button class="dsh-btn-del-sm" @click="displayManual.backupHints.splice(i, 1)">✕</button>
            </div>
            <button class="dsh-btn-add-sm" @click="displayManual.backupHints.push('')">➕ 添加</button>
          </template>
          <template v-else>
            <p>{{ (displayManual.backupHints || []).join('、') }}</p>
          </template>
        </div>

        <!-- 投票指引 -->
        <div class="dsh-edit-field">
          <label>投票指引</label>
          <template v-if="editMode">
            <textarea v-model="displayManual.votingGuide" class="dsh-edit-textarea" rows="3"></textarea>
          </template>
          <template v-else>
            <p>{{ displayManual.votingGuide }}</p>
          </template>
        </div>
      </div>
      <p v-else>暂无主持人手册</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { HostManual, GenerateRequest } from '../types'
import AiEditBar from './AiEditBar.vue'

const props = withDefaults(defineProps<{
  manual: HostManual | null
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
  (e: 'save', manual: HostManual): void
  (e: 'aiEdit', instruction: string): void
}>()

const editMode = ref(false)
const localManual = ref<HostManual | null>(null)

const displayManual = computed(() => editMode.value ? localManual.value : props.manual)

function startEdit() {
  if (!props.manual) return
  localManual.value = JSON.parse(JSON.stringify(props.manual))
  editMode.value = true
}

function cancelEdit() {
  editMode.value = false
  localManual.value = null
}

function saveAll() {
  if (localManual.value) {
    emit('save', localManual.value)
  }
  editMode.value = false
}

function handleAiEdit(instruction: string) {
  emit('aiEdit', instruction)
}
</script>

<style scoped>
.host-phase {
  margin-bottom: 8px;
  font-size: 0.88rem;
  color: var(--dsw-text-primary);
}
.host-phase__name { color: var(--dsw-alias-state-business-primary); }
.host-phase__dur { color: var(--dsw-text-tertiary); }
.host-divider {
  border: none;
  border-top: 1px solid var(--dsw-alias-border-l1);
  margin: 16px 0;
}
.dsh-card p {
  font-size: 0.88rem;
  margin: 4px 0;
  color: var(--dsw-text-primary);
}
.dsh-card p strong { color: var(--dsw-text-secondary); }

.edit-phase-row { margin-bottom: 8px; }
.edit-phase-top { margin-bottom: 4px; }
.edit-phase-name { width: 100px; }
.edit-phase-dur { width: 80px; }
.edit-phase-inst { width: 100%; box-sizing: border-box; }
</style>
