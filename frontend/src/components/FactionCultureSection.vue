<template>
  <div class="section-card faction-culture-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">✦</span> 文化归属
      <small>用占比分配文化构成（合计 100%），主流文化由占比与亚文化层级自动判定；态度表示阵营立场</small>
      <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再配置文化。</div>

    <template v-else>
      <!-- 文化占比饼图：与下方表格共用配色，主流扇区加粗强调 -->
      <div class="culture-composition">
        <div class="pie-panel">
          <svg class="pie-svg" viewBox="0 0 200 200" role="img" aria-label="文化占比饼图">
            <circle v-for="(seg, i) in pieSegments" :key="'seg-' + i" cx="100" cy="100" r="70"
              fill="none" :stroke="seg.color"
              :stroke-width="seg.cultureId === previewMainId ? 34 : 30"
              :stroke-dasharray="`${seg.dash} ${circumference - seg.dash}`"
              :stroke-dashoffset="-seg.offset" transform="rotate(-90 100 100)" />
            <circle cx="100" cy="100" r="50" fill="rgba(13,15,28,.85)" />
            <text x="100" y="94" text-anchor="middle" class="pie-center-label">占比合计</text>
            <text x="100" y="118" text-anchor="middle" class="pie-center-value">{{ totalRatio }}%</text>
          </svg>
          <div class="pie-caption" :class="{ invalid: !ratioValid }">
            {{ ratioValid
              ? (previewMainId != null ? '主流：' + nameOf(previewMainId) : '暂无主流文化')
              : '占比合计 ' + totalRatio + '%（需 100%）' }}
          </div>
        </div>
        <div class="culture-legend">
          <div v-for="item in rows" :key="item._key" class="legend-row" :class="{ main: item.cultureId === previewMainId }">
            <span class="legend-swatch" :style="{ background: colorFor(item.cultureId) }"></span>
            <span class="legend-name">{{ nameOf(item.cultureId) }}</span>
            <span v-if="item.cultureId === previewMainId" class="legend-badge main">主流</span>
            <span v-if="item.attitude === 'OFFICIAL'" class="legend-badge official">官方</span>
            <span class="legend-ratio">{{ item.ratio }}%</span>
          </div>
          <div v-if="!rows.length" class="legend-empty">暂未登记文化</div>
        </div>
      </div>

      <div class="culture-table">
        <div class="table-head">
          <span>文化</span>
          <span>占比</span>
          <span>阵营态度</span>
          <span>说明</span>
          <span>操作</span>
        </div>

        <div v-for="(item, index) in rows" :key="item._key" class="table-row">
          <button type="button" class="culture-cell" @click="openRowPicker(index)">
            <span class="culture-swatch" :style="{ background: colorFor(item.cultureId) }"></span>
            <span class="culture-name">{{ nameOf(item.cultureId) }}</span>
            <span v-if="item.cultureId === previewMainId" class="main-badge">主流</span>
            <span class="trigger-arrow">▾</span>
          </button>

          <div class="ratio-cell">
            <el-slider
              :model-value="item.ratio"
              :min="0"
              :max="100"
              :show-tooltip="false"
              class="ratio-slider"
              @input="(v) => onRatioInput(index, v)"
              @change="commitDraft"
            />
            <span class="ratio-value">{{ item.ratio }}%</span>
          </div>

          <div class="attitude-cell" :class="'att-' + item.attitude">
            <span class="attitude-bar"></span>
            <el-select v-model="item.attitude" size="small" class="cell-select" @change="onAttitudeChange(index)">
              <el-option v-for="a in ATTITUDES" :key="a.value" :label="a.label" :value="a.value">
                <span class="option-dot" :class="'att-' + a.value"></span>{{ a.label }}
              </el-option>
            </el-select>
          </div>

          <el-input v-model="item.note" size="small" placeholder="说明" @blur="commitDraft" />

          <button type="button" class="row-remove" :aria-label="`移除${nameOf(item.cultureId)}`" @click="removeRow(index)">删除</button>
        </div>

        <el-empty v-if="!rows.length" description="暂未登记文化" :image-size="50" />
      </div>

      <div class="ratio-summary" :class="ratioValid ? 'ok' : 'error'">
        <span>占比合计 {{ totalRatio }}%（必须恰好 100%）</span>
        <span v-if="previewMainId != null">· 主流文化：{{ nameOf(previewMainId) }}</span>
        <span v-else-if="rows.length">· 没有超过半数者，暂无主流文化</span>
      </div>

      <div class="table-actions">
        <button type="button" class="add-btn" @click="addPickerOpen = true">＋ 添加文化</button>
        <span class="table-hint">
          某文化与其所有亚文化合计超过 50% 即为「主流文化」；若某个亚文化单独超过 50%，则以该亚文化为主流文化。官方文化（态度）也最多一个，两者的「文化特有」价值观轴会加入「价值观」标签。
        </span>
      </div>

      <!-- 新增文化：多选，已登记的文化禁止重复添加 -->
      <RaceTreePickerDialog
        :open="addPickerOpen"
        title="选择文化"
        mode="multiple"
        entity-label="文化"
        root-label="主文化"
        child-label="亚文化"
        :entities="cultures"
        :selected-ids="[]"
        :disabled-ids="registeredIds"
        @update:open="addPickerOpen = $event"
        @selected="onAddSelected"
      />

      <!-- 替换某一行的文化：单选 -->
      <RaceTreePickerDialog
        :open="rowPickerOpen"
        title="更换文化"
        mode="single"
        entity-label="文化"
        root-label="主文化"
        child-label="亚文化"
        :entities="cultures"
        :selected-id="editingRow != null ? rows[editingRow]?.cultureId : null"
        :disabled-ids="otherIds"
        @update:open="onRowPickerOpenChange"
        @selected="onRowSelected"
      />
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listCultures } from '../api/culture'
import { getFactionCultures, saveFactionCultures } from '../api/faction'
import RaceTreePickerDialog from './RaceTreePickerDialog.vue'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

const props = defineProps({ factionId: [Number, String] })
const emit = defineEmits(['count-change', 'cultures-change'])

const ATTITUDES = [
  { value: 'OFFICIAL', label: '官方文化' },
  { value: 'RECOGNIZED', label: '认可' },
  { value: 'TOLERATED', label: '容忍' },
  { value: 'OPPOSED', label: '反对' }
]
const ATTITUDE_VALUES = ATTITUDES.map((item) => item.value)

const cultures = ref([])
const loading = ref(false)
const ready = ref(false)
const draft = ref({ rows: [] })
let rowSeq = 0
const addPickerOpen = ref(false)
const rowPickerOpen = ref(false)
const editingRow = ref(null)

const cultureMap = computed(() => new Map(cultures.value.map((c) => [Number(c.id), c])))
function nameOf(id) {
  if (id == null) return ''
  const culture = cultureMap.value.get(Number(id))
  return culture ? culture.name : '#' + id
}

const rows = computed(() => draft.value.rows || [])
const registeredIds = computed(() => rows.value.map((item) => Number(item.cultureId)))
const otherIds = computed(() => {
  if (editingRow.value == null) return []
  return rows.value
    .filter((_, index) => index !== editingRow.value)
    .map((item) => Number(item.cultureId))
})

function normalizeAttitude(value) {
  return ATTITUDE_VALUES.includes(value) ? value : 'RECOGNIZED'
}
function normalizeRatio(value) {
  const n = Number(value)
  return Number.isFinite(n) ? Math.min(100, Math.max(0, Math.round(n))) : 0
}

function emitCount() {
  emit('count-change', rows.value.length)
}

function applyConfig(config) {
  const list = config?.cultures || []
  draft.value = {
    rows: list.map((item) => ({
      _key: ++rowSeq,
      cultureId: Number(item.cultureId),
      ratio: normalizeRatio(item.ratio),
      attitude: normalizeAttitude(item.attitude),
      note: item.note || ''
    }))
  }
  emitCount()
}

// 本地预览主流判定，与后端 FactionValueScopeService 口径一致
function rootOf(id, visited = new Set()) {
  const key = Number(id)
  if (!Number.isFinite(key) || visited.has(key)) return key
  visited.add(key)
  const parent = cultureMap.value.get(key)?.parentId
  if (parent == null || Number(parent) === key) return key
  return rootOf(parent, visited)
}
const totalRatio = computed(() => rows.value.reduce((sum, row) => sum + (row.ratio || 0), 0))
const ratioValid = computed(() => !rows.value.length || totalRatio.value === 100)
const previewMainId = computed(() => {
  if (!rows.value.length) return null
  const groupSum = new Map()
  let singleOverHalf = null
  for (const row of rows.value) {
    const ratio = row.ratio || 0
    if (ratio > 50) singleOverHalf = row.cultureId
    const root = rootOf(row.cultureId)
    groupSum.set(root, (groupSum.get(root) || 0) + ratio)
  }
  if (singleOverHalf != null) return singleOverHalf
  for (const [root, sum] of groupSum) {
    if (sum > 50) return root
  }
  return null
})

// 饼图：与表格行、图例共用同一配色；按 cultureId 稳定取色，主流扇区加粗强调
const PALETTE = ['#3b82f6', '#22c55e', '#e5484d', '#8b5cf6', '#06b6d4', '#f59e0b', '#ec4899', '#84cc16']
const circumference = 2 * Math.PI * 70
function colorFor(cultureId) {
  const idx = (Number(cultureId) - 1) % PALETTE.length
  return PALETTE[idx < 0 ? 0 : idx]
}
const pieSegments = computed(() => {
  const segs = []
  // 草稿合计未满 100 时按 100 计算，扇区留缺口直观显示；超过时按实际值归一化
  const total = Math.max(100, totalRatio.value)
  let offset = 0
  for (const row of rows.value) {
    const ratio = row.ratio || 0
    if (ratio <= 0) continue
    const dash = ratio / total * circumference
    segs.push({ dash, offset, color: colorFor(row.cultureId), cultureId: row.cultureId })
    offset += dash
  }
  return segs
})

const sectionAuto = createAutoSaver({
  label: '阵营文化',
  read: () => (props.factionId && ready.value ? draft.value : null),
  validate: () => (ratioValid.value ? true : `文化占比合计必须为 100%（当前 ${totalRatio.value}%）`),
  build: (payload) => ({
    cultures: (payload.rows || []).map((row) => ({
      cultureId: row.cultureId,
      ratio: row.ratio,
      attitude: row.attitude,
      note: row.note || ''
    }))
  }),
  save: (payload) => saveFactionCultures(props.factionId, payload),
  onSaved: (saved) => {
    applyConfig(saved)
    // 可用价值观轴随主流/官方文化变化，通知父页面重新拉取
    emit('cultures-change')
  },
  restore: (snapshot) => {
    draft.value = { ...snapshot }
    emitCount()
  }
})

const sectionStatus = computed(() => sectionAuto.status.value)
const sectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[sectionAuto.status.value] || '')

async function loadCultures() {
  try {
    cultures.value = await listCultures()
  } catch (e) {
    ElMessage.error('加载文化列表失败：' + e.message)
  }
}

async function loadConfig() {
  if (!props.factionId) {
    ready.value = false
    applyConfig(null)
    sectionAuto.reset()
    return
  }
  loading.value = true
  try {
    applyConfig(await getFactionCultures(props.factionId))
    ready.value = true
    sectionAuto.reset()
  } catch (e) {
    ready.value = false
    ElMessage.error('加载阵营文化配置失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function commitDraft() {
  emitCount()
  sectionAuto.commit()
}

// 滑杆拖动时只更新本地草稿，松手后统一提交；此处钳制到 0~100 防止越界
function onRatioInput(index, value) {
  const row = rows.value[index]
  if (!row) return
  row.ratio = normalizeRatio(value)
}

// 官方文化唯一：新设官方时，原官方自动改为「认可」
function onAttitudeChange(index) {
  if (rows.value[index]?.attitude !== 'OFFICIAL') return
  rows.value.forEach((row, i) => {
    if (i !== index && row.attitude === 'OFFICIAL') row.attitude = 'RECOGNIZED'
  })
  commitDraft()
}

function onAddSelected(ids) {
  for (const rawId of ids || []) {
    const id = Number(rawId)
    if (registeredIds.value.includes(id)) continue
    rows.value.push({
      _key: ++rowSeq,
      cultureId: id,
      ratio: 0,
      attitude: 'RECOGNIZED',
      note: ''
    })
  }
  addPickerOpen.value = false
  commitDraft()
}

function openRowPicker(index) {
  editingRow.value = index
  rowPickerOpen.value = true
}

function onRowPickerOpenChange(value) {
  rowPickerOpen.value = value
  if (!value) editingRow.value = null
}

function onRowSelected(entity) {
  const index = editingRow.value
  rowPickerOpen.value = false
  editingRow.value = null
  if (index == null || !rows.value[index] || !entity?.id) return
  const id = Number(entity.id)
  if (rows.value.some((row, i) => i !== index && Number(row.cultureId) === id)) return
  rows.value[index].cultureId = id
  commitDraft()
}

function removeRow(index) {
  rows.value.splice(index, 1)
  commitDraft()
}

watch(() => props.factionId, () => loadConfig(), { immediate: true })
onMounted(loadCultures)
</script>

<style scoped>
.faction-culture-section { padding-bottom: 16px; }
.culture-composition { display: flex; gap: 24px; align-items: center; margin: 10px 0 18px; }
.pie-panel { flex: 0 0 200px; text-align: center; }
.pie-svg { width: 180px; height: 180px; }
.pie-center-label { font-size: 11px; fill: #8f97b5; }
.pie-center-value { font-size: 22px; font-weight: 700; fill: #d8b45a; }
.pie-caption { font-size: 11px; color: var(--muted); margin-top: 2px; }
.pie-caption.invalid { color: #e5484d; }
.culture-legend {
  flex: 1; min-width: 0; display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 6px 14px;
}
.legend-row {
  display: flex; align-items: center; gap: 6px; min-width: 0; font-size: 12px;
  padding: 6px 9px; border: 1px solid var(--border); border-radius: 7px;
  background: rgba(15, 18, 34, .5);
}
.legend-row.main { border-color: rgba(216, 180, 90, .55); background: rgba(216, 180, 90, .06); }
.legend-swatch { flex: 0 0 10px; width: 10px; height: 10px; border-radius: 3px; }
.legend-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.legend-badge { flex-shrink: 0; padding: 0 5px; border-radius: 8px; font-size: 10px; line-height: 1.6; }
.legend-badge.main { color: var(--gold); background: rgba(216, 180, 90, .16); }
.legend-badge.official { color: #5ea0e6; background: rgba(94, 160, 230, .14); }
.legend-ratio { flex: 0 0 40px; text-align: right; color: var(--gold); font-weight: 600; }
.legend-empty { font-size: 11px; color: var(--muted); }
.culture-swatch { flex: 0 0 10px; width: 10px; height: 10px; border-radius: 3px; }
.culture-table { margin: 10px 0 8px; }
.table-head,
.table-row {
  display: grid;
  grid-template-columns: minmax(130px, 1.4fr) 190px 132px minmax(120px, 1.6fr) 56px;
  gap: 10px;
  align-items: center;
}
.table-head {
  padding: 0 8px 6px;
  font-size: 11px;
  color: var(--muted);
  border-bottom: 1px solid var(--border);
}
.table-row {
  padding: 7px 8px;
  border-bottom: 1px solid rgba(255, 255, 255, .04);
}
.table-row:hover { background: rgba(255, 255, 255, .02); }
.culture-cell {
  display: flex; align-items: center; gap: 6px;
  width: 100%; min-height: 30px; padding: 5px 8px;
  border: 1px solid var(--border); border-radius: 6px;
  background: rgba(13, 15, 28, .55); color: inherit;
  font-size: 12px; text-align: left; cursor: pointer;
  transition: border-color .15s;
}
.culture-cell:hover { border-color: rgba(216, 180, 90, .6); }
.culture-name {
  flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.main-badge {
  flex-shrink: 0; padding: 1px 6px; border-radius: 8px;
  background: rgba(216, 180, 90, .16); color: var(--gold);
  font-size: 10px; line-height: 1.5;
}
.trigger-arrow { color: var(--muted); font-size: 10px; }
.ratio-cell { display: flex; align-items: center; gap: 8px; min-width: 0; }
.ratio-slider { flex: 1; min-width: 90px; }
.ratio-value { flex-shrink: 0; width: 38px; font-size: 12px; color: var(--gold); text-align: right; }
.ratio-summary {
  margin: 2px 8px 10px; font-size: 11px; line-height: 1.5;
}
.ratio-summary.ok { color: var(--muted); }
.ratio-summary.error { color: #e5484d; }
.cell-select { width: 100%; }
.attitude-cell { display: flex; align-items: center; gap: 5px; min-width: 0; }
.attitude-cell .cell-select { flex: 1; min-width: 0; }
.attitude-bar {
  flex: 0 0 3px; align-self: stretch; min-height: 20px;
  border-radius: 2px; background: var(--muted);
}
.attitude-cell.att-OFFICIAL .attitude-bar,
.option-dot.att-OFFICIAL { background: #d8b45a; }
.attitude-cell.att-RECOGNIZED .attitude-bar,
.option-dot.att-RECOGNIZED { background: #5ea0e6; }
.attitude-cell.att-TOLERATED .attitude-bar,
.option-dot.att-TOLERATED { background: #9aa0b4; }
.attitude-cell.att-OPPOSED .attitude-bar,
.option-dot.att-OPPOSED { background: #e5484d; }
.option-dot {
  display: inline-block; width: 7px; height: 7px;
  margin-right: 7px; border-radius: 50%; vertical-align: middle;
}
.row-remove {
  padding: 4px 6px; border: none; border-radius: 5px;
  background: transparent; color: var(--muted); font-size: 11px; cursor: pointer;
}
.row-remove:hover { background: rgba(229, 72, 77, .12); color: #e5484d; }
.table-actions {
  display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-bottom: 4px;
}
.add-btn {
  padding: 6px 12px; border: 1px solid rgba(216, 180, 90, .45); border-radius: 7px;
  background: rgba(216, 180, 90, .1); color: var(--gold);
  font-size: 11px; cursor: pointer;
}
.add-btn:hover { background: rgba(216, 180, 90, .18); }
.table-hint { flex: 1; font-size: 11px; line-height: 1.5; color: var(--muted); }
.readonly-note {
  margin-top: 10px; padding: 8px 10px; border: 1px dashed var(--border); border-radius: 6px;
  font-size: 11px; line-height: 1.6; color: var(--muted);
}
</style>
