<template>
  <el-dialog
    v-model="dialogOpen"
    title="外交互动表"
    width="1280px"
    top="5vh"
    append-to-body
    :style="{ maxWidth: '96vw' }"
    :close-on-click-modal="false"
    class="action-matrix-dialog"
  >
    <div class="matrix-stance-tabs">
      <button
        v-for="stance in stances"
        :key="stance.id"
        type="button"
        :class="['stance-tab', { active: stance.id === matrixStanceId }]"
        :style="{ '--tab-color': stance.color || '#d8b45a' }"
        @click="matrixStanceId = stance.id"
      >{{ stance.name }}</button>
      <button
        type="button"
        class="stance-tool"
        title="新增姿态"
        @click="emit('create-stance')"
      >＋</button>
      <button
        type="button"
        class="stance-tool"
        title="编辑当前姿态"
        :disabled="!activeStance"
        @click="emit('edit-stance', activeStance)"
      >✎</button>
      <button
        type="button"
        class="stance-tool danger"
        title="删除当前姿态"
        :disabled="!activeStance"
        @click="emit('delete-stance', activeStance)"
      >×</button>
      <span class="stance-hint">姿态 / 态度与「外交影响表」共用</span>
    </div>

    <div v-if="matrix" class="matrix-wrap" v-loading="loading">
      <table class="matrix-table">
        <thead>
          <tr>
            <th class="row-head">外交态度 ＼ 外交互动</th>
            <th v-for="action in matrix.actions" :key="action.id" class="action-head">
              <span class="action-name" :class="action.kind?.toLowerCase()">{{ action.name }}</span>
              <small :title="action.description">
                基础 {{ formatSigned(action.baseValue) }} · {{ action.description }}
              </small>
            </th>
            <th class="op-head">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in matrix.rows" :key="row.attitudeId">
            <td class="attitude-head">
              <button
                type="button"
                class="attitude-name"
                :style="{ color: row.color || 'var(--gold)' }"
                @click="emit('edit-attitude', row.attitudeId)"
              >{{ row.attitudeName }}</button>
              <small>倍率 {{ row.weight }}%</small>
            </td>
            <td v-for="action in matrix.actions" :key="action.id" class="value-cell">
              <input
                type="number"
                min="-100"
                max="100"
                class="cell-input"
                v-model.number="row.values[String(action.id)]"
                :title="action.name + ' · ' + row.attitudeName"
                @change="saveCell(row, action)"
              />
            </td>
            <td class="op-cell">
              <button type="button" class="row-remove" @click="emit('delete-attitude', row)">删</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="matrix-actions">
        <button type="button" class="add-btn" @click="emit('create-attitude')">＋ 新增外交态度</button>
        <button type="button" class="minor-btn" @click="resetMatrix">恢复当前姿态默认值</button>
        <span class="matrix-hint">
          横轴为外交互动，纵轴为外交态度；单元格是发起该互动时产生的评价增减值（-100~100）。
          默认值 = 互动基础值 × 态度倍率 × 姿态倍率；手调单元格不会被倍率变更覆盖。
        </span>
      </div>
    </div>
    <el-empty v-else description="请先创建外交姿态" :image-size="50" />

    <template #footer>
      <el-button @click="dialogOpen = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDiplomacyActionMatrix,
  saveDiplomacyActionMatrixCell,
  resetDiplomacyActionMatrix
} from '../api/diplomacy'

const props = defineProps({
  modelValue: Boolean,
  stances: { type: Array, default: () => [] },
  stanceId: [Number, String]
})
const emit = defineEmits([
  'update:modelValue', 'saved',
  'create-stance', 'edit-stance', 'delete-stance',
  'create-attitude', 'edit-attitude', 'delete-attitude'
])

const dialogOpen = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const loading = ref(false)
const matrix = ref(null)
const matrixStanceId = ref(props.stanceId ?? null)

const activeStance = computed(() =>
  props.stances.find((stance) => Number(stance.id) === Number(matrixStanceId.value)))

function formatSigned(value) {
  const number = Number(value) || 0
  return number > 0 ? '+' + number : String(number)
}

async function loadMatrix() {
  if (!matrixStanceId.value) {
    matrix.value = null
    return
  }
  loading.value = true
  try {
    matrix.value = await getDiplomacyActionMatrix(matrixStanceId.value)
  } catch (error) {
    ElMessage.error(error.message || '外交互动表加载失败')
  } finally {
    loading.value = false
  }
}

async function saveCell(row, action) {
  let value = Number(row.values[String(action.id)])
  if (!Number.isFinite(value)) value = 0
  value = Math.max(-100, Math.min(100, Math.round(value)))
  row.values[String(action.id)] = value
  try {
    matrix.value = await saveDiplomacyActionMatrixCell({
      stanceId: matrixStanceId.value,
      attitudeId: row.attitudeId,
      actionId: action.id,
      value
    })
    emit('saved')
  } catch (error) {
    ElMessage.error(error.message || '互动表数值保存失败')
    await loadMatrix()
  }
}

async function resetMatrix() {
  try {
    await ElMessageBox.confirm('恢复当前姿态下所有态度与互动的默认数值？手调值会被覆盖。', '恢复默认值', {
      type: 'warning'
    })
    matrix.value = await resetDiplomacyActionMatrix(matrixStanceId.value)
    emit('saved')
    ElMessage.success('已恢复默认外交互动表')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '恢复失败')
  }
}

watch(() => props.modelValue, (open) => {
  if (!open) return
  matrixStanceId.value = props.stanceId ?? props.stances[0]?.id ?? null
  loadMatrix()
})

watch(matrixStanceId, () => {
  if (props.modelValue) loadMatrix()
})

watch([() => props.stances, () => props.attitudes], ([stanceList]) => {
  const exists = stanceList.some((stance) => Number(stance.id) === Number(matrixStanceId.value))
  if (exists) {
    if (props.modelValue) loadMatrix()
    return
  }
  const preferred = props.stanceId && stanceList.some((s) => Number(s.id) === Number(props.stanceId))
    ? props.stanceId
    : (stanceList[0]?.id ?? null)
  if (Number(preferred) !== Number(matrixStanceId.value)) {
    matrixStanceId.value = preferred
  } else if (!preferred) {
    matrix.value = null
  }
})
</script>

<style scoped>
.matrix-stance-tabs { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin: 4px 0 12px; padding-bottom: 8px; border-bottom: 1px solid var(--border); }
.stance-tab { padding: 6px 12px; border: 1px solid var(--border); border-radius: 7px; background: rgba(13,15,28,.55); color: var(--muted); font-size: 12px; cursor: pointer; }
.stance-tab.active { border-color: var(--tab-color); color: var(--tab-color); background: rgba(216,180,90,.08); }
.stance-tool { padding: 5px 9px; border: 1px solid var(--border); border-radius: 6px; background: rgba(15,18,34,.5); color: var(--muted); font-size: 13px; cursor: pointer; }
.stance-tool:hover { border-color: rgba(216,180,90,.5); color: var(--gold); }
.stance-tool.danger:hover { color: #e5484d; border-color: rgba(229,72,77,.5); }
.stance-tool:disabled { opacity: .45; cursor: not-allowed; }
.stance-hint { margin-left: auto; font-size: 10px; color: var(--muted); }
.matrix-wrap { overflow-x: auto; }
.matrix-table { width: 100%; border-collapse: collapse; font-size: 11px; min-width: 1100px; }
.matrix-table th, .matrix-table td { padding: 6px 7px; border: 1px solid var(--border); text-align: center; vertical-align: middle; }
.matrix-table thead th { background: rgba(15,18,34,.7); color: var(--muted); font-weight: 500; }
.matrix-table .row-head, .matrix-table .attitude-head { text-align: left; min-width: 150px; }
.action-head { min-width: 112px; }
.action-name { display: block; font-size: 11px; color: var(--gold); }
.action-name.positive { color: #5fb3a1; }
.action-name.negative { color: #e5484d; }
.action-head small { display: block; margin-top: 2px; font-size: 9px; font-weight: 400; line-height: 1.3; color: var(--muted); }
.attitude-head { display: flex; flex-direction: column; align-items: flex-start; gap: 2px; }
.attitude-name { padding: 0; border: none; background: transparent; font-size: 12px; font-weight: 600; cursor: pointer; }
.attitude-name:hover { text-decoration: underline; }
.attitude-head small { font-size: 9px; color: var(--muted); }
.cell-input { width: 62px; padding: 4px 5px; border: 1px solid var(--border); border-radius: 5px; background: rgba(13,15,28,.65); color: inherit; font-size: 11px; text-align: center; }
.cell-input:focus { outline: none; border-color: var(--gold); }
.op-cell, .op-head { width: 44px; }
.row-remove { padding: 3px 6px; border: none; border-radius: 5px; background: transparent; color: var(--muted); font-size: 11px; cursor: pointer; }
.row-remove:hover { background: rgba(229,72,77,.12); color: #e5484d; }
.matrix-actions { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; margin-top: 12px; }
.add-btn { padding: 6px 12px; border: 1px solid rgba(216,180,90,.45); border-radius: 7px; background: rgba(216,180,90,.1); color: var(--gold); font-size: 11px; cursor: pointer; }
.add-btn:hover { background: rgba(216,180,90,.18); }
.minor-btn { padding: 6px 12px; border: 1px solid var(--border); border-radius: 7px; background: rgba(15,18,34,.5); color: var(--muted); font-size: 11px; cursor: pointer; }
.minor-btn:hover { border-color: rgba(216,180,90,.5); color: var(--gold); }
.matrix-hint { flex: 1; min-width: 260px; font-size: 11px; line-height: 1.5; color: var(--muted); }
</style>
