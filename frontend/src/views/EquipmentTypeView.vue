<template>
  <div :class="embedded ? 'equipment-type-embedded' : 'app-shell equipment-type-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">⛨</span>
        <div>
          <h1>装备类型</h1>
          <p>FANTASY CODEX · 装备类型志</p>
        </div>
      </div>
      <div class="topbar-meta">装备类型 → 装备类别 · 两级树形管理 · 改动自动保存</div>
    </header>

    <main class="unit-body equipment-type-body">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>装备类型树</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新增类型</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索类型或类别" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list equipment-type-list">
          <div
            v-for="row in treeRows"
            :key="row.node.id"
            class="faction-item et-node"
            :class="{ active: form && Number(form.id) === Number(row.node.id) }"
            :style="row.depth ? { paddingLeft: 10 + row.depth * 12 + 'px' } : null"
            @click="selectNode(row.node)"
          >
            <button
              v-if="row.hasChildren"
              type="button"
              class="et-toggle"
              :aria-label="collapsedIds.has(Number(row.node.id)) ? '展开装备类别' : '折叠装备类别'"
              @click.stop="toggleExpand(row.node.id)"
            >{{ collapsedIds.has(Number(row.node.id)) ? '▸' : '▾' }}</button>
            <span v-else class="et-toggle et-toggle-empty"></span>
            <div class="et-body">
              <div class="item-title">
                {{ row.node.name }}
                <span class="et-tag" :class="row.node.nodeType === 'TYPE' ? 'type' : 'category'">
                  {{ row.node.nodeType === 'TYPE' ? '装备类型' : '装备类别' }}
                </span>
              </div>
              <div v-if="row.hasChildren || row.node.nodeType === 'TYPE'" class="et-meta">
                <span>{{ row.node.childCount || 0 }} 个类别</span>
                <el-button v-if="row.node.nodeType === 'TYPE'" link type="primary" class="et-add" @click.stop="createChild(row.node)">+ 类别</el-button>
              </div>
            </div>
          </div>
          <el-empty v-if="!treeRows.length && !loading" :description="search ? '没有匹配的节点' : '暂无装备类型'" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑{{ form.nodeType === 'TYPE' ? '装备类型' : '装备类别' }}</h2>
              <p>ID #{{ form.id }} · {{ form.parentName ? '隶属 ' + form.parentName : '顶层节点' }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">⛨</span> 节点设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="节点名称">
                  <el-input v-model="form.name" maxlength="50" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="节点层级">
                  <el-radio-group v-model="form.nodeType" @change="onNodeTypeChange">
                    <el-radio-button label="TYPE">装备类型</el-radio-button>
                    <el-radio-button label="CATEGORY">装备类别</el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </el-col>
              <el-col v-if="form.nodeType === 'CATEGORY'" :span="12">
                <el-form-item label="所属装备类型">
                  <el-select v-model="form.parentId" style="width:100%" @change="auto.commit()">
                    <el-option v-for="root in roots" :key="root.id" :label="root.name" :value="root.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="同级排序">
                  <el-input-number v-model="form.sortOrder" :min="0" :max="9999" size="small" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="说明（解释这项名称的含义与内容）">
                  <el-input
                    v-model="form.description"
                    type="textarea"
                    :rows="3"
                    resize="none"
                    placeholder="解释该装备类型或类别的含义与内容……"
                    @blur="auto.commit()"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <div class="et-editor-actions">
              <el-button v-if="form.nodeType === 'TYPE'" type="primary" size="small" :icon="Plus" @click="createChild(form)">新增类别</el-button>
              <el-button type="danger" size="small" plain @click="handleDelete(form)">删除节点</el-button>
            </div>
            <p class="hint-text">装备类型位于顶层；装备类别必须隶属于一个装备类型。删除装备类型会一并删除其下所有类别。</p>
          </div>
        </template>
        <el-empty v-else description="从左侧选择节点，或点击「新增类型」" />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  listEquipmentTypes, listEquipmentTypeTree,
  createEquipmentType, updateEquipmentType, deleteEquipmentType
} from '../api/equipmentType'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

defineProps({
  embedded: { type: Boolean, default: false }
})

const loading = ref(false)
const search = ref('')
const flatNodes = ref([])
const treeData = ref([])
const form = ref(null)
const collapsedIds = ref(new Set())

const roots = computed(() => flatNodes.value.filter((n) => n.nodeType === 'TYPE'))
const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''

// 默认全部展开；搜索时保留命中节点及其祖先，保证层级路径完整
const treeRows = computed(() => {
  const q = search.value.trim().toLowerCase()
  function matches(node) {
    return (node.name || '').toLowerCase().includes(q)
      || (node.description || '').toLowerCase().includes(q)
  }
  function filterTree(nodes) {
    const result = []
    for (const node of nodes) {
      const children = filterTree(node.children || [])
      if (!q || matches(node) || children.length) result.push({ ...node, children })
    }
    return result
  }
  const source = q ? filterTree(treeData.value) : treeData.value

  const rows = []
  function walk(nodes, depth) {
    for (const node of nodes) {
      const children = node.children || []
      rows.push({ node, depth, hasChildren: children.length > 0 })
      if (children.length && (q || !collapsedIds.value.has(Number(node.id)))) walk(children, depth + 1)
    }
  }
  walk(source, 0)
  return rows
})

function toPayload(value) {
  const payload = { ...value }
  delete payload.parentName
  delete payload.childCount
  delete payload.createdAt
  delete payload.updatedAt
  return payload
}

const auto = createAutoSaver({
  label: '装备类型',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先创建节点'
    if (!value.name || !value.name.trim()) return '节点名称不能为空'
    if (value.nodeType === 'CATEGORY' && value.parentId == null) return '请选择所属装备类型'
    return true
  },
  build: toPayload,
  save: (payload) => updateEquipmentType(payload.id, payload),
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '装备类型',
  create: () => createEquipmentType({
    nodeType: 'TYPE', parentId: null, name: '未命名装备类型', description: '', sortOrder: null
  }),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectNode(node) {
  form.value = {
    id: node.id,
    parentId: node.parentId ?? null,
    nodeType: node.nodeType || (node.parentId ? 'CATEGORY' : 'TYPE'),
    name: node.name,
    description: node.description || '',
    sortOrder: node.sortOrder ?? 0,
    parentName: node.parentName || '',
    childCount: node.childCount || 0
  }
  auto.reset()
}

function selectById(id) {
  const found = flatNodes.value.find((n) => Number(n.id) === Number(id))
  if (found) selectNode(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

function onNodeTypeChange(type) {
  if (type === 'TYPE') {
    form.value.parentId = null
  } else if (form.value.parentId == null && roots.value.length) {
    form.value.parentId = roots.value[0].id
  }
  auto.commit()
}

async function createChild(parent) {
  try {
    const created = await createEquipmentType({
      nodeType: 'CATEGORY', parentId: parent.id, name: '未命名装备类别', description: '', sortOrder: null
    })
    await refresh()
    collapsedIds.value = new Set([...collapsedIds.value].filter((id) => Number(id) !== Number(parent.id)))
    selectById(created.id)
    ElMessage.success('已新增装备类别')
  } catch (e) {
    ElMessage.error('新增装备类别失败：' + e.message)
  }
}

async function handleDelete(node) {
  const count = node.childCount || 0
  const extra = node.nodeType === 'TYPE' && count ? `将同时删除其下 ${count} 个装备类别，` : ''
  try {
    await ElMessageBox.confirm(`确定删除「${node.name}」吗？${extra}此操作不可撤销。`, '删除节点', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteEquipmentType(node.id)
  ElMessage.success('节点已删除')
  if (form.value && Number(form.value.id) === Number(node.id)) form.value = null
  await refresh()
}

function toggleExpand(id) {
  const next = new Set(collapsedIds.value)
  const key = Number(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsedIds.value = next
}

async function refresh() {
  const [rows, tree] = await Promise.all([listEquipmentTypes(), listEquipmentTypeTree()])
  flatNodes.value = rows
  treeData.value = tree
}

onMounted(async () => {
  loading.value = true
  try {
    await refresh()
  } catch (e) {
    ElMessage.error('加载装备类型失败：' + e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.equipment-type-embedded {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
}

.equipment-type-body {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 20px 28px 26px;
}

.equipment-type-body .unit-sidebar {
  width: 280px;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(22, 26, 46, 0.7);
}

.equipment-type-body .faction-list { padding: 6px 8px; }
.equipment-type-body .faction-item { padding: 7px 10px; margin-bottom: 4px; border-radius: 8px; }
.equipment-type-body .item-title { font-size: 13px; margin-bottom: 0; line-height: 18px; }
.equipment-type-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
.equipment-type-body .panel-head { padding: 14px 14px 10px; }
.equipment-type-body .list-search { padding: 10px 10px 6px; }

.hint-text {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  margin: 8px 0 0;
}

.et-node {
  display: flex;
  align-items: flex-start;
  gap: 4px;
}

.et-toggle {
  flex-shrink: 0;
  width: 16px;
  height: 18px;
  margin-top: 0;
  padding: 0;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: var(--muted);
  font-size: 12px;
  line-height: 18px;
  text-align: center;
  cursor: pointer;
  transition: 0.15s;
}

.et-toggle:hover {
  color: var(--gold);
  background: rgba(216, 180, 90, 0.1);
}

.et-toggle-empty {
  cursor: default;
}

.et-toggle-empty:hover {
  color: var(--muted);
  background: transparent;
}

.et-body {
  flex: 1;
  min-width: 0;
}

.et-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
}

.et-tag.type {
  color: #d8b45a;
  background: rgba(216, 180, 90, 0.12);
}

.et-tag.category {
  color: #3b82f6;
  background: rgba(59, 130, 246, 0.12);
}

.et-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 3px;
  font-size: 11px;
  color: var(--muted);
}

.et-add {
  padding: 0;
  font-size: 11px;
}

.et-editor-actions {
  display: flex;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 1100px) {
  .equipment-type-body { padding: 14px 16px 20px; gap: 12px; }
}
</style>
