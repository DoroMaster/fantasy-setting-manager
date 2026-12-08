<template>
  <div class="character-skill-graph">
    <div v-if="mode === 'allocate'" class="skill-inline-toolbar">
      <span class="picker-tip">单击节点学习 / 取消技能 · 多等级技能用 + / − 调整 Lv1~最高级 · 前置节点需达到设定等级 · 取消时清空并移除依赖技能</span>
      <span class="skill-inline-count">已选 {{ selectedSkills.length }} 项</span>
    </div>

    <div class="skill-graph-canvas">
      <VueFlow
        v-if="flowNodes.length"
        :nodes="flowNodes"
        :edges="flowEdges"
        :min-zoom="0.25"
        :max-zoom="1.5"
        :nodes-draggable="false"
        :nodes-connectable="false"
        :elements-selectable="false"
        fit-view-on-init
        @node-click="onNodeClick"
        @pane-ready="onPaneReady"
      >
        <template #node-custom="{ data }">
          <div
            class="polity-node tech-node tech-picker-node skill-node"
            :class="{ selected: data.selected, locked: data.locked, focused: data.focused }"
            :style="{ borderColor: data.color, '--node-glow': data.glow }"
            :title="data.name + (data.description ? '：' + data.description : '')"
          >
            <div class="node-name">{{ data.name }}</div>
            <div class="node-era" :style="{ color: data.color }">{{ data.levelText }}</div>
            <div v-if="mode === 'allocate' && data.requireText" class="node-require">
              前置需求：{{ data.requireText }}
            </div>
            <div class="node-values">
              <span
                v-for="item in data.values"
                :key="item.key"
                :style="ideologyValueStyle(item, item.value)"
                :title="item.label + ' ' + signed(item.value)"
              >{{ signed(item.value) }}</span>
            </div>
            <div v-if="mode === 'allocate'" class="node-status">{{ data.statusText }}</div>
            <div v-if="mode === 'allocate' && data.locked" class="lock-reason">{{ data.lockReason }}</div>
            <div v-if="mode === 'allocate' && data.level > 0 && data.maxLevel > 1" class="node-level-actions">
              <el-button size="small" :disabled="data.level <= 1" @click.stop="changeLevel(data.id, -1)">−</el-button>
              <span class="node-level-value">Lv {{ data.level }}/{{ data.maxLevel }}</span>
              <el-button size="small" type="primary" :disabled="data.level >= data.maxLevel"
                         @click.stop="changeLevel(data.id, 1)">+</el-button>
            </div>
          </div>
        </template>
        <Background :gap="20" :size="1" color="#2a3150" />
        <GraphControls />
      </VueFlow>
      <el-empty v-else :description="emptyText" />
    </div>

    <div v-if="mode === 'allocate'" class="selected-techs">
      <span class="selected-tech-label">已加点 {{ selectedSkills.length }} 项</span>
      <template v-if="selectedSkills.length">
        <el-tag
          v-for="item in selectedSkills"
          :key="item.id"
          class="selected-tech-tag"
          size="small"
          type="warning"
          effect="dark"
          :title="`跳转并定位「${item.name}」`"
          @click="focusSkill(item.id)"
        >{{ item.name }} · Lv {{ item.level }}</el-tag>
      </template>
      <span v-else class="muted">尚未加点</span>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import dagre from '@dagrejs/dagre'
import GraphControls from './GraphControls.vue'
import { IDEOLOGIES, dominantIdeology, ideologyValueStyle } from '../utils/ideologies'
import { effectField, n, parseIds, parsePreLevelRequirements } from '../utils/characters'

const props = defineProps({
  nodes: { type: Array, default: () => [] },
  levels: { type: Object, default: () => ({}) },
  mode: { type: String, default: 'manage' }, // manage | allocate
  selectedId: { type: [Number, String], default: null },
  emptyText: { type: String, default: '这棵技能树还没有节点' }
})
const emit = defineEmits(['select', 'level-change'])

const focusedSkillId = ref(null)
let flowInstance = null

const signed = (value) => {
  const num = Number(value) || 0
  return num > 0 ? `+${num}` : String(num)
}

function levelById(id) {
  return Number(props.levels?.[id] ?? props.levels?.[String(id)]) || 0
}

function preNameOf(preId) {
  return props.nodes.find((item) => Number(item.id) === Number(preId))?.name || `#${preId}`
}

function requiredLevelOf(node, preId) {
  const value = parsePreLevelRequirements(node.preLevelRequirements)[Number(preId)]
  return Number.isFinite(value) && value > 0 ? value : 1
}

function unmetPreIds(node) {
  return parseIds(node.preIds).filter((pid) => levelById(pid) < requiredLevelOf(node, pid))
}

function lockReasonOf(node) {
  const missing = unmetPreIds(node)
  if (!missing.length) return ''
  const names = missing.map((pid) => `「${preNameOf(pid)}」Lv${requiredLevelOf(node, pid)}`)
  return `需要前置 ${names.join('、')}`
}

function requireTextOf(node) {
  if (props.mode !== 'allocate') return ''
  const parts = parseIds(node.preIds)
    .map((pid) => ({ pid, level: requiredLevelOf(node, pid) }))
    .filter((item) => item.level > 1)
    .map((item) => `${preNameOf(item.pid)} Lv${item.level}`)
  return parts.join('、')
}

function statusTextOf(level, maxLevel, locked) {
  if (locked) return '前置未达标'
  if (level <= 0) return maxLevel > 1 ? '点击学习 · Lv 1' : '点击学习'
  return `Lv ${level}/${maxLevel} · 点击取消技能`
}

function nodeHeightOf(node) {
  if (props.mode !== 'allocate') return 94
  const maxLevel = n(node.maxLevel) || 1
  const extra = requireTextOf(node) ? 18 : 0
  // 多等级节点预留等级按钮空间，避免加点时布局跳动
  return (maxLevel > 1 ? 154 : 126) + extra
}

const selectedSkills = computed(() => props.nodes
  .filter((node) => levelById(node.id) > 0)
  .map((node) => ({ id: node.id, name: node.name || '未命名技能', level: levelById(node.id) })))

const flowEdges = computed(() => {
  const ids = new Set(props.nodes.map((item) => Number(item.id)))
  const edges = []
  props.nodes.forEach((node) => {
    parseIds(node.preIds).forEach((preId) => {
      if (!ids.has(Number(preId))) return
      const active = levelById(preId) >= requiredLevelOf(node, preId) && levelById(node.id) > 0
      edges.push({
        id: `skill-${preId}-${node.id}`,
        source: String(preId),
        target: String(node.id),
        animated: active,
        style: { stroke: active ? '#d8b45a' : '#3a4166', strokeWidth: active ? 2 : 1.5 },
        markerEnd: { type: MarkerType.ArrowClosed, color: active ? '#d8b45a' : '#3a4166' }
      })
    })
  })
  return edges
})

const flowNodes = computed(() => {
  if (!props.nodes.length) return []
  return buildLayout()
})

function buildLayout() {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 55, ranksep: 100, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))
  props.nodes.forEach((node) => graph.setNode(String(node.id), { width: 190, height: nodeHeightOf(node) }))
  flowEdges.value.forEach((edge) => graph.setEdge(edge.source, edge.target))
  dagre.layout(graph)

  return props.nodes.map((node) => {
    const pos = graph.node(String(node.id)) || { x: 100, y: 100 }
    const level = levelById(node.id)
    const maxLevel = n(node.maxLevel) || 1
    const nodeHeight = nodeHeightOf(node)
    const lockReason = props.mode === 'allocate' ? lockReasonOf(node) : ''
    const requireText = requireTextOf(node)
    const locked = !!lockReason
    const dominant = dominantIdeology({
      destruction: n(node.effectDestruction),
      fusion: n(node.effectFusion),
      order: n(node.effectOrder),
      reason: n(node.effectReason),
      nature: n(node.effectNature)
    })
    return {
      id: String(node.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - nodeHeight / 2 },
      data: {
        id: node.id,
        name: node.name || '未命名技能',
        description: node.description || '',
        height: nodeHeight,
        maxLevel,
        level,
        locked,
        lockReason,
        requireText,
        focused: Number(focusedSkillId.value) === Number(node.id),
        selected: level > 0,
        levelText: props.mode === 'allocate'
          ? `Lv ${level}/${maxLevel}`
          : (node.code || '技能节点'),
        statusText: statusTextOf(level, maxLevel, locked),
        color: dominant.color,
        glow: dominant.glow,
        values: IDEOLOGIES.map((item) => ({
          key: item.key,
          label: item.label,
          color: item.color,
          glow: item.glow,
          value: n(node[effectField(item.key)])
        }))
      }
    }
  })
}

function onPaneReady(instance) {
  flowInstance = instance
}

function onNodeClick({ node }) {
  const data = node.data
  if (props.mode === 'manage') {
    emit('select', data.id)
    return
  }
  if (data.locked) {
    ElMessage.warning(`「${data.name}」${data.lockReason}`)
    return
  }
  // 未学习时单击升至 Lv1；已学习时单击取消技能，由父级清空等级并级联移除依赖
  emit('level-change', { id: data.id, delta: data.level > 0 ? -data.level : 1 })
}

function changeLevel(id, delta) {
  emit('level-change', { id, delta })
}

function focusSkill(id) {
  focusedSkillId.value = id
  nextTick(() => {
    const target = flowNodes.value.find((node) => Number(node.id) === Number(id))
    if (target && typeof flowInstance?.setCenter === 'function') {
      flowInstance.setCenter(target.position.x + 95,
        target.position.y + (target.data.height || 126) / 2,
        { zoom: 0.9, duration: 400 })
    }
  })
  setTimeout(() => {
    if (focusedSkillId.value === id) focusedSkillId.value = null
  }, 1200)
}
</script>

<style scoped>
.character-skill-graph {
  height: 420px;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border);
  border-radius: 14px;
  background: rgba(13, 15, 28, 0.5);
  overflow: hidden;
}

.skill-inline-toolbar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 12px 0;
}

.skill-inline-count {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--gold);
}

.skill-graph-canvas {
  flex: 1;
  min-height: 0;
  position: relative;
}

.skill-graph-canvas .el-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.skill-node {
  cursor: pointer;
}

.skill-node.selected .node-status {
  color: var(--gold);
}

.skill-node.focused {
  box-shadow: 0 0 0 3px rgba(255, 215, 106, 0.9), 0 0 22px rgba(255, 215, 106, 0.6), var(--node-glow, none);
  animation: skill-focus-pulse 1.1s ease-in-out 3;
}

@keyframes skill-focus-pulse {
  50% { box-shadow: 0 0 0 5px rgba(255, 215, 106, 0.35), 0 0 28px rgba(255, 215, 106, 0.45), var(--node-glow, none); }
}

.skill-node .node-name {
  font-size: 16px;
}

.skill-node .node-era {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-node .node-require {
  margin-bottom: 4px;
  font-size: 9px;
  line-height: 1.2;
  color: #a8895c;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-node .node-values span {
  padding: 1px 4px;
  border-radius: 6px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.node-level-actions {
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.node-level-actions .el-button {
  padding: 3px 7px;
  min-height: 22px;
}

.node-level-value {
  font-size: 10px;
  color: var(--gold);
  white-space: nowrap;
}

.selected-tech-tag {
  cursor: pointer;
  transition: filter 0.15s, transform 0.15s;
}

.selected-tech-tag:hover {
  filter: brightness(1.3);
  transform: translateY(-1px);
}
</style>
