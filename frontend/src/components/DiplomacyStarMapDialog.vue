<template>
  <el-dialog
    v-model="dialogOpen"
    title="外交星图"
    width="1280px"
    top="5vh"
    append-to-body
    :style="{ maxWidth: '96vw' }"
    :close-on-click-modal="false"
    class="star-map-dialog"
  >
    <div class="star-toolbar">
      <span class="toolbar-label">聚焦阵营</span>
      <el-select v-model="focusId" size="small" class="focus-select">
        <el-option label="全部阵营" value="all" />
        <el-option v-for="faction in factions" :key="faction.id" :label="faction.name" :value="faction.id" />
      </el-select>
      <el-checkbox v-model="showValues">显示数值</el-checkbox>
      <button type="button" class="minor-btn" :disabled="loading" @click="loadData">刷新</button>
      <span class="toolbar-hint">实线 = 已建交，虚线 = 预测；箭头为「评价方 → 被评价方」</span>
    </div>

    <div class="star-body" v-loading="loading">
      <div class="star-chart-wrap">
        <svg :viewBox="`0 0 ${chartSize} ${chartSize}`" role="img" aria-label="阵营外交评价星图">
          <defs>
            <marker
              v-for="level in levels"
              :key="level.code"
              :id="`diplomacy-arrow-${level.code}`"
              markerWidth="9"
              markerHeight="9"
              refX="7"
              refY="4.5"
              orient="auto"
            >
              <path d="M0,0 L9,4.5 L0,9 Z" :fill="level.color" />
            </marker>
          </defs>

          <g class="star-links">
            <g v-for="edge in edges" :key="edge.key" :opacity="edge.opacity">
              <path
                :d="edge.path"
                fill="none"
                :stroke="edge.color"
                :stroke-width="edge.width"
                :stroke-dasharray="edge.dash"
                :marker-end="`url(#diplomacy-arrow-${edge.level})`"
              />
              <g
                v-if="showValues"
                :transform="`translate(${edge.midX}, ${edge.midY})`"
              >
                <rect
                  :x="-edge.labelWidth / 2"
                  y="-10"
                  :width="edge.labelWidth"
                  height="20"
                  rx="9"
                  fill="rgba(10,12,24,.9)"
                  :stroke="edge.color"
                  stroke-width="1"
                />
                <text
                  text-anchor="middle"
                  dominant-baseline="central"
                  font-size="11"
                  :fill="edge.color"
                >{{ edge.label }}</text>
              </g>
            </g>
          </g>

          <g class="star-center">
            <circle :cx="chartCenter" :cy="chartCenter" r="46" />
            <text :x="chartCenter" :y="chartCenter - 4" text-anchor="middle">外交星图</text>
            <text :x="chartCenter" :y="chartCenter + 15" text-anchor="middle" class="center-sub">
              {{ factions.length }} 个阵营
            </text>
          </g>

          <g class="star-nodes">
            <g
              v-for="node in nodes"
              :key="node.id"
              class="star-node"
              :class="{ focused: Number(node.id) === Number(focusId) }"
              @click="focusId = node.id"
            >
              <circle :cx="node.x" :cy="node.y" :r="Number(node.id) === Number(focusId) ? 25 : 20" />
              <text :x="node.x" :y="node.y + 4" text-anchor="middle" class="node-short">{{ shortName(node.name) }}</text>
              <text :x="node.labelX" :y="node.labelY" :text-anchor="node.anchor" class="node-label">{{ node.name }}</text>
            </g>
          </g>
        </svg>
        <el-empty v-if="!factions.length && !loading" description="暂无阵营数据" :image-size="50" />
      </div>

      <div class="star-detail">
        <template v-if="focusedFaction">
          <div class="detail-title">
            <strong>{{ focusedFaction.name }}</strong>
            <small>双向外交评价</small>
          </div>
          <div class="detail-section-title">我方 → 对方</div>
          <div v-for="row in outgoingRows" :key="'out-' + row.id" class="detail-row">
            <span class="detail-name">{{ row.targetName }}</span>
            <span class="detail-badge" :style="levelStyle(row.evaluation)">
              <b>{{ formatSigned(row.evaluation) }}</b>
              <small>{{ row.evaluationLabel }}</small>
            </span>
            <span class="detail-link">{{ row.established ? '已建交' : '预测' }}</span>
          </div>
          <div v-if="!outgoingRows.length" class="detail-empty">暂无其他阵营</div>

          <div class="detail-section-title">对方 → 我方</div>
          <div v-for="row in incomingRows" :key="'in-' + row.id" class="detail-row">
            <span class="detail-name">{{ row.sourceName }}</span>
            <span class="detail-badge" :style="levelStyle(row.evaluation)">
              <b>{{ formatSigned(row.evaluation) }}</b>
              <small>{{ row.evaluationLabel }}</small>
            </span>
            <span class="detail-link">{{ row.established ? '已建交' : '预测' }}</span>
          </div>
          <div v-if="!incomingRows.length" class="detail-empty">暂无其他阵营</div>
        </template>
        <el-empty v-else description="选择阵营查看双向评价" :image-size="50" />
      </div>
    </div>

    <div class="star-legend">
      <span v-for="level in levels" :key="level.code" class="legend-item">
        <i :style="{ background: level.color }"></i>{{ level.label }}
      </span>
      <span class="legend-hint">线宽随评价绝对值变化；点击节点或右侧列表可切换聚焦阵营</span>
    </div>

    <template #footer>
      <el-button @click="dialogOpen = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { listFactions } from '../api/faction'
import { getFactionDiplomacyRelations } from '../api/diplomacy'

const props = defineProps({
  modelValue: Boolean,
  factionId: [Number, String]
})
const emit = defineEmits(['update:modelValue'])

const dialogOpen = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const chartSize = 760
const chartCenter = chartSize / 2
const chartRadius = 258
const nodeRadius = 21

const levels = [
  { code: 'HOSTILE', label: '敌对 ≤-60', color: '#e5484d' },
  { code: 'POOR', label: '恶劣 -59~-20', color: '#d8a13a' },
  { code: 'NEUTRAL', label: '中立 -19~19', color: '#8f97b5' },
  { code: 'GOOD', label: '良好 20~59', color: '#5fb3a1' },
  { code: 'FRIENDLY', label: '友善 ≥60', color: '#62c79b' }
]

const loading = ref(false)
const factions = ref([])
const evaluationMap = ref({})
const focusId = ref(props.factionId ?? 'all')
const showValues = ref(true)

function formatSigned(value) {
  const number = Number(value) || 0
  return number > 0 ? '+' + number : String(number)
}

function shortName(name) {
  return (name || '?').slice(0, 2)
}

function levelOf(value) {
  const v = Number(value) || 0
  if (v <= -60) return levels[0]
  if (v <= -20) return levels[1]
  if (v < 20) return levels[2]
  if (v < 60) return levels[3]
  return levels[4]
}

function levelStyle(value) {
  return { color: levelOf(value).color }
}

async function loadData() {
  loading.value = true
  try {
    const list = await listFactions()
    factions.value = list || []
    const results = await Promise.all(list.map((faction) =>
      getFactionDiplomacyRelations(faction.id).catch(() => [])))
    const map = {}
    list.forEach((faction, index) => {
      map[faction.id] = {}
      for (const row of results[index] || []) {
        map[faction.id][row.targetFactionId] = row
      }
    })
    evaluationMap.value = map
    if (!factions.value.some((faction) => faction.id === focusId.value)) {
      focusId.value = factions.value[0]?.id ?? 'all'
    }
  } catch (error) {
    ElMessage.error(error.message || '外交星图加载失败')
  } finally {
    loading.value = false
  }
}

const nodes = computed(() => {
  const list = factions.value
  if (!list.length) return []
  if (list.length === 1) {
    return [{
      ...list[0],
      x: chartCenter,
      y: chartCenter,
      labelX: chartCenter,
      labelY: chartCenter - 72,
      anchor: 'middle'
    }]
  }
  return list.map((faction, index) => {
    const angle = -Math.PI / 2 + (index * 2 * Math.PI) / list.length
    const cos = Math.cos(angle)
    const sin = Math.sin(angle)
    return {
      ...faction,
      x: chartCenter + cos * chartRadius,
      y: chartCenter + sin * chartRadius,
      labelX: chartCenter + cos * (chartRadius + 34),
      labelY: chartCenter + sin * (chartRadius + 34),
      anchor: cos > 0.25 ? 'start' : (cos < -0.25 ? 'end' : 'middle')
    }
  })
})

const edges = computed(() => {
  const result = []
  for (const source of nodes.value) {
    const targets = evaluationMap.value[source.id] || {}
    for (const target of nodes.value) {
      if (source.id === target.id) continue
      const row = targets[target.id]
      if (!row) continue
      const value = Number(row.evaluation) || 0
      const level = levelOf(value)
      const dx = target.x - source.x
      const dy = target.y - source.y
      const length = Math.hypot(dx, dy) || 1
      const ux = dx / length
      const uy = dy / length
      const sx = source.x + ux * (nodeRadius + 5)
      const sy = source.y + uy * (nodeRadius + 5)
      const tx = target.x - ux * (nodeRadius + 11)
      const ty = target.y - uy * (nodeRadius + 11)
      const bend = 28
      const cx = (sx + tx) / 2 - uy * bend
      const cy = (sy + ty) / 2 + ux * bend
      const midX = 0.25 * sx + 0.5 * cx + 0.25 * tx
      const midY = 0.25 * sy + 0.5 * cy + 0.25 * ty
      const isFocused = focusId.value === 'all'
        || Number(source.id) === Number(focusId.value)
        || Number(target.id) === Number(focusId.value)
      const isOutgoing = Number(source.id) === Number(focusId.value)
      const label = formatSigned(value)
      result.push({
        key: `${source.id}-${target.id}`,
        sourceId: source.id,
        targetId: target.id,
        evaluation: value,
        established: row.established,
        evaluationLabel: row.evaluationLabel,
        level: level.code,
        color: level.color,
        label,
        labelWidth: Math.max(34, label.length * 9 + 12),
        path: `M ${sx.toFixed(1)} ${sy.toFixed(1)} Q ${cx.toFixed(1)} ${cy.toFixed(1)} ${tx.toFixed(1)} ${ty.toFixed(1)}`,
        midX,
        midY,
        width: Math.max(1.4, Math.min(4.6, Math.abs(value) / 24)),
        dash: row.established ? '' : '6 5',
        opacity: isFocused ? (isOutgoing ? 0.96 : 0.52) : 0.08
      })
    }
  }
  return result
})

const focusedFaction = computed(() =>
  factions.value.find((faction) => Number(faction.id) === Number(focusId.value)))

const outgoingRows = computed(() => {
  if (!focusedFaction.value) return []
  const targets = evaluationMap.value[focusedFaction.value.id] || {}
  return factions.value
    .filter((faction) => faction.id !== focusedFaction.value.id)
    .map((faction) => ({ ...(targets[faction.id] || {}), targetName: faction.name }))
    .filter((row) => row.targetName)
})

const incomingRows = computed(() => {
  if (!focusedFaction.value) return []
  return factions.value
    .filter((faction) => faction.id !== focusedFaction.value.id)
    .map((faction) => ({
      ...((evaluationMap.value[faction.id] || {})[focusedFaction.value.id] || {}),
      sourceName: faction.name
    }))
    .filter((row) => row.sourceName)
})

watch(() => props.modelValue, (open) => {
  if (!open) return
  focusId.value = props.factionId ?? factions.value[0]?.id ?? 'all'
  loadData()
})
</script>

<style scoped>
.star-toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; padding-bottom: 10px; border-bottom: 1px solid var(--border); }
.toolbar-label { font-size: 12px; color: var(--muted); }
.focus-select { width: 180px; }
.toolbar-hint { margin-left: auto; font-size: 10px; color: var(--muted); }
.minor-btn { padding: 5px 12px; border: 1px solid var(--border); border-radius: 6px; background: rgba(15,18,34,.5); color: var(--muted); font-size: 11px; cursor: pointer; }
.minor-btn:hover { border-color: rgba(216,180,90,.5); color: var(--gold); }
.minor-btn:disabled { opacity: .45; cursor: not-allowed; }

.star-body { display: flex; gap: 16px; min-height: 560px; }
.star-chart-wrap { flex: 1; min-width: 0; display: flex; align-items: center; justify-content: center; }
.star-chart-wrap svg { width: 100%; height: auto; max-height: 68vh; }
.star-links path { transition: opacity .15s; }
.star-center circle { fill: rgba(12,14,28,.94); stroke: rgba(216,180,90,.55); stroke-width: 1.4; }
.star-center text { fill: var(--gold); font-size: 13px; font-weight: 600; }
.star-center .center-sub { fill: var(--muted); font-size: 10px; font-weight: 400; }
.star-node { cursor: pointer; }
.star-node circle { fill: rgba(13,15,28,.95); stroke: var(--gold); stroke-width: 1.4; }
.star-node.focused circle { fill: rgba(216,180,90,.2); stroke-width: 2.6; }
.star-node .node-short { fill: #fff3d2; font-size: 11px; font-weight: 600; pointer-events: none; }
.star-node .node-label { fill: var(--muted); font-size: 10px; pointer-events: none; }
.star-node.focused .node-label { fill: var(--gold); }

.star-detail { width: 300px; flex-shrink: 0; padding-left: 16px; border-left: 1px solid var(--border); max-height: 68vh; overflow-y: auto; }
.detail-title { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.detail-title strong { font-size: 14px; color: var(--gold); }
.detail-title small { font-size: 10px; color: var(--muted); }
.detail-section-title { margin: 12px 0 6px; font-size: 11px; font-weight: 600; color: var(--gold); }
.detail-row { display: grid; grid-template-columns: minmax(0, 1fr) 84px 36px; gap: 6px; align-items: center; padding: 6px 4px; border-bottom: 1px solid rgba(255,255,255,.04); font-size: 11px; }
.detail-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.detail-badge { display: flex; align-items: baseline; justify-content: flex-end; gap: 4px; }
.detail-badge b { font-size: 12px; }
.detail-badge small { font-size: 9px; }
.detail-link { font-size: 9px; color: var(--muted); text-align: right; }
.detail-empty { padding: 6px 4px; font-size: 10px; color: var(--muted); }

.star-legend { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-top: 10px; padding-top: 10px; border-top: 1px dashed var(--border); font-size: 10px; color: var(--muted); }
.legend-item { display: inline-flex; align-items: center; gap: 5px; }
.legend-item i { width: 8px; height: 8px; border-radius: 50%; }
.legend-hint { margin-left: auto; }

@media (max-width: 980px) {
  .star-body { flex-direction: column; }
  .star-detail { width: 100%; max-height: 260px; padding-left: 0; padding-top: 12px; border-left: none; border-top: 1px solid var(--border); }
  .star-chart-wrap svg { max-height: 48vh; }
}
</style>
