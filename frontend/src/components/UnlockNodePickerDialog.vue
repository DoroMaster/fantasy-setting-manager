<template>
  <el-dialog
    :model-value="open"
    title="选择解锁节点"
    width="min(1060px, 94vw)"
    top="5vh"
    class="polity-picker-dialog unlock-picker-dialog"
    @update:model-value="close"
  >
    <div class="unlock-picker-head">
      <el-radio-group v-model="activeType" size="small" @change="onTypeChange">
        <el-radio-button v-for="item in availableTypes" :key="item.value" :label="item.value">
          {{ item.label }}
        </el-radio-button>
      </el-radio-group>
      <span class="unlock-picker-desc">{{ activeDesc }}</span>
    </div>

    <div class="unlock-dialog-main" :class="{ 'with-tree-tabs': activeType === 'TECH' }">
      <!-- 科技标签卡：与科技树编辑页一致的左侧竖排列表 -->
      <div v-if="activeType === 'TECH'" class="unlock-tree-tabs">
        <button
          v-for="tree in trees"
          :key="tree.id"
          type="button"
          class="tech-tree-tab"
          :class="{ active: activeTreeId === tree.id }"
          :style="{ '--tab-accent': tree.color || '#d8b45a' }"
          @click="switchTree(tree.id)"
        >
          <span class="tt-dot"></span>
          <span class="tt-name">{{ tree.name }}</span>
          <span class="tt-count">{{ nodeCountOf(tree.id) }}</span>
        </button>
        <span class="unlock-tree-tabs-meta">共 {{ trees.length }} 张标签卡</span>
      </div>

      <!-- 文化 / 信仰：平铺列表，直接点选 -->
      <div v-if="activeType === 'CULTURE' || activeType === 'FAITH'" class="culture-picker-list">
        <div class="culture-picker-search">
          <el-input v-model="cultureSearch" size="small" clearable
                    :placeholder="activeType === 'FAITH' ? '搜索信仰名称或简介' : '搜索文化名称或简介'"
                    :prefix-icon="Search" />
        </div>
        <div class="culture-picker-items">
          <button
            v-for="culture in filteredCultures"
            :key="culture.id"
            type="button"
            class="culture-picker-item"
            :class="{ selected: Number(culture.id) === Number(selectedId) }"
            @click="selectedId = Number(culture.id)"
            @dblclick="confirm"
          >
            <span class="cp-head">
              <strong>{{ culture.name }}</strong>
              <span v-if="culture.parentName" class="cp-tag sub">亚文化 · {{ culture.parentName }}</span>
              <span v-else-if="activeType === 'CULTURE'" class="cp-tag main">主文化</span>
            </span>
            <span class="cp-desc">{{ culture.description || '暂无简介' }}</span>
          </button>
          <el-empty v-if="!filteredCultures.length"
                    :description="activeType === 'FAITH' ? '暂无信仰' : '暂无文化'" :image-size="40" />
        </div>
      </div>

      <div v-if="activeType !== 'CULTURE' && activeType !== 'FAITH'" class="picker-canvas unlock-canvas" v-loading="loading">
      <VueFlow
        v-if="graphNodes.length"
        :key="graphKey"
        :nodes="flowNodes"
        :edges="flowEdges"
        :min-zoom="0.3"
        :max-zoom="1.6"
        :nodes-draggable="false"
        :nodes-connectable="false"
        :elements-selectable="false"
        fit-view-on-init
        @node-click="handleNodeClick"
        @node-double-click="confirm"
      >
        <template #node-custom="{ data }">
          <div
            class="polity-node picker-node unlock-picker-node"
            :class="{ selected: data.selected }"
            :style="{ borderColor: data.color, '--node-glow': data.glow }"
            :title="'点击选择：' + data.name"
          >
            <div class="node-name">{{ data.name }}</div>
            <div class="node-era">
              {{ data.eraName }}<span v-if="data.subLabel" class="node-sub"> · {{ data.subLabel }}</span>
            </div>
            <div class="node-ideology" :style="{ color: data.color, textShadow: data.glow }">
              {{ data.ideologyLabel }} {{ data.ideologyValue }}
            </div>
            <div class="node-values">
              <span v-for="v in data.values" :key="v.key" :style="ideologyValueStyle(v, v.value)">{{ v.value }}</span>
            </div>
          </div>
        </template>
        <Background :gap="20" :size="1" color="#2a3150" />
        <GraphControls />
      </VueFlow>
      <el-empty v-else-if="!loading" :description="activeEmptyText" />
      </div>
    </div>

    <template #footer>
      <div class="picker-footer">
        <span class="picker-tip">单击选中 · 双击直接确认</span>
        <el-button :disabled="!currentKey" @click="clear">清空解锁</el-button>
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :disabled="!selectedId" @click="confirm">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import GraphControls from './GraphControls.vue'
import dagre from '@dagrejs/dagre'
import { listTechTrees } from '../api/tech'
import { UNLOCK_TYPES, parseUnlockKey, unlockKey, unlockTypeName } from '../utils/units'
import { IDEOLOGIES as ideologies, dominantIdeology as dominant, ideologyValueStyle } from '../utils/ideologies'
import { eraName } from '../utils/eras'
import { parsePreIds } from '../utils/techTree'

const props = defineProps({
  open: { type: Boolean, default: false },
  currentKey: { type: String, default: '' },
  techNodes: { type: Array, default: () => [] },
  polityNodes: { type: Object, default: () => ({}) },
  cultures: { type: Array, default: () => [] },
  faiths: { type: Array, default: () => [] },
  allowedTypes: { type: Array, default: null },
  typeOptions: { type: Array, default: null }
})

const emit = defineEmits(['update:open', 'selected', 'clear'])

const trees = ref([])
const loading = ref(false)
const activeType = ref('TECH')
const activeTreeId = ref(null)
const selectedId = ref(null)
const cultureSearch = ref('')

const current = computed(() => parseUnlockKey(props.currentKey))
const availableTypes = computed(() => {
  const options = props.typeOptions?.length ? props.typeOptions : UNLOCK_TYPES
  const allowed = props.allowedTypes
  return allowed?.length ? options.filter((t) => allowed.includes(t.value)) : options
})
const flatItems = computed(() => activeType.value === 'FAITH' ? (props.faiths || []) : (props.cultures || []))
const filteredCultures = computed(() => {
  const q = cultureSearch.value.trim().toLowerCase()
  const rows = flatItems.value
  if (!q) return rows
  return rows.filter((c) => (c.name || '').toLowerCase().includes(q)
    || (c.description || '').toLowerCase().includes(q)
    || (c.parentName || '').toLowerCase().includes(q))
})
const activeMeta = computed(() => availableTypes.value.find((t) => t.value === activeType.value) || availableTypes.value[0])
const activeDesc = computed(() => activeMeta.value.desc || '')
const activeEmptyText = computed(() => `${activeMeta.value.label}图谱暂无节点，请先创建节点`)
const graphKey = computed(() => `${activeType.value}-${activeTreeId.value ?? 'all'}`)

// 科技按标签卡分页展示，政体按三类图谱分别展示
const graphNodes = computed(() => {
  if (activeType.value === 'TECH') {
    const rows = props.techNodes || []
    if (activeTreeId.value == null) return rows
    return rows.filter((n) => Number(n.treeId) === Number(activeTreeId.value))
  }
  if (activeType.value === 'CULTURE' || activeType.value === 'FAITH') return flatItems.value
  return props.polityNodes?.[activeType.value] || []
})

function nodeCountOf(treeId) {
  return (props.techNodes || []).filter((n) => Number(n.treeId) === Number(treeId)).length
}

function switchTree(treeId) {
  if (Number(activeTreeId.value) === Number(treeId)) return
  activeTreeId.value = treeId
  selectedId.value = null
}

function nodeData(n) {
  const dom = dominant(n)
  const treeName = trees.value.find((t) => Number(t.id) === Number(n.treeId))?.name
  return {
    name: n.name || '未命名节点',
    eraName: eraName(n.era || 'TRIBE'),
    subLabel: activeType.value === 'TECH' ? treeName : '',
    color: dom.color,
    glow: dom.glow,
    ideologyLabel: dom.label,
    ideologyValue: dom.value,
    selected: Number(n.id) === Number(selectedId.value),
    values: ideologies.map((i) => ({
      key: i.key,
      label: i.label,
      color: i.color,
      glow: i.glow,
      value: Number(n[i.key]) || 0
    }))
  }
}

// 只读 DAG 布局：与阵营政体选择弹窗一致，节点不拖动、不连线
const flowNodes = computed(() => {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 50, ranksep: 90, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))
  const ids = new Set(graphNodes.value.map((n) => Number(n.id)))

  graphNodes.value.forEach((n) => graph.setNode(String(n.id), { width: 190, height: 104 }))
  graphNodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (ids.has(Number(pid))) graph.setEdge(String(pid), String(n.id))
    })
  })
  dagre.layout(graph)

  return graphNodes.value.map((n) => {
    const pos = graph.node(String(n.id)) || { x: 100, y: 100 }
    return {
      id: String(n.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - 52 },
      data: nodeData(n)
    }
  })
})

const flowEdges = computed(() => {
  const ids = new Set(graphNodes.value.map((n) => Number(n.id)))
  const edges = []
  graphNodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (ids.has(Number(pid))) {
        edges.push({
          id: `e-${pid}-${n.id}`,
          source: String(pid),
          target: String(n.id),
          animated: true,
          style: { stroke: '#6b74a8', strokeWidth: 1.5 },
          markerEnd: { type: MarkerType.ArrowClosed, color: '#6b74a8' }
        })
      }
    })
  })
  return edges
})

function handleNodeClick({ node }) {
  selectedId.value = Number(node.id)
}

function onTypeChange(type) {
  selectedId.value = type === current.value.unlockType ? current.value.unlockNodeId : null
  if (type === 'TECH') ensureTechTree()
}

function ensureTechTree() {
  const currentNode = (props.techNodes || []).find((n) => Number(n.id) === Number(current.value.unlockNodeId))
  // 优先定位当前解锁节点所在标签卡，否则显示第一张科技树
  activeTreeId.value = currentNode?.treeId ?? trees.value[0]?.id ?? null
}

function confirm() {
  const node = graphNodes.value.find((n) => Number(n.id) === Number(selectedId.value))
  if (!node) return
  emit('selected', {
    type: activeType.value,
    node,
    key: unlockKey(activeType.value, node.id),
    label: `${activeMeta.value?.label || unlockTypeName(activeType.value)} · ${node.name}`
  })
  emit('update:open', false)
}

function clear() {
  emit('clear')
  emit('update:open', false)
}

function close() {
  emit('update:open', false)
}

watch(
  () => props.open,
  async (open) => {
    if (!open) return
    loading.value = true
    const preferred = availableTypes.value.some((t) => t.value === current.value.unlockType)
      ? current.value.unlockType
      : (availableTypes.value[0]?.value || 'TECH')
    activeType.value = preferred
    selectedId.value = current.value.unlockNodeId || null
    try {
      trees.value = await listTechTrees()
    } catch {
      trees.value = []
    } finally {
      loading.value = false
    }
    activeTreeId.value = null
    if (activeType.value === 'TECH') ensureTechTree()
  }
)
</script>

<style scoped>
.unlock-picker-head {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding: 8px 2px 12px;
}

.unlock-picker-desc {
  margin-left: auto;
  font-size: 12px;
  color: var(--muted);
}

.unlock-dialog-main {
  display: flex;
  min-height: 0;
}

.unlock-tree-tabs {
  width: 190px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 5px;
  padding: 12px 10px;
  border: 1px solid var(--border);
  border-right: none;
  border-radius: 10px 0 0 10px;
  background: rgba(22, 26, 46, 0.6);
  overflow-y: auto;
  scrollbar-width: none;
  height: 52vh;
  min-height: 340px;
}

.unlock-tree-tabs::-webkit-scrollbar { display: none; }

.unlock-dialog-main.with-tree-tabs .unlock-canvas {
  border-left: none;
  border-radius: 0 10px 10px 0;
}

.unlock-canvas {
  flex: 1;
  min-width: 0;
  height: 52vh;
  min-height: 340px;
}

.unlock-tree-tabs .tech-tree-tab {
  width: 100%;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: transparent;
  border: 1px solid var(--border);
  border-bottom: 2px solid transparent;
  border-radius: 6px;
  color: var(--muted);
  padding: 5px 9px;
  font-size: 12px;
  text-align: left;
  white-space: nowrap;
  cursor: pointer;
  transition: 0.15s;
}

.unlock-tree-tabs .tech-tree-tab:hover { color: var(--text); }

.unlock-tree-tabs .tech-tree-tab.active {
  color: var(--tab-accent);
  border-color: rgba(216, 180, 90, 0.22);
  border-bottom-color: var(--tab-accent);
  background: rgba(216, 180, 90, 0.07);
}

.unlock-tree-tabs .tt-dot {
  width: 8px;
  height: 8px;
  flex-shrink: 0;
  border-radius: 50%;
  background: var(--tab-accent);
  box-shadow: 0 0 8px var(--tab-accent);
}

.unlock-tree-tabs .tt-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
}

.unlock-tree-tabs .tt-count {
  flex-shrink: 0;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  color: var(--muted);
}

.unlock-tree-tabs-meta {
  margin-top: auto;
  padding: 4px 6px;
  font-size: 11px;
  color: var(--muted);
  white-space: nowrap;
}

.unlock-picker-node .node-sub {
  color: var(--muted);
  font-size: 10px;
}

.culture-picker-list {
  flex: 1;
  min-width: 0;
  height: 52vh;
  min-height: 340px;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(22, 26, 46, 0.6);
  overflow: hidden;
}
.culture-picker-search { flex-shrink: 0; padding: 10px 12px; border-bottom: 1px solid var(--border); }
.culture-picker-items { flex: 1; min-height: 0; overflow-y: auto; padding: 8px; display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 8px; align-content: start; }
.culture-picker-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.02);
  color: var(--text);
  text-align: left;
  cursor: pointer;
  transition: 0.15s;
}
.culture-picker-item:hover { border-color: rgba(216, 180, 90, 0.5); background: rgba(216, 180, 90, 0.06); }
.culture-picker-item.selected { border-color: var(--gold, #d8b45a); background: rgba(216, 180, 90, 0.12); box-shadow: inset 3px 0 0 var(--gold, #d8b45a); }
.cp-head { display: flex; align-items: center; gap: 6px; min-width: 0; }
.cp-head strong { font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cp-tag { flex-shrink: 0; font-size: 9px; padding: 1px 5px; border-radius: 4px; background: rgba(148, 163, 184, 0.16); color: var(--muted); }
.cp-tag.main { background: rgba(216, 180, 90, 0.16); color: #e8c978; }
.cp-desc { font-size: 11px; line-height: 1.4; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

@media (max-width: 760px) {
  .unlock-dialog-main { flex-direction: column; }
  .unlock-tree-tabs {
    width: 100%;
    height: 140px;
    min-height: 0;
    border-right: 1px solid var(--border);
    border-bottom: none;
    border-radius: 10px 10px 0 0;
  }
  .unlock-dialog-main.with-tree-tabs .unlock-canvas {
    border-radius: 0 0 10px 10px;
    border-left: 1px solid var(--border);
  }
}
</style>
