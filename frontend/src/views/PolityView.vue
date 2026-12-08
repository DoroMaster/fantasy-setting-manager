<template>
  <div :class="embedded ? 'polity-shell polity-embedded' : 'polity-shell'">
    <div v-if="!embedded" class="polity-header">
      <div>
        <h2>政体</h2>
        <p>三座工坊，各自的技艺沿 DAG 血脉演化；阵营的政体从这里取材。</p>
      </div>
    </div>

    <el-tabs v-model="activeType" class="polity-tabs" @tab-change="handleTabChange">
      <el-tab-pane v-for="tab in tabs" :key="tab.type" :label="tab.label" :name="tab.type" />
    </el-tabs>

    <!-- 种族权利：独立的权利与档位管理（含解锁链） -->
    <RaceRightsPanel v-if="activeType === 'RACE_RIGHT'" />

    <div class="polity-body" v-else>
      <!-- 左：DAG 图谱 -->
      <div class="graph-area">
        <div class="graph-toolbar">
          <span class="graph-caption">发展路线 · 共 {{ nodes.length }} 个节点</span>
          <el-button type="primary" size="small" :icon="Plus" :loading="nodeCreating" @click="handleCreate">新增节点</el-button>
        </div>
        <div class="graph-canvas" v-loading="loading">
          <VueFlow
            v-if="nodes.length"
            :nodes="flowNodes"
            :edges="flowEdges"
            :min-zoom="0.3"
            :max-zoom="1.8"
            fit-view-on-init
            @node-click="handleNodeClick"
            @pane-click="onPaneClick"
          >
            <template #node-custom="{ data }">
              <div class="polity-node" :style="{ borderColor: data.color, '--node-glow': data.glow }">
                <div class="node-name">{{ data.name }}</div>
                <div class="node-ideology" :style="{ color: data.color, textShadow: data.glow }">
                  {{ data.ideologyLabel }} {{ data.ideologyValue }}
                </div>
                <div class="node-values">
                  <span
                    v-for="v in data.values"
                    :key="v.key"
                    :style="ideologyValueStyle(v, v.value)"
                    :title="v.label + ' ' + v.value"
                  >{{ v.value }}</span>
                </div>
                <UnlockRefs :drills="data.unlockRefs.drills" :blueprints="data.unlockRefs.blueprints" :enhancements="data.unlockRefs.enhancements" />
              </div>
            </template>
            <Background :gap="20" :size="1" color="#2a3150" />
            <GraphControls />
          </VueFlow>
          <el-empty v-else-if="!loading" description="暂无节点，点击「新增节点」开始铸造" />
        </div>
      </div>

      <!-- 右：节点编辑台 -->
      <aside class="node-editor">
        <template v-if="editing">
          <div class="editor-title">
            <span>雕琢节点</span>
            <div class="title-actions">
              <span class="autosave-state" :class="nodeAuto.status"><i></i>{{ nodeStatusText }}</span>
              <el-button link type="danger" :icon="Delete" @click="handleDelete">删除</el-button>
            </div>
          </div>

          <el-form :model="editing" label-position="top" class="node-form">
            <el-form-item label="名称">
              <el-input v-model="editing.name" placeholder="例如：城邦联邦" maxlength="50" @blur="nodeAuto.commit()" />
            </el-form-item>
            <el-form-item label="说明">
              <el-input v-model="editing.description" type="textarea" :rows="2" placeholder="这个形态的传说……" @blur="nodeAuto.commit()" />
            </el-form-item>

            <el-form-item label="时代限制">
              <el-select v-model="editing.era" placeholder="选择时代" @change="nodeAuto.commit()">
                <el-option v-for="e in eras" :key="e.code" :label="`${e.name}（门槛 ${e.threshold}）`" :value="e.code" />
              </el-select>
              <div class="scope-hint">阵营时代不足时不可选择该政体节点</div>
            </el-form-item>

            <div v-if="ideologyEnabled" class="form-subtitle">社会理念值 <small>该形态体现的理念倾向，负数表示逆向倾向</small></div>
            <div v-if="ideologyEnabled" class="ideology-rows">
              <div v-for="item in ideologies" :key="item.key" class="ideology-row">
                <span class="row-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}</span>
                <el-slider v-model="editing[item.key]" :min="IDEOLOGY_MIN" :max="IDEOLOGY_MAX" :show-tooltip="false" class="row-slider" :style="{ '--row-accent': item.color, '--row-glow': item.glow }" @change="nodeAuto.commit()" />
                <el-input-number v-model="editing[item.key]" :min="IDEOLOGY_MIN" :max="IDEOLOGY_MAX" :controls="false" size="small" class="row-num" @change="nodeAuto.commit()" />
              </div>
            </div>

            <div v-if="ideologyEnabled" class="form-subtitle">选择限制 <small>阵营有效理念至少达到该值才能选择，留空表示不限</small></div>
            <div v-if="ideologyEnabled" class="tech-limits">
              <div v-for="item in ideologies" :key="item.key" class="limit-row">
                <span class="row-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}</span>
                <el-input-number
                  v-model="editing[minKey(item.key)]"
                  :min="0" :max="200" :controls="false" value-on-clear="null"
                  placeholder="至少达到" size="small" class="limit-input"
                  @change="nodeAuto.commit()"
                />
              </div>
            </div>

            <el-form-item label="所需科技（可多选，留空不限）" class="pre-item">
              <el-select
                v-model="requiredTechIds"
                multiple filterable collapse-tags
                placeholder="选择必须先研发的科技"
                class="pre-select"
                @change="onReqTechIdsChange"
              >
                <el-option v-for="t in techNodes" :key="t.id" :label="`${t.name}（${eraName(t.era || 'TRIBE')}）`" :value="t.id" />
              </el-select>
            </el-form-item>

            <el-form-item label="前置节点（发展来源，可多选）" class="pre-item">
              <el-select
                v-model="preIds"
                multiple
                filterable
                collapse-tags
                placeholder="选择该形态由哪些形态发展而来"
                class="pre-select"
                @change="onPreIdsChange"
              >
                <el-option
                  v-for="n in availablePreNodes"
                  :key="n.id"
                  :label="n.name"
                  :value="n.id"
                />
              </el-select>
            </el-form-item>

            <div class="form-actions">
              <el-button @click="editing = null">关闭</el-button>
            </div>
          </el-form>
        </template>
        <el-empty v-else description="点击图谱中的节点进行雕琢，或新增一个" />
      </aside>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import GraphControls from '../components/GraphControls.vue'
import UnlockRefs from '../components/UnlockRefs.vue'
import dagre from '@dagrejs/dagre'
import { Plus, Delete } from '@element-plus/icons-vue'
import {
  POLITY_TYPES,
  listPolityNodes,
  createPolityNode,
  updatePolityNode,
  deletePolityNode
} from '../api/polity'
import {
  IDEOLOGIES as ideologies,
  IDEOLOGY_MIN,
  IDEOLOGY_MAX,
  dominantIdeology as dominant,
  ideologyValueStyle
} from '../utils/ideologies'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { listTechNodes } from '../api/tech'
import { listEras } from '../api/era'
import { ERAS as eraFallback, eraName } from '../utils/eras'
import { minKey } from '../utils/techTree'
import { unlockKey } from '../utils/units'
import { listUnlockReferences } from '../api/unit'
import RaceRightsPanel from '../components/RaceRightsPanel.vue'
import { ideologyEnabled } from '../utils/globalConfig'

defineProps({
  embedded: { type: Boolean, default: false }
})

const tabs = [...Object.values(POLITY_TYPES), { label: '种族权利', type: 'RACE_RIGHT' }]

const activeType = ref(POLITY_TYPES.ORGANIZATION_FORM.type)
const nodes = ref([])
// 以解锁需求节点为键的反查表：政体节点卡片显示可解锁的操典 / 图纸
const unlockRefsByKey = ref(new Map())
const techNodes = ref([])
const eras = ref(eraFallback)
const editing = ref(null)
const preIds = ref([])
const requiredTechIds = ref([])
const loading = ref(false)

// 统一自动保存：文本框失焦、滑块/数字/前置节点变更后立即提交
const nodeAuto = createAutoSaver({
  label: '政体节点',
  read: () => editing.value ? {
    ...editing.value,
    preIds: JSON.stringify(preIds.value),
    reqTechIds: requiredTechIds.value.length ? JSON.stringify(requiredTechIds.value) : null
  } : null,
  validate: (value) => {
    if (!value?.id) return '请先创建节点，再编辑设定'
    return (value.name || '').trim() ? true : '请输入节点名称'
  },
  save: (payload) => updatePolityNode(payload.id, payload),
  onSaved: (saved) => {
    const idx = nodes.value.findIndex((n) => Number(n.id) === Number(saved.id))
    if (idx >= 0) nodes.value[idx] = saved
  },
  restore: (snapshot) => {
    const { preIds: pre, reqTechIds: req, ...rest } = snapshot
    if (editing.value?.id) editing.value = { ...rest }
    preIds.value = parsePreIds(pre || '[]')
    requiredTechIds.value = parsePreIds(req || '[]')
  }
})
const nodeCreator = createAutoCreator({
  label: '政体节点',
  create: () => createPolityNode({
    type: activeType.value,
    name: '未命名节点',
    description: '',
    destruction: 0,
    fusion: 0,
    order: 0,
    reason: 0,
    nature: 0,
    era: 'TRIBE',
    preIds: '[]',
    reqTechIds: null
  }),
  onCreated: async (created) => {
    await loadNodes()
    openNode(created)
  }
})
const nodeStatusText = computed(() => AUTOSAVE_STATUS_TEXT[nodeAuto.status.value] || '')
const nodeCreating = computed(() => nodeCreator.creating.value)

function onPreIdsChange() {
  nodeAuto.commit()
}

function onReqTechIdsChange() {
  nodeAuto.commit()
}

// 解析前置节点 ID（后端以 JSON 字符串存储）
function parsePreIds(json) {
  if (!json) return []
  try {
    const value = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(value) ? value : []
  } catch {
    return []
  }
}

// 判断把 candidate 作为当前节点的前置是否会成环
function wouldCycle(candidateId, selfId) {
  if (!selfId) return false
  const stack = [candidateId]
  const visited = new Set()
  while (stack.length) {
    const id = stack.pop()
    if (id === selfId) return true
    if (visited.has(id)) continue
    visited.add(id)
    const node = nodes.value.find((n) => n.id === id)
    if (node) stack.push(...parsePreIds(node.preIds))
  }
  return false
}

const availablePreNodes = computed(() => {
  if (!editing.value) return nodes.value
  return nodes.value.filter(
    (n) => n.id !== editing.value.id && !wouldCycle(n.id, editing.value.id)
  )
})

// dagre 自动布局：上游在前置层，下游在后续层
const flowNodes = computed(() => {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 55, ranksep: 95, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))

  const refOf = (n) => unlockRefsByKey.value.get(unlockKey(n.type, n.id)) || { drills: [], blueprints: [], enhancements: [] }
  nodes.value.forEach((n) => {
    const ref = refOf(n)
    graph.setNode(String(n.id), {
      width: 190,
      height: 104 + Math.min(4, ref.drills.length + ref.blueprints.length + (ref.enhancements?.length || 0)) * 14
    })
  })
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
    const ref = refOf(n)
    const nodeHeight = 104 + Math.min(4, ref.drills.length + ref.blueprints.length + (ref.enhancements?.length || 0)) * 14
    return {
      id: String(n.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - nodeHeight / 2 },
      data: {
        name: n.name,
        color: dom.color,
        glow: dom.glow,
        ideologyLabel: dom.label,
        ideologyValue: dom.value,
        unlockRefs: ref,
        values: ideologies.map((i) => ({ key: i.key, label: i.label, color: i.color, glow: i.glow, value: Number(n[i.key]) || 0 }))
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
    const [rows, refs] = await Promise.all([
      listPolityNodes(activeType.value),
      listUnlockReferences().catch(() => [])
    ])
    nodes.value = rows
    unlockRefsByKey.value = new Map(refs.map((r) => [unlockKey(r.unlockType, r.unlockNodeId), r]))
  } catch (e) {
    ElMessage.error('加载政体节点失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function handleTabChange() {
  editing.value = null
  if (activeType.value !== 'RACE_RIGHT') {
    loadNodes()
  }
}

function openNode(node) {
  editing.value = { ...node }
  if (!editing.value.era) editing.value.era = 'TRIBE'
  for (const item of ideologies) {
    if (editing.value[minKey(item.key)] === undefined) editing.value[minKey(item.key)] = null
  }
  preIds.value = parsePreIds(node.preIds)
  requiredTechIds.value = parsePreIds(node.reqTechIds)
  nodeAuto.reset()
}

function handleNodeClick({ node }) {
  const found = nodes.value.find((n) => String(n.id) === node.id)
  if (found) openNode(found)
}

function handleCreate() {
  nodeCreator.create()
}

async function handleDelete() {
  const node = editing.value
  try {
    await ElMessageBox.confirm(
      `确定删除节点「${node.name}」吗？与它相连的发展路线会自动重接。`,
      '删除节点',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deletePolityNode(node.id)
    ElMessage.success('节点已删除')
    editing.value = null
    await loadNodes()
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

// 点击画布空白处取消选中
function onPaneClick() {
  // 保留当前编辑，避免误触丢失
}

watch(activeType, () => { preIds.value = [] })
onMounted(async () => {
  try {
    const list = await listEras()
    if (Array.isArray(list) && list.length) eras.value = list
  } catch { /* 沿用内置时代兜底常量 */ }
  try {
    techNodes.value = await listTechNodes()
  } catch { /* 科技列表不可用时所需科技选项为空 */ }
  await loadNodes()
})
</script>

<style scoped>
.scope-hint { margin-top: 6px; font-size: 10px; color: var(--muted); line-height: 1.5; }
.polity-embedded .polity-tabs { padding: 12px 28px 0; }
.polity-embedded .polity-body { padding: 12px 28px 22px; }
</style>
