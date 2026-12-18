// ============== 请求 ==============

export type GenerationMode = 'LLM_ONLY' | 'LLM_SMALL_COOP'

export interface GenerateRequest {
  theme: string
  playerCount: number
  durationHours: number
  era: string
  horrorLevel: number
  extraRequirements: string
  mode: GenerationMode
  targetDifficulty: DifficultyLevel | null
}

// ============== 进度事件（SSE） ==============

export interface GenerationProgress {
  type: 'progress' | 'done' | 'error' | 'cancelled'
  step: string
  message: string
  pkg: ScriptPackage | null
}

/** 步骤中文名映射 */
export const STEP_LABELS: Record<string, string> = {
  start: '初始化',
  characters: '生成角色设定',
  truth: '生成案件真相',
  timeline: '生成时间线',
  clues: '生成线索卡',
  scripts: '生成个人剧本',
  endings: '生成结局分支',
  manual: '生成主持人手册',
  check: '小模型逻辑检测',
  repair: '修复逻辑矛盾',
  score: '难度评分'
}

// ============== 枚举 ==============

export type RoleType = 'VICTIM' | 'MURDERER' | 'NORMAL'

export type ClueType = 'PHYSICAL' | 'WITNESS'

export type IssueType = 'TIMELINE_CONFLICT' | 'MOTIVE_INCONSISTENT' | 'ORPHAN_CLUE' | 'REDUNDANT_CLUE' | 'RELATION_INCOMPLETE'

export type Severity = 'CRITICAL' | 'WARNING' | 'INFO'

export type DifficultyLevel = 'NOVICE' | 'INTERMEDIATE' | 'HARDCORE'

// ============== 模型 ==============

export interface Relation {
  target: string
  relation: string
  detail: string
}

export interface GameCharacter {
  id: string
  name: string
  age: number
  gender: string
  occupation: string
  appearance: string
  personality: string
  background: string
  secretMission: string
  relations: Relation[]
  roleType: RoleType
}

export interface DifficultyReport {
  level: DifficultyLevel
  stars: number
  dimensionScores: Record<string, number>
  recommendedPlayers: string
  targetDifficulty: DifficultyLevel | null
  targetDeviation: string | null
}

export interface Meta {
  scriptId: string
  title: string
  theme: string
  era: string
  playerCount: number
  durationHours: number
  horrorLevel: number
  difficulty: DifficultyReport
  generatedAt: string
  mode: GenerationMode
  logicScore: number
  generationRounds: number
}

export interface TimelineEvent {
  time: string
  event: string
  involved: string[]
}

export interface ClueCard {
  id: string
  round: number
  type: ClueType
  location: string
  content: string
  isPublic: boolean
  relatedCharacter: string
  hint: string
}

export interface CharacterScript {
  knownInfo: string
  secret: string
  objectives: string[]
  suggestedLines: string[]
  scriptText: string
}

export interface GamePhase {
  phase: string
  duration: string
  instructions: string
}

export interface HostManual {
  gameFlow: GamePhase[]
  keyMoments: string[]
  backupHints: string[]
  votingGuide: string
}

export interface Ending {
  condition: string
  narrative: string
}

export interface LogicIssue {
  type: IssueType
  severity: Severity
  location: string
  description: string
  suggestion: string
}

export interface ScriptPackage {
  meta: Meta
  characters: GameCharacter[]
  victim: GameCharacter
  murderer: GameCharacter
  timeline: TimelineEvent[]
  truth: string
  clueCards: ClueCard[]
  characterScripts: Record<string, CharacterScript>
  hostManual: HostManual
  endings: Ending[]
  logicIssues: LogicIssue[]
}

// ============== 对比实验报告 ==============

export interface ComparisonModeMetrics {
  logicScore: number
  totalIssues: number
  issuesByType: Record<string, number>
  issuesBySeverity: Record<string, number>
  generationRounds: number
  difficultyLevel: string
  difficultyStars: number
  elapsedMs: number
}

export interface ComparisonScenarioDelta {
  logicScoreDiff: number
  issuesReduced: number
  timeOverheadPercent: number
}

export interface ComparisonScenarioResult {
  scenarioName: string
  request: GenerateRequest
  llmOnly: ComparisonModeMetrics
  llmSmallCoop: ComparisonModeMetrics
  delta: ComparisonScenarioDelta
}

export interface ComparisonExperimentSummary {
  avgLogicScoreLLMOnly: number
  avgLogicScoreLLMSmallCoop: number
  avgIssuesLLMOnly: number
  avgIssuesLLMSmallCoop: number
  avgTimeLLMOnlyMs: number
  avgTimeLLMSmallCoopMs: number
  difficultyDistLLMOnly: Record<string, number>
  difficultyDistLLMSmallCoop: Record<string, number>
  issueTypeDistLLMOnly: Record<string, number>
  issueTypeDistLLMSmallCoop: Record<string, number>
}

export interface ComparisonReport {
  id: string
  experimentName: string
  timestamp: string
  description: string
  request: GenerateRequest
  llmOnly: ComparisonModeMetrics
  llmSmallCoop: ComparisonModeMetrics
  delta: ComparisonScenarioDelta
  scenarios: ComparisonScenarioResult[]
  summary: ComparisonExperimentSummary
}

// ============== 中文映射 ==============

export const ROLE_TYPE_LABELS: Record<RoleType, string> = {
  VICTIM: '受害者',
  MURDERER: '凶手',
  NORMAL: '嫌疑人'
}

export const CLUE_TYPE_LABELS: Record<ClueType, string> = {
  PHYSICAL: '物证',
  WITNESS: '人证'
}

export const ISSUE_TYPE_LABELS: Record<IssueType, string> = {
  TIMELINE_CONFLICT: '时间线矛盾',
  MOTIVE_INCONSISTENT: '动机不一致',
  ORPHAN_CLUE: '孤立线索',
  REDUNDANT_CLUE: '冗余线索',
  RELATION_INCOMPLETE: '关系不完整'
}

export const SEVERITY_LABELS: Record<Severity, string> = {
  CRITICAL: '严重',
  WARNING: '警告',
  INFO: '提示'
}

export const DIFFICULTY_LABELS: Record<DifficultyLevel, string> = {
  NOVICE: '新手',
  INTERMEDIATE: '进阶',
  HARDCORE: '硬核'
}

export const MODE_LABELS: Record<GenerationMode, string> = {
  LLM_ONLY: '纯大模型',
  LLM_SMALL_COOP: '大模型+小模型协同'
}

export const DIMENSION_LABELS: Record<string, string> = {
  clueDensity: '线索密度',
  logicComplexity: '逻辑复杂度',
  characterInterweaving: '人物交织度',
  timelineIntricacy: '时间线复杂度',
  motiveDepth: '动机深度'
}