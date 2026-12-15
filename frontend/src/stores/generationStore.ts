import { reactive, readonly } from 'vue'
import type { GenerateRequest, GenerationProgress, ScriptPackage } from '../types'
import { STEP_LABELS } from '../types'
import { useApi } from '../composables/useApi'

/**
 * 全局生成状态存储（模块级单例）。
 * 状态独立于组件生命周期，切换路由/卸载组件都不会中断正在进行的生成请求。
 */
export interface StepState {
  step: string
  label: string
  detail: string
  done: boolean
}

export const STEP_ORDER = [
  'start',
  'characters',
  'truth',
  'timeline',
  'clues',
  'scripts',
  'endings',
  'manual',
  'check',
  'repair',
  'score'
]

const state = reactive({
  running: false,
  error: '',
  progress: 0,
  progressText: '准备生成…',
  steps: [] as StepState[],
  currentStep: 0,
  finalPkg: null as ScriptPackage | null
})

function resetSteps() {
  state.steps = STEP_ORDER.map((s) => ({
    step: s,
    label: STEP_LABELS[s] || s,
    detail: '',
    done: false
  }))
  state.currentStep = 0
  state.progress = 0
  state.progressText = '准备生成…'
}

function applyProgress(p: GenerationProgress) {
  if (p.type !== 'progress') return
  state.progressText = p.message || p.step || ''
  const idx = STEP_ORDER.indexOf(p.step)
  if (idx < 0) return
  state.currentStep = idx
  // 标记当前之前的步骤为完成
  state.steps.forEach((s, i) => {
    s.done = i < idx
  })
  const step = state.steps[idx]
  if (step) {
    step.done = false
    step.detail = p.message || ''
  }
  if (p.step === 'repair') {
    const repair = state.steps.find((s) => s.step === 'repair')
    if (repair) repair.detail = p.message || ''
  }
  state.progress = Math.min(95, Math.round(((idx + 1) / STEP_ORDER.length) * 100))
}

async function startGeneration(req: GenerateRequest, onDone?: (pkg: ScriptPackage) => void): Promise<ScriptPackage | null> {
  if (state.running) return null
  state.running = true
  state.error = ''
  state.finalPkg = null
  resetSteps()

  try {
    const { generateStream } = useApi()
    const pkg = await generateStream({ ...req }, applyProgress)
    state.progress = 100
    state.steps.forEach((s) => (s.done = true))
    state.finalPkg = pkg
    onDone?.(pkg)
    return pkg
  } catch (err) {
    state.error = err instanceof Error ? err.message : '生成出错'
    return null
  } finally {
    state.running = false
  }
}

/** 清空错误提示（用于视图重新挂载时保留进度但清掉旧错误） */
function clearError() {
  state.error = ''
}

export function useGenerationStore() {
  return {
    state: readonly(state),
    startGeneration,
    clearError
  }
}
