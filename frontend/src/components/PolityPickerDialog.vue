<template>
  <el-dialog
    :model-value="open"
    :title="title"
    width="min(1000px, 94vw)"
    top="6vh"
    class="polity-picker-dialog"
    @update:model-value="close"
  >
    <div class="picker-canvas" v-loading="loading">
      <VueFlow
        v-if="nodes.length"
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
            class="polity-node picker-node"
            :class="{ selected: data.selected, locked: data.locked }"
            :style="{ borderColor: data.color, '--node-glow': data.glow }"
            :title="data.reason || '点击选择'"
          >
            <div class="node-name">{{ data.name }}</div>
            <div class="node-era">{{ data.eraName }}</div>
            <div class="node-ideology" :style="{ color: data.color, textShadow: data.glow }">
              {{ data.ideologyLabel }} {{ data.ideologyValue }}
            </div>
            <div class="node-values">
              <span
                v-for="v in data.values"
                :key="v.key"
                :style="ideologyValueStyle(v, v.value)"
              >{{ v.value }}</span>
            </div>
          </div>
        </template>
        <Background :gap="20" :size="1" color="#2a3150" />
        <GraphControls />
      </VueFlow>
      <el-empty v-else-if="!loading" description="该图谱暂无节点，请先在「社会发展 → 政体」中创建" />
    </div>

    <template #footer>
      <div class="picker-footer">
        <span class="picker-tip">单击选中 · 双击直接确认</span>
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :disabled="!selectedId" @click="confirm">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import GraphControls from './GraphControls.vue'
import dagre from '@dagrejs/dagre'
import { listPolityNodes } from '../api/polity'
import { IDEOLOGIES as ideologies, dominantIdeology as dominant, ideologyValueStyle } from '../utils/ideologies'
import { eraIndexOf, eraName } from '../utils/eras'
import { minKey } from '../utils/techTree'

const props = defineProps({
  open: { type: Boolean, default: false },
  type: { type: String, required: true },
  title: { type: String, default: '选择政体节点' },
  currentId: { type: [Number, String], default: null },
  // 阵营当前有效理念（政体+科技）与时代，用于锁定不满足限制的节点
  effective: { type: Object, default: () => ({}) },
  factionEra: { type: String, default: 'TRIBE' },
  researchedTechIds: { type: Array, default: () => [] },
  techNodes: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:open', 'selected'])

const nodes = ref([])
const loading = ref(false)
const selectedId = ref(null)

function parsePreIds(json) {
  if (!json) return []
  try {
    const value = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(value) ? value : []
  } catch {
    return []
  }
}

// 节点限制校验：时代 / 所需科技 / 理念下限（与后端 validatePolityRefs 同构）
function lockReason(node) {
  const era = node.era || 'TRIBE'
  if (eraIndexOf(era) > eraIndexOf(props.factionEra || 'TRIBE')) {
    return `属于${eraName(era)}时代，阵营当前为${eraName(props.factionEra || 'TRIBE')}时代，尚不可选`
  }
  const techIds = parsePreIds(node.reqTechIds)
  if (techIds.length) {
    const researched = new Set((props.researchedTechIds || []).map(Number))
    const missing = techIds.filter((id) => !researched.has(Number(id)))
    if (missing.length) {
      const names = missing.map((id) => {
        const t = (props.techNodes || []).find((x) => Number(x.id) === Number(id))
        return t ? t.name : id
      })
      return `需要先研发科技：${names.join('、')}`
    }
  }
  for (const item of ideologies) {
    const min = node[minKey(item.key)]
    if (min != null && (Number(props.effective?.[item.key]) || 0) < Number(min)) {
      return `${item.label}至少需要 ${min} 点`
    }
  }
  return null
}

// 只读图谱：dagre 布局，选中节点高亮
const flowNodes = computed(() => {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 50, ranksep: 90, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))

  nodes.value.forEach((n) => graph.setNode(String(n.id), { width: 190, height: 104 }))
  nodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (nodes.value.some((x) => x.id === pid)) {
        graph.setEdge(String(pid), String(n.id))
      }
    })
  })
  dagre.layout(graph)

  return nodes.value.map((n) => {
    const pos = graph.node(String(n.id)) || { x: 100, y: 100 }
    const dom = dominant(n)
    const reason = n.id === selectedId.value ? null : lockReason(n)
    return {
      id: String(n.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - 52 },
      data: {
        name: n.name,
        color: dom.color,
        glow: dom.glow,
        ideologyLabel: dom.label,
        ideologyValue: dom.value,
        eraName: eraName(n.era || 'TRIBE'),
        selected: n.id === selectedId.value,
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
  const edges = []
  nodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (nodes.value.some((x) => x.id === pid)) {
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

async function loadNodes() {
  loading.value = true
  try {
    nodes.value = await listPolityNodes(props.type)
  } catch (e) {
    nodes.value = []
  } finally {
    loading.value = false
  }
}

function handleNodeClick({ node }) {
  const found = nodes.value.find((n) => Number(n.id) === Number(node.id))
  if (found && found.id !== selectedId.value) {
    const reason = lockReason(found)
    if (reason) {
      // 仅提示，不阻止选中；后端保存时会再次校验
      ElMessage.warning(`「${found.name}」${reason}`)
    }
  }
  selectedId.value = Number(node.id)
}

function confirm() {
  const node = nodes.value.find((n) => n.id === selectedId.value)
  if (node) {
    emit('selected', node)
    emit('update:open', false)
  }
}

function close() {
  emit('update:open', false)
}

// 每次打开时加载对应类型的图谱，并预选当前节点
watch(
  () => props.open,
  (open) => {
    if (open) {
      selectedId.value = props.currentId
      loadNodes()
    }
  }
)
</script>
