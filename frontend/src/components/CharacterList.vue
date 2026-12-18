<template>
  <section>
    <div class="dsh-section-header">
      <h4 class="dsh-section-title">🎭 角色列表</h4>
      <div class="dsh-section-actions" v-if="editable">
        <button v-if="!editMode" class="dsh-btn-edit" @click="startEdit">✏️ 编辑</button>
        <template v-else>
          <button class="dsh-btn-add-sm" @click="addChar">➕ 添加角色</button>
          <button class="dsh-btn-save" @click="saveAll" :disabled="saving">💾 保存</button>
          <button class="dsh-btn-cancel" @click="cancelEdit" :disabled="saving">取消</button>
        </template>
      </div>
    </div>

    <AiEditBar v-if="editable" :loading="aiLoading" placeholder="输入修改指令，例如：把受害者的背景改成富商之女，增加一个医生角色..."
                @ai-edit="handleAiEdit" />

    <div class="char-grid">
      <div v-for="(c, idx) in displayChars" :key="idx" class="dsh-card char-card">
        <div class="char-card__header">
          <template v-if="editMode">
            <select v-model="c.roleType" class="dsh-edit-select edit-role">
              <option value="NORMAL">嫌疑人</option>
              <option value="VICTIM">受害者</option>
              <option value="MURDERER">凶手</option>
            </select>
            <div class="dsh-edit-field edit-name-field">
              <label>姓名</label>
              <input v-model="c.name" class="dsh-edit-input" placeholder="角色姓名" />
            </div>
          </template>
          <template v-else>
            <span class="dsh-badge" :class="badgeClass(c.roleType)">{{ roleLabel(c.roleType) }}</span>
            <span class="char-card__name">{{ c.name }}</span>
          </template>
          <button v-if="editMode" class="dsh-btn-del-char" @click="removeChar(idx)" title="删除">🗑️</button>
        </div>

        <template v-if="editMode">
          <div class="edit-row">
            <div class="dsh-edit-field edit-age-field">
              <label>年龄</label>
              <input v-model.number="c.age" type="number" class="dsh-edit-input" placeholder="年龄" />
            </div>
            <div class="dsh-edit-field edit-gender-field">
              <label>性别</label>
              <input v-model="c.gender" class="dsh-edit-input" placeholder="性别" />
            </div>
            <div class="dsh-edit-field edit-occ-field">
              <label>职业</label>
              <input v-model="c.occupation" class="dsh-edit-input" placeholder="职业" />
            </div>
          </div>
          <div class="dsh-edit-field">
            <label>外貌描述</label>
            <textarea v-model="c.appearance" class="dsh-edit-textarea" placeholder="外貌描述" rows="2"></textarea>
          </div>
          <div class="dsh-edit-field">
            <label>性格</label>
            <textarea v-model="c.personality" class="dsh-edit-textarea" placeholder="性格特征" rows="2"></textarea>
          </div>
          <div class="dsh-edit-field">
            <label>背景故事</label>
            <textarea v-model="c.background" class="dsh-edit-textarea" placeholder="背景故事" rows="3"></textarea>
          </div>
          <div class="dsh-edit-field">
            <label>秘密任务</label>
            <textarea v-model="c.secretMission" class="dsh-edit-textarea" placeholder="秘密任务" rows="2"></textarea>
          </div>
          <div class="edit-relations">
            <label class="edit-relations-label">关系</label>
            <div v-for="(r, ri) in c.relations" :key="ri" class="dsh-edit-list-row">
              <input v-model="r.target" class="dsh-edit-input edit-rel-target" placeholder="目标角色名" />
              <input v-model="r.relation" class="dsh-edit-input edit-rel-type" placeholder="关系" />
              <input v-model="r.detail" class="dsh-edit-input edit-rel-detail" placeholder="详情" />
              <button class="dsh-btn-del-sm" @click="c.relations!.splice(ri, 1)">✕</button>
            </div>
            <button class="dsh-btn-add-sm" @click="c.relations!.push({ target: '', relation: '', detail: '' })">➕ 添加关系</button>
          </div>
        </template>

        <template v-else>
          <p class="char-card__sub">{{ c.age }}岁 / {{ c.gender }} / {{ c.occupation }}</p>
          <p><strong>外貌：</strong>{{ c.appearance }}</p>
          <p><strong>性格：</strong>{{ c.personality }}</p>
          <p><strong>背景：</strong>{{ c.background }}</p>
          <p><strong>秘密：</strong>{{ c.secretMission }}</p>
          <p v-if="c.relations?.length">
            <strong>关系：</strong>
            <span v-for="(r, i) in c.relations" :key="i">
              <span v-if="i > 0"> | </span>{{ r.target }}（{{ r.relation }}）
            </span>
          </p>
        </template>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ROLE_TYPE_LABELS, type GameCharacter, type RoleType, type GenerateRequest } from '../types'
import AiEditBar from './AiEditBar.vue'

const props = withDefaults(defineProps<{
  characters: GameCharacter[]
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
  (e: 'save', characters: GameCharacter[]): void
  (e: 'aiEdit', instruction: string): void
}>()

const editMode = ref(false)
const localChars = ref<GameCharacter[]>([])

const displayChars = computed(() => editMode.value ? localChars.value : props.characters)

function roleLabel(role: RoleType): string {
  return ROLE_TYPE_LABELS[role]
}

function badgeClass(role: RoleType): string {
  if (role === 'VICTIM') return 'dsh-badge--victim'
  if (role === 'MURDERER') return 'dsh-badge--murderer'
  return 'dsh-badge--normal'
}

function startEdit() {
  localChars.value = JSON.parse(JSON.stringify(props.characters))
  editMode.value = true
}

function cancelEdit() {
  editMode.value = false
  localChars.value = []
}

function addChar() {
  localChars.value.push({
    id: 'C' + (localChars.value.length + 1),
    name: '', age: 30, gender: '男', occupation: '', appearance: '',
    personality: '', background: '', secretMission: '',
    relations: [], roleType: 'NORMAL'
  })
}

function removeChar(idx: number) {
  localChars.value.splice(idx, 1)
}

function saveAll() {
  emit('save', localChars.value)
  editMode.value = false
}

function handleAiEdit(instruction: string) {
  emit('aiEdit', instruction)
}
</script>

<style scoped>
.char-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.char-card__header {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 4px;
  flex-wrap: wrap;
}
.char-card__name {
  font-size: 1.05rem;
  color: var(--dsw-text-primary);
}
.char-card__sub {
  color: var(--dsw-text-tertiary);
  font-size: 0.85rem;
  margin-bottom: 8px;
}
.char-card p {
  font-size: 0.88rem;
  margin: 4px 0;
  color: var(--dsw-text-primary);
}
.char-card p strong { color: var(--dsw-text-secondary); }

.edit-row { display: flex; gap: 8px; margin-bottom: 4px; }
.edit-role { width: 90px; flex-shrink: 0; }
.edit-name-field { flex: 1; }
.edit-age-field { width: 70px; flex-shrink: 0; }
.edit-gender-field { width: 70px; flex-shrink: 0; }
.edit-occ-field { flex: 1; }

.edit-relations { margin-top: 8px; }
.edit-relations-label {
  display: block;
  font-size: 0.8rem;
  color: var(--dsw-text-secondary);
  margin-bottom: 4px;
  font-weight: 500;
}
.edit-rel-target { flex: 1; min-width: 80px; }
.edit-rel-type { width: 80px; flex-shrink: 0; }
.edit-rel-detail { flex: 2; min-width: 100px; }

.dsh-btn-del-char {
  background: rgba(242, 90, 90, 0.12);
  border: 1px solid rgba(242, 90, 90, 0.3);
  border-radius: var(--dsw-radius-xs);
  cursor: pointer;
  padding: 2px 8px;
  font-size: 0.85rem;
  flex-shrink: 0;
}
.dsh-btn-del-char:hover {
  background: rgba(242, 90, 90, 0.2);
}

@media (max-width: 640px) {
  .char-grid { grid-template-columns: 1fr; }
  .edit-row { flex-direction: column; }
  .edit-age-field, .edit-gender-field { width: 100%; }
}
</style>
