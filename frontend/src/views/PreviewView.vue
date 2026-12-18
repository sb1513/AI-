<template>
  <div v-if="pkg">
    <!-- 顶栏 -->
    <div class="preview-topbar">
      <h2 class="preview-topbar__title">{{ pkg.meta.title }}</h2>
      <div class="preview-topbar__actions">
        <router-link to="/" class="dsh-btn dsh-btn--ghost">← 返回</router-link>
        <a :href="getJsonUrl(pkg.meta.scriptId)" class="dsh-btn dsh-btn--ghost" target="_blank">📦 导出 JSON</a>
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

    <!-- 角色列表（可编辑 + AI修改 + 重新生成） -->
    <CharacterList
      :characters="pkg.characters"
      :editable="true"
      :script-id="pkg.meta.scriptId"
      :request="lastRequest"
      :saving="savingModule === 'characters'"
      :ai-loading="aiEditingModule === 'characters'"
      @save="handleSaveCharacters"
      @ai-edit="(inst: string) => handleAiEdit('characters', inst)"
    />
    <div class="regen-row">
      <button class="dsh-btn dsh-btn--secondary module-btn" :disabled="regenerating === 'characters'" @click="regenModule('characters')">
        {{ regenerating === 'characters' ? '⏳ 重新生成中…' : '🔄 重新生成角色' }}
      </button>
    </div>

    <!-- 人物关系图 -->
    <RelationGraph :characters="pkg.characters" />

    <!-- 案件真相（可编辑 + AI修改） -->
    <section>
      <div class="dsh-section-header">
        <h4 class="dsh-section-title">🔍 案件真相</h4>
        <div class="dsh-section-actions">
          <button v-if="!truthEditMode" class="dsh-btn-edit" @click="startTruthEdit">✏️ 编辑</button>
          <template v-else>
            <button class="dsh-btn-save" @click="saveTruth" :disabled="savingModule === 'truth'">💾 保存</button>
            <button class="dsh-btn-cancel" @click="truthEditMode = false" :disabled="savingModule === 'truth'">取消</button>
          </template>
        </div>
      </div>
      <AiEditBar
        :loading="aiEditingModule === 'truth'"
        placeholder="输入修改指令，例如：修改凶手动机，增加真相的反转…"
        @ai-edit="(inst: string) => handleAiEdit('truth', inst)"
      />
      <div class="dsh-card">
        <textarea v-if="truthEditMode" v-model="localTruth" class="dsh-edit-textarea" rows="10"></textarea>
        <p v-else class="pre-wrap">{{ pkg.truth }}</p>
      </div>
    </section>

    <!-- 时间线（可编辑 + AI修改 + 重新生成） -->
    <TimelinePanel
      :events="pkg.timeline"
      :editable="true"
      :script-id="pkg.meta.scriptId"
      :request="lastRequest"
      :saving="savingModule === 'timeline'"
      :ai-loading="aiEditingModule === 'timeline'"
      @save="handleSaveTimeline"
      @ai-edit="(inst: string) => handleAiEdit('timeline', inst)"
    />
    <div class="regen-row">
      <button class="dsh-btn dsh-btn--secondary module-btn" :disabled="regenerating === 'timeline'" @click="regenModule('timeline')">
        {{ regenerating === 'timeline' ? '⏳ 重新生成中…' : '🔄 重新生成时间线' }}
      </button>
    </div>

    <!-- 线索卡（已有编辑功能） -->
    <ClueList :clues="pkg.clueCards" :editable="true" :script-id="pkg.meta.scriptId" :request="lastRequest" @updated="onCluesUpdated" />

    <!-- 角色个人剧本（可编辑 + AI修改 + 重新生成） -->
    <ScriptPanels
      :scripts="pkg.characterScripts"
      :editable="true"
      :script-id="pkg.meta.scriptId"
      :request="lastRequest"
      :saving="savingModule === 'scripts'"
      :ai-loading="aiEditingModule === 'scripts'"
      @save="handleSaveScripts"
      @ai-edit="(inst: string) => handleAiEdit('scripts', inst)"
    />
    <div class="regen-row">
      <button class="dsh-btn dsh-btn--secondary module-btn" :disabled="regenerating === 'scripts'" @click="regenModule('scripts')">
        {{ regenerating === 'scripts' ? '⏳ 重新生成中…' : '🔄 重新生成剧本' }}
      </button>
    </div>

    <!-- 主持人手册（可编辑 + AI修改 + 重新生成） -->
    <HostManualPanel
      :manual="pkg.hostManual"
      :editable="true"
      :script-id="pkg.meta.scriptId"
      :request="lastRequest"
      :saving="savingModule === 'manual'"
      :ai-loading="aiEditingModule === 'manual'"
      @save="handleSaveManual"
      @ai-edit="(inst: string) => handleAiEdit('manual', inst)"
    />
    <div class="regen-row">
      <button class="dsh-btn dsh-btn--secondary module-btn" :disabled="regenerating === 'manual'" @click="regenModule('manual')">
        {{ regenerating === 'manual' ? '⏳ 重新生成中…' : '🔄 重新生成手册' }}
      </button>
    </div>

    <!-- 结局分支（可编辑 + AI修改 + 重新生成） -->
    <EndingsPanel
      :endings="pkg.endings"
      :editable="true"
      :script-id="pkg.meta.scriptId"
      :request="lastRequest"
      :saving="savingModule === 'endings'"
      :ai-loading="aiEditingModule === 'endings'"
      @save="handleSaveEndings"
      @ai-edit="(inst: string) => handleAiEdit('endings', inst)"
    />
    <div class="regen-row">
      <button class="dsh-btn dsh-btn--secondary module-btn" :disabled="regenerating === 'endings'" @click="regenModule('endings')">
        {{ regenerating === 'endings' ? '⏳ 重新生成中…' : '🔄 重新生成结局' }}
      </button>
    </div>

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
  type GenerateRequest,
  type ScriptPackage,
  type GameCharacter,
  type TimelineEvent,
  type CharacterScript,
  type HostManual,
  type Ending
} from '../types'
import CharacterList from '../components/CharacterList.vue'
import RelationGraph from '../components/RelationGraph.vue'
import TimelinePanel from '../components/TimelinePanel.vue'
import ClueList from '../components/ClueList.vue'
import ScriptPanels from '../components/ScriptPanels.vue'
import HostManualPanel from '../components/HostManualPanel.vue'
import EndingsPanel from '../components/EndingsPanel.vue'
import LogicIssuesPanel from '../components/LogicIssuesPanel.vue'
import DifficultyPanel from '../components/DifficultyPanel.vue'
import AiEditBar from '../components/AiEditBar.vue'

const props = defineProps<{ id: string }>()

const {
  getPackage, getPdfUrl, getJsonUrl, regenerateModule,
  updateCharacters, updateTimeline, updateScripts, updateEndings,
  updateHostManual, updateTruth, aiEditModule
} = useApi()

const pkg = ref<ScriptPackage | null>(null)
const loading = ref(true)
const regenerating = ref('')
const savingModule = ref('')
const aiEditingModule = ref('')

// Truth edit state
const truthEditMode = ref(false)
const localTruth = ref('')

// 从 meta 重建 request
const lastRequest = computed<GenerateRequest | null>(() => {
  if (!pkg.value) return null
  return {
    theme: pkg.value.meta.theme,
    era: pkg.value.meta.era,
    playerCount: pkg.value.meta.playerCount,
    durationHours: pkg.value.meta.durationHours,
    horrorLevel: pkg.value.meta.horrorLevel,
    extraRequirements: '',
    mode: pkg.value.meta.mode,
    targetDifficulty: pkg.value.meta.difficulty.targetDifficulty ?? null
  }
})

const difficultyLabel = computed(() =>
  pkg.value ? DIFFICULTY_LABELS[pkg.value.meta.difficulty.level] : ''
)
const modeLabel = computed(() => (pkg.value ? MODE_LABELS[pkg.value.meta.mode] : ''))

onMounted(async () => {
  pkg.value = await getPackage(props.id)
  loading.value = false
})

// ── 重新生成 ──
async function regenModule(module: string) {
  if (!pkg.value || !lastRequest.value) return
  regenerating.value = module
  try {
    const updated = await regenerateModule(props.id, module, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    console.error('重新生成失败:', e)
    alert(`重新生成失败: ${(e as Error).message}`)
  } finally {
    regenerating.value = ''
  }
}

// ── 保存处理 ──
async function handleSaveCharacters(chars: GameCharacter[]) {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'characters'
  try {
    const updated = await updateCharacters(props.id, chars, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

async function handleSaveTimeline(events: TimelineEvent[]) {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'timeline'
  try {
    const updated = await updateTimeline(props.id, events, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

async function handleSaveScripts(scripts: Record<string, CharacterScript>) {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'scripts'
  try {
    const updated = await updateScripts(props.id, scripts, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

async function handleSaveManual(manual: HostManual) {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'manual'
  try {
    const updated = await updateHostManual(props.id, manual, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

async function handleSaveEndings(endings: Ending[]) {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'endings'
  try {
    const updated = await updateEndings(props.id, endings, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

// ── Truth 编辑 ──
function startTruthEdit() {
  if (!pkg.value) return
  localTruth.value = pkg.value.truth
  truthEditMode.value = true
}

async function saveTruth() {
  if (!pkg.value || !lastRequest.value) return
  savingModule.value = 'truth'
  try {
    const updated = await updateTruth(props.id, localTruth.value, lastRequest.value)
    if (updated) pkg.value = updated
    truthEditMode.value = false
  } catch (e) {
    alert(`保存失败: ${(e as Error).message}`)
  } finally {
    savingModule.value = ''
  }
}

// ── AI 定向修改 ──
async function handleAiEdit(module: string, instruction: string) {
  if (!pkg.value || !lastRequest.value) return
  aiEditingModule.value = module
  try {
    const updated = await aiEditModule(props.id, module, instruction, lastRequest.value)
    if (updated) pkg.value = updated
  } catch (e) {
    alert(`AI修改失败: ${(e as Error).message}`)
  } finally {
    aiEditingModule.value = ''
  }
}

function onCluesUpdated(updatedPkg: ScriptPackage) {
  pkg.value = updatedPkg
}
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

.regen-row {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 20px;
}

.module-btn {
  font-size: 0.8rem;
  padding: 6px 14px;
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
