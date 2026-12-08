<template>
  <div class="building-page">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">⌂</span>
        <div>
          <h1>建筑</h1>
          <p>FANTASY CODEX · 建筑志</p>
        </div>
      </div>
      <div class="topbar-meta">建筑全局库 · 多条件同时满足才解锁 · 改动自动保存</div>
    </header>

    <main class="building-body">
      <aside class="building-sidebar">
        <div class="panel-head">
          <h2>建筑</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新建建筑</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索建筑名称或说明" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div v-for="row in filtered" :key="row.id" class="faction-item building-node"
               :class="{ active: form && Number(form.id) === Number(row.id) }" @click="selectRow(row)">
            <span class="building-dot" />
            <div class="building-item-main">
              <div class="item-title">{{ row.name }}</div>
              <div class="building-sub">
                <span>{{ row.category || '未分类' }}</span>
                <span class="building-sub-sep">·</span>
                <span>{{ (row.conditions || []).length }} 项解锁条件</span>
              </div>
              <div v-if="statusMap[row.id]" class="building-flag"
                   :class="statusMap[row.id].unlocked ? 'ok' : 'locked'">
                {{ statusMap[row.id].unlocked ? '已解锁' : '未解锁' }}
              </div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(row)" />
          </div>
          <el-empty v-if="!filtered.length && !loading" :description="search ? '没有匹配的建筑' : '暂无建筑'" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑建筑</h2>
              <p>ID #{{ form.id }} · {{ form.code || '未设置标识' }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">✦</span> 建筑设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="建筑名称">
                  <el-input v-model="form.name" maxlength="60" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="稳定标识">
                  <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="建筑类别">
                  <el-select v-model="form.category" style="width:100%" @change="auto.commit()">
                    <el-option v-for="c in BUILDING_CATEGORIES" :key="c" :label="c" :value="c" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="说明（解释这座建筑名称的含义与内容）">
                  <el-input v-model="form.description" type="textarea" :rows="3" resize="none"
                            placeholder="解释这座建筑是什么、为何如此命名……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="效果说明">
                  <el-input v-model="form.effect" type="textarea" :rows="2" resize="none"
                            placeholder="这座建筑建成后带来的作用……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">⚿</span> 解锁条件</div>
            <p class="hint-text">以下条件为「且」关系：必须全部满足，阵营才能使用这座建筑。一项条件都不设则视为无条件解锁。</p>
            <div class="condition-list">
              <div v-for="(condition, index) in form.conditions" :key="index" class="condition-row">
                <span class="condition-index">{{ index + 1 }}</span>
                <span class="condition-type">{{ buildingConditionTypeName(condition.type) }}</span>
                <span class="condition-value">{{ buildingConditionText(condition) }}</span>
                <el-button link type="danger" size="small" @click="removeCondition(index)">移除</el-button>
              </div>
              <div v-if="!form.conditions.length" class="condition-empty">暂无条件 · 当前所有阵营均可解锁</div>
            </div>
            <div class="condition-add">
              <el-select v-model="eraDraft" placeholder="选择阵营时代" style="width: 170px">
                <el-option v-for="era in ERAS" :key="era.code" :label="era.name" :value="era.code" />
              </el-select>
              <el-button plain :disabled="!eraDraft" @click="addEraCondition">＋ 时代条件</el-button>
              <el-button plain :icon="Lock" @click="nodePickerOpen = true">＋ 选择节点条件</el-button>
            </div>
            <p class="hint-text">节点条件包括科技、组织形态、权力制度、议政制度、文化与信仰。文化需为官方 / 认可，信仰需为国教 / 认可。</p>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">⚑</span> 阵营解锁预览</div>
            <el-row :gutter="20" align="middle">
              <el-col :span="12">
                <el-form-item label="选择阵营">
                  <el-select v-model="factionId" style="width:100%" clearable placeholder="按阵营时代与设定计算解锁状态">
                    <el-option v-for="f in factions" :key="f.id" :label="f.name" :value="f.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <span v-if="factionId" class="autosave-state saved"><i></i>{{ unlockedCount }} / {{ rows.length }} 座已解锁</span>
                <span v-else class="hint-text">选择阵营后显示该阵营的解锁状态。</span>
              </el-col>
            </el-row>
            <div v-if="currentStatus && factionId" class="status-conditions">
              <div v-for="(c, i) in currentStatus.conditions" :key="i"
                   class="status-condition" :class="c.met ? 'met' : 'unmet'">
                <span>{{ c.met ? '✓' : '✕' }}</span>
                {{ c.label }} · {{ c.name }}
              </div>
              <div v-if="!currentStatus.conditions.length" class="condition-empty">该建筑无解锁条件，所有阵营均可使用。</div>
            </div>
          </div>
        </template>
        <el-empty v-else description="从左侧选择建筑，或点击「新建建筑」" />
      </section>
    </main>

    <UnlockNodePickerDialog
      :open="nodePickerOpen"
      :type-options="BUILDING_NODE_TYPES"
      :tech-nodes="techNodes"
      :polity-nodes="polityNodes"
      :cultures="cultures"
      :faiths="faiths"
      @update:open="nodePickerOpen = $event"
      @selected="onNodePicked"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Lock, Plus, Search } from '@element-plus/icons-vue'
import {
  listBuildings, createBuilding, updateBuilding, deleteBuilding, listBuildingUnlockStatus
} from '../api/building'
import { listFactions } from '../api/faction'
import { listTechNodes } from '../api/tech'
import { listCultures } from '../api/culture'
import { listFaiths } from '../api/faith'
import { listPolityNodes, POLITY_TYPES } from '../api/polity'
import UnlockNodePickerDialog from '../components/UnlockNodePickerDialog.vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { ERAS, eraName } from '../utils/eras'
import {
  BUILDING_CATEGORIES, BUILDING_NODE_TYPES, buildingConditionText, buildingConditionTypeName
} from '../utils/buildings'

const props = defineProps({
  embedded: { type: Boolean, default: false }
})

const loading = ref(false)
const search = ref('')
const rows = ref([])
const form = ref(null)
const factions = ref([])
const factionId = ref(null)
const statuses = ref([])
const techNodes = ref([])
const cultures = ref([])
const faiths = ref([])
const polityNodes = ref({ ORGANIZATION_FORM: [], POWER_SYSTEM: [], COUNCIL_SYSTEM: [] })
const eraDraft = ref('')
const nodePickerOpen = ref(false)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const filtered = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return rows.value
  return rows.value.filter((row) => (row.name || '').toLowerCase().includes(q)
    || (row.description || '').toLowerCase().includes(q)
    || (row.category || '').toLowerCase().includes(q))
})
const statusMap = computed(() => {
  const map = {}
  statuses.value.forEach((s) => { map[s.buildingId] = s })
  return map
})
const currentStatus = computed(() => form.value ? statusMap.value[form.value.id] : null)
const unlockedCount = computed(() => statuses.value.filter((s) => s.unlocked).length)

function toForm(row) {
  return {
    id: row.id,
    code: row.code || '',
    name: row.name || '',
    description: row.description || '',
    category: row.category || '',
    effect: row.effect || '',
    conditions: (row.conditions || []).map((c) => ({
      type: c.type, eraCode: c.eraCode || null, nodeId: c.nodeId || null, nodeName: c.nodeName || ''
    }))
  }
}

function conditionKey(condition) {
  return condition.type === 'ERA'
    ? `ERA#${condition.eraCode}`
    : `${condition.type}#${condition.nodeId}`
}

const auto = createAutoSaver({
  label: '建筑',
  read: () => form.value,
  validate: (v) => {
    if (!v?.id) return '请先创建建筑'
    if (!v.name || !v.name.trim()) return '建筑名称不能为空'
    return true
  },
  build: (v) => ({
    id: v.id,
    code: v.code || null,
    name: v.name,
    description: v.description || '',
    category: v.category || null,
    effect: v.effect || '',
    conditions: (v.conditions || []).map((c) => ({
      type: c.type, eraCode: c.eraCode || null, nodeId: c.nodeId || null
    }))
  }),
  save: (payload) => updateBuilding(payload.id, payload),
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '建筑',
  create: () => createBuilding({
    code: `BLD_${Date.now()}`,
    name: '未命名建筑',
    description: '',
    category: '',
    effect: '',
    conditions: []
  }),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectRow(row) {
  form.value = toForm(row)
  eraDraft.value = ''
  auto.reset()
}

function selectById(id) {
  const found = rows.value.find((row) => Number(row.id) === Number(id))
  if (found) selectRow(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

function addEraCondition() {
  if (!form.value || !eraDraft.value) return
  const condition = { type: 'ERA', eraCode: eraDraft.value, nodeId: null, nodeName: eraName(eraDraft.value) }
  if (form.value.conditions.some((c) => conditionKey(c) === conditionKey(condition))) {
    ElMessage.warning('该时代条件已存在')
    return
  }
  form.value.conditions.push(condition)
  eraDraft.value = ''
  auto.commit()
}

function onNodePicked({ type, node, label }) {
  if (!form.value || !node) return
  const condition = { type, eraCode: null, nodeId: node.id, nodeName: node.name }
  if (form.value.conditions.some((c) => conditionKey(c) === conditionKey(condition))) {
    ElMessage.warning('该条件已存在')
    return
  }
  form.value.conditions.push(condition)
  auto.commit()
  ElMessage.success(`已添加条件：${label}`)
}

function removeCondition(index) {
  if (!form.value) return
  form.value.conditions.splice(index, 1)
  auto.commit()
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除建筑「${row.name}」吗？其解锁条件会一并删除。`, '删除建筑', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteBuilding(row.id)
  ElMessage.success('建筑已删除')
  if (form.value && Number(form.value.id) === Number(row.id)) form.value = null
  await refresh()
}

async function refresh() {
  rows.value = await listBuildings()
  if (factionId.value) await refreshStatuses()
}

async function refreshStatuses() {
  if (!factionId.value) {
    statuses.value = []
    return
  }
  statuses.value = await listBuildingUnlockStatus(factionId.value)
}

watch(factionId, () => { refreshStatuses() })

onMounted(async () => {
  loading.value = true
  try {
    const [buildingRows, techRows, cultureRows, faithRows, factionRows] = await Promise.all([
      listBuildings(),
      listTechNodes().catch(() => []),
      listCultures().catch(() => []),
      listFaiths().catch(() => []),
      listFactions().catch(() => [])
    ])
    rows.value = buildingRows
    techNodes.value = techRows
    cultures.value = cultureRows
    faiths.value = faithRows
    factions.value = factionRows
    const polity = {}
    await Promise.all(Object.keys(POLITY_TYPES).map(async (type) => {
      polity[type] = await listPolityNodes(type).catch(() => [])
    }))
    polityNodes.value = polity
    if (rows.value.length) selectRow(rows.value[0])
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.building-page {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* 左右分栏：侧栏卡片 + 右侧编辑台，各自独立滚动。
   原先复用的 unit-body / unit-sidebar / hint-text 定义在 UnitView 的 scoped 里，
   建筑页拿不到，这里改为本页自有样式。 */
.building-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 20px 28px 26px;
}

.building-sidebar {
  width: 280px;
  flex-shrink: 0;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(22, 26, 46, 0.7);
  display: flex;
  flex-direction: column;
}

.building-body .faction-list { padding: 8px 10px; }
.building-body .faction-item { padding: 10px 14px; margin-bottom: 6px; }
.building-body .item-title { font-size: 14px; margin-bottom: 3px; }
.building-body .editor { padding: 0 4px; min-width: 0; }
.building-body .panel-head { padding: 14px 14px 10px; }
.building-body .list-search { padding: 10px 10px 6px; }

.hint-text {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  margin: 8px 0 0;
}

@media (max-width: 960px) {
  .building-body { padding: 14px 16px 20px; gap: 12px; }
  .building-sidebar { width: 240px; }
}

.building-node {
  align-items: flex-start;
}

.building-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--gold, #d8b45a);
  margin-top: 5px;
  flex: 0 0 auto;
}

.building-item-main {
  min-width: 0;
  flex: 1;
}

.building-sub {
  font-size: 11px;
  color: var(--muted);
  display: flex;
  gap: 4px;
  margin-top: 2px;
}

.building-sub-sep {
  opacity: .6;
}

.building-flag {
  margin-top: 4px;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 10px;
  display: inline-block;
}

.building-flag.ok {
  color: #7bd8a0;
  border: 1px solid rgba(123, 216, 160, .35);
}

.building-flag.locked {
  color: var(--muted);
  border: 1px solid var(--border);
}

.condition-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 8px 0;
}

.condition-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: rgba(13, 15, 28, .5);
}

.condition-index {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: rgba(216, 180, 90, .12);
  color: var(--gold, #d8b45a);
  font-size: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
}

.condition-type {
  color: var(--gold, #d8b45a);
  font-size: 12px;
  flex: 0 0 84px;
}

.condition-value {
  flex: 1;
  font-size: 12px;
  min-width: 0;
}

.condition-empty {
  color: var(--muted);
  font-size: 12px;
  padding: 8px 0;
}

.condition-add {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.status-conditions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}

.status-condition {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 10px;
  border: 1px solid var(--border);
}

.status-condition.met {
  color: #7bd8a0;
  border-color: rgba(123, 216, 160, .35);
}

.status-condition.unmet {
  color: #e08a8a;
  border-color: rgba(224, 138, 138, .35);
}
</style>
