<template>
  <div :class="embedded ? 'enhancement-embedded' : 'app-shell enhancement-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">✦</span>
        <div>
          <h1>装备强化</h1>
          <p>FANTASY CODEX · 装备强化志</p>
        </div>
      </div>
      <div class="topbar-meta">全局强化库 · 主要强化 / 次要强化 · 科技或文化解锁 · 改动自动保存</div>
    </header>

    <main class="unit-body enhancement-body">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>装备强化</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新建强化</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索强化名称或说明" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div v-for="row in filtered" :key="row.id" class="faction-item ee-node"
               :class="{ active: form && Number(form.id) === Number(row.id) }" @click="selectRow(row)">
            <span class="ee-dot" :style="{ background: row.color || '#d8b45a' }"></span>
            <div class="ee-body">
              <div class="item-title">{{ row.name }}</div>
              <div class="ee-sub">{{ enhancementTypeName(row.enhancementType) }} · {{ arrayCount(row.allowedCategories) }} 类适用</div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(row)" />
          </div>
          <el-empty v-if="!filtered.length && !loading" :description="search ? '没有匹配的强化' : '暂无装备强化'" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑装备强化</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">✦</span> 强化设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="强化名称">
                  <el-input v-model="form.name" maxlength="50" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="稳定代码">
                  <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="强化类型">
                  <el-select v-model="form.enhancementType" style="width:100%" @change="auto.commit()">
                    <el-option v-for="t in ENHANCEMENT_TYPES" :key="t.value" :label="t.label" :value="t.value">
                      <span>{{ t.label }}</span>
                      <span class="type-desc"> · {{ t.desc }}</span>
                    </el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="展示色值">
                  <el-color-picker v-model="form.color" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="展示顺序">
                  <el-input-number v-model="form.sortOrder" :min="0" :max="9999" size="small" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="适用装备类别">
                  <el-select v-model="form.allowedCategoryList" multiple filterable style="width:100%"
                             placeholder="从装备类型树的装备类别中多选" @change="auto.commit()">
                    <el-option-group v-for="group in categoryOptions" :key="group.label" :label="group.label">
                      <el-option v-for="c in group.options" :key="c.value" :label="c.label" :value="c.value">
                        <span>{{ c.label }}</span>
                        <span v-if="c.description" class="type-desc"> · {{ c.description }}</span>
                      </el-option>
                    </el-option-group>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="解锁需求">
                  <div class="unlock-field">
                    <el-button size="small" plain :icon="Lock" @click="unlockPickerOpen = true">
                      {{ form.unlockKey ? unlockNodeName(form.unlockKey) : '无限制（点击选择科技或文化）' }}
                    </el-button>
                    <el-button v-if="form.unlockKey" link type="danger" size="small" @click="clearUnlock">清空</el-button>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="说明（解释这项名称的含义与内容）">
                  <el-input v-model="form.description" type="textarea" :rows="3" resize="none"
                            placeholder="解释该强化名称的含义与内容……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">主要强化每件装备最多选择一项，次要强化可叠加多项；适用范围选择装备类型树下的具体装备类别。阵营须研发对应科技或将对应文化设为官方 / 认可，才能在装备库中使用。</p>
          </div>
        </template>
        <el-empty v-else description="从左侧选择强化，或点击「新建强化」" />
      </section>
    </main>

    <UnlockNodePickerDialog
      v-model:open="unlockPickerOpen"
      :current-key="form?.unlockKey || ''"
      :tech-nodes="techNodes"
      :cultures="cultures"
      :allowed-types="['TECH', 'CULTURE']"
      @selected="onUnlockPicked"
      @clear="clearUnlock"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Lock, Plus, Search } from '@element-plus/icons-vue'
import {
  listEquipmentEnhancements, createEquipmentEnhancement,
  updateEquipmentEnhancement, deleteEquipmentEnhancement
} from '../api/equipmentEnhancement'
import { listEquipmentTypeTree } from '../api/equipmentType'
import { listTechNodes } from '../api/tech'
import { listCultures } from '../api/culture'
import UnlockNodePickerDialog from '../components/UnlockNodePickerDialog.vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  ENHANCEMENT_TYPES, enhancementTypeName, equipmentCategoryGroups,
  parseStringArray, parseUnlockKey, unlockKey
} from '../utils/units'

const props = defineProps({
  embedded: { type: Boolean, default: false },
  focusId: { type: [Number, String], default: null }
})

const loading = ref(false)
const search = ref('')
const rows = ref([])
const form = ref(null)
const categoryTree = ref([])
const techNodes = ref([])
const cultures = ref([])
const unlockPickerOpen = ref(false)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const arrayCount = (value) => parseStringArray(value).length
const filtered = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return rows.value
  return rows.value.filter((row) => (row.name || '').toLowerCase().includes(q)
    || (row.description || '').toLowerCase().includes(q))
})
const categoryOptions = computed(() => equipmentCategoryGroups(
  categoryTree.value,
  form.value?.allowedCategoryList || []
))

function toForm(row) {
  return {
    id: row.id,
    code: row.code || '',
    name: row.name,
    description: row.description || '',
    enhancementType: row.enhancementType || 'SECONDARY',
    color: row.color || '#d8b45a',
    allowedCategoryList: parseStringArray(row.allowedCategories),
    unlockKey: unlockKey(row.unlockType, row.unlockNodeId),
    sortOrder: row.sortOrder ?? 0
  }
}

const auto = createAutoSaver({
  label: '装备强化',
  read: () => form.value,
  validate: (v) => {
    if (!v?.id) return '请先创建强化'
    if (!v.name || !v.name.trim()) return '强化名称不能为空'
    if (!v.enhancementType) return '请选择强化类型'
    return true
  },
  build: (v) => {
    const { unlockType, unlockNodeId } = parseUnlockKey(v.unlockKey)
    return {
      ...v,
      allowedCategories: JSON.stringify(v.allowedCategoryList || []),
      unlockType: unlockType || null,
      unlockNodeId: unlockNodeId || null
    }
  },
  save: (payload) => {
    const data = { ...payload }
    delete data.unlockKey
    delete data.allowedCategoryList
    delete data.createdAt
    delete data.updatedAt
    return updateEquipmentEnhancement(data.id, data)
  },
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '装备强化',
  create: () => createEquipmentEnhancement({
    name: '未命名强化',
    description: '',
    enhancementType: 'SECONDARY',
    color: '#38bdf8',
    allowedCategories: '[]'
  }),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectRow(row) {
  form.value = toForm(row)
  auto.reset()
}

function selectById(id) {
  const found = rows.value.find((row) => Number(row.id) === Number(id))
  if (found) selectRow(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

function unlockNodeName(key) {
  const { unlockType, unlockNodeId } = parseUnlockKey(key)
  if (!unlockType) return ''
  const nodes = unlockType === 'TECH' ? techNodes.value : cultures.value
  return nodes.find((n) => Number(n.id) === Number(unlockNodeId))?.name || `节点 #${unlockNodeId}`
}

function onUnlockPicked({ type, node, label }) {
  if (!form.value) return
  form.value.unlockKey = unlockKey(type, node.id)
  auto.commit()
  ElMessage.success(`解锁需求已设为「${label}」`)
}

function clearUnlock() {
  if (!form.value) return
  form.value.unlockKey = ''
  auto.commit()
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除强化「${row.name}」吗？阵营装备上的引用会一并移除。`, '删除装备强化', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteEquipmentEnhancement(row.id)
  ElMessage.success('强化已删除')
  if (form.value && Number(form.value.id) === Number(row.id)) form.value = null
  await refresh()
}

async function refresh() {
  rows.value = await listEquipmentEnhancements()
}

onMounted(async () => {
  loading.value = true
  try {
    const [enhancementRows, tree, techRows, cultureRows] = await Promise.all([
      listEquipmentEnhancements(),
      listEquipmentTypeTree().catch(() => []),
      listTechNodes().catch(() => []),
      listCultures().catch(() => [])
    ])
    rows.value = enhancementRows
    categoryTree.value = tree
    techNodes.value = techRows
    cultures.value = cultureRows
    if (props.focusId != null) selectById(props.focusId)
    else if (rows.value.length) selectRow(rows.value[0])
  } catch (e) {
    ElMessage.error('加载装备强化失败：' + e.message)
  } finally {
    loading.value = false
  }
})

watch(() => props.focusId, (id) => {
  if (id != null && rows.value.length) selectById(id)
})
</script>

<style scoped>
.enhancement-embedded { flex: 1; min-width: 0; min-height: 0; display: flex; }
.enhancement-body {
  flex: 1; min-width: 0; min-height: 0; display: flex; gap: 20px;
  padding: 20px 28px 26px;
}
.enhancement-body .unit-sidebar {
  width: 280px; border: 1px solid var(--border); border-radius: 12px;
  overflow: hidden; background: rgba(22, 26, 46, 0.7);
}
.enhancement-body .faction-list { padding: 6px 8px; }
.enhancement-body .faction-item { padding: 7px 10px; margin-bottom: 4px; border-radius: 8px; }
.enhancement-body .item-title { font-size: 13px; margin-bottom: 0; line-height: 18px; }
.enhancement-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
.enhancement-body .panel-head { padding: 14px 14px 10px; }
.enhancement-body .list-search { padding: 10px 10px 6px; }
.hint-text { font-size: 11px; line-height: 1.5; color: var(--muted); margin: 8px 0 0; }
.ee-node { display: flex; align-items: center; gap: 8px; }
.ee-dot { flex-shrink: 0; width: 10px; height: 10px; border-radius: 50%; box-shadow: 0 0 6px currentColor; }
.ee-body { flex: 1; min-width: 0; }
.ee-sub { font-size: 10px; color: var(--muted); margin-top: 2px; }
.type-desc { font-size: 11px; color: var(--muted); }
.unlock-field { display: flex; align-items: center; gap: 8px; }
@media (max-width: 1100px) {
  .enhancement-body { padding: 14px 16px 20px; gap: 12px; }
}
</style>
