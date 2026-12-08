<template>
  <div class="section-card faction-equipment-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">⛨</span> 装备库
      <small>仅可通过装备制造图纸结合阵营资源制造</small>
      <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再管理装备库。</div>

    <template v-else>
      <div class="equip-layout">
        <!-- 左栏：资源库存 -->
        <div class="resource-panel">
          <div class="panel-subtitle">
            <span>资源库存</span>
            <el-button size="small" :icon="Plus" @click="addResourceRow">添加</el-button>
          </div>
          <div v-for="(row, idx) in resourceRows" :key="idx" class="resource-edit-row">
            <el-select v-model="row.resourceCode" filterable allow-create size="small" placeholder="资源"
                       style="width:100%" @change="onResourceCodeChange(row)">
              <el-option v-for="r in resourceOptions" :key="r.code" :label="r.label" :value="r.code" />
            </el-select>
            <div class="resource-edit-second">
              <el-input-number v-model="row.amount" :min="0" :max="999999" size="small" controls-position="right" @change="commitResources" />
              <el-button link type="danger" :icon="Delete" @click="removeResourceRow(idx)" />
            </div>
          </div>
          <el-empty v-if="!resourceRows.length" description="暂无资源，点击添加" :image-size="50" />
          <p class="hint-text">制造装备与单位时按图纸清单扣除此处库存。</p>
          <el-button type="primary" size="small" :loading="savingResources" @click="saveResources">保存库存</el-button>
        </div>

        <!-- 右栏：装备列表 + 编辑 -->
        <div class="equip-main">
          <div class="equip-toolbar">
            <el-button type="primary" size="small" :icon="MagicStick" :disabled="!craftableEquipmentBlueprints.length" @click="openCraftDialog">图纸制造</el-button>
            <span class="equip-count">共 {{ equipments.length }} 件装备</span>
          </div>

          <div class="equip-grid">
            <div v-for="eq in equipments" :key="eq.id"
                 class="equip-card" :class="{ active: editForm && editForm.id === eq.id }"
                 @click="selectEquipment(eq)">
              <div class="equip-card-head">
                <span class="equip-name">{{ eq.name }}</span>
                <span v-if="eq.source === 'BLUEPRINT'" class="source-tag">图纸</span>
              </div>
              <div class="equip-card-meta">
                <span v-if="eq.category">{{ eq.category }}</span>
                <span v-if="eq.slot">{{ eq.slot }}</span>
                <span v-if="eq.material">{{ eq.material }}</span>
                <span v-if="eq.quality">{{ eq.quality }}</span>
                <span v-if="enhancementSummary(eq)" class="enhance-meta">强化：{{ enhancementSummary(eq) }}</span>
              </div>
              <div class="equip-card-desc">{{ eq.description || '暂无说明' }}</div>
              <el-button class="equip-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(eq)" />
            </div>
            <el-empty v-if="!equipments.length" description="装备库为空，请通过图纸制造" />
          </div>

          <div v-if="editForm" class="equip-editor">
            <div class="editor-mini-head">
              <strong>编辑装备</strong>
              <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
            </div>
            <el-row :gutter="12">
              <el-col :span="8">
                <el-form-item label="装备名称">
                  <el-input v-model="editForm.name" @blur="equipAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="装备类别">
                  <el-select v-model="editForm.category" filterable clearable style="width:100%"
                             placeholder="从装备类型树下的装备类别中选择"
                             @change="onCategoryChange">
                    <el-option-group v-for="group in equipmentCategoryOptions" :key="group.label" :label="group.label">
                      <el-option v-for="c in group.options" :key="c.value" :label="c.label" :value="c.value">
                        <span>{{ c.label }}</span>
                        <span v-if="c.description" class="equip-category-desc"> · {{ c.description }}</span>
                      </el-option>
                    </el-option-group>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="装备槽位">
                  <el-select v-model="editForm.slot" filterable allow-create clearable style="width:100%" @change="equipAuto.commit()">
                    <el-option v-for="s in EQUIPMENT_SLOTS" :key="s" :label="s" :value="s" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="材质">
                  <el-input v-model="editForm.material" @blur="equipAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="品质">
                  <el-select v-model="editForm.quality" filterable allow-create style="width:100%" @change="equipAuto.commit()">
                    <el-option v-for="q in EQUIPMENT_QUALITIES" :key="q" :label="q" :value="q" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="来源">
                  <el-input :model-value="editForm.source === 'BLUEPRINT' ? '图纸制造' : '历史登记'" disabled />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="装备说明">
                  <el-input v-model="editForm.description" type="textarea" :rows="2" resize="none" @blur="equipAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="主要强化">
                  <EquipmentEnhancementField
                    v-model="editForm.primaryEnhancementList"
                    :enhancements="enhancements"
                    :type="'PRIMARY'"
                    :category="editForm.category"
                    :available-ids="availableEnhancementIds"
                    :multiple="false"
                    placeholder="点击选择主要强化（最多一项）"
                    dialog-title="选择主要强化"
                    @change="onEnhancementChange"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="次要强化">
                  <EquipmentEnhancementField
                    v-model="editForm.secondaryEnhancementList"
                    :enhancements="enhancements"
                    :type="'SECONDARY'"
                    :category="editForm.category"
                    :available-ids="availableEnhancementIds"
                    :multiple="true"
                    placeholder="点击选择次要强化（可多选）"
                    dialog-title="选择次要强化"
                    @change="onEnhancementChange"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">强化须先研发对应科技，或将对应文化设为官方文化 / 认可；适用范围须包含当前装备类别。</p>
          </div>
        </div>
      </div>

      <!-- 图纸制造弹窗 -->
      <el-dialog v-model="craftOpen" title="按装备图纸制造" width="520px">
        <el-form label-position="top">
          <el-form-item label="选择装备图纸">
            <el-select v-model="craftForm.blueprintId" filterable style="width:100%" @change="onCraftBlueprintChange">
              <el-option v-for="bp in craftableEquipmentBlueprints" :key="bp.id" :label="bp.name" :value="bp.id" />
            </el-select>
          </el-form-item>
          <div v-if="craftBlueprint" class="craft-preview">
            <div>产出：{{ craftBlueprint.outputName || craftBlueprint.name }}（{{ craftBlueprint.outputCategory || '未分类' }}）</div>
            <div>消耗：{{ resourceSummary(craftBlueprint.resources) }}</div>
            <div v-if="craftBlueprint.description" class="craft-desc">{{ craftBlueprint.description }}</div>
          </div>
          <el-form-item label="装备名称（留空用图纸产出名）">
            <el-input v-model="craftForm.name" />
          </el-form-item>
          <el-form-item label="材质（留空按消耗资源推断）">
            <el-input v-model="craftForm.material" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="craftOpen = false">取消</el-button>
          <el-button type="primary" :loading="crafting" @click="submitCraft">制造</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, MagicStick } from '@element-plus/icons-vue'
import { getWorldCatalog } from '../api/worldMap'
import { listEquipmentTypeTree } from '../api/equipmentType'
import { listEquipmentEnhancements } from '../api/equipmentEnhancement'
import EquipmentEnhancementField from './EquipmentEnhancementField.vue'
import {
  getFactionEquipments, updateFactionEquipment, deleteFactionEquipment,
  craftFactionEquipment, getFactionResources, saveFactionResources, listBlueprints,
  listAvailableBlueprintIds, listAvailableEnhancementIds
} from '../api/unit'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  EQUIPMENT_CATEGORIES, EQUIPMENT_QUALITIES, EQUIPMENT_SLOTS,
  resourceSummary, parseResources, equipmentCategoryGroups, parseIdArray
} from '../utils/units'

const props = defineProps({ factionId: [Number, String] })
const emit = defineEmits(['count-change'])

const loading = ref(false)
const equipments = ref([])
const resourceRows = ref([])
const resourceOptions = ref([])
const equipmentBlueprints = ref([])
const availableEquipmentBlueprintIds = ref([])
const craftableEquipmentBlueprints = computed(() => {
  const ids = new Set(availableEquipmentBlueprintIds.value.map(Number))
  return equipmentBlueprints.value.filter((bp) => ids.has(Number(bp.id)))
})
const equipmentTypeTree = ref([])
const enhancements = ref([])
const availableEnhancementIds = ref(null)
const editForm = ref(null)
const savingResources = ref(false)
const craftOpen = ref(false)
const crafting = ref(false)
const craftForm = ref({ blueprintId: null, name: '', material: '' })

const sectionStatus = computed(() => equipAuto.status.value)
const sectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[sectionStatus.value] || '')
const equipmentCount = computed(() => equipments.value.length)
const craftBlueprint = computed(() => equipmentBlueprints.value.find((b) => b.id === craftForm.value.blueprintId))

// 装备类别选项取自装备类型树的第二级节点，按所属装备类型分组；历史类别保留为旧值选项
const equipmentCategoryOptions = computed(() => equipmentCategoryGroups(
  equipmentTypeTree.value,
  [...EQUIPMENT_CATEGORIES, ...equipments.value.map((e) => e.category)]
))
const enhancementNameMap = computed(() => Object.fromEntries(
  enhancements.value.map((e) => [Number(e.id), e.name])
))

function enhancementSummary(eq) {
  if (!eq) return ''
  const names = []
  if (eq.primaryEnhancementId != null) names.push(enhancementNameMap.value[Number(eq.primaryEnhancementId)] || `强化 #${eq.primaryEnhancementId}`)
  for (const id of parseIdArray(eq.secondaryEnhancementIds)) {
    names.push(enhancementNameMap.value[id] || `强化 #${id}`)
  }
  return names.join('、')
}

watch(equipmentCount, (n) => emit('count-change', n), { immediate: true })

const equipAuto = createAutoSaver({
  label: '装备',
  read: () => editForm.value,
  validate: (v) => {
    if (!props.factionId) return '请先选择阵营'
    if (!v?.id) return '请先通过图纸制造装备'
    if (!v.name || !v.name.trim()) return '装备名称不能为空'
    return true
  },
  build: (v) => {
    const payload = { ...v }
    payload.primaryEnhancementId = v.primaryEnhancementList?.[0] ?? null
    payload.secondaryEnhancementIds = JSON.stringify(v.secondaryEnhancementList || [])
    delete payload.primaryEnhancementList
    delete payload.secondaryEnhancementList
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateFactionEquipment(props.factionId, payload.id, payload),
  onSaved: () => loadEquipments(),
  restore: (snapshot) => { editForm.value = { ...snapshot } }
})

watch(() => props.factionId, (id) => load(id), { immediate: true })

async function load(id) {
  if (!id) {
    equipments.value = []
    resourceRows.value = []
    equipmentBlueprints.value = []
    availableEquipmentBlueprintIds.value = []
    enhancements.value = []
    availableEnhancementIds.value = null
    editForm.value = null
    return
  }
  loading.value = true
  try {
    const [eqs, res, catalog, bps, availableIds, typeTree, enhancementRows, availableEnhancementRows] = await Promise.all([
      getFactionEquipments(id),
      getFactionResources(id),
      getWorldCatalog().catch(() => ({ resources: [] })),
      listBlueprints('EQUIPMENT').catch(() => []),
      listAvailableBlueprintIds(id, 'EQUIPMENT').catch(() => []),
      listEquipmentTypeTree().catch(() => []),
      listEquipmentEnhancements().catch(() => []),
      listAvailableEnhancementIds(id).catch(() => [])
    ])
    equipmentTypeTree.value = typeTree
    equipments.value = eqs
    resourceRows.value = res.map((r) => ({ ...r }))
    resourceOptions.value = (catalog.resources || []).map((r) => ({ code: r.code, label: r.label || r.name }))
    equipmentBlueprints.value = bps
    availableEquipmentBlueprintIds.value = availableIds
    enhancements.value = enhancementRows
    availableEnhancementIds.value = availableEnhancementRows
    editForm.value = null
  } catch (e) {
    ElMessage.error('加载装备库失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function loadEquipments() {
  if (!props.factionId) return
  const eqs = await getFactionEquipments(props.factionId)
  equipments.value = eqs
  if (editForm.value?.id) {
    const found = eqs.find((e) => e.id === editForm.value.id)
    if (found) editForm.value = toEditForm(found)
  }
}

function toEditForm(eq) {
  return {
    ...eq,
    primaryEnhancementList: eq.primaryEnhancementId != null ? [Number(eq.primaryEnhancementId)] : [],
    secondaryEnhancementList: parseIdArray(eq.secondaryEnhancementIds)
  }
}

// ==================== 资源库存 ====================
function addResourceRow() {
  resourceRows.value.push({ resourceCode: '', resourceName: '', amount: 0 })
}

function removeResourceRow(idx) { resourceRows.value.splice(idx, 1) }

function onResourceCodeChange(row) {
  const found = resourceOptions.value.find((r) => r.code === row.resourceCode)
  if (found && !row.resourceName) row.resourceName = found.label
  commitResources()
}

function commitResources() { /* 资源库存由显式「保存库存」按钮提交，避免逐次请求 */ }

async function saveResources() {
  if (!props.factionId) return
  const seen = new Set()
  for (const row of resourceRows.value) {
    if (!row.resourceCode?.trim()) {
      ElMessage.warning('资源代码不能为空')
      return
    }
    if (seen.has(row.resourceCode)) {
      ElMessage.warning('资源代码重复：' + row.resourceCode)
      return
    }
    seen.add(row.resourceCode)
    if ((row.amount ?? 0) < 0) {
      ElMessage.warning('资源数量不能为负')
      return
    }
  }
  savingResources.value = true
  try {
    resourceRows.value = await saveFactionResources(props.factionId, resourceRows.value.map((r) => ({
      resourceCode: r.resourceCode, resourceName: r.resourceName, amount: Number(r.amount) || 0
    })))
    ElMessage.success('资源库存已保存')
  } catch (e) {
    ElMessage.error('保存资源库存失败：' + e.message)
  } finally {
    savingResources.value = false
  }
}

// ==================== 装备 CRUD ====================
async function selectEquipment(eq) {
  editForm.value = toEditForm(eq)
  equipAuto.reset()
  try {
    availableEnhancementIds.value = await listAvailableEnhancementIds(props.factionId)
  } catch { /* 保留上次可用列表 */ }
}

function onCategoryChange() {
  if (!editForm.value) return
  editForm.value.primaryEnhancementList = []
  editForm.value.secondaryEnhancementList = []
  equipAuto.commit()
}

function onEnhancementChange() {
  equipAuto.commit()
}

async function handleDelete(eq) {
  try {
    await ElMessageBox.confirm(`确定删除装备「${eq.name}」吗？单位配备中会一并移除。`, '删除装备', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteFactionEquipment(props.factionId, eq.id)
    if (editForm.value?.id === eq.id) editForm.value = null
    await loadEquipments()
    ElMessage.success('装备已删除')
  } catch (e) {
    ElMessage.error('删除装备失败：' + e.message)
  }
}

// ==================== 图纸制造 ====================
async function openCraftDialog() {
  try {
    // 每次打开都按阵营当前状态刷新，避免解锁状态变化后列表过期
    availableEquipmentBlueprintIds.value = await listAvailableBlueprintIds(props.factionId, 'EQUIPMENT')
  } catch (e) {
    ElMessage.error('加载可用图纸失败：' + e.message)
    return
  }
  if (!craftableEquipmentBlueprints.value.length) {
    ElMessage.warning('当前阵营暂无可用的装备制造图纸（需满足图纸时代与解锁需求）')
    return
  }
  craftForm.value = { blueprintId: craftableEquipmentBlueprints.value[0].id, name: '', material: '' }
  craftOpen.value = true
}

function onCraftBlueprintChange() {
  craftForm.value.name = ''
  craftForm.value.material = ''
}

async function submitCraft() {
  if (!craftForm.value.blueprintId) {
    ElMessage.warning('请选择装备图纸')
    return
  }
  crafting.value = true
  try {
    await craftFactionEquipment(props.factionId, craftForm.value)
    craftOpen.value = false
    await Promise.all([loadEquipments(), getFactionResources(props.factionId).then((res) => { resourceRows.value = res.map((r) => ({ ...r })) })])
    ElMessage.success('装备已按图纸制造并存入装备库')
  } catch (e) {
    ElMessage.error('制造失败：' + e.message)
  } finally {
    crafting.value = false
  }
}
</script>

<style scoped>
.faction-equipment-section { min-height: 0; }
.equip-layout { display: grid; grid-template-columns: 230px minmax(0, 1fr); gap: 14px; }
.resource-panel {
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 10px;
  background: rgba(13,15,28,.35);
}
.panel-subtitle {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 12px; font-weight: 600; margin-bottom: 8px;
}
.resource-edit-row { margin-bottom: 6px; }
.resource-edit-second { display: flex; align-items: center; gap: 4px; margin-top: 4px; }
.hint-text { font-size: 11px; color: var(--muted); margin: 6px 0; }
.equip-category-desc { font-size: 11px; color: var(--muted); }
.equip-toolbar { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.equip-count { margin-left: auto; font-size: 11px; color: var(--muted); }
.equip-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 8px; }
.equip-card {
  position: relative; border: 1px solid var(--border); border-radius: 8px;
  padding: 8px 10px; cursor: pointer; background: rgba(29,34,57,.5); transition: .15s;
}
.equip-card:hover { border-color: var(--gold); }
.equip-card.active { border-color: var(--gold); box-shadow: 0 0 0 1px var(--gold) inset; }
.equip-card-head { display: flex; align-items: center; gap: 6px; }
.equip-name { font-weight: 600; font-size: 13px; }
.source-tag { font-size: 10px; color: #3b82f6; border: 1px solid rgba(59,130,246,.5); border-radius: 6px; padding: 0 4px; }
.equip-card-meta { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 4px; }
.equip-card-meta span { font-size: 10px; color: var(--muted); background: rgba(255,255,255,.06); padding: 1px 5px; border-radius: 6px; }
.equip-card-meta .enhance-meta { color: #7ee7bd; background: rgba(52,211,153,.12); }
.equip-card-desc { font-size: 11px; color: var(--muted); margin-top: 4px; line-height: 1.4; }
.equip-delete { position: absolute; top: 4px; right: 4px; }
.equip-editor { margin-top: 12px; border-top: 1px solid var(--border); padding-top: 10px; }
.editor-mini-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.craft-preview { padding: 10px; border: 1px solid var(--border); border-radius: 8px; font-size: 12px; line-height: 1.8; margin-bottom: 12px; }
.craft-desc { color: var(--muted); }
@media (max-width: 1100px) {
  .equip-layout { grid-template-columns: 1fr; }
}
</style>
