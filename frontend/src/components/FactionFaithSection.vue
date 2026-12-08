<template>
  <div class="section-card faction-faith-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">✦</span> 信仰构成
      <small>用占比分配派系构成（合计 100%），主流派系由占比与所属信仰派生；国教最多一个</small>
      <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再配置信仰。</div>

    <template v-else>
      <div class="faith-composition">
        <div class="pie-panel">
          <svg class="pie-svg" viewBox="0 0 200 200" role="img" aria-label="派系占比饼图">
            <circle v-for="(seg, i) in pieSegments" :key="'seg-' + i" cx="100" cy="100" r="70"
              fill="none" :stroke="seg.color"
              :stroke-width="seg.id === previewMainId ? 34 : 30"
              :stroke-dasharray="`${seg.dash} ${circumference - seg.dash}`"
              :stroke-dashoffset="-seg.offset" transform="rotate(-90 100 100)" />
            <circle cx="100" cy="100" r="50" fill="rgba(13,15,28,.85)" />
            <text x="100" y="94" text-anchor="middle" class="pie-center-label">派系占比</text>
            <text x="100" y="118" text-anchor="middle" class="pie-center-value">{{ totalRatio }}%</text>
          </svg>
          <div class="pie-caption" :class="{ invalid: !ratioValid }">
            {{ ratioValid
              ? (previewMainId != null ? '主流：' + sectLabel(previewMainId) : '暂无主流派系')
              : '占比合计 ' + totalRatio + '%（需 100%）' }}
          </div>
        </div>
        <div class="pie-panel">
          <svg class="pie-svg" viewBox="0 0 200 200" role="img" aria-label="信仰占比饼图">
            <circle v-for="(seg, i) in faithPieSegments" :key="'faith-seg-' + i" cx="100" cy="100" r="70"
              fill="none" :stroke="seg.color"
              :stroke-width="seg.id === dominantFaithId ? 34 : 30"
              :stroke-dasharray="`${seg.dash} ${circumference - seg.dash}`"
              :stroke-dashoffset="-seg.offset" transform="rotate(-90 100 100)" />
            <circle cx="100" cy="100" r="50" fill="rgba(13,15,28,.85)" />
            <text x="100" y="94" text-anchor="middle" class="pie-center-label">信仰合计</text>
            <text x="100" y="118" text-anchor="middle" class="pie-center-value">{{ totalRatio }}%</text>
          </svg>
          <div class="pie-caption" :class="{ invalid: !ratioValid }">
            {{ ratioValid ? faithSummaryText : '信仰合计 ' + totalRatio + '%（需 100%）' }}
          </div>
        </div>
        <div class="faith-legend">
          <div v-for="item in rows" :key="item._key" class="legend-row" :class="{ main: item.sectId === previewMainId }">
            <span class="legend-swatch" :style="{ background: colorFor(item.sectId) }"></span>
            <span class="legend-name">{{ sectLabel(item.sectId) }}</span>
            <span v-if="item.sectId === previewMainId" class="legend-badge main">主流</span>
            <span v-if="item.attitude === 'STATE'" class="legend-badge state">国教</span>
            <span class="legend-ratio">{{ item.ratio }}%</span>
          </div>
          <div v-if="!rows.length" class="legend-empty">暂未登记派系</div>
        </div>
      </div>

      <div class="faith-table">
        <div class="table-head">
          <span>派系</span>
          <span>占比</span>
          <span>阵营态度</span>
          <span>说明</span>
          <span>操作</span>
        </div>
        <div v-for="(item, index) in rows" :key="item._key" class="table-row">
          <button type="button" class="faith-cell" @click="openRowPicker(index)">
            <span class="faith-swatch" :style="{ background: colorFor(item.sectId) }"></span>
            <span class="faith-name">{{ sectLabel(item.sectId) }}</span>
            <span v-if="item.sectId === previewMainId" class="main-badge">主流</span>
            <span class="trigger-arrow">▾</span>
          </button>
          <div class="ratio-cell">
            <el-slider :model-value="item.ratio" :min="0" :max="100" :show-tooltip="false"
              class="ratio-slider" @input="(v) => onRatioInput(index, v)" @change="commitDraft" />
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
          <button type="button" class="row-remove" :aria-label="`移除${sectLabel(item.sectId)}`" @click="removeRow(index)">删除</button>
        </div>
        <el-empty v-if="!rows.length" description="暂未登记派系" :image-size="50" />
      </div>

      <div class="ratio-summary" :class="ratioValid ? 'ok' : 'error'">
        <span>占比合计 {{ totalRatio }}%（必须恰好 100%）</span>
        <span v-if="previewMainId != null">· 主流派系：{{ sectLabel(previewMainId) }}</span>
        <span v-else-if="rows.length">· 没有超过半数者，暂无主流派系</span>
      </div>

      <div class="table-actions">
        <button type="button" class="add-btn" @click="openAddPicker">＋ 添加派系</button>
        <span class="table-hint">
          同一信仰下的派系合计超过 50% 即为「主流派系」；若某个派系单独超过 50%，则以该派系为主流。
          主流派系与国教派系所属信仰的「信仰特有」价值观轴会加入「价值观」标签（两者取并集）。
        </span>
      </div>

      <el-dialog v-model="pickerOpen" :title="editingRow != null ? '更换派系' : '添加派系'" width="560px">
        <el-input v-model="pickerSearch" placeholder="搜索信仰或派系名称" clearable size="small" class="picker-search" />
        <div class="picker-list">
          <div v-for="faith in groupedSects" :key="faith.faithId" class="picker-tree-root">
            <div class="picker-faith" @click="togglePickerFaith(faith.faithId)">
              <button type="button" class="tree-toggle"
                :aria-label="expandedPickerFaithIds.has(faith.faithId) ? '折叠派系' : '展开派系'"
                @click.stop="togglePickerFaith(faith.faithId)">
                {{ expandedPickerFaithIds.has(faith.faithId) ? '▾' : '▸' }}
              </button>
              <span class="pf-name">{{ faith.name }}</span>
              <span class="pf-badge">派系 {{ faith.sects.length }}</span>
            </div>
            <div v-if="expandedPickerFaithIds.has(faith.faithId)" class="picker-sect-list">
              <div v-for="s in faith.sects" :key="s.id" class="picker-item"
                :class="{ active: isPicked(s.id), disabled: isPickerDisabled(s.id) }" @click="pick(s.id)">
                <span class="pi-check">{{ isPicked(s.id) ? '✓' : '' }}</span>
                <span class="pi-name">{{ s.name }}</span>
                <span v-if="s.isOrthodox" class="pi-badge orthodox">正统</span>
                <span class="pi-badge">经典 {{ s.classicCount || 0 }}</span>
              </div>
            </div>
          </div>
          <el-empty v-if="!groupedSects.length" description="暂无派系" :image-size="40" />
        </div>
        <template #footer>
          <el-button @click="pickerOpen = false">关闭</el-button>
          <el-button v-if="editingRow == null" type="primary" @click="confirmAdd">确定（已选 {{ pendingIds.length }}）</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listFaithSects } from '../api/faith'
import { getFactionFaiths, saveFactionFaiths } from '../api/faction'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'

const props = defineProps({ factionId: [Number, String] })
const emit = defineEmits(['count-change', 'faiths-change'])

const ATTITUDES = [
  { value: 'STATE', label: '国教' },
  { value: 'RECOGNIZED', label: '认可' },
  { value: 'TOLERATED', label: '容忍' },
  { value: 'OPPOSED', label: '反对' },
  { value: 'BANNED', label: '清除' }
]
const ATTITUDE_VALUES = ATTITUDES.map((item) => item.value)
const sects = ref([])
const loading = ref(false)
const ready = ref(false)
const draft = ref({ rows: [] })
let rowSeq = 0
const pickerOpen = ref(false)
const pickerSearch = ref('')
const pendingIds = ref([])
const editingRow = ref(null)
const expandedPickerFaithIds = ref(new Set())

const sectMap = computed(() => new Map(sects.value.map((s) => [Number(s.id), s])))
function sectNameOf(id) {
  if (id == null) return ''
  const sect = sectMap.value.get(Number(id))
  return sect ? sect.name : '#' + id
}
const faithNameMap = computed(() => {
  const map = new Map()
  for (const sect of sects.value) {
    const id = Number(sect.faithId)
    if (!Number.isFinite(id) || map.has(id)) continue
    map.set(id, sect.faithName || ('信仰 #' + id))
  }
  return map
})
function faithNameById(id) {
  const key = Number(id)
  return Number.isFinite(key) ? (faithNameMap.value.get(key) || ('信仰 #' + key)) : ''
}
function sectLabel(id) {
  if (id == null) return ''
  const sect = sectMap.value.get(Number(id))
  if (!sect) return '#' + id
  const prefix = sect.faithName || (sect.faithId != null ? faithNameById(sect.faithId) : '')
  return prefix && prefix !== sect.name ? prefix + ' · ' + sect.name : sect.name
}

const rows = computed(() => draft.value.rows || [])
const registeredIds = computed(() => rows.value.map((item) => Number(item.sectId)))
// 选择器按「信仰 → 派系」分组，与信仰管理页侧栏树保持一致
const groupedSects = computed(() => {
  const q = pickerSearch.value.trim().toLowerCase()
  const groups = new Map()
  for (const sect of sects.value) {
    const faithId = Number(sect.faithId)
    if (!groups.has(faithId)) {
      groups.set(faithId, {
        faithId,
        name: sect.faithName || ('信仰 #' + faithId),
        sects: []
      })
    }
    groups.get(faithId).sects.push(sect)
  }
  const list = [...groups.values()]
  if (!q) return list
  return list.map((faith) => {
    if ((faith.name || '').toLowerCase().includes(q)) return faith
    return { ...faith, sects: faith.sects.filter((s) => (s.name || '').toLowerCase().includes(q)) }
  }).filter((faith) => faith.sects.length)
})
function togglePickerFaith(faithId) {
  const key = Number(faithId)
  const next = new Set(expandedPickerFaithIds.value)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  expandedPickerFaithIds.value = next
}
// 搜索时自动展开命中的信仰，避免只看到分组名而看不到派系
watch(pickerSearch, (value) => {
  if (value.trim()) expandedPickerFaithIds.value = new Set(groupedSects.value.map((f) => f.faithId))
})

function normalizeAttitude(value) {
  return ATTITUDE_VALUES.includes(value) ? value : 'RECOGNIZED'
}
function normalizeRatio(value) {
  const n = Number(value)
  return Number.isFinite(n) ? Math.min(100, Math.max(0, Math.round(n))) : 0
}
function emitCount() { emit('count-change', rows.value.length) }

function applyConfig(config) {
  const list = config?.faiths || []
  draft.value = {
    rows: list.map((item) => ({
      _key: ++rowSeq,
      sectId: Number(item.sectId),
      faithId: Number(item.faithId),
      ratio: normalizeRatio(item.ratio),
      attitude: normalizeAttitude(item.attitude),
      note: item.note || ''
    }))
  }
  emitCount()
}

// 本地预览主流判定：单个派系 > 50% 优先，否则同信仰派系合计 > 50%，取其中占比最高者
const totalRatio = computed(() => rows.value.reduce((sum, row) => sum + (row.ratio || 0), 0))
const ratioValid = computed(() => !rows.value.length || totalRatio.value === 100)
const previewMainId = computed(() => {
  if (!rows.value.length) return null
  const groupSum = new Map()
  let singleOverHalf = null
  for (const row of rows.value) {
    const ratio = row.ratio || 0
    if (ratio > 50) singleOverHalf = row.sectId
    const faithId = sectMap.value.get(Number(row.sectId))?.faithId ?? row.faithId
    groupSum.set(Number(faithId), (groupSum.get(Number(faithId)) || 0) + ratio)
  }
  if (singleOverHalf != null) return singleOverHalf
  for (const [faithId, sum] of groupSum) {
    if (sum <= 50) continue
    let best = null
    let bestRatio = -1
    for (const row of rows.value) {
      const id = sectMap.value.get(Number(row.sectId))?.faithId ?? row.faithId
      if (Number(id) === faithId && (row.ratio || 0) > bestRatio) {
        best = row.sectId
        bestRatio = row.ratio || 0
      }
    }
    if (best != null) return best
  }
  return null
})

// 按所属信仰汇总占比，供第二张饼图展示
const faithTotals = computed(() => {
  const sums = new Map()
  for (const row of rows.value) {
    const sect = sectMap.value.get(Number(row.sectId))
    const faithId = Number(sect?.faithId ?? row.faithId)
    if (!Number.isFinite(faithId)) continue
    sums.set(faithId, (sums.get(faithId) || 0) + (row.ratio || 0))
  }
  return [...sums.entries()]
    .filter((entry) => entry[1] > 0)
    .map(([faithId, ratio]) => ({ faithId, ratio, name: faithNameById(faithId) }))
    .sort((a, b) => b.ratio - a.ratio || a.faithId - b.faithId)
})
const dominantFaithId = computed(() => faithTotals.value.length ? faithTotals.value[0].faithId : null)
const faithSummaryText = computed(() => dominantFaithId.value != null
  ? (faithTotals.value.length > 1 ? `主导：${faithNameById(dominantFaithId.value)}` : `仅含：${faithNameById(dominantFaithId.value)}`)
  : '暂无信仰占比')

const PALETTE = ['#3b82f6', '#22c55e', '#e5484d', '#8b5cf6', '#06b6d4', '#f59e0b', '#ec4899', '#84cc16']
const circumference = 2 * Math.PI * 70
function colorFor(sectId) {
  const idx = (Number(sectId) - 1) % PALETTE.length
  return PALETTE[idx < 0 ? 0 : idx]
}
function segmentsOf(items, idOf, ratioOf) {
  const segs = []
  const total = Math.max(100, totalRatio.value)
  let offset = 0
  for (const item of items) {
    const ratio = ratioOf(item)
    if (ratio <= 0) continue
    const dash = ratio / total * circumference
    segs.push({ id: idOf(item), dash, offset, color: colorFor(idOf(item)) })
    offset += dash
  }
  return segs
}
const pieSegments = computed(() => segmentsOf(rows.value, (row) => row.sectId, (row) => row.ratio || 0))
const faithPieSegments = computed(() => segmentsOf(faithTotals.value, (faith) => faith.faithId, (faith) => faith.ratio))

const sectionAuto = createAutoSaver({
  label: '阵营派系信仰',
  read: () => (props.factionId && ready.value ? draft.value : null),
  validate: () => (ratioValid.value ? true : `派系占比合计必须为 100%（当前 ${totalRatio.value}%）`),
  build: (payload) => ({
    faiths: (payload.rows || []).map((row) => ({
      sectId: row.sectId,
      ratio: row.ratio,
      attitude: row.attitude,
      note: row.note || ''
    }))
  }),
  save: (payload) => saveFactionFaiths(props.factionId, payload),
  onSaved: (saved) => {
    applyConfig(saved)
    emit('faiths-change', saved)
  },
  restore: (snapshot) => {
    draft.value = { ...snapshot }
    emitCount()
  }
})
const sectionStatus = computed(() => sectionAuto.status.value)
const sectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[sectionAuto.status.value] || '')

async function loadSects() {
  try {
    sects.value = await listFaithSects()
    expandedPickerFaithIds.value = new Set(sects.value.map((s) => Number(s.faithId)))
  } catch (e) {
    ElMessage.error('加载派系列表失败：' + e.message)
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
    applyConfig(await getFactionFaiths(props.factionId))
    ready.value = true
    sectionAuto.reset()
  } catch (e) {
    ready.value = false
    ElMessage.error('加载阵营派系配置失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function commitDraft() { emitCount(); sectionAuto.commit() }
function onRatioInput(index, value) {
  const row = rows.value[index]
  if (row) row.ratio = normalizeRatio(value)
}
function onAttitudeChange(index) {
  if (rows.value[index]?.attitude !== 'STATE') return
  rows.value.forEach((row, i) => {
    if (i !== index && row.attitude === 'STATE') row.attitude = 'RECOGNIZED'
  })
  commitDraft()
}

function openAddPicker() {
  pendingIds.value = []
  editingRow.value = null
  pickerSearch.value = ''
  pickerOpen.value = true
}
function openRowPicker(index) {
  pendingIds.value = []
  editingRow.value = index
  pickerSearch.value = ''
  pickerOpen.value = true
}
function isPickerDisabled(id) {
  return editingRow.value == null
    ? registeredIds.value.includes(Number(id))
    : rows.value.some((row, i) => i !== editingRow.value && Number(row.sectId) === Number(id))
}
function isPicked(id) { return pendingIds.value.map(Number).includes(Number(id)) }
function pick(id) {
  if (isPickerDisabled(id)) return
  const key = Number(id)
  const sect = sectMap.value.get(key)
  if (editingRow.value != null) {
    rows.value[editingRow.value].sectId = key
    rows.value[editingRow.value].faithId = sect?.faithId
    pickerOpen.value = false
    editingRow.value = null
    commitDraft()
    return
  }
  const idx = pendingIds.value.map(Number).indexOf(key)
  if (idx >= 0) pendingIds.value.splice(idx, 1)
  else pendingIds.value.push(key)
}
function confirmAdd() {
  // 空配置下新增派系时默认把首个派系设为 100%，否则占比合计不为 100 会被校验拦住
  const needInitialRatio = rows.value.length === 0 || totalRatio.value === 0
  let firstAdded = true
  for (const rawId of pendingIds.value) {
    const id = Number(rawId)
    if (registeredIds.value.includes(id)) continue
    rows.value.push({
      _key: ++rowSeq, sectId: id,
      faithId: sectMap.value.get(id)?.faithId,
      ratio: needInitialRatio && firstAdded ? 100 : 0,
      attitude: 'RECOGNIZED',
      note: ''
    })
    firstAdded = false
  }
  pickerOpen.value = false
  pendingIds.value = []
  commitDraft()
}
function removeRow(index) { rows.value.splice(index, 1); commitDraft() }

watch(() => props.factionId, () => loadConfig(), { immediate: true })
onMounted(loadSects)
</script>

<style scoped>
.faction-faith-section { padding-bottom: 16px; }
.faith-composition { display: flex; gap: 16px; align-items: center; margin: 10px 0 18px; }
.pie-panel { flex: 0 0 160px; text-align: center; }
.pie-svg { width: 150px; height: 150px; }
.pie-center-label { font-size: 11px; fill: #8f97b5; }
.pie-center-value { font-size: 22px; font-weight: 700; fill: #d8b45a; }
.pie-caption { font-size: 11px; color: var(--muted); margin-top: 2px; }
.pie-caption.invalid { color: #e5484d; }
.faith-legend { flex: 1; min-width: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 6px 12px; }
.legend-row { display: flex; align-items: center; gap: 6px; min-width: 0; font-size: 12px; padding: 6px 9px; border: 1px solid var(--border); border-radius: 7px; background: rgba(15,18,34,.5); }
.legend-row.main { border-color: rgba(216,180,90,.55); background: rgba(216,180,90,.06); }
.legend-swatch, .faith-swatch { flex: 0 0 10px; width: 10px; height: 10px; border-radius: 3px; }
.legend-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.legend-badge { flex-shrink: 0; padding: 0 5px; border-radius: 8px; font-size: 10px; line-height: 1.6; }
.legend-badge.main { color: var(--gold); background: rgba(216,180,90,.16); }
.legend-badge.state { color: #e5484d; background: rgba(229,72,77,.14); }
.legend-ratio { flex: 0 0 40px; text-align: right; color: var(--gold); font-weight: 600; }
.legend-empty { font-size: 11px; color: var(--muted); }
.faith-table { margin: 10px 0 8px; }
.table-head, .table-row { display: grid; grid-template-columns: minmax(180px, 1.6fr) 190px 132px minmax(120px, 1.5fr) 56px; gap: 10px; align-items: center; }
.table-head { padding: 0 8px 6px; font-size: 11px; color: var(--muted); border-bottom: 1px solid var(--border); }
.table-row { padding: 7px 8px; border-bottom: 1px solid rgba(255,255,255,.04); }
.table-row:hover { background: rgba(255,255,255,.02); }
.faith-cell { display: flex; align-items: center; gap: 6px; width: 100%; min-height: 30px; padding: 5px 8px; border: 1px solid var(--border); border-radius: 6px; background: rgba(13,15,28,.55); color: inherit; font-size: 12px; text-align: left; cursor: pointer; }
.faith-cell:hover { border-color: rgba(216,180,90,.6); }
.faith-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.main-badge { flex-shrink: 0; padding: 1px 6px; border-radius: 8px; background: rgba(216,180,90,.16); color: var(--gold); font-size: 10px; line-height: 1.5; }
.trigger-arrow { color: var(--muted); font-size: 10px; }
.ratio-cell { display: flex; align-items: center; gap: 8px; min-width: 0; }
.ratio-slider { flex: 1; min-width: 90px; }
.ratio-value { flex-shrink: 0; width: 38px; font-size: 12px; color: var(--gold); text-align: right; }
.ratio-summary { margin: 2px 8px 10px; font-size: 11px; line-height: 1.5; }
.ratio-summary.ok { color: var(--muted); }
.ratio-summary.error { color: #e5484d; }
.cell-select { width: 100%; }
.attitude-cell { display: flex; align-items: center; gap: 5px; min-width: 0; }
.attitude-cell .cell-select { flex: 1; min-width: 0; }
.attitude-bar { flex: 0 0 3px; align-self: stretch; min-height: 20px; border-radius: 2px; background: var(--muted); }
.attitude-cell.att-STATE .attitude-bar, .option-dot.att-STATE { background: #e5484d; }
.attitude-cell.att-RECOGNIZED .attitude-bar, .option-dot.att-RECOGNIZED { background: #5ea0e6; }
.attitude-cell.att-TOLERATED .attitude-bar, .option-dot.att-TOLERATED { background: #9aa0b4; }
.attitude-cell.att-OPPOSED .attitude-bar, .option-dot.att-OPPOSED { background: #d8b45a; }
.attitude-cell.att-BANNED .attitude-bar, .option-dot.att-BANNED { background: #6b7280; }
.option-dot { display: inline-block; width: 7px; height: 7px; margin-right: 7px; border-radius: 50%; vertical-align: middle; }
.row-remove { padding: 4px 6px; border: none; border-radius: 5px; background: transparent; color: var(--muted); font-size: 11px; cursor: pointer; }
.row-remove:hover { background: rgba(229,72,77,.12); color: #e5484d; }
.table-actions { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-bottom: 4px; }
.add-btn { padding: 6px 12px; border: 1px solid rgba(216,180,90,.45); border-radius: 7px; background: rgba(216,180,90,.1); color: var(--gold); font-size: 11px; cursor: pointer; }
.add-btn:hover { background: rgba(216,180,90,.18); }
.table-hint { flex: 1; font-size: 11px; line-height: 1.5; color: var(--muted); }
.readonly-note { margin-top: 10px; padding: 8px 10px; border: 1px dashed var(--border); border-radius: 6px; font-size: 11px; line-height: 1.6; color: var(--muted); }
.picker-search { margin-bottom: 10px; }
.picker-list { max-height: 380px; overflow: auto; padding: 2px 4px; }
.picker-tree-root { margin-bottom: 8px; }
.picker-faith { display: flex; align-items: center; gap: 6px; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--panel2); cursor: pointer; }
.picker-faith:hover { border-color: rgba(216,180,90,.5); }
.tree-toggle { flex: 0 0 16px; width: 16px; padding: 0; border: none; background: transparent; color: var(--gold); font-size: 12px; cursor: pointer; }
.pf-name { flex: 1; font-weight: 600; font-size: 12px; }
.pf-badge { font-size: 10px; color: var(--gold); border: 1px solid rgba(216,180,90,.3); border-radius: 10px; padding: 1px 7px; }
.picker-sect-list { margin: 4px 0 8px 14px; padding-left: 10px; border-left: 1px dashed rgba(216,180,90,.35); }
.picker-item { display: flex; align-items: center; gap: 8px; padding: 7px 10px; margin-bottom: 4px; border: 1px solid transparent; border-radius: 7px; background: rgba(13,15,28,.5); cursor: pointer; }
.picker-item:hover { border-color: var(--border); }
.picker-item.active { border-color: var(--gold); background: rgba(216,180,90,.08); }
.picker-item.disabled { opacity: .4; cursor: not-allowed; }
.pi-check { flex: 0 0 14px; width: 14px; height: 14px; line-height: 12px; text-align: center; font-size: 11px; border: 1px solid var(--border); border-radius: 3px; color: var(--gold); }
.picker-item.active .pi-check { border-color: var(--gold); background: rgba(216,180,90,.12); }
.pi-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12px; }
.pi-badge { font-size: 9px; color: var(--muted); border: 1px solid var(--border); border-radius: 8px; padding: 1px 6px; }
.pi-badge.orthodox { color: #d8a13a; border-color: rgba(216,161,58,.45); }
@media (max-width: 960px) { .faith-composition, .table-head, .table-row { grid-template-columns: 1fr; } .faith-composition { display: block; } }
</style>
