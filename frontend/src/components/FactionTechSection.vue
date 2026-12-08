<template>
  <div class="faction-tech-section">
    <div class="tech-tree-tabs">
      <button
        v-for="tree in trees"
        :key="tree.id"
        type="button"
        class="tech-tree-tab"
        :class="{ active: effectiveTreeId === tree.id }"
        :style="{ '--tab-accent': tree.color || '#d8b45a' }"
        @click="activeTreeId = tree.id; focusedTechId = null"
      >
        <span class="tt-dot"></span>
        <span class="tt-name">{{ tree.name }}</span>
        <span class="tt-count">{{ pickedInTree(tree.id) }}</span>
      </button>
      <span class="tech-tree-tabs-meta">共 {{ trees.length }} 张科技树</span>
    </div>

    <div class="tech-inline-toolbar">
      <span class="picker-tip">点击节点研发 / 取消 · 取消时自动移除后续依赖 · 每次点击立即自动保存</span>
      <span class="tech-inline-count">已研发 {{ candidateIds.length }} 项</span>
    </div>

    <div class="picker-canvas tech-inline-canvas">
      <VueFlow
        v-if="visibleNodes.length"
        :nodes="flowNodes"
        :edges="flowEdges"
        :min-zoom="0.25"
        :max-zoom="1.5"
        :nodes-draggable="false"
        :nodes-connectable="false"
        :elements-selectable="false"
        fit-view-on-init
        @node-click="handleNodeClick"
        @pane-ready="onPaneReady"
      >
        <template #node-custom="{ data }">
          <div
            class="polity-node picker-node tech-picker-node tech-node"
            :class="{ selected: data.selected, locked: data.locked, focused: data.focused }"
            :style="{ borderColor: data.color, '--node-glow': data.glow }"
            :title="data.reason || (data.selected ? '点击取消研发' : '点击研发')"
          >
            <div class="node-name">{{ data.name }}</div>
            <div class="node-era" :style="{ color: data.eraColor }">{{ data.eraName }}</div>
            <div class="node-values">
              <span
                v-for="v in data.values"
                :key="v.key"
                :style="ideologyValueStyle(v, v.value)"
              >{{ v.value }}</span>
            </div>
            <div class="node-status">
              {{ data.selected ? '已研发 · 点击取消' : data.locked ? '条件不足' : '可研发 · 点击选择' }}
            </div>
            <div v-if="data.locked" class="lock-reason">{{ data.reason }}</div>
            <UnlockRefs :drills="data.unlockRefs.drills" :blueprints="data.unlockRefs.blueprints" :enhancements="data.unlockRefs.enhancements" />
          </div>
        </template>
        <Background :gap="20" :size="1" color="#2a3150" />
        <GraphControls />
      </VueFlow>
      <el-empty v-else description="科技树尚无节点，请先在「社会发展 → 科技树」中设计" />
    </div>

    <div class="effective-preview tech-inline-preview">
      <span class="preview-label">研发后有效理念</span>
      <span
        v-for="item in ideologies"
        :key="item.key"
        :style="{ color: item.color, textShadow: item.glow }"
      >
        {{ item.label }} {{ simulation.effective[item.key] }}
        <small v-if="simulation.bonus[item.key]">+{{ simulation.bonus[item.key] }}</small>
      </span>
    </div>

    <div v-if="simulation.error" class="tech-error">科技选择异常：{{ simulation.error }}</div>

    <div class="selected-techs">
      <span class="selected-tech-label">已研发 {{ selectedNames.length }} 项</span>
      <div v-if="selectedNames.length" class="selected-era-groups">
        <div v-for="group in selectedByEra" :key="group.code" class="selected-era-group">
          <span class="selected-era-label" :style="{ color: eraColor(group.code) }">
            {{ group.name }}（{{ group.nodes.length }}）
          </span>
          <el-tag
            v-for="tech in group.nodes"
            :key="group.code + '-' + tech.id"
            class="selected-tech-tag"
            size="small"
            type="warning"
            effect="dark"
            :title="`跳转到「${treeNameOf(tech.treeId)}」科技树并定位该节点`"
            @click="jumpToTech(tech)"
          >{{ tech.name }}</el-tag>
          <span v-if="!group.nodes.length" class="muted">暂无</span>
        </div>
      </div>
      <span v-else class="muted">尚未研发任何科技</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import GraphControls from './GraphControls.vue'
import UnlockRefs from './UnlockRefs.vue'
import dagre from '@dagrejs/dagre'
import {
  IDEOLOGIES as ideologies,
  dominantIdeology as dominant,
  ideologyValueStyle
} from '../utils/ideologies'
import {
  parsePreIds,
  simulateTechs,
  techAvailability,
  descendantsOf,
  limitCount
} from '../utils/techTree'
import { ERAS, eraOf, eraIndexOf, eraName, eraColor } from '../utils/eras'
import { unlockKey } from '../utils/units'
import { listUnlockReferences } from '../api/unit'

const eraHelpers = { eraOf, eraIndexOf, eraName }

const props = defineProps({
  nodes: { type: Array, default: () => [] },
  trees: { type: Array, default: () => [] },
  selectedIds: { type: Array, default: () => [] },
  base: { type: Object, default: () => ({}) },
  disabled: { type: Boolean, default: false }
})

const emit = defineEmits(['selected'])

const candidateIds = ref((props.selectedIds || []).map(Number))
const activeTreeId = ref(null)
// 由底部已研发标签点击定位的节点，仅用于画布高亮提示
const focusedTechId = ref(null)
// 与科技树设计页一致：按解锁需求节点反查可解锁的操典 / 图纸
const unlockRefsByKey = ref(new Map())
onMounted(async () => {
  const refs = await listUnlockReferences().catch(() => [])
  unlockRefsByKey.value = new Map(refs.map((r) => [unlockKey(r.unlockType, r.unlockNodeId), r]))
})
let flowInstance = null
function onPaneReady(instance) {
  flowInstance = instance
}

// 当前标签卡；trees 迟到加载时默认落在第一张，始终保证有值
const effectiveTreeId = computed(() => {
  if (props.trees.some((t) => Number(t.id) === Number(activeTreeId.value))) return activeTreeId.value
  return props.trees[0]?.id ?? null
})
watch(() => props.trees, (list) => {
  if (!list.some((t) => Number(t.id) === Number(activeTreeId.value))) activeTreeId.value = list[0]?.id ?? null
}, { immediate: true })

// 画布只展示当前标签卡的节点；理念结算仍用全量 nodes（跨卡产出同样计入）
const visibleNodes = computed(() => {
  const id = effectiveTreeId.value
  if (id == null) return props.nodes
  return props.nodes.filter((n) => Number(n.treeId) === Number(id))
})

// 每张标签卡统计自己树内已研发的科技，不能复用当前画布的 visibleNodes
function pickedInTree(treeId) {
  const ids = new Set(
    props.nodes
      .filter((n) => Number(n.treeId) === Number(treeId))
      .map((n) => Number(n.id))
  )
  return candidateIds.value.filter((id) => ids.has(Number(id))).length
}

// 切换阵营或自动保存失败回滚时，用父级最新选择重建本地草稿
watch(
  () => props.selectedIds,
  (ids) => {
    const next = (ids || []).map(Number)
    const current = candidateIds.value
    const same = next.length === current.length && next.every((id) => current.includes(id))
    if (!same) candidateIds.value = next
  }
)

const selectedNames = computed(() => candidateIds.value
  .map((id) => props.nodes.find((n) => Number(n.id) === Number(id))?.name)
  .filter(Boolean))

/** 已研发科技按时代分组，保留节点对象以便点击跳转到所属科技树 */
const selectedByEra = computed(() => {
  const selected = new Set(candidateIds.value.map(Number))
  return ERAS.map((era) => ({
    code: era.code,
    name: era.name,
    nodes: props.nodes.filter(
      (n) => selected.has(Number(n.id)) && (n.era || 'TRIBE') === era.code
    )
  }))
})

function treeNameOf(treeId) {
  return props.trees.find((t) => Number(t.id) === Number(treeId))?.name || '未知科技树'
}

/** 点击已研发标签：切到该科技所在的标签卡，并把画布定位、高亮到对应节点 */
function jumpToTech(tech) {
  if (tech?.treeId == null) return
  activeTreeId.value = tech.treeId
  focusedTechId.value = tech.id
  nextTick(() => {
    const target = flowNodes.value.find((n) => Number(n.id) === Number(tech.id))
    if (target && typeof flowInstance?.setCenter === 'function') {
      // dagre 坐标以节点中心为准，flowNodes 存的是左上角，这里加回半宽半高（高度随可解锁内容变化）
      flowInstance.setCenter(target.position.x + 95, target.position.y + (target.data.height || 110) / 2, {
        zoom: 0.9,
        duration: 400
      })
    }
  })
}

const simulation = computed(() => simulateTechs(props.nodes, candidateIds.value, props.base))

// 节点内可解锁条目最多显示 4 行，高度随反显内容增加，避免与后续节点重叠
function unlockRefsOf(node) {
  return unlockRefsByKey.value.get(unlockKey('TECH', node.id)) || { drills: [], blueprints: [], enhancements: [] }
}
function nodeHeightOf(node) {
  const ref = unlockRefsOf(node)
  const count = (ref.drills?.length || 0) + (ref.blueprints?.length || 0) + (ref.enhancements?.length || 0)
  return count ? 110 + 16 + Math.min(4, count) * 14 : 110
}

const flowNodes = computed(() => {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 55, ranksep: 100, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))

  visibleNodes.value.forEach((n) => graph.setNode(String(n.id), { width: 190, height: nodeHeightOf(n) }))
  visibleNodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (visibleNodes.value.some((x) => Number(x.id) === Number(pid))) {
        graph.setEdge(String(pid), String(n.id))
      }
    })
  })
  dagre.layout(graph)

  const selected = new Set(candidateIds.value.map(Number))
  return visibleNodes.value.map((n) => {
    const pos = graph.node(String(n.id)) || { x: 100, y: 100 }
    const dom = dominant(n)
    const isSelected = selected.has(Number(n.id))
    const reason = isSelected ? null : techAvailability(n, candidateIds.value, simulation.value.effective, props.nodes, eraHelpers)
    const ref = unlockRefsOf(n)
    const nodeHeight = nodeHeightOf(n)
    return {
      id: String(n.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - nodeHeight / 2 },
      data: {
        name: n.name,
        color: dom.color,
        glow: dom.glow,
        eraName: eraName(n.era || 'TRIBE'),
        eraColor: eraColor(n.era || 'TRIBE'),
        limitCount: limitCount(n),
        height: nodeHeight,
        unlockRefs: ref,
        selected: isSelected,
        focused: Number(focusedTechId.value) === Number(n.id),
        locked: !!reason,
        reason,
        values: ideologies.map((i) => ({
          key: i.key,
          label: i.label,
          color: i.color,
          glow: i.glow,
          value: Number(n[i.key]) || 0
        }))
      }
    }
  })
})

const flowEdges = computed(() => {
  const selected = new Set(candidateIds.value.map(Number))
  const edges = []
  visibleNodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (visibleNodes.value.some((x) => Number(x.id) === Number(pid))) {
        const active = selected.has(Number(pid)) && selected.has(Number(n.id))
        edges.push({
          id: `e-${pid}-${n.id}`,
          source: String(pid),
          target: String(n.id),
          animated: active,
          style: { stroke: active ? '#d8b45a' : '#3a4166', strokeWidth: active ? 2 : 1.5 },
          markerEnd: { type: MarkerType.ArrowClosed, color: active ? '#d8b45a' : '#3a4166' }
        })
      }
    })
  })
  return edges
})

function handleNodeClick({ node }) {
  if (props.disabled) {
    ElMessage.warning('阵营设定正在保存，请稍候再研发科技')
    return
  }
  const id = Number(node.id)
  const target = props.nodes.find((n) => Number(n.id) === id)
  if (!target) return

  const isSelected = candidateIds.value.some((x) => Number(x) === id)
  if (isSelected) {
    // 取消研发时一并移除依赖该节点的后代，避免留下不满足前置的选择
    const removed = new Set([id, ...descendantsOf(props.nodes, id)])
    candidateIds.value = candidateIds.value.filter((x) => !removed.has(Number(x)))
  } else {
    const reason = techAvailability(target, candidateIds.value, simulation.value.effective, props.nodes, eraHelpers)
    if (reason) {
      ElMessage.warning(`「${target.name}」${reason}`)
      return
    }
    candidateIds.value = [...candidateIds.value, id]
  }
  emit('selected', candidateIds.value.map(Number))
}
</script>

<style scoped>
/* 标签卡竖排在左侧，画布与研发信息占据右侧剩余空间 */
.faction-tech-section {
  display: grid;
  grid-template-columns: 148px minmax(0, 1fr);
  grid-template-rows: auto minmax(0, 1fr) auto auto auto;
  gap: 10px 12px;
  height: 100%;
  min-height: 0;
}
.faction-tech-section > .tech-tree-tabs {
  grid-column: 1;
  grid-row: 1 / -1;
  flex-direction: column;
  flex-wrap: nowrap;
  align-items: stretch;
  align-content: flex-start;
  gap: 4px;
  padding: 2px 8px 2px 0;
  border-bottom: none;
  border-right: 1px solid var(--border);
  overflow-y: auto;
  min-height: 0;
  scrollbar-width: none;
}
.faction-tech-section > .tech-tree-tabs::-webkit-scrollbar { display: none; }
.faction-tech-section > .tech-inline-toolbar { grid-column: 2; grid-row: 1; }
.faction-tech-section > .tech-inline-canvas { grid-column: 2; grid-row: 2; }
.faction-tech-section > .tech-inline-preview { grid-column: 2; grid-row: 3; }
.faction-tech-section > .tech-error { grid-column: 2; grid-row: 4; }
.faction-tech-section > .selected-techs { grid-column: 2; grid-row: 5; }

/* 已研发科技按时代分组：五个时代横向平铺，组内标签自动换行 */
.selected-era-groups {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 4px 14px;
  min-width: 0;
}
.selected-era-group {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}
.selected-era-label {
  font-size: 11px;
  font-weight: 600;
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

/* 由已研发标签跳转过来时短暂高亮目标节点 */
.tech-picker-node.focused {
  box-shadow: 0 0 0 3px rgba(255, 215, 106, 0.9), 0 0 22px rgba(255, 215, 106, 0.6), var(--node-glow, none);
  animation: tech-focus-pulse 1.1s ease-in-out 3;
}
@keyframes tech-focus-pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.06); }
}

.tech-tree-tabs {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border);
}

.tech-tree-tab {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: transparent;
  border: 1px solid var(--border);
  color: var(--muted);
  padding: 4px 9px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 11px;
  white-space: nowrap;
  transition: 0.15s;
}
.faction-tech-section > .tech-tree-tabs .tech-tree-tab { width: 100%; justify-content: flex-start; text-align: left; }

.tech-tree-tab:hover { color: var(--text); }
.tech-tree-tab.active {
  color: var(--tab-accent);
  border-color: var(--tab-accent);
  background: rgba(216, 180, 90, 0.07);
}
.tt-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--tab-accent);
  box-shadow: 0 0 6px var(--tab-accent);
}
.tt-count {
  font-size: 10px;
  padding: 0 5px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  color: var(--muted);
}
.tech-tree-tabs-meta { font-size: 11px; color: var(--muted); white-space: nowrap; padding: 4px 6px; }

.tech-inline-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.tech-inline-count {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--gold);
}

.tech-inline-canvas {
  height: auto;
  min-height: 220px;
}
@media (max-width: 1280px) {
  .faction-tech-section { grid-template-columns: 124px minmax(0, 1fr); }
}
@media (max-width: 980px) {
  .faction-tech-section { grid-template-columns: 108px minmax(0, 1fr); }
  .tech-tree-tabs-meta { display: none; }
}

.tech-inline-preview {
  margin-top: 0;
}

.tech-inline-preview + .selected-techs {
  margin-top: 0;
}
</style>
