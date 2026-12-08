<template>
  <div class="section-card faction-diplomacy-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">⚑</span> 外交
      <small>关系双向建立；评价按「外交姿态 × 对对方态度 × 已触发影响 / 外交互动」逐项结算</small>
      <button type="button" class="matrix-entry-btn" @click="openMatrixDialog">外交影响表</button>
      <button type="button" class="matrix-entry-btn action-matrix-entry-btn" @click="actionMatrixDialogOpen = true">外交互动表</button>
      <button type="button" class="matrix-entry-btn star-map-entry-btn" @click="starMapDialogOpen = true">外交星图</button>
    </div>

    <!-- ==================== 外交关系 ==================== -->
    <div class="stance-bar">
        <span class="stance-label">本阵营外交姿态</span>
        <el-select
          :model-value="stanceId"
          size="small"
          class="stance-select"
          placeholder="选择外交姿态"
          :disabled="!props.factionId"
          @change="onStanceChange"
        >
          <el-option v-for="s in stances" :key="s.id" :label="s.name" :value="s.id">
            <span class="option-dot" :style="{ background: s.color || '#8f97b5' }"></span>{{ s.name }}
            <span class="option-factor">×{{ s.factor }}%</span>
          </el-option>
        </el-select>
        <span class="stance-desc">{{ selectedStance?.description || '姿态决定使用哪一张外交影响表' }}</span>
        <button type="button" class="minor-btn" :disabled="!props.factionId" @click="loadRelations">刷新评价</button>
      </div>

      <div class="relation-table">
        <div class="relation-head">
          <span>对方阵营</span>
          <span>我的外交态度</span>
          <span>外交评价</span>
          <span>触发影响</span>
          <span>关系备注</span>
          <span>操作</span>
        </div>
        <div v-for="row in rows" :key="row.targetFactionId" class="relation-row" :class="{ linked: row.established }">
          <div class="target-cell">
            <strong>{{ row.targetName }}</strong>
            <span class="link-badge" :class="row.established ? 'on' : 'off'">
              {{ row.established ? '已建交' : '未建立' }}
            </span>
          </div>
          <div class="attitude-cell">
            <el-select
              :model-value="row.attitudeId"
              size="small"
              class="cell-select"
              placeholder="选择态度"
              :disabled="!row.established || !props.factionId"
              @change="(v) => onAttitudeChange(row, v)"
            >
              <el-option v-for="a in attitudes" :key="a.id" :label="a.name" :value="a.id">
                <span class="option-dot" :style="{ background: a.color || '#8f97b5' }"></span>{{ a.name }}
                <span class="option-factor">{{ a.weight }}%</span>
              </el-option>
            </el-select>
          </div>
          <div class="evaluation-cell">
            <span class="eval-badge" :class="'level-' + String(row.evaluationLevel || 'NEUTRAL').toLowerCase()">
              <b>{{ row.evaluation > 0 ? '+' + row.evaluation : row.evaluation }}</b>
              <small>{{ row.evaluationLabel }}</small>
            </span>
            <span class="eval-track"><i :style="evaluationStyle(row.evaluation)"></i></span>
          </div>
          <div class="trigger-cell">
            <span v-for="hit in row.triggers" :key="hit.code" class="trigger-chip" :class="hit.kind?.toLowerCase()">
              {{ hit.name }} <b>{{ hit.value > 0 ? '+' + hit.value : hit.value }}</b>
            </span>
            <span v-if="row.interactions?.length" class="interaction-chip" :class="interactionTotal(row) >= 0 ? 'positive' : 'negative'">
              外交互动 <b>{{ formatSigned(interactionTotal(row)) }}</b>
              <small>({{ row.interactions.length }}次)</small>
            </span>
            <span v-if="!row.triggers.length && !row.interactions?.length" class="no-trigger">暂无触发</span>
          </div>
          <el-input
            v-model="row.noteDraft"
            size="small"
            class="note-input"
            placeholder="备注"
            maxlength="500"
            :disabled="!row.established || !props.factionId"
            @blur="() => onNoteBlur(row)"
          />
          <div class="row-actions">
            <button
              v-if="!row.established"
              type="button"
              class="link-btn"
              :disabled="!props.factionId"
              @click="createRelation(row)"
            >建立</button>
            <template v-else>
              <button
                type="button"
                class="action-btn"
                :disabled="!props.factionId"
                @click="openInteractionDialog(row)"
              >互动</button>
              <button
                type="button"
                class="unlink-btn"
                :disabled="!props.factionId"
                @click="removeRelation(row)"
              >解除</button>
            </template>
          </div>
        </div>
        <el-empty v-if="!rows.length && !loading" description="暂无其他阵营" :image-size="50" />
      </div>

    <div class="readonly-note">
      建立关系时会同时写入双方记录；我方对对方的态度与评价各自独立。评价从当前姿态页取「对对方态度行 × 已触发影响列」的数值累加，
      再叠加我方已发起且未撤销的外交互动固定增减，截断到 -100~100：敌对 / 恶劣 / 中立 / 良好 / 友善。
      触发条件由双方五项有效理念、主流与官方文化、主流与国教信仰、异端关系、社会发展度对比实时判定；互动按「外交互动表」在当前姿态与目标态度下取值并写快照，可在弹窗中撤销。
    </div>

    <!-- ==================== 外交影响表弹窗 ==================== -->
    <el-dialog v-model="matrixDialogOpen" title="外交影响表" width="1280px" top="5vh"
               :style="{ maxWidth: '96vw' }" :close-on-click-modal="false" class="matrix-dialog">
      <div class="matrix-stance-tabs">
        <button
          v-for="s in stances"
          :key="s.id"
          type="button"
          :class="['stance-tab', { active: s.id === matrixStanceId }]"
          :style="{ '--tab-color': s.color || '#d8b45a' }"
          @click="matrixStanceId = s.id"
        >{{ s.name }}</button>
        <button type="button" class="stance-tool" title="新增姿态" @click="openStanceDialog()">＋</button>
        <button type="button" class="stance-tool" title="编辑当前姿态" @click="openStanceDialog(activeStance)">✎</button>
        <button type="button" class="stance-tool danger" title="删除当前姿态" @click="removeStance()">×</button>
      </div>

      <div v-if="matrix" class="matrix-wrap">
        <table class="matrix-table">
          <thead>
            <tr>
              <th class="row-head">外交态度 ＼ 外交影响</th>
              <th v-for="impact in matrix.impacts" :key="impact.id" class="impact-head">
                <span class="impact-name" :class="impact.kind?.toLowerCase()">{{ impact.name }}</span>
                <small :title="impact.description">{{ impact.description }}</small>
              </th>
              <th class="op-head">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in matrix.rows" :key="row.attitudeId">
              <td class="attitude-head">
                <button type="button" class="attitude-name" :style="{ color: row.color || 'var(--gold)' }"
                  @click="openAttitudeDialog(row.attitudeId)">{{ row.attitudeName }}</button>
                <small>倍率 {{ row.weight }}%</small>
              </td>
              <td v-for="impact in matrix.impacts" :key="impact.id" class="value-cell">
                <input
                  type="number"
                  min="-100"
                  max="100"
                  class="cell-input"
                  v-model.number="row.values[String(impact.id)]"
                  :title="impact.name + ' · ' + row.attitudeName"
                  @change="saveCell(row, impact)"
                />
              </td>
              <td class="op-cell">
                <button type="button" class="row-remove" @click="removeAttitude(row)">删</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div class="matrix-actions">
          <button type="button" class="add-btn" @click="openAttitudeDialog()">＋ 新增外交态度</button>
          <button type="button" class="minor-btn" @click="resetMatrix">恢复当前姿态默认值</button>
          <span class="matrix-hint">
            横轴为固定触发条件，纵轴可增删改；单元格是评价增减值（-100~100）。姿态倍率与态度倍率决定新行 / 新姿态的默认值，
            手调单元格不会被倍率变更覆盖。
          </span>
        </div>
      </div>
      <el-empty v-else description="请先创建外交姿态" :image-size="50" />
    </el-dialog>

    <!-- ==================== 外交互动弹窗 ==================== -->
    <el-dialog
      v-model="interactionDialogOpen"
      :title="`外交互动 · ${interactionTarget?.targetName || ''}`"
      width="760px"
      top="8vh"
      append-to-body
      :close-on-click-modal="false"
      class="interaction-dialog"
    >
      <div class="interaction-section-label">
        选择互动
        <small class="interaction-hint">实际评价影响见「外交互动表」（按当前姿态 × 对该阵营态度取值）</small>
      </div>
      <div class="interaction-grid">
        <button
          v-for="action in actions"
          :key="action.id"
          type="button"
          class="action-card"
          :class="{
            selected: interactionActionId === action.id,
            negative: action.kind === 'NEGATIVE',
            positive: action.kind !== 'NEGATIVE'
          }"
          @click="interactionActionId = action.id"
        >
          <span class="action-card-head">
            <strong>{{ action.name }}</strong>
            <b class="action-value">基础 {{ formatSigned(action.value) }}</b>
          </span>
          <small :title="action.description">{{ action.description }}</small>
        </button>
      </div>
      <el-empty v-if="!actions.length" description="暂无可发起的外交互动" :image-size="40" />

      <el-form label-position="top" class="interaction-note-form">
        <el-form-item label="互动备注">
          <el-input
            v-model="interactionNote"
            type="textarea"
            :rows="2"
            maxlength="500"
            placeholder="可选：记录本次互动的背景、对象或附带条件"
          />
        </el-form-item>
      </el-form>

      <div class="interaction-history">
        <div class="interaction-section-label">
          互动记录（{{ currentInteractionRow?.interactions?.length || 0 }}）
        </div>
        <div
          v-for="item in currentInteractionRow?.interactions || []"
          :key="item.id"
          class="interaction-history-row"
        >
          <span class="history-name">{{ item.name || ('互动 #' + item.actionId) }}</span>
          <b class="history-value" :class="item.value >= 0 ? 'positive' : 'negative'">{{ formatSigned(item.value) }}</b>
          <span class="history-note" :title="item.note || ''">{{ item.note || '—' }}</span>
          <span class="history-time">{{ formatTime(item.createdAt) }}</span>
          <button type="button" class="row-remove" @click="undoInteraction(item)">撤销</button>
        </div>
        <div v-if="!(currentInteractionRow?.interactions || []).length" class="interaction-empty">
          尚未对该阵营发起外交互动
        </div>
      </div>

      <template #footer>
        <el-button @click="interactionDialogOpen = false">关闭</el-button>
        <el-button type="primary" :disabled="!interactionActionId" @click="applyInteraction">发起互动</el-button>
      </template>
    </el-dialog>

    <DiplomacyActionMatrixDialog
      v-model="actionMatrixDialogOpen"
      :stances="stances"
      :stance-id="localStanceId"
      @saved="loadRelations"
      @create-stance="openStanceDialog()"
      @edit-stance="openStanceDialog($event)"
      @delete-stance="removeStance($event)"
      @create-attitude="openAttitudeDialog()"
      @edit-attitude="openAttitudeDialog($event)"
      @delete-attitude="removeAttitude($event)"
    />

    <DiplomacyStarMapDialog
      v-model="starMapDialogOpen"
      :faction-id="props.factionId"
    />

    <!-- 姿态编辑 -->
    <el-dialog v-model="stanceDialogOpen" :title="editingStanceId ? '编辑外交姿态' : '新增外交姿态'" width="480px" append-to-body>
      <el-form :model="stanceForm" label-position="top">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="名称">
              <el-input v-model="stanceForm.name" maxlength="50" placeholder="例如：和平共处" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="代号">
              <el-input v-model="stanceForm.code" maxlength="40" :disabled="!!editingStanceId" placeholder="留空自动生成" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明">
          <el-input v-model="stanceForm.description" type="textarea" :rows="2" maxlength="300" placeholder="解释这项姿态的含义与内容" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="姿态倍率（%）">
              <el-input-number v-model="stanceForm.factor" :min="0" :max="300" :controls="false" class="full-input" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="展示色">
              <el-input v-model="stanceForm.color" maxlength="20" placeholder="#5fb3a1" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="顺序">
              <el-input-number v-model="stanceForm.sortOrder" :min="0" :max="999" :controls="false" class="full-input" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="stanceDialogOpen = false">取消</el-button>
        <el-button type="primary" @click="saveStance">保存</el-button>
      </template>
    </el-dialog>

    <!-- 态度编辑 -->
    <el-dialog v-model="attitudeDialogOpen" :title="editingAttitudeId ? '编辑外交态度' : '新增外交态度'" width="480px" append-to-body>
      <el-form :model="attitudeForm" label-position="top">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="名称">
              <el-input v-model="attitudeForm.name" maxlength="50" placeholder="例如：友好合作" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="代号">
              <el-input v-model="attitudeForm.code" maxlength="40" :disabled="!!editingAttitudeId" placeholder="留空自动生成" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明">
          <el-input v-model="attitudeForm.description" type="textarea" :rows="2" maxlength="300" placeholder="解释这项态度的含义与内容" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="影响倍率（%）">
              <el-input-number v-model="attitudeForm.weight" :min="-100" :max="200" :controls="false" class="full-input" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="展示色">
              <el-input v-model="attitudeForm.color" maxlength="20" placeholder="#5fb3a1" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="顺序">
              <el-input-number v-model="attitudeForm.sortOrder" :min="0" :max="999" :controls="false" class="full-input" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="attitudeDialogOpen = false">取消</el-button>
        <el-button type="primary" @click="saveAttitude">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import DiplomacyActionMatrixDialog from './DiplomacyActionMatrixDialog.vue'
import DiplomacyStarMapDialog from './DiplomacyStarMapDialog.vue'
import {
  getDiplomacyBootstrap,
  createDiplomacyStance, updateDiplomacyStance, deleteDiplomacyStance,
  createDiplomacyAttitude, updateDiplomacyAttitude, deleteDiplomacyAttitude,
  getDiplomacyMatrix, saveDiplomacyCell, resetDiplomacyMatrix,
  getFactionDiplomacyRelations, createFactionDiplomacyRelation,
  updateFactionDiplomacyRelation, deleteFactionDiplomacyRelation,
  setFactionDiplomacyStance,
  applyFactionDiplomacyAction, undoFactionDiplomacyAction
} from '../api/diplomacy'

const props = defineProps({
  factionId: [Number, String],
  stanceId: [Number, String]
})
const emit = defineEmits(['stance-change', 'count-change'])

const DEFAULT_ATTITUDE_CODE = 'INDIFFERENT'

const matrixDialogOpen = ref(false)
const actionMatrixDialogOpen = ref(false)
const starMapDialogOpen = ref(false)
const loading = ref(false)
const stances = ref([])
const attitudes = ref([])
const impacts = ref([])
const actions = ref([])
const rows = ref([])
const matrix = ref(null)
const interactionDialogOpen = ref(false)
const interactionTarget = ref(null)
const interactionActionId = ref(null)
const interactionNote = ref('')
const localStanceId = ref(props.stanceId ?? null)
const matrixStanceId = ref(props.stanceId ?? null)

const stanceDialogOpen = ref(false)
const editingStanceId = ref(null)
const stanceForm = ref(emptyStanceForm())
const attitudeDialogOpen = ref(false)
const editingAttitudeId = ref(null)
const attitudeForm = ref(emptyAttitudeForm())

const selectedStance = computed(() => stances.value.find((s) => Number(s.id) === Number(localStanceId.value)))
const activeStance = computed(() => stances.value.find((s) => Number(s.id) === Number(matrixStanceId.value)))
const currentInteractionRow = computed(() =>
  interactionTarget.value
    ? rows.value.find((row) => Number(row.targetFactionId) === Number(interactionTarget.value.targetFactionId))
    : null)
const defaultAttitudeId = computed(() =>
  attitudes.value.find((a) => a.code === DEFAULT_ATTITUDE_CODE)?.id ?? attitudes.value[0]?.id ?? null)

function emptyStanceForm() {
  return { name: '', code: '', description: '', color: '#d8b45a', factor: 100, sortOrder: 99 }
}
function emptyAttitudeForm() {
  return { name: '', code: '', description: '', color: '#5fb3a1', weight: 100, sortOrder: 99 }
}

function formatSigned(value) {
  const number = Number(value) || 0
  return number > 0 ? '+' + number : String(number)
}

function formatTime(value) {
  if (!value) return ''
  const date = Array.isArray(value)
    ? new Date(value[0], (value[1] || 1) - 1, value[2] || 1, value[3] || 0, value[4] || 0, value[5] || 0)
    : new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function interactionTotal(row) {
  return (row.interactions || []).reduce((sum, item) => sum + (Number(item.value) || 0), 0)
}

function withNoteDraft(data) {
  return (data || []).map((item) => ({ ...item, noteDraft: item.note || '' }))
}

function evaluationStyle(value) {
  const width = Math.min(50, Math.abs(Number(value) || 0) / 2)
  return {
    width: width + '%',
    left: Number(value) >= 0 ? '50%' : (50 - width) + '%',
    background: Number(value) >= 0 ? '#5fb3a1' : '#c0603e'
  }
}

function openMatrixDialog() {
  matrixDialogOpen.value = true
  loadMatrix()
}

async function loadAll() {
  if (!props.factionId) {
    rows.value = []
    return
  }
  loading.value = true
  try {
    const boot = await getDiplomacyBootstrap()
    stances.value = boot.stances || []
    attitudes.value = boot.attitudes || []
    impacts.value = boot.impacts || []
    actions.value = boot.actions || []
    if (!localStanceId.value && stances.value.length) {
      localStanceId.value = stances.value[0].id
    }
    if (!matrixStanceId.value) matrixStanceId.value = localStanceId.value
    await Promise.all([loadRelations(), loadMatrix()])
  } catch (error) {
    ElMessage.error(error.message || '外交数据加载失败')
  } finally {
    loading.value = false
  }
}

async function loadRelations() {
  if (!props.factionId) return
  try {
    const data = await getFactionDiplomacyRelations(props.factionId)
    rows.value = withNoteDraft(data)
    emit('count-change', rows.value.filter((item) => item.established).length)
  } catch (error) {
    ElMessage.error(error.message || '外交关系加载失败')
  }
}

async function loadMatrix() {
  if (!matrixStanceId.value) return
  try {
    matrix.value = await getDiplomacyMatrix(matrixStanceId.value)
  } catch (error) {
    ElMessage.error(error.message || '外交影响表加载失败')
  }
}

async function onStanceChange(value) {
  if (!props.factionId) return
  try {
    const saved = await setFactionDiplomacyStance(props.factionId, value)
    localStanceId.value = saved.diplomacyStanceId ?? value
    matrixStanceId.value = localStanceId.value
    emit('stance-change', saved)
    await Promise.all([loadRelations(), loadMatrix()])
    ElMessage.success('外交姿态已更新，评价已重新结算')
  } catch (error) {
    ElMessage.error(error.message || '外交姿态保存失败')
  }
}

async function onAttitudeChange(row, value) {
  try {
    const saved = await updateFactionDiplomacyRelation(props.factionId, row.targetFactionId, {
      attitudeId: value,
      note: row.noteDraft
    })
    replaceRow(saved)
    ElMessage.success('外交态度已保存')
  } catch (error) {
    ElMessage.error(error.message || '外交态度保存失败')
    await loadRelations()
  }
}

async function onNoteBlur(row) {
  if (!row.established) return
  if ((row.note || '') === (row.noteDraft || '')) return
  try {
    const saved = await updateFactionDiplomacyRelation(props.factionId, row.targetFactionId, {
      attitudeId: row.attitudeId,
      note: row.noteDraft
    })
    replaceRow(saved)
  } catch (error) {
    ElMessage.error(error.message || '关系备注保存失败')
  }
}

function replaceRow(saved) {
  const index = rows.value.findIndex((item) => item.targetFactionId === saved.targetFactionId)
  if (index < 0) return
  rows.value[index] = { ...saved, noteDraft: saved.note || '' }
}

async function createRelation(row) {
  try {
    const data = await createFactionDiplomacyRelation(props.factionId, {
      targetFactionId: row.targetFactionId,
      attitudeId: defaultAttitudeId.value,
      note: row.noteDraft
    })
    rows.value = withNoteDraft(data)
    emit('count-change', rows.value.filter((item) => item.established).length)
    ElMessage.success('外交关系已建立，双方均生成记录')
  } catch (error) {
    ElMessage.error(error.message || '外交关系建立失败')
  }
}

async function removeRelation(row) {
  try {
    await ElMessageBox.confirm(`确定解除与「${row.targetName}」的外交关系？双方记录都会删除。`, '解除外交关系', {
      type: 'warning'
    })
    await deleteFactionDiplomacyRelation(props.factionId, row.targetFactionId)
    await loadRelations()
    ElMessage.success('外交关系已解除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '解除失败')
  }
}

function openInteractionDialog(row) {
  interactionTarget.value = { targetFactionId: row.targetFactionId, targetName: row.targetName }
  interactionActionId.value = null
  interactionNote.value = ''
  interactionDialogOpen.value = true
}

async function applyInteraction() {
  if (!interactionTarget.value || !interactionActionId.value) return
  try {
    const data = await applyFactionDiplomacyAction(
      props.factionId,
      interactionTarget.value.targetFactionId,
      { actionId: interactionActionId.value, note: interactionNote.value }
    )
    rows.value = withNoteDraft(data)
    interactionNote.value = ''
    ElMessage.success('外交互动已发起，评价已重新结算')
  } catch (error) {
    ElMessage.error(error.message || '外交互动发起失败')
  }
}

async function undoInteraction(item) {
  if (!interactionTarget.value) return
  try {
    await ElMessageBox.confirm(`确定撤销「${item.name || '这条外交互动'}」？对应评价增减会一并移除。`, '撤销外交互动', {
      type: 'warning'
    })
    const data = await undoFactionDiplomacyAction(
      props.factionId,
      interactionTarget.value.targetFactionId,
      item.id
    )
    rows.value = withNoteDraft(data)
    ElMessage.success('外交互动已撤销')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '撤销失败')
  }
}

async function saveCell(row, impact) {
  let value = Number(row.values[String(impact.id)])
  if (!Number.isFinite(value)) value = 0
  value = Math.max(-100, Math.min(100, Math.round(value)))
  row.values[String(impact.id)] = value
  try {
    matrix.value = await saveDiplomacyCell({
      stanceId: matrixStanceId.value,
      attitudeId: row.attitudeId,
      impactId: impact.id,
      value
    })
    await loadRelations()
  } catch (error) {
    ElMessage.error(error.message || '影响数值保存失败')
    await loadMatrix()
  }
}

async function resetMatrix() {
  try {
    await ElMessageBox.confirm('恢复当前姿态下所有态度与影响的默认数值？手调值会被覆盖。', '恢复默认值', {
      type: 'warning'
    })
    matrix.value = await resetDiplomacyMatrix(matrixStanceId.value)
    await loadRelations()
    ElMessage.success('已恢复默认影响表')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '恢复失败')
  }
}

function openStanceDialog(stance = null) {
  editingStanceId.value = stance?.id ?? null
  stanceForm.value = stance
    ? { name: stance.name, code: stance.code, description: stance.description || '', color: stance.color || '', factor: stance.factor ?? 100, sortOrder: stance.sortOrder ?? 0 }
    : emptyStanceForm()
  stanceDialogOpen.value = true
}

async function saveStance() {
  if (!(stanceForm.value.name || '').trim()) {
    ElMessage.error('姿态名称不能为空')
    return
  }
  try {
    if (editingStanceId.value) await updateDiplomacyStance(editingStanceId.value, stanceForm.value)
    else await createDiplomacyStance(stanceForm.value)
    stanceDialogOpen.value = false
    await loadAll()
    ElMessage.success('外交姿态已保存')
  } catch (error) {
    ElMessage.error(error.message || '外交姿态保存失败')
  }
}

async function removeStance(stance = activeStance.value) {
  if (!stance) return
  try {
    await ElMessageBox.confirm(`确定删除姿态「${stance.name}」？该姿态下的影响表与互动表会一并删除。`, '删除外交姿态', {
      type: 'warning'
    })
    await deleteDiplomacyStance(stance.id)
    matrixStanceId.value = null
    if (Number(localStanceId.value) === Number(stance.id)) localStanceId.value = null
    await loadAll()
    ElMessage.success('外交姿态已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '删除失败')
  }
}

function openAttitudeDialog(attitudeId = null) {
  const attitude = attitudes.value.find((a) => Number(a.id) === Number(attitudeId))
  editingAttitudeId.value = attitude?.id ?? null
  attitudeForm.value = attitude
    ? { name: attitude.name, code: attitude.code, description: attitude.description || '', color: attitude.color || '', weight: attitude.weight ?? 100, sortOrder: attitude.sortOrder ?? 0 }
    : emptyAttitudeForm()
  attitudeDialogOpen.value = true
}

async function saveAttitude() {
  if (!(attitudeForm.value.name || '').trim()) {
    ElMessage.error('态度名称不能为空')
    return
  }
  try {
    if (editingAttitudeId.value) await updateDiplomacyAttitude(editingAttitudeId.value, attitudeForm.value)
    else await createDiplomacyAttitude(attitudeForm.value)
    attitudeDialogOpen.value = false
    await loadAll()
    ElMessage.success('外交态度已保存')
  } catch (error) {
    ElMessage.error(error.message || '外交态度保存失败')
  }
}

async function removeAttitude(row) {
  try {
    await ElMessageBox.confirm(`确定删除态度「${row.attitudeName}」？所有姿态下的影响表 / 互动表行与关系引用都会被移除。`, '删除外交态度', {
      type: 'warning'
    })
    await deleteDiplomacyAttitude(row.attitudeId)
    await loadAll()
    ElMessage.success('外交态度已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '删除失败')
  }
}

watch(() => props.factionId, () => {
  localStanceId.value = null
  matrixStanceId.value = null
  loadAll()
}, { immediate: true })

watch(() => props.stanceId, (value) => {
  if (value != null && Number(value) !== Number(localStanceId.value)) {
    localStanceId.value = value
    if (!matrix.value) matrixStanceId.value = value
  }
})

watch(matrixStanceId, () => loadMatrix())
</script>

<style scoped>
.faction-diplomacy-section { padding-bottom: 14px; }
.matrix-entry-btn { margin-left: auto; flex-shrink: 0; padding: 5px 12px; border: 1px solid rgba(216,180,90,.45); border-radius: 7px; background: rgba(216,180,90,.1); color: var(--gold); font-size: 11px; cursor: pointer; }
.matrix-entry-btn:hover { background: rgba(216,180,90,.18); }
.action-matrix-entry-btn, .star-map-entry-btn { margin-left: 6px; }
.stance-bar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; }
.stance-label { font-size: 12px; color: var(--muted); }
.stance-select { width: 180px; }
.option-dot { display: inline-block; width: 7px; height: 7px; margin-right: 7px; border-radius: 50%; vertical-align: middle; }
.option-factor { float: right; margin-left: 16px; font-size: 10px; color: var(--muted); }
.stance-desc { flex: 1; min-width: 160px; font-size: 11px; color: var(--muted); }
.minor-btn, .stance-tool { padding: 5px 10px; border: 1px solid var(--border); border-radius: 6px; background: rgba(15,18,34,.5); color: var(--muted); font-size: 11px; cursor: pointer; }
.minor-btn:hover, .stance-tool:hover { border-color: rgba(216,180,90,.5); color: var(--gold); }
.minor-btn:disabled { opacity: .45; cursor: not-allowed; }
.relation-table { border: 1px solid var(--border); border-radius: 8px; overflow: hidden; }
.relation-head, .relation-row { display: grid; grid-template-columns: minmax(110px, 1fr) 132px 122px minmax(180px, 2fr) minmax(120px, 1.2fr) 116px; gap: 8px; align-items: center; }
.relation-head { padding: 8px 10px; font-size: 11px; color: var(--muted); background: rgba(15,18,34,.7); border-bottom: 1px solid var(--border); }
.relation-row { padding: 8px 10px; border-bottom: 1px solid rgba(255,255,255,.04); font-size: 12px; }
.relation-row:last-child { border-bottom: none; }
.relation-row:hover { background: rgba(255,255,255,.02); }
.target-cell { display: flex; align-items: center; gap: 6px; min-width: 0; }
.target-cell strong { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.link-badge { flex-shrink: 0; padding: 1px 6px; border-radius: 8px; font-size: 10px; line-height: 1.5; }
.link-badge.on { color: #5fb3a1; background: rgba(95,179,161,.12); }
.link-badge.off { color: var(--muted); background: rgba(143,151,181,.12); }
.cell-select { width: 100%; }
.evaluation-cell { display: flex; align-items: center; gap: 6px; min-width: 0; }
.eval-badge { display: flex; align-items: baseline; gap: 4px; white-space: nowrap; }
.eval-badge b { font-size: 14px; }
.eval-badge small { font-size: 10px; }
.eval-badge.level-friendly { color: #62c79b; }
.eval-badge.level-good { color: #5fb3a1; }
.eval-badge.level-neutral { color: var(--muted); }
.eval-badge.level-poor { color: #d8a13a; }
.eval-badge.level-hostile { color: #e5484d; }
.eval-track { position: relative; flex: 1; min-width: 14px; height: 3px; border-radius: 2px; background: rgba(255,255,255,.08); }
.eval-track i { position: absolute; top: 0; bottom: 0; border-radius: 2px; }
.trigger-cell { display: flex; flex-wrap: wrap; gap: 4px; min-width: 0; }
.trigger-chip { padding: 2px 6px; border-radius: 8px; font-size: 10px; line-height: 1.5; border: 1px solid var(--border); color: var(--muted); }
.trigger-chip.positive { color: #5fb3a1; border-color: rgba(95,179,161,.35); }
.trigger-chip.negative { color: #e5484d; border-color: rgba(229,72,77,.35); }
.no-trigger { font-size: 10px; color: var(--muted); }
.interaction-chip { padding: 2px 6px; border-radius: 8px; border: 1px solid rgba(216,180,90,.35); background: rgba(216,180,90,.1); color: var(--gold); font-size: 10px; line-height: 1.5; white-space: nowrap; }
.interaction-chip small { margin-left: 2px; color: var(--muted); font-size: 9px; }
.interaction-chip.positive b { color: #5fb3a1; }
.interaction-chip.negative b { color: #e5484d; }
.note-input { width: 100%; }
.row-actions { display: flex; justify-content: flex-end; gap: 5px; }
.link-btn, .unlink-btn, .action-btn { padding: 4px 8px; border: 1px solid var(--border); border-radius: 6px; background: transparent; color: var(--muted); font-size: 11px; cursor: pointer; }
.link-btn:hover, .action-btn:hover { color: var(--gold); border-color: rgba(216,180,90,.55); }
.unlink-btn:hover { color: #e5484d; border-color: rgba(229,72,77,.5); }
.link-btn:disabled, .unlink-btn:disabled, .action-btn:disabled { opacity: .45; cursor: not-allowed; }
.readonly-note { margin-top: 12px; padding: 8px 10px; border: 1px dashed var(--border); border-radius: 6px; font-size: 11px; line-height: 1.6; color: var(--muted); }

.interaction-section-label { margin: 4px 0 8px; font-size: 12px; font-weight: 600; color: var(--gold); }
.interaction-hint { margin-left: 8px; font-size: 10px; font-weight: 400; color: var(--muted); }
.interaction-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
.action-card { display: flex; flex-direction: column; gap: 4px; padding: 9px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.55); color: inherit; text-align: left; cursor: pointer; transition: border-color .15s, background .15s; }
.action-card:hover { border-color: rgba(216,180,90,.55); }
.action-card.selected { border-color: var(--gold); background: rgba(216,180,90,.1); }
.action-card-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.action-card-head strong { font-size: 12px; }
.action-value { font-size: 12px; }
.action-card.positive .action-value { color: #5fb3a1; }
.action-card.negative .action-value { color: #e5484d; }
.action-card small { min-height: 28px; font-size: 10px; line-height: 1.4; color: var(--muted); }
.interaction-note-form { margin-top: 14px; }
.interaction-note-form :deep(.el-form-item) { margin-bottom: 0; }
.interaction-history { margin-top: 14px; padding-top: 10px; border-top: 1px dashed var(--border); }
.interaction-history-row { display: grid; grid-template-columns: 100px 48px minmax(0, 1fr) 116px 44px; gap: 8px; align-items: center; padding: 6px 4px; border-bottom: 1px solid rgba(255,255,255,.04); font-size: 11px; }
.interaction-history-row:last-child { border-bottom: none; }
.history-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.history-value.positive { color: #5fb3a1; }
.history-value.negative { color: #e5484d; }
.history-note { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--muted); }
.history-time { color: var(--muted); font-size: 10px; text-align: right; }
.interaction-empty { padding: 10px 4px; font-size: 11px; color: var(--muted); }

.matrix-stance-tabs { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin: 4px 0 12px; padding-bottom: 8px; border-bottom: 1px solid var(--border); }
.stance-tab { padding: 6px 12px; border: 1px solid var(--border); border-radius: 7px; background: rgba(13,15,28,.55); color: var(--muted); font-size: 12px; cursor: pointer; }
.stance-tab.active { border-color: var(--tab-color); color: var(--tab-color); background: rgba(216,180,90,.08); }
.stance-tool { padding: 5px 9px; font-size: 13px; }
.stance-tool.danger:hover { color: #e5484d; border-color: rgba(229,72,77,.5); }
.matrix-wrap { overflow-x: auto; }
.matrix-table { width: 100%; border-collapse: collapse; font-size: 11px; min-width: 900px; }
.matrix-table th, .matrix-table td { padding: 6px 7px; border: 1px solid var(--border); text-align: center; vertical-align: middle; }
.matrix-table thead th { background: rgba(15,18,34,.7); color: var(--muted); font-weight: 500; }
.matrix-table .row-head, .matrix-table .attitude-head { text-align: left; min-width: 150px; }
.impact-head { min-width: 104px; }
.impact-name { display: block; font-size: 11px; color: var(--gold); }
.impact-name.positive { color: #5fb3a1; }
.impact-name.negative { color: #e5484d; }
.impact-head small { display: block; margin-top: 2px; font-size: 9px; font-weight: 400; line-height: 1.3; color: var(--muted); }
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
.matrix-hint { flex: 1; min-width: 220px; font-size: 11px; line-height: 1.5; color: var(--muted); }
.full-input { width: 100%; }
@media (max-width: 1100px) {
  .relation-head, .relation-row { grid-template-columns: minmax(110px,1fr) 120px 110px minmax(160px,1.6fr) 116px; }
  .relation-head > :nth-child(5), .relation-row > :nth-child(5) { display: none; }
}
@media (max-width: 640px) {
  .interaction-grid { grid-template-columns: minmax(0, 1fr); }
  .interaction-history-row { grid-template-columns: 88px 42px minmax(0, 1fr) 44px; }
  .interaction-history-row .history-time { display: none; }
}
</style>
