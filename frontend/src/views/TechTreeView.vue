<template>
  <div :class="embedded ? 'polity-shell tech-shell tech-embedded' : 'polity-shell tech-shell'">
    <div v-if="!embedded" class="polity-header">
      <div>
        <h2>科技树</h2>
        <p>每张标签卡是一条独立的 DAG 演化路线：每项理念产出可自由设定（0~10 点），并由阵营理念限制解锁。</p>
      </div>
      <div class="tech-header-tip">单项产出 <strong>0~10</strong> 点 · 合计不限</div>
    </div>

    <!-- 科技树标签卡：每张卡是一张独立画布 -->
    <div class="tech-tree-tabs">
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
        <span class="tt-actions" @click.stop>
          <el-button link size="small" :icon="EditPen" title="重命名标签卡" @click="renameTreeClick(tree)" />
          <el-button link size="small" :icon="Delete" title="删除标签卡" :disabled="trees.length <= 1" @click="deleteTreeClick(tree)" />
        </span>
      </button>
      <button type="button" class="tech-tree-tab add" @click="createTreeClick">
        <span class="tt-plus">＋</span> 新增标签卡
      </button>
      <span class="tech-tree-tabs-meta">共 {{ trees.length }} 张标签卡</span>
    </div>

    <div class="polity-body">
      <!-- 左：DAG 图谱 -->
      <div class="graph-area">
        <div class="graph-toolbar">
          <span class="graph-caption">{{ activeTreeName }} · 共 {{ nodes.length }} 个节点</span>
          <el-button type="primary" size="small" :icon="Plus" :loading="nodeCreating" @click="handleCreate">新增科技</el-button>
        </div>
        <div class="graph-canvas" v-loading="loading">
          <VueFlow
            v-if="nodes.length"
            :nodes="flowNodes"
            :edges="flowEdges"
            :min-zoom="0.25"
            :max-zoom="1.8"
            fit-view-on-init
            @node-click="handleNodeClick"
            @pane-click="onPaneClick"
          >
            <template #node-custom="{ data }">
              <div class="polity-node tech-node" :style="{ borderColor: data.color, '--node-glow': data.glow }">
                <div class="node-name">{{ data.name }}</div>
                <div class="node-era" :style="{ color: data.eraColor }">{{ data.eraName }}</div>
                <div class="node-values">
                  <span
                    v-for="v in data.values"
                    :key="v.key"
                    :style="ideologyValueStyle(v, v.value)"
                    :title="v.label + ' +' + v.value"
                  >{{ v.value }}</span>
                </div>
                <div v-if="data.limitCount" class="node-limit">限制 {{ data.limitCount }} 项</div>
                <UnlockRefs :drills="data.unlockRefs.drills" :blueprints="data.unlockRefs.blueprints" :enhancements="data.unlockRefs.enhancements" />
              </div>
            </template>
            <Background :gap="20" :size="1" color="#2a3150" />
            <GraphControls />
          </VueFlow>
          <el-empty v-else-if="!loading" description="暂无科技节点，点击「新增科技」开始设计" />
        </div>
      </div>

      <!-- 右：科技编辑台 -->
      <aside class="node-editor">
        <template v-if="editing">
          <div class="editor-title">
            <span>雕琢科技</span>
            <div class="title-actions">
              <span class="autosave-state" :class="nodeAuto.status"><i></i>{{ nodeStatusText }}</span>
              <el-button link type="danger" :icon="Delete" @click="handleDelete">删除</el-button>
            </div>
          </div>

          <el-form :model="editing" label-position="top" class="node-form">
            <el-form-item label="所属科技树">
              <el-select v-model="editing.treeId" placeholder="选择标签卡" class="tree-select" @change="onTreeIdChange">
                <el-option v-for="tree in trees" :key="tree.id" :label="tree.name" :value="tree.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="所属时代">
              <el-select v-model="editing.era" placeholder="选择时代" class="tree-select" @change="nodeAuto.commit()">
                <el-option v-for="e in eras" :key="e.code" :label="e.range ? `${e.name}（${e.range}）` : e.name" :value="e.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="科技名称">
              <el-input v-model="editing.name" placeholder="例如：灌溉农业" maxlength="50" @blur="nodeAuto.commit()" />
            </el-form-item>
            <el-form-item label="科技说明">
              <el-input v-model="editing.description" type="textarea" :rows="2" placeholder="解释这项科技的名称与内容……" @blur="nodeAuto.commit()" />
            </el-form-item>

            <div v-if="ideologyEnabled" class="form-subtitle">
              理念产出 <small>单项 0~10 点，五项合计不限</small>
              <span class="effect-total">合计 {{ effectTotal }}</span>
            </div>
            <div v-if="ideologyEnabled" class="ideology-rows">
              <div v-for="item in ideologies" :key="item.key" class="ideology-row">
                <span class="row-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}</span>
                <el-slider
                  v-model="editing[item.key]"
                  :min="0"
                  :max="10"
                  :show-tooltip="false"
                  class="row-slider"
                  :style="{ '--row-accent': item.color, '--row-glow': item.glow }"
                  @change="nodeAuto.commit()"
                />
                <el-input-number v-model="editing[item.key]" :min="0" :max="10" :controls="false" size="small" class="row-num" @change="nodeAuto.commit()" />
              </div>
            </div>

            <div v-if="ideologyEnabled" class="form-subtitle">
              选择限制
              <small>单项 0~200 点，留空不限；五项合计不限</small>
            </div>
            <div v-if="ideologyEnabled" class="tech-limits">
              <div v-for="item in ideologies" :key="item.key" class="limit-row">
                <span class="row-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}</span>
                <el-input-number
                  v-model="editing[minKey(item.key)]"
                  :min="0"
                  :max="200"
                  :controls="false"
                  value-on-clear="null"
                  placeholder="至少达到"
                  size="small"
                  class="limit-input"
                  @change="nodeAuto.commit()"
                />
              </div>
            </div>

            <el-form-item label="前置科技（发展来源，可多选）" class="pre-item">
              <el-select
                v-model="preIds"
                multiple
                filterable
                collapse-tags
                placeholder="选择这项科技由哪些科技发展而来"
                class="pre-select"
                @change="onPreIdsChange"
              >
                <el-option v-for="n in availablePreNodes" :key="n.id" :label="n.name" :value="n.id" />
              </el-select>
            </el-form-item>

            <div class="form-actions">
              <el-button @click="editing = null">关闭</el-button>
            </div>
          </el-form>
        </template>
        <el-empty v-else description="点击图谱中的节点进行雕琢，或新增一项科技" />
      </aside>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { VueFlow, MarkerType } from '@vue-flow/core'
import { Background } from '@vue-flow/background'
import GraphControls from '../components/GraphControls.vue'
import UnlockRefs from '../components/UnlockRefs.vue'
import dagre from '@dagrejs/dagre'
import { Plus, Delete, EditPen } from '@element-plus/icons-vue'
import {
  listTechNodes, createTechNode, updateTechNode, deleteTechNode,
  listTechTrees, createTechTree, updateTechTree, deleteTechTree
} from '../api/tech'
import {
  IDEOLOGIES as ideologies,
  dominantIdeology as dominant,
  ideologyValueStyle
} from '../utils/ideologies'
import { parsePreIds, limitCount, minKey } from '../utils/techTree'
import { ideologyEnabled } from '../utils/globalConfig'
import { unlockKey } from '../utils/units'
import { listUnlockReferences } from '../api/unit'
import { ERAS as eraFallback, eraName as fallbackEraName, eraColor } from '../utils/eras'
import { listEras } from '../api/era'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

defineProps({
  embedded: { type: Boolean, default: false }
})

const eras = ref(eraFallback)

const trees = ref([])
const activeTreeId = ref(null)
const allNodes = ref([])
// 以解锁需求节点为键的反查表：科技节点卡片显示可解锁的操典 / 图纸
const unlockRefsByKey = ref(new Map())
// 当前标签卡下的节点：画布、前置候选、统计均以此为准
const nodes = computed(() => allNodes.value.filter((n) => Number(n.treeId) === Number(activeTreeId.value)))
const editing = ref(null)
const preIds = ref([])
const loading = ref(false)

const activeTree = computed(() => trees.value.find((t) => Number(t.id) === Number(activeTreeId.value)))
const activeTreeName = computed(() => activeTree.value?.name || '科技发展路线')

function nodeCountOf(treeId) {
  return allNodes.value.filter((n) => Number(n.treeId) === Number(treeId)).length
}

// 统一自动保存：文本框失焦、滑块/数字/前置节点变更后立即提交
const nodeAuto = createAutoSaver({
  label: '科技',
  read: () => editing.value ? { ...editing.value, preIds: JSON.stringify(preIds.value) } : null,
  validate: (value) => {
    if (!value?.id) return '请先创建科技，再编辑设定'
    if (!(value.name || '').trim()) return '请输入科技名称'
    for (const item of ideologies) {
      const effect = Number(value[item.key]) || 0
      if (effect < 0 || effect > 10) return `${item.label}产出必须在 0 到 10 之间`
    }
    return true
  },
  save: (payload) => updateTechNode(payload.id, payload),
  onSaved: (saved) => {
    const idx = allNodes.value.findIndex((n) => Number(n.id) === Number(saved.id))
    if (idx >= 0) allNodes.value[idx] = saved
    // 若节点被移出当前标签卡，关闭编辑器避免留在一张看不见节点的画布上
    if (Number(saved.treeId) !== Number(activeTreeId.value)) editing.value = null
  },
  restore: (snapshot) => {
    const { preIds: pre, ...rest } = snapshot
    if (editing.value?.id) editing.value = { ...rest }
    preIds.value = parsePreIds(pre || '[]')
  }
})
// 新建科技直接落库：默认五项产出均为 0，由设计者自行分配
const nodeCreator = createAutoCreator({
  label: '科技',
  create: () => createTechNode(emptyTech()),
  onCreated: async (created) => {
    await loadNodes()
    openNode(created)
  }
})
const nodeStatusText = computed(() => AUTOSAVE_STATUS_TEXT[nodeAuto.status.value] || '')
const nodeCreating = computed(() => nodeCreator.creating.value)

function emptyTech() {
  const seed = {
    name: '未命名科技',
    description: '',
    treeId: activeTreeId.value,
    era: 'TRIBE',
    preIds: '[]',
    destruction: 0,
    fusion: 0,
    order: 0,
    reason: 0,
    nature: 0
  }
  for (const item of ideologies) {
    seed[minKey(item.key)] = null
  }
  return seed
}

function onPreIdsChange() {
  nodeAuto.commit()
}

const effectTotal = computed(() => {
  if (!editing.value) return 0
  return ideologies.reduce((sum, item) => sum + (Number(editing.value[item.key]) || 0), 0)
})

// 判断把 candidate 作为当前节点的前置是否会成环
function wouldCycle(candidateId, selfId) {
  if (!selfId) return false
  const stack = [candidateId]
  const visited = new Set()
  while (stack.length) {
    const id = stack.pop()
    if (Number(id) === Number(selfId)) return true
    if (visited.has(id)) continue
    visited.add(id)
    const node = nodes.value.find((n) => Number(n.id) === Number(id))
    if (node) stack.push(...parsePreIds(node.preIds))
  }
  return false
}

const availablePreNodes = computed(() => {
  if (!editing.value) return nodes.value
  return nodes.value.filter(
    (n) => Number(n.id) !== Number(editing.value.id) && !wouldCycle(n.id, editing.value.id)
  )
})

const flowNodes = computed(() => {
  const graph = new dagre.graphlib.Graph()
  graph.setGraph({ rankdir: 'TB', nodesep: 55, ranksep: 100, marginx: 20, marginy: 20 })
  graph.setDefaultEdgeLabel(() => ({}))

  const refOf = (n) => unlockRefsByKey.value.get(unlockKey('TECH', n.id)) || { drills: [], blueprints: [], enhancements: [] }
  nodes.value.forEach((n) => {
    const ref = refOf(n)
    graph.setNode(String(n.id), {
      width: 190,
      height: 94 + Math.min(4, ref.drills.length + ref.blueprints.length + (ref.enhancements?.length || 0)) * 14
    })
  })
  nodes.value.forEach((n) => {
    parsePreIds(n.preIds).forEach((pid) => {
      if (nodes.value.some((x) => Number(x.id) === Number(pid))) {
        graph.setEdge(String(pid), String(n.id))
      }
    })
  })
  dagre.layout(graph)

  return nodes.value.map((n) => {
    const pos = graph.node(String(n.id)) || { x: 100, y: 100 }
    const dom = dominant(n)
    const ref = refOf(n)
    const nodeHeight = 94 + Math.min(4, ref.drills.length + ref.blueprints.length + (ref.enhancements?.length || 0)) * 14
    return {
      id: String(n.id),
      type: 'custom',
      position: { x: pos.x - 95, y: pos.y - nodeHeight / 2 },
      data: {
        name: n.name,
        color: dom.color,
        glow: dom.glow,
        eraName: eras.value.find((e) => e.code === n.era)?.name || fallbackEraName(n.era || 'TRIBE'),
        eraColor: eraColor(n.era || 'TRIBE'),
        limitCount: limitCount(n),
        unlockRefs: ref,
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
      if (nodes.value.some((x) => Number(x.id) === Number(pid))) {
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
      listTechNodes(),
      listUnlockReferences().catch(() => [])
    ])
    allNodes.value = rows
    unlockRefsByKey.value = new Map(refs.map((r) => [unlockKey(r.unlockType, r.unlockNodeId), r]))
  } catch (e) {
    ElMessage.error('加载科技树失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function loadTrees() {
  try {
    trees.value = await listTechTrees()
    if (!trees.value.some((t) => Number(t.id) === Number(activeTreeId.value))) {
      activeTreeId.value = trees.value[0]?.id ?? null
    }
  } catch (e) {
    ElMessage.error('加载科技树标签卡失败：' + e.message)
  }
}

/** 切换标签卡：关闭当前编辑器，避免跨卡编辑 */
function switchTree(treeId) {
  if (Number(treeId) === Number(activeTreeId.value)) return
  activeTreeId.value = treeId
  editing.value = null
}

async function createTreeClick() {
  try {
    const { value } = await ElMessageBox.prompt('为新标签卡起个名字，例如「战争」或「探索」。', '新增科技树标签卡', {
      confirmButtonText: '创建',
      cancelButtonText: '取消',
      inputPlaceholder: '请输入标签卡名称',
      inputValidator: (v) => (v && v.trim() ? true : '标签卡名称不能为空'),
      inputPattern: /\S/,
      inputErrorMessage: '标签卡名称不能为空'
    })
    const created = await createTechTree({ name: value.trim(), description: '', color: '#8b5cf6', sortOrder: trees.value.length })
    trees.value.push(created)
    switchTree(created.id)
    ElMessage.success('标签卡已创建')
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('创建失败：' + e.message)
  }
}

async function renameTreeClick(tree) {
  try {
    const { value } = await ElMessageBox.prompt('修改标签卡名称', '重命名科技树标签卡', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValue: tree.name,
      inputValidator: (v) => (v && v.trim() ? true : '标签卡名称不能为空')
    })
    const saved = await updateTechTree(tree.id, { ...tree, name: value.trim() })
    const idx = trees.value.findIndex((t) => Number(t.id) === Number(tree.id))
    if (idx >= 0) trees.value[idx] = saved
    ElMessage.success('标签卡已重命名')
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('重命名失败：' + e.message)
  }
}

async function deleteTreeClick(tree) {
  const targets = trees.value.filter((t) => Number(t.id) !== Number(tree.id))
  if (!targets.length) {
    ElMessage.warning('至少需要保留一张标签卡')
    return
  }
  const count = nodeCountOf(tree.id)
  try {
    const { value: targetId } = await ElMessageBox.prompt(
      count
        ? `标签卡「${tree.name}」下有 ${count} 个科技节点，删除后将迁移到目标标签卡。请输入目标标签卡的 ID：\n${targets.map((t) => `${t.id} = ${t.name}`).join('\n')}`
        : `确定删除标签卡「${tree.name}」吗？`,
      '删除科技树标签卡',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning',
        inputValue: String(targets[0].id),
        inputValidator: (v) => (targets.some((t) => String(t.id) === String(v)) ? true : '请输入有效的目标标签卡 ID')
      }
    )
    await deleteTechTree(tree.id, targetId)
    const removedId = tree.id
    trees.value = trees.value.filter((t) => Number(t.id) !== Number(removedId))
    if (Number(activeTreeId.value) === Number(removedId)) activeTreeId.value = targets[0].id
    editing.value = null
    await loadNodes()
    ElMessage.success('标签卡已删除，科技节点已迁移')
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('删除失败：' + e.message)
  }
}

/** 修改节点所属标签卡：后端校验前置同卡并清理跨卡引用 */
function onTreeIdChange() {
  nodeAuto.commit()
}

function openNode(node) {
  editing.value = { ...node }
  preIds.value = parsePreIds(node.preIds)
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
      `确定删除科技「${node.name}」吗？后续科技的依赖关系与阵营的该科技记录会一并清理。`,
      '删除科技',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deleteTechNode(node.id)
    ElMessage.success('科技已删除')
    editing.value = null
    await loadNodes()
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

function onPaneClick() {
  // 保留当前编辑，避免误触丢失
}

onMounted(async () => {
  try {
    const res = await listEras()
    const list = Array.isArray(res) ? res : (res?.data || res?.data?.list)
    if (Array.isArray(list) && list.length) eras.value = list
  } catch { /* 目录接口不可用时沿用内置兜底常量 */ }
  await loadTrees()
  await loadNodes()
})
</script>

<style scoped>
/* 标签卡改为左侧竖排：头部通栏，下方左侧标签栏、右侧图谱 + 编辑台 */
.polity-shell.tech-shell {
  display: grid;
  grid-template-columns: 190px minmax(0, 1fr);
  grid-template-rows: auto minmax(0, 1fr);
}
.polity-shell.tech-shell > .polity-header { grid-column: 1 / -1; }
.polity-shell.tech-shell > .tech-tree-tabs {
  grid-column: 1;
  grid-row: 2;
  flex-direction: column;
  flex-wrap: nowrap;
  align-items: stretch;
  align-content: flex-start;
  gap: 5px;
  padding: 12px 10px;
  border-bottom: none;
  border-right: 1px solid var(--border);
  overflow-y: auto;
  min-height: 0;
  scrollbar-width: none;
}
.polity-shell.tech-shell > .tech-tree-tabs::-webkit-scrollbar { display: none; }
.polity-shell.tech-shell > .polity-body {
  grid-column: 2;
  grid-row: 2;
  padding: 0 28px 22px 18px;
}
.polity-shell.tech-shell.tech-embedded { grid-template-rows: minmax(0, 1fr); }
.polity-shell.tech-shell.tech-embedded > .tech-tree-tabs { grid-row: 1; }
.polity-shell.tech-shell.tech-embedded > .polity-body { grid-row: 1; }

.tech-tree-tabs {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 8px 28px 8px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.tech-tree-tab {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: transparent;
  border: 1px solid var(--border);
  border-bottom: 2px solid transparent;
  color: var(--muted);
  padding: 4px 9px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  white-space: nowrap;
  transition: 0.15s;
}
.tech-shell .tech-tree-tab { width: 100%; justify-content: flex-start; text-align: left; }
.tech-shell .tt-actions { margin-left: auto; }

.tech-tree-tab:hover { color: var(--text); }

.tech-tree-tab.active {
  color: var(--tab-accent);
  border-color: rgba(216, 180, 90, 0.22);
  border-bottom-color: var(--tab-accent);
  background: rgba(216, 180, 90, 0.07);
}

.tt-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--tab-accent);
  box-shadow: 0 0 8px var(--tab-accent);
}

.tt-count {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
  color: var(--muted);
}

.tt-actions {
  display: none;
  align-items: center;
  gap: 2px;
  margin-left: 2px;
}

.tech-tree-tab:hover .tt-actions,
.tech-tree-tab.active .tt-actions { display: inline-flex; }
.tt-actions .el-button { padding: 1px; margin: 0; font-size: 11px; }
.tech-tree-tab.add { color: var(--gold); border-style: dashed; border-color: var(--border); }
.tt-plus { font-size: 15px; line-height: 1; }
.tech-tree-tabs-meta { font-size: 11px; color: var(--muted); white-space: nowrap; padding: 4px 6px; }
.tree-select { width: 100%; }
@media (max-width: 1280px) {
  .polity-shell.tech-shell { grid-template-columns: 156px minmax(0, 1fr); }
  .tech-shell :deep(.node-editor) { width: 288px; padding: 14px; }
  .polity-shell.tech-shell > .polity-body { padding-right: 18px; padding-left: 12px; }
}
@media (max-width: 980px) {
  .polity-shell.tech-shell { grid-template-columns: 132px minmax(0, 1fr); }
  .tech-shell :deep(.node-editor) { width: 232px; }
  .tech-shell .tech-tree-tabs-meta { display: none; }
}
</style>
