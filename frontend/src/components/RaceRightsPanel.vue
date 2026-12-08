<template>
  <div class="rights-panel">
    <!-- 左：权利列表 -->
    <div class="rights-list-area">
      <div class="graph-toolbar">
        <span class="graph-caption">种族权利 · 共 {{ rights.length }} 项</span>
        <el-button type="primary" size="small" :icon="Plus" :loading="creating" @click="handleCreate">新增权利</el-button>
      </div>
      <div class="rights-list" v-loading="loading">
        <div
          v-for="right in rights"
          :key="right.id"
          class="right-item"
          :class="{ active: editing && editing.id === right.id }"
          @click="selectRight(right)"
        >
          <div class="right-item-title">
            {{ right.name }}
            <span class="right-root-tag" :class="{ locked: isDerived(right) }">{{ isDerived(right) ? '解锁项' : '根权利' }}</span>
          </div>
          <div class="right-item-desc">{{ right.description || '暂无说明' }}</div>
          <div class="right-item-meta">{{ (right.options || []).length }} 个档位 · {{ right.code }}</div>
          <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(right)" />
        </div>
        <el-empty v-if="!rights.length && !loading" description="尚无种族权利" />
      </div>
    </div>

    <!-- 右：权利编辑台 -->
    <div class="rights-editor">
      <template v-if="editing">
        <div class="editor-title">
          <span>雕琢种族权利</span>
          <div class="title-actions">
            <span class="autosave-state" :class="rightAuto.status"><i></i>{{ rightStatusText }}</span>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(editing)">删除</el-button>
          </div>
        </div>

        <el-form :model="editing" label-position="top" class="rights-form">
          <el-form-item label="权利名称">
            <el-input v-model="editing.name" placeholder="例如：公民权" maxlength="50" @blur="rightAuto.commit()" />
          </el-form-item>
          <el-form-item label="权利代号">
            <el-input v-model="editing.code" placeholder="例如：CITIZENSHIP" maxlength="64" @blur="rightAuto.commit()" />
          </el-form-item>
          <el-form-item label="说明">
            <el-input v-model="editing.description" type="textarea" :rows="2" placeholder="这项权利决定什么？" @blur="rightAuto.commit()" />
          </el-form-item>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="展示顺序">
                <el-input-number v-model="editing.sortOrder" :min="0" :max="999" :controls="false" style="width:100%" @change="rightAuto.commit()" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="启用">
                <div class="rights-switch"><el-switch v-model="editing.enabled" @change="rightAuto.commit()" /></div>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>

        <div class="section-title options-title">
          <span class="section-icon">✧</span> 可选档位
          <small>每个档位可解锁其他种族权利</small>
          <el-button size="small" :icon="Plus" @click="handleAddOption">添加档位</el-button>
        </div>

        <div class="options-list">
          <div v-for="(option, index) in editing.options || []" :key="option.id" class="option-card">
            <div class="option-card-head">
              <span class="option-index">{{ index + 1 }}</span>
              <span class="option-code">{{ option.code }}</span>
              <el-button link type="danger" :icon="Delete" @click="handleDeleteOption(option)" />
            </div>
            <el-form-item label="档位名称">
              <el-input v-model="option.name" maxlength="50" @blur="saveOption(option)" />
            </el-form-item>
            <el-form-item label="档位代号">
              <el-input v-model="option.code" maxlength="64" @blur="saveOption(option)" />
            </el-form-item>
            <el-form-item label="说明">
              <el-input v-model="option.description" type="textarea" :rows="2" resize="none" @blur="saveOption(option)" />
            </el-form-item>
            <el-form-item label="时代限制">
              <el-select v-model="option.era" style="width: 100%" @change="saveOption(option)">
                <el-option v-for="e in eras" :key="e.code" :label="`${e.name}（门槛 ${e.threshold}）`" :value="e.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="所需科技（可多选，留空不限）">
              <el-select
                :model-value="parseUnlockIds(option.reqTechIds)"
                multiple filterable collapse-tags collapse-tags-tooltip
                placeholder="不要求科技"
                style="width: 100%"
                @change="(val) => { option.reqTechIds = val.length ? JSON.stringify(val) : null; saveOption(option) }"
              >
                <el-option v-for="t in techNodes" :key="t.id" :label="t.name" :value="t.id" />
              </el-select>
            </el-form-item>
            <div class="option-limit-grid">
              <div v-for="item in ideologies" :key="item.key" class="option-limit-row">
                <span class="option-limit-label">{{ item.label }}</span>
                <el-input-number
                  v-model="option[minKey(item.key)]"
                  :min="0" :max="200" :controls="false" value-on-clear="null"
                  placeholder="下限" size="small"
                  @change="saveOption(option)"
                />
              </div>
            </div>
            <el-form-item :label="'解锁的种族权利（选中本档后可用）'">
              <el-select
                :model-value="parseUnlockIds(option.unlockRightIds)"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                placeholder="不解锁任何权利"
                style="width: 100%"
                @change="(val) => onUnlockChange(option, val)"
              >
                <el-option
                  v-for="r in unlockCandidates(option)"
                  :key="r.id"
                  :label="r.name"
                  :value="r.id"
                />
              </el-select>
            </el-form-item>
            <div class="option-autosave-hint" :class="currentOption?.id === option.id ? optionAuto.status : ''">
              {{ currentOption?.id === option.id ? optionStatusText : '失焦即保存' }}
            </div>
          </div>
          <el-empty v-if="!(editing.options || []).length" description="尚无档位，点击「添加档位」" :image-size="60" />
        </div>
      </template>
      <el-empty v-else description="从左侧选择种族权利，或新增一个" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  listRaceRights, createRaceRight, updateRaceRight, deleteRaceRight,
  createRaceRightOption, updateRaceRightOption, deleteRaceRightOption
} from '../api/raceRight'
import { listEras } from '../api/era'
import { listTechNodes } from '../api/tech'
import { ERAS as eraFallback } from '../utils/eras'
import { IDEOLOGIES as ideologies } from '../utils/ideologies'
import { minKey } from '../utils/techTree'

const rights = ref([])
const eras = ref(eraFallback)
const techNodes = ref([])
const editing = ref(null)
const currentOption = ref(null)
const loading = ref(false)

function clone(value) {
  return JSON.parse(JSON.stringify(value ?? null))
}

function parseUnlockIds(json) {
  if (!json) return []
  try {
    const value = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(value) ? value.map(Number) : []
  } catch {
    return []
  }
}

const rightAuto = createAutoSaver({
  label: '种族权利',
  read: () => editing.value,
  validate: (value) => {
    if (!value?.id) return '请先创建种族权利'
    return (value.name || '').trim() && (value.code || '').trim() ? true : '权利名称与代号不能为空'
  },
  build: (value) => {
    const payload = { ...value }
    delete payload.options
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateRaceRight(payload.id, payload),
  onSaved: (saved) => {
    const idx = rights.value.findIndex((r) => r.id === saved.id)
    if (idx >= 0) rights.value[idx] = { ...saved, options: rights.value[idx].options }
  },
  restore: (snapshot) => {
    if (editing.value?.id) editing.value = { ...snapshot }
  }
})

const optionAuto = createAutoSaver({
  label: '种族权利档位',
  read: () => currentOption.value,
  validate: (value) => {
    if (!value?.id) return '请先添加档位'
    return (value.name || '').trim() && (value.code || '').trim() ? true : '档位名称与代号不能为空'
  },
  build: (value) => ({
    name: value.name,
    code: value.code,
    description: value.description,
    unlockRightIds: value.unlockRightIds,
    era: value.era || 'TRIBE',
    reqTechIds: value.reqTechIds || null,
    minDestruction: value.minDestruction ?? null,
    minFusion: value.minFusion ?? null,
    minOrder: value.minOrder ?? null,
    minReason: value.minReason ?? null,
    minNature: value.minNature ?? null,
    sortOrder: value.sortOrder
  }),
  save: (payload) => {
    const { id, ...body } = payload
    return updateRaceRightOption(editing.value.id, id, body)
  },
  onSaved: (saved) => {
    const list = editing.value?.options || []
    const idx = list.findIndex((o) => o.id === saved.id)
    if (idx >= 0) list[idx] = { ...saved }
  },
  restore: (snapshot) => {
    if (currentOption.value?.id) Object.assign(currentOption.value, snapshot)
  }
})

const creator = createAutoCreator({
  label: '种族权利',
  create: () => createRaceRight({
    name: '未命名权利',
    code: `NEW_RIGHT_${Date.now()}`.toUpperCase(),
    description: '',
    sortOrder: rights.value.length + 1,
    enabled: true
  }),
  onCreated: async (created) => {
    await loadRights(created.id)
  }
})

const rightStatusText = computed(() => AUTOSAVE_STATUS_TEXT[rightAuto.status.value] || '')
const optionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[optionAuto.status.value] || '')
const creating = computed(() => creator.creating.value)

// 派生权利：被任何档位 unlock 的权利（不能解锁自身所属权利，候选里排除）
const derivedRightIds = computed(() => {
  const ids = new Set()
  for (const right of rights.value) {
    for (const option of right.options || []) {
      parseUnlockIds(option.unlockRightIds).forEach((id) => ids.add(id))
    }
  }
  return ids
})

function isDerived(right) {
  return derivedRightIds.value.has(right.id)
}

function unlockCandidates(option) {
  return rights.value.filter((r) => r.id !== editing.value?.id)
}

function saveOption(option) {
  currentOption.value = option
  optionAuto.commit()
}

function onUnlockChange(option, values) {
  option.unlockRightIds = JSON.stringify(values)
  saveOption(option)
}

async function loadRights(keepId) {
  loading.value = true
  try {
    rights.value = await listRaceRights()
    // 优先保持正在编辑的项；首次进入（未指定 keepId）则默认选中第一项，避免右侧编辑台空白
    const target = rights.value.find((r) => r.id === keepId) || rights.value[0] || null
    editing.value = target ? clone(target) : null
    currentOption.value = null
  } catch (e) {
    ElMessage.error('加载种族权利失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function selectRight(right) {
  editing.value = clone(right)
  currentOption.value = null
  rightAuto.reset()
  optionAuto.reset()
}

function handleCreate() {
  creator.create()
}

async function handleAddOption() {
  if (!editing.value?.id) return
  try {
    const created = await createRaceRightOption(editing.value.id, {
      name: '新档位',
      code: `OPT_${Date.now()}`.toUpperCase(),
      description: '',
      unlockRightIds: '[]',
      era: 'TRIBE',
      reqTechIds: null,
      sortOrder: (editing.value.options || []).length + 1
    })
    await loadRights(editing.value.id)
    const option = editing.value.options?.find((o) => o.id === created.id)
    if (option) currentOption.value = option
    ElMessage.success('档位已创建')
  } catch (e) {
    ElMessage.error('添加档位失败：' + e.message)
  }
}

async function handleDeleteOption(option) {
  try {
    await ElMessageBox.confirm(`删除档位「${option.name}」？引用该档位的阵营选择会一并清除。`, '删除档位', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteRaceRightOption(editing.value.id, option.id)
    ElMessage.success('档位已删除')
    await loadRights(editing.value.id)
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

async function handleDelete(right) {
  try {
    await ElMessageBox.confirm(`确定删除种族权利「${right.name}」吗？所有档位与阵营选择会一并清除。`, '删除种族权利', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteRaceRight(right.id)
    ElMessage.success('种族权利已删除')
    if (editing.value?.id === right.id) editing.value = null
    await loadRights(editing.value?.id)
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

onMounted(async () => {
  try {
    const list = await listEras()
    if (Array.isArray(list) && list.length) eras.value = list
  } catch { /* 沿用内置时代兜底常量 */ }
  try {
    techNodes.value = await listTechNodes()
  } catch { /* 科技列表不可用时所需科技选项为空 */ }
  await loadRights()
})

defineExpose({ loadRights })
</script>

<style scoped>
.option-limit-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 12px;
  margin: 8px 0;
}
.option-limit-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.option-limit-label { width: 28px; font-size: 11px; color: var(--muted); }
.rights-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 0 32px 26px;
}

.rights-list-area {
  flex: 0 0 280px;
  min-width: 0;
  display: flex;
  flex-direction: column;
  border: 1px solid var(--border);
  border-radius: 14px;
  overflow: hidden;
  background: rgba(13, 15, 28, 0.5);
}

.rights-list {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
}

.right-item {
  position: relative;
  padding: 12px 14px;
  margin-bottom: 8px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: var(--panel-2);
  cursor: pointer;
  transition: 0.15s;
}

.right-item:hover { border-color: var(--border); }
.right-item.active {
  border-color: var(--gold);
  background: linear-gradient(135deg, rgba(216, 180, 90, 0.12), rgba(124, 140, 255, 0.08));
  box-shadow: inset 3px 0 0 var(--gold);
}

.right-item-title { font-size: 14px; font-weight: 600; margin-bottom: 4px; }
.right-item-desc { font-size: 12px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; padding-right: 24px; }
.right-item-meta { margin-top: 8px; font-size: 11px; color: var(--muted); }

.right-root-tag {
  margin-left: 6px; padding: 1px 6px;
  border: 1px solid #22c55e; border-radius: 10px;
  font-size: 10px; font-weight: 400; color: #6bc98a;
}
.right-root-tag.locked { border-color: #e5a13a; color: #e5a13a; }

.rights-editor {
  flex: 1;
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: 14px;
  background: rgba(29, 34, 57, 0.7);
  padding: 18px;
  overflow-y: auto;
}

.rights-editor .editor-title {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 15px; font-weight: 600; margin-bottom: 14px;
}
.title-actions { display: flex; align-items: center; gap: 10px; }
.rights-switch { height: 32px; display: flex; align-items: center; }

.options-title { margin-top: 18px; }
.options-title .el-button { margin-left: auto; }

.options-list { display: flex; flex-direction: column; gap: 10px; }
.option-card {
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.5);
}
.option-card-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.option-index {
  width: 20px; height: 20px; display: grid; place-items: center;
  border-radius: 50%; background: rgba(216, 180, 90, 0.15);
  color: var(--gold); font-size: 11px; font-weight: 700;
}
.option-code { font-size: 11px; color: var(--muted); letter-spacing: 0.5px; }
.option-card-head .el-button { margin-left: auto; }
.option-autosave-hint { font-size: 10px; color: var(--muted); text-align: right; }
.option-autosave-hint.saved { color: #6bc98a; }
.option-autosave-hint.saving { color: var(--gold); }
.option-autosave-hint.invalid, .option-autosave-hint.error { color: #e5484d; }

@media (max-width: 1100px) {
  .rights-panel { flex-direction: column; }
  .rights-list-area { flex: 1 1 auto; width: auto; min-height: 180px; }
  .rights-editor { flex: 1 1 auto; width: auto; max-height: 60vh; }
}
</style>
