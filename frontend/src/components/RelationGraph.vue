<template>
  <section>
    <div class="rg-header">
      <h4 class="dsh-section-title">🕸️ 人物关系图</h4>
      <div class="rg-actions">
        <button class="rg-toggle-btn" :class="{ active: viewMode === 'graph' }" @click="viewMode = 'graph'">📊 图谱</button>
        <button class="rg-toggle-btn" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'">📋 列表</button>
        <button class="dsh-btn dsh-btn--secondary rg-btn" @click="exportSvg">📥 SVG</button>
        <button class="dsh-btn dsh-btn--secondary rg-btn" @click="exportPng">📥 PNG</button>
      </div>
    </div>

    <!-- 模式切换 -->
    <div v-if="viewMode === 'graph'" class="dsh-card rg-card">
      <p class="rg-hint">💡 点击人物节点查看其关系列表，悬停高亮关系连线</p>
      <svg
        ref="svgEl"
        :viewBox="`0 0 ${svgWidth} ${svgHeight}`"
        class="rg-svg"
        xmlns="http://www.w3.org/2000/svg"
      >
        <defs>
          <marker id="arrowhead" markerWidth="8" markerHeight="6" refX="7" refY="3" orient="auto">
            <polygon points="0 0, 8 3, 0 6" fill="#999" />
          </marker>
          <marker id="arrowhead-active" markerWidth="8" markerHeight="6" refX="7" refY="3" orient="auto">
            <polygon points="0 0, 8 3, 0 6" fill="#e74c3c" />
          </marker>
        </defs>

        <!-- 连线 -->
        <g class="rg-edges">
          <g v-for="(edge, i) in edges" :key="'e' + i"
             :class="{ 'rg-edge-highlight': selectedId && (edge.fromId === selectedId || edge.toId === selectedId),
                        'rg-edge-dim': selectedId && edge.fromId !== selectedId && edge.toId !== selectedId }">
            <line
              :x1="edge.x1" :y1="edge.y1"
              :x2="edge.x2" :y2="edge.y2"
              class="rg-edge-line"
              :class="{ 'rg-edge-dup': edge.curved, 'rg-edge-highlight-line': selectedId && (edge.fromId === selectedId || edge.toId === selectedId) }"
              :stroke-dasharray="edge.curved ? '6 4' : 'none'"
              :marker-end="selectedId && (edge.fromId === selectedId || edge.toId === selectedId) ? 'url(#arrowhead-active)' : ''"
            />
            <g
              :transform="`translate(${edge.labelX}, ${edge.labelY})`"
              class="rg-edge-label-group"
            >
              <rect
                :x="-(edge.labelWidth / 2)" y="-9"
                :width="edge.labelWidth" height="18" rx="4"
                class="rg-edge-label-bg"
                :class="{ 'rg-edge-label-active': selectedId && (edge.fromId === selectedId || edge.toId === selectedId) }"
              />
              <text
                x="0" y="4" text-anchor="middle"
                class="rg-edge-label-text"
                :class="{ 'rg-edge-label-text-active': selectedId && (edge.fromId === selectedId || edge.toId === selectedId) }"
              >{{ edge.label }}</text>
            </g>
          </g>
        </g>

        <!-- 节点 -->
        <g class="rg-nodes">
          <g
            v-for="node in nodes"
            :key="node.id"
            :transform="`translate(${node.x}, ${node.y})`"
            class="rg-node"
            :class="{ 'rg-node-selected': selectedId === node.id,
                       'rg-node-dim': selectedId && selectedId !== node.id && !isRelated(node.id) }"
            @click="selectNode(node.id)"
          >
            <circle
              :r="selectedId === node.id ? 34 : 30"
              class="rg-node-circle"
              :class="`rg-node--${node.roleType.toLowerCase()}`"
            />
            <text
              y="5" text-anchor="middle"
              class="rg-node-text"
              :class="`rg-node-text--${node.roleType.toLowerCase()}`"
            >{{ node.shortName }}</text>
            <text
              y="-24" text-anchor="middle"
              class="rg-node-badge"
              :class="`rg-badge--${node.roleType.toLowerCase()}`"
            >{{ node.badge }}</text>
            <!-- 选中指示 -->
            <circle v-if="selectedId === node.id" r="40" fill="none" stroke="#e74c3c" stroke-width="2" stroke-dasharray="4 3" class="rg-node-pulse" />
          </g>
        </g>
      </svg>
    </div>

    <!-- 列表模式 / 选中人物详情 -->
    <div v-if="viewMode === 'list' || selectedNode" class="rg-list-area">
      <!-- 列表模式：显示全部人物列表 -->
      <template v-if="viewMode === 'list'">
        <div class="rg-char-grid">
          <div
            v-for="c in characters"
            :key="c.id"
            class="rg-char-tile"
            :class="{ 'rg-char-tile--active': selectedId === c.id }"
            @click="selectNode(c.id)"
          >
            <span class="rg-char-tile__badge" :class="`rg-badge-dot--${c.roleType.toLowerCase()}`"></span>
            <span class="rg-char-tile__name">{{ c.name }}</span>
            <span class="rg-char-tile__role">{{ ROLE_BADGES[c.roleType] }}</span>
          </div>
        </div>
        <div v-if="selectedNode" class="rg-detail-panel">
          <h5 class="rg-detail-title">
            <span class="rg-detail-name">{{ selectedNode.name }}</span>
            <span class="rg-detail-role" :class="`rg-role-tag--${selectedNode.roleType.toLowerCase()}`">{{ ROLE_BADGES[selectedNode.roleType] }}</span>
            <button class="rg-detail-close" @click="clearSelection">✕</button>
          </h5>
          <div v-if="selectedRelations.length" class="rg-rel-list">
            <div v-for="(rel, i) in selectedRelations" :key="i" class="rg-rel-item">
              <span class="rg-rel-target" @click="selectByName(rel.target)">{{ rel.target }}</span>
              <span class="rg-rel-arrow">→</span>
              <span class="rg-rel-type">{{ rel.relation }}</span>
              <p v-if="rel.detail" class="rg-rel-detail">{{ rel.detail }}</p>
            </div>
          </div>
          <div v-else class="rg-rel-empty">该角色没有已知关系</div>
        </div>
      </template>

      <!-- 图谱模式：选中人物详情侧栏 -->
      <template v-else>
        <div class="rg-detail-panel rg-detail-panel--sidebar">
          <h5 class="rg-detail-title">
            <span class="rg-detail-name">{{ selectedNode.name }}</span>
            <span class="rg-detail-role" :class="`rg-role-tag--${selectedNode.roleType.toLowerCase()}`">{{ ROLE_BADGES[selectedNode.roleType] }}</span>
            <button class="rg-detail-close" @click="clearSelection">✕</button>
          </h5>
          <p class="rg-detail-info"><strong>年龄：</strong>{{ selectedNode.age }} | <strong>职业：</strong>{{ selectedNode.occupation }}</p>
          <p class="rg-detail-info"><strong>性格：</strong>{{ selectedNode.personality }}</p>
          <div v-if="selectedRelations.length" class="rg-rel-list">
            <div v-for="(rel, i) in selectedRelations" :key="i" class="rg-rel-item">
              <div class="rg-rel-row">
                <span class="rg-rel-target" @click="selectByName(rel.target)">{{ rel.target }}</span>
                <span class="rg-rel-arrow">→</span>
                <span class="rg-rel-type">{{ rel.relation }}</span>
              </div>
              <p v-if="rel.detail" class="rg-rel-detail">{{ rel.detail }}</p>
            </div>
          </div>
          <div v-else class="rg-rel-empty">该角色没有已知关系</div>
        </div>
      </template>
    </div>

    <!-- 图例 -->
    <div class="rg-legend">
      <span class="rg-legend-item"><span class="rg-dot rg-dot--victim"></span>受害者</span>
      <span class="rg-legend-item"><span class="rg-dot rg-dot--murderer"></span>凶手</span>
      <span class="rg-legend-item"><span class="rg-dot rg-dot--normal"></span>嫌疑人</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { GameCharacter, RoleType, Relation } from '../types'

const props = defineProps<{ characters: GameCharacter[] }>()

const svgEl = ref<SVGSVGElement | null>(null)
const svgWidth = 760
const svgHeight = 560
const cx = svgWidth / 2
const cy = svgHeight / 2
const radius = Math.min(svgWidth, svgHeight) / 2 - 80

const selectedId = ref<string | null>(null)
const viewMode = ref<'graph' | 'list'>('graph')

const ROLE_BADGES: Record<RoleType, string> = {
  VICTIM: '受害',
  MURDERER: '凶手',
  NORMAL: '嫌疑人'
}

interface GraphNode {
  id: string
  name: string
  shortName: string
  roleType: RoleType
  badge: string
  age: string
  occupation: string
  personality: string
  x: number
  y: number
}

interface GraphEdge {
  x1: number; y1: number; x2: number; y2: number
  labelX: number; labelY: number
  label: string
  labelWidth: number
  curved: boolean
  fromId: string
  toId: string
}

const nodes = computed<GraphNode[]>(() => {
  const n = props.characters.length
  return props.characters.map((c, i) => {
    const angle = (i / n) * Math.PI * 2 - Math.PI / 2
    return {
      id: c.id,
      name: c.name,
      shortName: c.name.length > 4 ? c.name.slice(0, 3) + '…' : c.name,
      roleType: c.roleType,
      badge: ROLE_BADGES[c.roleType],
      age: c.age,
      occupation: c.occupation,
      personality: c.personality,
      x: cx + radius * Math.cos(angle),
      y: cy + radius * Math.sin(angle)
    }
  })
})

const nodeMap = computed(() => {
  const m = new Map<string, GraphNode>()
  for (const node of nodes.value) {
    m.set(node.name, node)
  }
  return m
})

const nodeById = computed(() => {
  const m = new Map<string, GraphNode>()
  for (const node of nodes.value) {
    m.set(node.id, node)
  }
  return m
})

const edges = computed<GraphEdge[]>(() => {
  const result: GraphEdge[] = []
  const edgePairs = new Set<string>()

  for (const c of props.characters) {
    const fromNode = nodeMap.value.get(c.name)
    if (!fromNode) continue
    for (const rel of c.relations || []) {
      const toNode = nodeMap.value.get(rel.target)
      if (!toNode || toNode.id === fromNode.id) continue

      const pairKey = [fromNode.id, toNode.id].sort().join('-')
      const isDup = edgePairs.has(pairKey)
      edgePairs.add(pairKey)

      const dx = toNode.x - fromNode.x
      const dy = toNode.y - fromNode.y
      const dist = Math.sqrt(dx * dx + dy * dy)
      const ux = dx / dist
      const uy = dy / dist
      const nodeR = 32

      let x1 = fromNode.x + ux * nodeR
      let y1 = fromNode.y + uy * nodeR
      let x2 = toNode.x - ux * nodeR
      let y2 = toNode.y - uy * nodeR

      if (isDup) {
        const mx = (x1 + x2) / 2
        const my = (y1 + y2) / 2
        const perpX = -uy * 25
        const perpY = ux * 25
        x1 = fromNode.x + (ux * 0.3 + (-uy) * 0.5) * nodeR
        y1 = fromNode.y + (uy * 0.3 + ux * 0.5) * nodeR
        x2 = toNode.x + (-ux * 0.3 + (-uy) * 0.5) * nodeR
        y2 = toNode.y + (-uy * 0.3 + ux * 0.5) * nodeR
        const labelX = mx + perpX
        const labelY = my + perpY
        result.push({ x1, y1, x2, y2, labelX, labelY, label: rel.relation, labelWidth: measureLabel(rel.relation), curved: true, fromId: fromNode.id, toId: toNode.id })
      } else {
        const labelX = (x1 + x2) / 2
        const labelY = (y1 + y2) / 2
        result.push({ x1, y1, x2, y2, labelX, labelY, label: rel.relation, labelWidth: measureLabel(rel.relation), curved: false, fromId: fromNode.id, toId: toNode.id })
      }
    }
  }
  return result
})

// ── 选中相关 ──

const selectedNode = computed(() => {
  if (!selectedId.value) return null
  return nodeById.value.get(selectedId.value) || null
})

const selectedRelations = computed<Relation[]>(() => {
  if (!selectedId.value) return []
  const c = props.characters.find(c => c.id === selectedId.value)
  return c?.relations || []
})

function selectNode(id: string) {
  selectedId.value = selectedId.value === id ? null : id
}

function selectByName(name: string) {
  const node = nodeMap.value.get(name)
  if (node) {
    selectedId.value = node.id
    viewMode.value = 'list'
  }
}

function clearSelection() {
  selectedId.value = null
}

function isRelated(id: string): boolean {
  if (!selectedId.value) return false
  const sel = selectedId.value
  return edges.value.some(e =>
    (e.fromId === sel && e.toId === id) || (e.toId === sel && e.fromId === id)
  )
}

function measureLabel(text: string): number {
  return Math.max(28, text.length * 14 + 12)
}

// ── 导出 ──

function exportSvg() {
  const svg = svgEl.value
  if (!svg) return
  const clone = svg.cloneNode(true) as SVGSVGElement
  clone.setAttribute('width', String(svgWidth))
  clone.setAttribute('height', String(svgHeight))
  inlineSvgStyles(clone)
  const svgStr = new XMLSerializer().serializeToString(clone)
  const blob = new Blob([svgStr], { type: 'image/svg+xml;charset=utf-8' })
  downloadBlob(blob, '人物关系图.svg')
}

function exportPng() {
  const svg = svgEl.value
  if (!svg) return
  const clone = svg.cloneNode(true) as SVGSVGElement
  clone.setAttribute('width', String(svgWidth))
  clone.setAttribute('height', String(svgHeight))
  inlineSvgStyles(clone)
  const svgStr = new XMLSerializer().serializeToString(clone)
  const svgBlob = new Blob([svgStr], { type: 'image/svg+xml;charset=utf-8' })
  const url = URL.createObjectURL(svgBlob)

  const img = new Image()
  img.onload = () => {
    const canvas = document.createElement('canvas')
    canvas.width = svgWidth * 2
    canvas.height = svgHeight * 2
    const ctx = canvas.getContext('2d')!
    ctx.fillStyle = '#151517'
    ctx.fillRect(0, 0, canvas.width, canvas.height)
    ctx.drawImage(img, 0, 0, canvas.width, canvas.height)
    URL.revokeObjectURL(url)
    canvas.toBlob((blob) => {
      if (blob) downloadBlob(blob, '人物关系图.png')
    }, 'image/png')
  }
  img.src = url
}

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

function inlineSvgStyles(svg: SVGSVGElement) {
  const styleEl = document.createElementNS('http://www.w3.org/2000/svg', 'style')
  styleEl.textContent = `
    .rg-edge-line { stroke: rgba(255,255,255,0.25); stroke-width: 1.5; }
    .rg-edge-dup { stroke: rgba(255,255,255,0.18); stroke-width: 1.5; stroke-dasharray: 6 4; }
    .rg-edge-highlight-line { stroke: #f25a5a; stroke-width: 2.5; }
    .rg-edge-dim { opacity: 0.15; }
    .rg-edge-label-bg { fill: #2c2c2e; stroke: rgba(255,255,255,0.12); stroke-width: 0.5; }
    .rg-edge-label-active { fill: rgba(242,90,90,0.15); stroke: #f25a5a; stroke-width: 0.5; }
    .rg-edge-label-text { font-size: 11px; fill: rgba(255,255,255,0.6); font-family: sans-serif; }
    .rg-edge-label-text-active { fill: #f25a5a; font-weight: 700; }
    .rg-node-circle { stroke-width: 2; }
    .rg-node--victim { fill: rgba(242,90,90,0.15); stroke: #f25a5a; }
    .rg-node--murderer { fill: #353538; stroke: #f25a5a; }
    .rg-node--normal { fill: rgba(122,170,255,0.12); stroke: #7aaaff; }
    .rg-node-text { font-size: 12px; fill: rgba(255,255,255,0.9); font-family: sans-serif; font-weight: 600; }
    .rg-node-text--murderer { fill: #f25a5a; }
    .rg-node-badge { font-size: 9px; font-family: sans-serif; font-weight: 700; }
    .rg-badge--victim { fill: #f25a5a; }
    .rg-badge--murderer { fill: #f25a5a; }
    .rg-badge--normal { fill: #7aaaff; }
    .rg-node-selected .rg-node-circle { stroke-width: 3; }
    .rg-node-dim { opacity: 0.3; }
    .rg-node-pulse { opacity: 0.4; }
  `
  svg.insertBefore(styleEl, svg.firstChild)
}
</script>

<style scoped>
.rg-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.rg-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.rg-toggle-btn {
  padding: 4px 12px;
  border: 1px solid var(--dsw-alias-border-l3);
  border-radius: var(--dsw-radius-sm);
  cursor: pointer;
  font-size: 0.82rem;
  background: transparent;
  color: var(--dsw-text-secondary);
  transition: all 0.15s;
  font-family: var(--dsw-font-sans);
}
.rg-toggle-btn:hover {
  background: var(--dsw-alias-bg-layer-2);
}
.rg-toggle-btn.active {
  background: var(--dsw-alias-state-business-primary);
  color: #fff;
  border-color: var(--dsw-alias-state-business-primary);
}

.rg-btn {
  font-size: 0.8rem;
  padding: 4px 10px;
}

.rg-card {
  padding: 16px;
  overflow-x: auto;
}

.rg-hint {
  font-size: 0.78rem;
  color: var(--dsw-text-tertiary);
  margin-bottom: 8px;
  text-align: center;
}

.rg-svg {
  width: 100%;
  max-width: 760px;
  height: auto;
}

/* ── SVG edges ── 暗色主题 ── */
.rg-edge-line { stroke: rgba(255, 255, 255, 0.25); stroke-width: 1.5; }
.rg-edge-dup { stroke: rgba(255, 255, 255, 0.18); stroke-width: 1.5; }
.rg-edge-highlight-line { stroke: var(--dsw-alias-state-error-primary); stroke-width: 2.5; }
.rg-edge-dim { opacity: 0.15; transition: opacity 0.2s; }

.rg-edge-label-bg {
  fill: var(--dsw-alias-bg-layer-2);
  stroke: var(--dsw-alias-border-l2);
  stroke-width: 0.5;
}
.rg-edge-label-active {
  fill: rgba(242, 90, 90, 0.15);
  stroke: var(--dsw-alias-state-error-primary);
}
.rg-edge-label-text {
  font-size: 11px;
  fill: var(--dsw-text-secondary);
  font-family: var(--dsw-font-sans);
}
.rg-edge-label-text-active {
  fill: var(--dsw-alias-state-error-primary);
  font-weight: 700;
}

/* ── SVG nodes ── */
.rg-node-circle {
  stroke-width: 2;
  cursor: pointer;
  transition: all 0.2s;
}
.rg-node:hover .rg-node-circle { stroke-width: 3; }
.rg-node--victim { fill: rgba(242, 90, 90, 0.15); stroke: var(--dsw-alias-state-error-primary); }
.rg-node--murderer { fill: var(--dsw-alias-bg-layer-3); stroke: var(--dsw-alias-state-error-primary); }
.rg-node--normal { fill: rgba(122, 170, 255, 0.12); stroke: var(--dsw-alias-state-business-primary); }

.rg-node-text {
  font-size: 12px;
  fill: var(--dsw-text-primary);
  font-family: var(--dsw-font-sans);
  font-weight: 600;
  pointer-events: none;
}
.rg-node-text--murderer { fill: var(--dsw-alias-state-error-primary); }

.rg-node-badge {
  font-size: 9px;
  font-family: var(--dsw-font-sans);
  font-weight: 700;
  pointer-events: none;
}
.rg-badge--victim { fill: var(--dsw-alias-state-error-primary); }
.rg-badge--murderer { fill: var(--dsw-alias-state-error-primary); }
.rg-badge--normal { fill: var(--dsw-alias-state-business-primary); }

.rg-node-selected .rg-node-circle { stroke-width: 3.5; }
.rg-node-dim { opacity: 0.3; transition: opacity 0.2s; }
.rg-node-pulse { animation: rgPulse 1.5s ease-in-out infinite; }

@keyframes rgPulse {
  0%, 100% { opacity: 0.2; }
  50% { opacity: 0.6; }
}

/* ── 列表模式 ── 紧凑暗色 ── */
.rg-list-area { margin-top: 12px; }

.rg-char-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 8px;
  margin-bottom: 12px;
}
.rg-char-tile {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid var(--dsw-alias-border-l2);
  border-radius: var(--dsw-radius-sm);
  cursor: pointer;
  transition: all 0.15s;
  background: var(--dsw-alias-bg-layer-1);
}
.rg-char-tile:hover {
  border-color: var(--dsw-alias-state-business-primary);
  background: var(--dsw-alias-bg-layer-2);
}
.rg-char-tile--active {
  border-color: var(--dsw-alias-state-business-primary);
  background: rgba(122, 170, 255, 0.08);
}
.rg-char-tile__badge {
  width: 8px; height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.rg-badge-dot--victim { background: rgba(242, 90, 90, 0.2); border: 2px solid var(--dsw-alias-state-error-primary); }
.rg-badge-dot--murderer { background: var(--dsw-alias-bg-layer-3); border: 2px solid var(--dsw-alias-state-error-primary); }
.rg-badge-dot--normal { background: rgba(122, 170, 255, 0.15); border: 2px solid var(--dsw-alias-state-business-primary); }
.rg-char-tile__name {
  font-weight: 600;
  font-size: 0.85rem;
  color: var(--dsw-text-primary);
}
.rg-char-tile__role {
  font-size: 0.72rem;
  color: var(--dsw-text-tertiary);
  margin-left: auto;
}

/* ── 关系详情面板 ── 紧凑暗色 ── */
.rg-detail-panel {
  border: 1px solid var(--dsw-alias-border-l2);
  border-radius: var(--dsw-radius-md);
  padding: 14px 16px;
  background: var(--dsw-alias-bg-layer-1);
}
.rg-detail-panel--sidebar {
  margin-top: 12px;
  border-left: 3px solid var(--dsw-alias-state-business-primary);
}
.rg-detail-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.rg-detail-name {
  font-size: 1rem;
  font-weight: 700;
  color: var(--dsw-text-primary);
}
.rg-detail-role {
  font-size: 0.72rem;
  padding: 2px 8px;
  border-radius: var(--dsw-radius-xs);
  font-weight: 600;
}
.rg-role-tag--victim { background: rgba(242, 90, 90, 0.15); color: var(--dsw-alias-state-error-primary); }
.rg-role-tag--murderer { background: rgba(242, 90, 90, 0.2); color: var(--dsw-alias-state-error-primary); }
.rg-role-tag--normal { background: rgba(122, 170, 255, 0.12); color: var(--dsw-alias-state-business-primary); }
.rg-detail-close {
  margin-left: auto;
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 0.9rem;
  color: var(--dsw-text-tertiary);
  padding: 2px 6px;
}
.rg-detail-close:hover { color: var(--dsw-text-primary); }

.rg-detail-info {
  font-size: 0.8rem;
  margin: 2px 0;
  color: var(--dsw-text-secondary);
  line-height: 1.5;
}
.rg-detail-info strong { color: var(--dsw-text-primary); }

/* ── 关系列表项 ── 紧凑 ── */
.rg-rel-list { margin-top: 8px; }
.rg-rel-item {
  padding: 6px 0;
  border-bottom: 1px solid var(--dsw-alias-border-l1);
}
.rg-rel-item:last-child { border-bottom: none; }
.rg-rel-row { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.rg-rel-target {
  font-weight: 600;
  font-size: 0.85rem;
  color: var(--dsw-alias-state-business-primary);
  cursor: pointer;
  text-decoration: underline;
  text-decoration-style: dotted;
}
.rg-rel-target:hover { color: var(--dsw-static-deepseek-500); }
.rg-rel-arrow { color: var(--dsw-text-tertiary); font-size: 0.8rem; }
.rg-rel-type {
  font-size: 0.78rem;
  padding: 1px 8px;
  border-radius: var(--dsw-radius-xs);
  background: var(--dsw-alias-bg-layer-3);
  color: var(--dsw-text-secondary);
}
.rg-rel-detail {
  font-size: 0.78rem;
  color: var(--dsw-text-tertiary);
  margin-top: 2px;
  line-height: 1.5;
  padding-left: 4px;
}
.rg-rel-empty {
  font-size: 0.82rem;
  color: var(--dsw-text-tertiary);
  padding: 8px 0;
}

/* ── 图例 ── */
.rg-legend {
  display: flex;
  gap: 20px;
  justify-content: center;
  margin-top: 12px;
  font-size: 0.82rem;
  color: var(--dsw-text-secondary);
}
.rg-legend-item { display: flex; align-items: center; gap: 6px; }
.rg-dot {
  display: inline-block;
  width: 12px; height: 12px;
  border-radius: 50%;
  border: 2px solid;
}
.rg-dot--victim { background: rgba(242, 90, 90, 0.15); border-color: var(--dsw-alias-state-error-primary); }
.rg-dot--murderer { background: var(--dsw-alias-bg-layer-3); border-color: var(--dsw-alias-state-error-primary); }
.rg-dot--normal { background: rgba(122, 170, 255, 0.12); border-color: var(--dsw-alias-state-business-primary); }
</style>
