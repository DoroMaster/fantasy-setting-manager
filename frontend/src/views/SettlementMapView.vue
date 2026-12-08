<template>
  <div class="sm-page">
    <div class="sm-toolbar">
      <div class="sm-toolbar-row">
        <span class="sm-title">定居点地图</span>
        <el-select v-model="selectedWorldId" size="small" class="sm-world-select" placeholder="选择世界" @change="onWorldChange">
          <el-option v-for="w in worlds" :key="w.id" :label="w.name" :value="w.id" />
        </el-select>
        <el-select v-model="selectedSettlementId" size="small" class="sm-world-select" placeholder="选择定居点" :disabled="!selectedWorldId" @change="onSettlementChange">
          <el-option v-for="s in settlements" :key="s.id" :label="`${s.name}（${settlementTypeName(s.type)}）`" :value="s.id" />
        </el-select>
        <template v-if="map">
          <span class="sm-source" :class="map.layoutSource === 'WORLD' ? 'world' : ''">{{ layoutSourceText }}</span>
          <span class="sm-meta">{{ cells.length }} 格 · 已放置 {{ buildings.length }} 座建筑 · 占用 {{ stats.occupiedCells || 0 }} 格</span>
          <el-button size="small" @click="fit">适应视图</el-button>
          <el-button size="small" plain @click="resyncFromWorld">从世界地图同步</el-button>
        </template>
        <span class="sm-spacer" />
        <label class="sm-toggle"><input type="checkbox" v-model="showLandforms" @change="redrawAll"> 地貌</label>
        <label class="sm-toggle"><input type="checkbox" v-model="showRivers" @change="redrawAll"> 河流</label>
        <label class="sm-toggle"><input type="checkbox" v-model="showDistricts" @change="redrawAll"> 区划</label>
        <label class="sm-toggle"><input type="checkbox" v-model="showDistrictBorders" @change="redrawAll"> 区界</label>
        <label class="sm-toggle"><input type="checkbox" v-model="showLegend"> 图例</label>
        <span class="sm-zoom">{{ zoomText }}</span>
      </div>
    </div>

    <div class="sm-body">
      <aside class="sm-panel sm-left">
        <h3>绘制模式</h3>
        <div class="sm-hint">世界地图每格已展开为六环同心六边形（127 格）。一格只能放一座建筑，占用格再次放置会提示替换；选中建筑后按 Delete 可删除；地形/地貌/区划用笔刷绘制；右键或空格拖动平移，滚轮缩放。</div>
        <div class="sm-btn-grid sm-btn-grid-two">
          <button :class="['sm-tool', { on: mode === 'select' }]" @click="chooseMode('select')">选择</button>
          <button :class="['sm-tool', { on: mode === 'erase' }]" @click="chooseMode('erase')">擦除</button>
        </div>
        <div class="sm-btn-grid sm-btn-grid-four">
          <button :class="['sm-tool', { on: mode === 'place' }]" @click="chooseMode('place')">放置</button>
          <button :class="['sm-tool', { on: mode === 'terrain' }]" @click="chooseMode('terrain')">地形</button>
          <button :class="['sm-tool', { on: mode === 'landform' }]" @click="chooseMode('landform')">地貌</button>
          <button :class="['sm-tool', { on: mode === 'district' }]" @click="chooseMode('district')">区划</button>
        </div>

        <template v-if="mode === 'place'">
          <h3>阵营解锁提示</h3>
          <el-select v-model="hintFactionId" size="small" clearable placeholder="选择阵营查看解锁状态" style="width:100%" @change="loadUnlockHints">
            <el-option v-for="f in factions" :key="f.id" :label="f.name" :value="f.id" />
          </el-select>
          <div class="sm-hint">解锁状态仅作参考，不影响放置。</div>
        </template>

        <template v-if="mode === 'terrain'">
          <h3>地形笔刷</h3>
          <div class="sm-library-list">
            <button v-for="t in catalog.terrains" :key="t.code"
                    :class="['sm-library-item', { on: terrainBrush === t.code }]"
                    @click="chooseTerrain(t)">
              <i class="sm-swatch" :style="{ background: t.color }" />
              <span class="sm-lib-main">
                <span class="sm-lib-name">{{ t.label || t.code }}</span>
                <small class="sm-lib-cat">{{ t.code }}</small>
              </span>
            </button>
            <div v-if="!catalog.terrains.length" class="sm-hint">地形目录为空。</div>
          </div>
          <div class="sm-hint">切换地形后，与该地形不兼容的原地貌会自动清除。</div>
        </template>

        <template v-if="mode === 'landform'">
          <h3>地貌笔刷</h3>
          <div class="sm-library-list">
            <button :class="['sm-library-item', { on: landformBrush === '' }]" @click="chooseLandform(null)">
              <i class="sm-swatch sm-swatch-empty" />
              <span class="sm-lib-main">
                <span class="sm-lib-name">无地貌</span>
                <small class="sm-lib-cat">清除当前格地貌</small>
              </span>
            </button>
            <button v-for="l in catalog.landforms" :key="l.code"
                    :class="['sm-library-item', { on: landformBrush === l.code }]"
                    @click="chooseLandform(l)">
              <i class="sm-swatch" :style="{ background: l.color || '#8f9ba8' }" />
              <span class="sm-lib-main">
                <span class="sm-lib-name">{{ l.label || l.code }}</span>
                <small class="sm-lib-cat">{{ (l.allowedTerrains || []).join('/') || '不限地形' }}</small>
              </span>
            </button>
            <div v-if="!catalog.landforms.length" class="sm-hint">地貌目录为空。</div>
          </div>
          <div class="sm-hint">地貌需与格子当前地形兼容；不兼容的格子会被跳过。</div>
        </template>

        <template v-if="mode === 'district'">
          <h3>区划列表 <small>（参照世界地图行省）</small></h3>
          <div class="sm-library-list">
            <button v-for="d in districts" :key="d.id"
                    :class="['sm-library-item', { on: selectedDistrictId === d.id }]"
                    @click="chooseDistrict(d)">
              <i class="sm-swatch" :style="{ background: d.color }" />
              <span class="sm-lib-main">
                <span class="sm-lib-name">{{ d.name }}</span>
                <small class="sm-lib-cat">{{ d.cellCount || 0 }} 格 · {{ districtTypeName(d.type) }}</small>
              </span>
            </button>
            <div v-if="!districts.length" class="sm-hint">暂无区划，先新建一个。</div>
          </div>
          <el-button size="small" type="primary" plain class="sm-wide-btn" :disabled="!map" @click="createDistrict">新建区划</el-button>
          <h3>区划笔刷</h3>
          <div class="sm-btn-grid sm-btn-grid-two">
            <button :class="['sm-tool', { on: districtBrush === 'ADD' }]" @click="districtBrush = 'ADD'">划入</button>
            <button :class="['sm-tool', { on: districtBrush === 'REMOVE' }]" @click="districtBrush = 'REMOVE'">移出</button>
          </div>
          <div class="sm-hint">选中区划后用笔刷点击/拖动划入；划入会覆盖原归属，移出只清当前区划。</div>
          <template v-if="selectedDistrict">
            <h3>区划详情</h3>
            <div class="sm-field">
              <label>名称（失焦保存）</label>
              <el-input size="small" :model-value="selectedDistrict.name" @input="v => onDistrictInput('name', v)" @blur="patchDistrict('name', selectedDistrict.name)" />
            </div>
            <div class="sm-field">
              <label>代号（失焦保存）</label>
              <el-input size="small" :model-value="selectedDistrict.code || ''" @input="v => onDistrictInput('code', v)" @blur="patchDistrict('code', selectedDistrict.code || '')" />
            </div>
            <div class="sm-field">
              <label>类型（选择即保存）</label>
              <el-select size="small" :model-value="selectedDistrict.type" @change="v => patchDistrict('type', v)">
                <el-option v-for="t in DISTRICT_TYPES" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </div>
            <div class="sm-field">
              <label>颜色（选择即保存）</label>
              <el-color-picker :model-value="selectedDistrict.color" @change="v => patchDistrict('color', v)" />
            </div>
            <div class="sm-field">
              <label>说明（失焦保存）</label>
              <el-input type="textarea" :rows="2" :model-value="selectedDistrict.description || ''" @input="v => onDistrictInput('description', v)" @blur="patchDistrict('description', selectedDistrict.description || '')" />
            </div>
            <el-button size="small" type="danger" plain class="sm-wide-btn" @click="deleteDistrict">删除区划</el-button>
          </template>
        </template>

        <template v-if="mode !== 'terrain' && mode !== 'landform' && mode !== 'district'">
          <h3>建筑库 <small>（点击选中后放置）</small></h3>
          <div class="sm-search">
            <el-input v-model="librarySearch" size="small" clearable placeholder="搜索建筑" :prefix-icon="Search" />
          </div>
          <div class="sm-library-list">
            <button v-for="b in filteredLibrary" :key="b.id"
                    :class="['sm-library-item', { on: selectedBuildingId === b.id }]"
                    @click="chooseBuilding(b)">
              <i class="sm-swatch" :style="{ background: categoryColor(b.category) }" />
              <span class="sm-lib-main">
                <span class="sm-lib-name">{{ b.name }}</span>
                <small class="sm-lib-cat">{{ b.category || '未分类' }}</small>
              </span>
              <span v-if="unlockHint(b)" class="sm-unlock" :class="unlockHint(b).ok ? 'ok' : 'no'">{{ unlockHint(b).ok ? '✓' : '✕' }}</span>
            </button>
            <div v-if="!filteredLibrary.length" class="sm-hint">暂无建筑，请先在「社会发展 → 建筑」添加。</div>
          </div>

          <h3>自定义建筑 <small>（仅存在于本图）</small></h3>
          <div class="sm-field">
            <label>名称</label>
            <el-input v-model="customBuildingName" size="small" maxlength="100" placeholder="输入建筑名称" />
          </div>
          <div class="sm-field">
            <label>颜色</label>
            <el-color-picker v-model="customBuildingColor" size="small" :predefine="PRESET_COLORS" />
            <span class="sm-hint-inline">{{ customBuildingColor }}</span>
          </div>
          <div class="sm-field">
            <label>符号</label>
            <el-input v-model="customBuildingIcon" size="small" maxlength="2" placeholder="留空取名称首字" />
          </div>
          <el-button size="small" type="primary" :disabled="!map" @click="createCustomBuilding">创建自定义建筑</el-button>
          <div class="sm-hint">创建后在画布逐格点击放置，每次点击生成一座新建筑；可在右侧实例详情继续修改。</div>

          <h3>放置设置</h3>
          <div class="sm-field">
            <label>标记颜色</label>
            <el-color-picker v-model="placeColor" size="small" :predefine="PRESET_COLORS" @change="onPlaceColorChange" />
            <span class="sm-hint-inline">{{ placeColor }}</span>
          </div>
          <div class="sm-field">
            <label>标记符号</label>
            <el-input v-model="placeIcon" size="small" maxlength="2" placeholder="如 ⌂ ⚔ ✦（留空取建筑名首字）" />
          </div>
          <div class="sm-hint">在画布上拖动可让一座建筑连续占多格；单击占一格。</div>
        </template>
      </aside>

      <main class="sm-main">
        <div ref="wrapRef" class="sm-canvas-wrap">
          <canvas ref="canvasRef" @contextmenu.prevent />
          <div v-if="!map" class="sm-empty">
            {{ selectedSettlementId ? '正在准备地图…' : '请先选择世界与定居点，开始布置建筑。' }}
          </div>
          <div class="sm-tooltip" :style="tooltipStyle" v-if="tooltipText">{{ tooltipText }}</div>
          <div v-if="map && showLegend && legendBuildings.length" class="sm-building-legend">
            <div class="sm-legend-title">已用建筑</div>
            <div v-for="b in legendBuildings" :key="b.key" class="sm-legend-item">
              <i class="sm-legend-icon" :style="{ background: b.color }">{{ b.icon }}</i>
              <span class="sm-legend-name">{{ b.name }}</span>
              <small v-if="b.count > 1">×{{ b.count }}</small>
            </div>
          </div>
        </div>
        <div class="sm-status">
          <span v-if="!map">未选择定居点</span>
          <template v-else>
            <span>模式：{{ modeName }}</span>
            <span v-if="mode === 'place' && selectedBuilding">当前建筑：{{ selectedBuilding.name || selectedBuilding.label }}</span>
            <span v-if="mode === 'terrain' && terrainBrush">当前地形：{{ terrainByCode[terrainBrush]?.label || terrainBrush }}</span>
            <span v-if="mode === 'landform'">当前地貌：{{ landformBrush ? (landformByCode[landformBrush]?.label || landformBrush) : '无地貌' }}</span>
            <span v-if="mode === 'district'">当前区划：{{ selectedDistrict?.name || '未选择' }} · {{ districtBrush === 'ADD' ? '划入' : '移出' }}</span>
            <span class="sm-spacer" />
            <span>{{ hoverText }}</span>
          </template>
        </div>
      </main>

      <aside class="sm-panel sm-right">
        <h3>地图上的建筑</h3>
        <div ref="buildingListRef" class="sm-building-list">
          <button v-for="b in buildings" :key="b.id"
                  :data-instance-id="b.id"
                  :class="['sm-building-item', { on: selectedInstanceId === b.id }]"
                  @click="selectInstance(b)">
            <i class="sm-swatch" :style="{ background: b.color || categoryColor(b.buildingCategory) }" />
            <span class="sm-bi-main">
              <span class="sm-bi-name">{{ b.label || b.buildingName || ('建筑 #' + b.buildingId) }}</span>
              <small>{{ (b.cells || []).length }} 格 · {{ b.buildingCategory || '未分类' }}</small>
            </span>
            <el-button link type="danger" :icon="Delete" @click.stop="removeBuilding(b)" />
          </button>
          <div v-if="!buildings.length" class="sm-hint">还没有建筑，选择左侧建筑后在画布上放置。</div>
        </div>

        <template v-if="selectedInstance">
          <h3>建筑详情</h3>
          <div class="sm-field">
            <label>显示名称</label>
            <el-input v-model="selectedInstance.label" size="small" placeholder="留空使用全局建筑名" @blur="patchInstance('label', selectedInstance.label)" />
          </div>
          <div class="sm-field">
            <label>标记颜色</label>
            <el-color-picker v-model="selectedInstance.color" size="small" :predefine="PRESET_COLORS" @change="patchInstance('color', selectedInstance.color)" />
          </div>
          <div class="sm-field">
            <label>标记符号</label>
            <el-input v-model="selectedInstance.icon" size="small" maxlength="2" @blur="patchInstance('icon', selectedInstance.icon)" />
          </div>
          <div class="sm-field">
            <label>备注</label>
            <el-input v-model="selectedInstance.note" size="small" type="textarea" :rows="2" @blur="patchInstance('note', selectedInstance.note)" />
          </div>
          <div class="sm-hint">占 {{ (selectedInstance.cells || []).length }} 格。用「放置」模式在已有建筑相邻格点击可增加一座新建筑；如需调整占地形状，可先擦除再重新放置。</div>
        </template>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'

const props = defineProps({
  /** 从世界地图跳转过来时指定的目标：{ worldId, settlementId, settlementName } */
  target: { type: Object, default: null }
})
const emit = defineEmits(['target-consumed'])
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Search } from '@element-plus/icons-vue'
import { cellCenter, cellCorners, traceCell, gridSize, pickCell, SQRT3 } from '../utils/settlementGrid'
import { neighborsOf } from '../utils/worldMapGeometry'
import { drawLandform } from '../utils/landformPainter'
import { listWorlds, listSettlements, getWorldCatalog } from '../api/worldMap'
import { listFactions } from '../api/faction'
import { listBuildings, listBuildingUnlockStatus } from '../api/building'
import {
  listSettlementMaps, ensureSettlementMap, resyncSettlementMap, listSettlementCells, updateSettlementCells,
  listSettlementBuildings, createSettlementBuilding, updateSettlementBuilding,
  deleteSettlementBuilding, getSettlementMapStats,
  listSettlementDistricts, createSettlementDistrict, updateSettlementDistrict, deleteSettlementDistrict
} from '../api/settlementMap'

const PRESET_COLORS = ['#d8b45a', '#7bd8a0', '#6aa9e0', '#e08a8a', '#b58ce0', '#e0a860']
const DISTRICT_TYPES = [
  { value: 'DISTRICT', label: '区划' },
  { value: 'CAPITAL', label: '核心区' },
  { value: 'AUTONOMY', label: '自治区' },
  { value: 'COLONY', label: '殖民区' },
  { value: 'FRONTIER', label: '边疆区' }
]
const CELL = 9 // 本地六边形子格外接圆半径（像素）
const DEFAULT_SUBDIVISION = 6

/** 当前地图每个世界格展开的同心六边形半径 */
function currentSubdivision () { return map.value?.subdivision || DEFAULT_SUBDIVISION }

/** 本地六边形子格所属的世界格（六环形态直接读 cell 上的世界坐标） */
function worldCellOf (col, row) {
  const info = cellInfo([col, row])
  if (info && info.worldCol != null && info.worldRow != null) return [info.worldCol, info.worldRow]
  const sub = currentSubdivision()
  const originCol = map.value?.originCol || 0
  const originRow = map.value?.originRow || 0
  return [Math.floor(col / sub) + originCol, Math.floor(row / sub) + originRow]
}
const SETTLEMENT_TYPES = { VILLAGE: '村庄', TOWN: '乡镇', CITY: '城市', CITY_CLUSTER: '城市群' }
const CATEGORY_COLORS = { 行政: '#d8b45a', 军事: '#e08a8a', 文化: '#7bc8d8', 宗教: '#b58ce0', 生产: '#7bd8a0' }

const worlds = ref([])
const settlements = ref([])
const factions = ref([])
const library = ref([])
const catalog = ref({ terrains: [], landforms: [] })
const selectedWorldId = ref(null)
const selectedSettlementId = ref(null)
const map = ref(null)
const cells = ref([])
const buildings = ref([])
const stats = ref({})
const selectedBuildingId = ref(null)
const selectedInstanceId = ref(null)
const buildingListRef = ref(null)
const customTemplate = ref(null)
const terrainBrush = ref(null)
const landformBrush = ref(null)
const districts = ref([])
const selectedDistrictId = ref(null)
const districtEdits = ref({})
const districtBrush = ref('ADD')
const customBuildingName = ref('')
const customBuildingColor = ref('#d8b45a')
const customBuildingIcon = ref('')
const mode = ref('place')
const librarySearch = ref('')
const hintFactionId = ref(null)
const unlockHints = ref({})
const showLegend = ref(true)
const showRivers = ref(true)
const showLandforms = ref(true)
const showDistricts = ref(true)
const showDistrictBorders = ref(true)
const placeColor = ref('#d8b45a')
const placeIcon = ref('')
const hoverText = ref('')
const tooltipText = ref('')
const tooltipStyle = ref({})
const zoomText = ref('100%')

const canvasRef = ref(null)
const wrapRef = ref(null)
let ctx = null
let observer = null
let offscreen = null
let dirty = false
const view = { zoom: 1, tx: 0, ty: 0 }
let painting = false
let panning = false
let spaceDown = false
let panStart = null
let hover = null
let selected = null
let strokeCells = []

const filteredLibrary = computed(() => {
  const q = librarySearch.value.trim().toLowerCase()
  if (!q) return library.value
  return library.value.filter((b) => (b.name || '').toLowerCase().includes(q)
    || (b.category || '').toLowerCase().includes(q))
})
const selectedBuilding = computed(() => customTemplate.value
  || library.value.find((b) => b.id === selectedBuildingId.value) || null)
const selectedInstance = computed(() => buildings.value.find((b) => b.id === selectedInstanceId.value) || null)
const districtByCode = computed(() => {
  const m = {}
  districts.value.forEach((d) => { m[d.id] = d })
  return m
})
const selectedDistrict = computed(() => {
  if (!selectedDistrictId.value) return null
  const d = districts.value.find((x) => x.id === selectedDistrictId.value)
  if (!d) return null
  return { ...d, ...(districtEdits.value[d.id] || {}) }
})
const legendBuildings = computed(() => {
  const groups = new Map()
  for (const b of buildings.value) {
    if (!(b.cells || []).length) continue
    const name = b.label || b.buildingName || `建筑 #${b.buildingId}`
    const color = b.color || CATEGORY_COLORS[b.buildingCategory] || '#d8b45a'
    const icon = glyphOf(b)
    const key = `${name}|${color}|${icon}`
    if (!groups.has(key)) groups.set(key, { key, name, color, icon, count: 0 })
    groups.get(key).count++
  }
  return Array.from(groups.values())
})
const modeName = computed(() => ({
  place: '放置建筑', erase: '擦除', select: '选择', terrain: '地形绘制', landform: '地貌绘制', district: '区划绘制'
})[mode.value] || mode.value)

// 选中建筑（画布点选、放置、右侧列表等）时，把右侧列表滚动并聚焦到对应实例
async function focusInstanceInList (id) {
  if (id == null) return
  await nextTick()
  const el = buildingListRef.value?.querySelector(`[data-instance-id="${id}"]`)
  if (!el) return
  el.scrollIntoView({ block: 'nearest' })
  el.focus({ preventScroll: true })
}
watch(selectedInstanceId, (id) => focusInstanceInList(id))

const terrainByCode = computed(() => {
  const m = {}
  ;(catalog.value.terrains || []).forEach((t) => { m[t.code] = t })
  return m
})
const landformByCode = computed(() => {
  const m = {}
  ;(catalog.value.landforms || []).forEach((l) => { m[l.code] = l })
  return m
})
const cellSet = computed(() => new Set(cells.value.map((c) => `${c.col}:${c.row}`)))
const layoutSourceText = computed(() => {
  const base = map.value?.layoutSource === 'WORLD' ? '世界地图预设' : '默认网格'
  if (map.value?.cellMode === 'SQUARE') {
    const sub = currentSubdivision()
    return `${base} · 每格 ${sub}×${sub}（旧版）`
  }
  const r = currentSubdivision()
  const count = 1 + 3 * r * (r + 1)
  return `${base} · 六环 ${r} 圈 ${count} 格`
})

function cellExists (col, row) { return cellSet.value.has(`${col}:${row}`) }
function cellInfo (cell) { return cells.value.find((c) => c.col === cell[0] && c.row === cell[1]) || null }
function mapExtent () {
  if (!cells.value.length) return [map.value?.cols || 1, map.value?.rows || 1]
  let maxCol = 0; let maxRow = 0
  for (const cell of cells.value) {
    if (cell.col > maxCol) maxCol = cell.col
    if (cell.row > maxRow) maxRow = cell.row
  }
  return [maxCol + 1, maxRow + 1]
}

const settlementTypeName = (t) => SETTLEMENT_TYPES[t] || t || '未知'
const categoryColor = (c) => CATEGORY_COLORS[c] || '#d8b45a'
const unlockHint = (b) => hintFactionId.value ? unlockHints.value[b.id] : null

const districtTypeName = (t) => DISTRICT_TYPES.find((x) => x.value === t)?.label || t || '区划'

function chooseMode (m) {
  mode.value = m
  if (m === 'terrain' && !terrainBrush.value && (catalog.value.terrains || []).length) {
    terrainBrush.value = catalog.value.terrains[0].code
  }
  if (m === 'landform' && landformBrush.value == null) landformBrush.value = ''
  if (m === 'district' && !selectedDistrictId.value && districts.value.length) {
    selectedDistrictId.value = districts.value[0].id
  }
  render()
}
function chooseBuilding (b) {
  selectedBuildingId.value = b.id
  customTemplate.value = null
  mode.value = 'place'
  if (b.category && CATEGORY_COLORS[b.category]) placeColor.value = CATEGORY_COLORS[b.category]
  placeIcon.value = ''
  render()
}
function chooseTerrain (t) {
  terrainBrush.value = t.code
  mode.value = 'terrain'
  render()
}
function chooseLandform (l) {
  landformBrush.value = l ? l.code : ''
  mode.value = 'landform'
  render()
}
function chooseDistrict (d) {
  selectedDistrictId.value = d.id
  districtEdits.value = { ...districtEdits.value, [d.id]: {} }
  mode.value = 'district'
  render()
}
function selectInstance (b) {
  selectedInstanceId.value = b.id
  render()
}
async function createCustomBuilding () {
  if (!map.value) return
  const name = customBuildingName.value.trim()
  if (!name) { ElMessage.warning('请输入自定义建筑名称'); return }
  const payload = {
    buildingId: null,
    label: name,
    color: customBuildingColor.value,
    icon: customBuildingIcon.value || name.charAt(0),
    note: '',
    cells: []
  }
  try {
    // 后端创建时必须落一条实例记录；这里立即删除空实例，仅保留可反复放置的本地模板
    const created = await createSettlementBuilding(map.value.id, payload)
    await deleteSettlementBuilding(map.value.id, created.id)
    customTemplate.value = { name, ...payload }
    selectedBuildingId.value = null
    selectedInstanceId.value = null
    mode.value = 'place'
    customBuildingName.value = ''
    customBuildingIcon.value = ''
    ElMessage.success('自定义建筑已创建，点击地图逐格放置')
  } catch (e) { ElMessage.error('创建失败：' + (e?.response?.data?.message || e.message)) }
}
function onPlaceColorChange () { render() }

async function loadDistricts () {
  if (!map.value) { districts.value = []; selectedDistrictId.value = null; return }
  districts.value = await listSettlementDistricts(map.value.id)
  if (!districts.value.some((d) => d.id === selectedDistrictId.value)) {
    selectedDistrictId.value = districts.value.length ? districts.value[0].id : null
  }
  districtEdits.value = {}
}
async function createDistrict () {
  if (!map.value) return
  try {
    const created = await createSettlementDistrict(map.value.id, {
      name: '新区划 ' + String(Date.now()).slice(-4)
    })
    await loadDistricts()
    chooseDistrict(created)
    redrawAll()
    ElMessage.success('区划已创建，可用笔刷划入格子')
  } catch (e) { ElMessage.error('创建失败：' + (e?.response?.data?.message || e.message)) }
}
function onDistrictInput (field, value) {
  if (!selectedDistrictId.value) return
  const id = selectedDistrictId.value
  districtEdits.value = {
    ...districtEdits.value,
    [id]: { ...(districtEdits.value[id] || {}), [field]: value }
  }
}
async function patchDistrict (field, value) {
  if (!map.value || !selectedDistrictId.value) return
  try {
    const updated = await updateSettlementDistrict(map.value.id, selectedDistrictId.value, { [field]: value })
    districts.value = districts.value.map((d) => (d.id === updated.id ? updated : d))
    districtEdits.value = { ...districtEdits.value, [updated.id]: {} }
    redrawAll()
  } catch (e) {
    ElMessage.error('保存失败：' + (e?.response?.data?.message || e.message))
    districtEdits.value = { ...districtEdits.value, [selectedDistrictId.value]: {} }
  }
}
async function deleteDistrict () {
  if (!map.value || !selectedDistrictId.value) return
  const d = selectedDistrict.value
  try {
    await ElMessageBox.confirm(`删除区划「${d?.name || ''}」？其格子归属会清空。`, '删除区划', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteSettlementDistrict(map.value.id, selectedDistrictId.value)
    selectedDistrictId.value = null
    await loadDistricts()
    redrawAll()
    ElMessage.success('区划已删除')
  } catch (e) { ElMessage.error('删除失败：' + (e?.response?.data?.message || e.message)) }
}

async function loadWorlds () {
  try {
    worlds.value = await listWorlds()
    if (worlds.value.length) {
      selectedWorldId.value = worlds.value[0].id
      await loadSettlements()
    }
  } catch (e) { worlds.value = [] }
}
async function loadSettlements () {
  if (!selectedWorldId.value) { settlements.value = []; return }
  try {
    settlements.value = await listSettlements(selectedWorldId.value)
    if (!settlements.value.some((s) => s.id === selectedSettlementId.value)) {
      selectedSettlementId.value = settlements.value.length ? settlements.value[0].id : null
      await loadMap()
    }
  } catch (e) { settlements.value = [] }
}

/** 应用从世界地图传入的目标定居点，加载对应地图 */
async function applyTarget () {
  const t = props.target
  if (!t || !t.worldId || !t.settlementId) return
  if (selectedWorldId.value !== t.worldId) {
    selectedWorldId.value = t.worldId
    settlements.value = []
    try { settlements.value = await listSettlements(t.worldId) } catch (e) { settlements.value = [] }
  }
  selectedSettlementId.value = t.settlementId
  await loadMap()
  emit('target-consumed')
}
async function onWorldChange () {
  selectedSettlementId.value = null
  customTemplate.value = null
  map.value = null
  cells.value = []
  buildings.value = []
  districts.value = []
  stats.value = {}
  await loadSettlements()
}
async function onSettlementChange () { await loadMap() }

async function loadMap () {
  if (!selectedSettlementId.value) {
    map.value = null; cells.value = []; buildings.value = []; districts.value = []; stats.value = {}
    customTemplate.value = null
    redrawAll(); return
  }
  try {
    map.value = await ensureSettlementMap(selectedWorldId.value, selectedSettlementId.value)
    selectedInstanceId.value = null
    customTemplate.value = null
    strokeCells = []
    await reloadMapData()
    redrawAll()
    fit()
  } catch (e) {
    ElMessage.error('加载地图失败：' + (e?.response?.data?.message || e.message))
  }
}
async function reloadMapData () {
  if (!map.value) return
  const [cellRows, buildingRows, st, districtRows] = await Promise.all([
    listSettlementCells(map.value.id),
    listSettlementBuildings(map.value.id),
    getSettlementMapStats(map.value.id),
    listSettlementDistricts(map.value.id)
  ])
  cells.value = cellRows
  buildings.value = buildingRows
  stats.value = st
  districts.value = districtRows
  if (!districts.value.some((d) => d.id === selectedDistrictId.value)) {
    selectedDistrictId.value = districts.value.length ? districts.value[0].id : null
  }
  districtEdits.value = {}
  redrawAll()
}

async function resyncFromWorld () {
  if (!map.value) return
  try {
    await ElMessageBox.confirm(
      '将按世界地图当前占格重建这张定居点地图：每个世界格展开为六环同心六边形（127 格），地形与地貌一并同步；仍在占格范围内的建筑会保留，范围外的建筑会被移除。是否继续？',
      '从世界地图同步',
      { type: 'warning', confirmButtonText: '同步', cancelButtonText: '取消' }
    )
  } catch { return }
  try {
    map.value = await resyncSettlementMap(map.value.id)
    selectedInstanceId.value = null
    customTemplate.value = null
    strokeCells = []
    await reloadMapData()
    fit()
    ElMessage.success('已按世界地图占格重建地图')
  } catch (e) { ElMessage.error('同步失败：' + (e?.response?.data?.message || e.message)) }
}

async function loadUnlockHints () {
  if (!hintFactionId.value) { unlockHints.value = {}; render(); return }
  try {
    const rows = await listBuildingUnlockStatus(hintFactionId.value)
    const map = {}
    ;(rows || []).forEach((r) => { map[r.buildingId] = { ok: !!r.unlocked, status: r } })
    unlockHints.value = map
  } catch (e) { unlockHints.value = {} }
  render()
}

async function patchInstance (field, value) {
  if (!selectedInstance.value || !map.value) return
  try {
    const updated = await updateSettlementBuilding(map.value.id, selectedInstance.value.id, { [field]: value || null })
    Object.assign(selectedInstance.value, updated)
    redrawAll()
  } catch (e) { ElMessage.error('保存失败：' + (e?.response?.data?.message || e.message)) }
}

async function removeBuilding (b) {
  try {
    await ElMessageBox.confirm(`确定移除「${b.label || b.buildingName || '这座建筑'}」吗？其占用的格子将清空。`, '移除建筑', {
      type: 'warning', confirmButtonText: '移除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteSettlementBuilding(map.value.id, b.id)
    if (selectedInstanceId.value === b.id) selectedInstanceId.value = null
    ElMessage.success('建筑已移除')
    await reloadMapData()
    render()
  } catch (e) { ElMessage.error('移除失败：' + (e?.response?.data?.message || e.message)) }
}

// ---------------- 画布 ----------------

function resize () {
  if (!canvasRef.value || !wrapRef.value) return
  const dpr = window.devicePixelRatio || 1
  const w = wrapRef.value.clientWidth
  const h = wrapRef.value.clientHeight
  canvasRef.value.width = Math.max(1, Math.round(w * dpr))
  canvasRef.value.height = Math.max(1, Math.round(h * dpr))
  render()
}

function redrawAll () {
  if (!map.value) { offscreen = null; render(); return }
  const [extCols, extRows] = mapExtent()
  const size = gridSize(extCols, extRows, CELL)
  offscreen = document.createElement('canvas')
  const dpr = window.devicePixelRatio || 1
  offscreen.width = Math.ceil(size[0] * dpr)
  offscreen.height = Math.ceil(size[1] * dpr)
  const c = offscreen.getContext('2d')
  c.scale(dpr, dpr)
  c.clearRect(0, 0, size[0], size[1])
  const sub = currentSubdivision()

  // 1) 地形底色：世界地图每个 hex 展开成半径 sub 的同心六边形（空洞格不绘制）
  for (const cell of cells.value) {
    const p = cellCenter(cell.col, cell.row, CELL)
    c.beginPath()
    traceCell(c, p[0], p[1], CELL)
    const terrain = terrainByCode.value[cell.terrain]
    c.fillStyle = terrain?.color || 'rgba(30,35,58,0.85)'
    c.fill()
    c.strokeStyle = 'rgba(255,255,255,0.22)'
    c.lineWidth = 0.6
    c.stroke()
  }

  // 2) 区划着色：仅叠加颜色，不改变地形底色
  if (showDistricts.value) {
    for (const cell of cells.value) {
      if (!cell.districtId) continue
      const d = districtByCode.value[cell.districtId]
      if (!d) continue
      const p = cellCenter(cell.col, cell.row, CELL)
      c.beginPath()
      traceCell(c, p[0], p[1], CELL)
      c.fillStyle = hexToRgba(d.color, 0.28)
      c.fill()
    }
  }

  // 3) 世界格块边界：沿每个六环块的外轮廓描边。
  //    按 cell 上的 worldCol/worldRow 判同块；邻居跨块（或不存在）即画该边。
  //    旧版 SQUARE 地图回退到整除还原。
  c.strokeStyle = 'rgba(220,235,255,0.5)'
  c.lineWidth = 1.1
  c.beginPath()
  const cellByPos = new Map(cells.value.map((cell) => [`${cell.col}:${cell.row}`, cell]))
  const ringMode = map.value?.cellMode !== 'SQUARE'
  for (const cell of cells.value) {
    const p = cellCenter(cell.col, cell.row, CELL)
    const corners = cellCorners(p[0], p[1], CELL)
    const neis = neighborsOf(cell.col, cell.row)
    for (let i = 0; i < 6; i++) {
      const [nc, nr] = neis[i]
      const nb = cellByPos.get(`${nc}:${nr}`)
      let sameBlock
      if (ringMode && cell.worldCol != null) {
        sameBlock = nb && nb.worldCol === cell.worldCol && nb.worldRow === cell.worldRow
      } else {
        sameBlock = Math.floor(nc / sub) === Math.floor(cell.col / sub)
          && Math.floor(nr / sub) === Math.floor(cell.row / sub)
      }
      if (sameBlock) continue
      const a = corners[i]
      const b = corners[(i + 1) % 6]
      c.moveTo(a[0], a[1]); c.lineTo(b[0], b[1])
    }
  }
  c.stroke()

  // 3.5) 区划边界：深色描边 + 金色内衬，沿不同区划/未划分格之间绘制
  if (showDistrictBorders.value) {
    c.save()
    c.beginPath()
    for (const cell of cells.value) {
      const pid = cell.districtId || 0
      if (!pid) continue
      const p = cellCenter(cell.col, cell.row, CELL)
      const corners = cellCorners(p[0], p[1], CELL)
      const neis = neighborsOf(cell.col, cell.row)
      for (let i = 0; i < 6; i++) {
        const nb = cellByPos.get(`${neis[i][0]}:${neis[i][1]}`)
        const other = nb?.districtId || 0
        if (other === pid || (other > 0 && pid > other)) continue
        const a = corners[i]
        const b = corners[(i + 1) % 6]
        c.moveTo(a[0], a[1]); c.lineTo(b[0], b[1])
      }
    }
    c.strokeStyle = 'rgba(16,14,24,0.92)'
    c.lineWidth = 2.2
    c.stroke()
    c.strokeStyle = 'rgba(216,180,90,0.65)'
    c.lineWidth = 0.9
    c.stroke()
    c.restore()
  }

  // 4) 河流线：继承世界地块的 river_edges（6 位边掩码），按世界地图同款样式绘制。
  //    世界边 k 经块中心保向矩阵后方向恒旋转 +27.5°，故六边形顶点一并旋转，
  //    使河流线朝向对应相邻块中心，与世界地图的方位保持一致。
  if (ringMode && showRivers.value) {
    const rot = 27.5 * Math.PI / 180
    const riverR = sub * SQRT3 * CELL * 0.88
    for (const cell of cells.value) {
      if (cell.subQ !== 0 || cell.subR !== 0) continue
      const mask = cell.riverEdges || 0
      if (!mask) continue
      const p = cellCenter(cell.col, cell.row, CELL)
      const pts = []
      for (let k = 0; k < 6; k++) {
        const ang = (-90 + 60 * k) * Math.PI / 180 + rot
        pts.push([p[0] + riverR * Math.cos(ang), p[1] + riverR * Math.sin(ang)])
      }
      c.save()
      c.lineCap = 'round'
      for (let k = 0; k < 6; k++) {
        if (!(mask & (1 << k))) continue
        const a = pts[k]
        const b = pts[(k + 1) % 6]
        c.beginPath()
        c.moveTo(a[0], a[1]); c.lineTo(b[0], b[1])
        c.lineWidth = 2.6
        c.strokeStyle = 'rgba(23,72,108,0.34)'
        c.stroke()
        c.lineWidth = 1.3
        c.strokeStyle = '#4b9fd4'
        c.stroke()
      }
      c.restore()
    }
  }

  // 5) 地貌符号：按世界地块继承的 landform 铺满其六环范围内的每个子格
  if (showLandforms.value) {
    for (const cell of cells.value) {
      if (!cell.landform) continue
      const lf = landformByCode.value[cell.landform]
      if (!lf || lf.showOnMap === false) continue
      const p = cellCenter(cell.col, cell.row, CELL)
      c.save()
      c.translate(p[0], p[1])
      c.scale(0.78, 0.78)
      drawLandform(c, 0, 0, lf, CELL)
      c.restore()
    }
  }

  // 6) 建筑占地：按实例颜色填充格子
  const instanceMap = {}
  buildings.value.forEach((b) => { instanceMap[b.id] = b })
  cells.value.forEach((cell) => {
    if (!cell.instanceId) return
    const b = instanceMap[cell.instanceId]
    const color = b?.color || categoryColor(b?.buildingCategory)
    const p = cellCenter(cell.col, cell.row, CELL)
    c.beginPath()
    traceCell(c, p[0], p[1], CELL)
    c.fillStyle = hexToRgba(color, 0.42)
    c.fill()
    c.strokeStyle = hexToRgba(color, 0.85)
    c.lineWidth = 1.1
    c.stroke()
  })
  dirty = false
  render()
}

function render () {
  if (!ctx || !canvasRef.value) return
  const dpr = window.devicePixelRatio || 1
  const w = canvasRef.value.width / dpr
  const h = canvasRef.value.height / dpr
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  ctx.clearRect(0, 0, w, h)
  ctx.fillStyle = '#0d0f1c'
  ctx.fillRect(0, 0, w, h)
  ctx.setTransform(dpr * view.zoom, 0, 0, dpr * view.zoom, dpr * view.tx, dpr * view.ty)
  if (offscreen) ctx.drawImage(offscreen, 0, 0, offscreen.width / dpr, offscreen.height / dpr)

  // 选中实例的占格描边
  if (selectedInstance.value) drawInstanceOutline(ctx, selectedInstance.value, '#f0c860', 2.6)
  // 本次笔刷预览
  if (strokeCells.length) {
    strokeCells.forEach((cell) => markCell(ctx, cell, 'rgba(240,200,96,0.85)', 2))
  }
  // 悬停 / 选中单格
  if (selected) markCell(ctx, selected, '#b08328', 2.2)
  if (hover) markCell(ctx, hover, '#2f6f79', 1.8)

  // 建筑符号
  for (const b of buildings.value) drawBuildingMark(ctx, b)
  zoomText.value = Math.round(view.zoom * 100) + '%'
}

function drawBuildingMark (c, b) {
  const coords = b.cells || []
  if (!coords.length) return
  let sx = 0; let sy = 0
  coords.forEach((cell) => { const p = cellCenter(cell.col, cell.row, CELL); sx += p[0]; sy += p[1] })
  const cx = sx / coords.length
  const cy = sy / coords.length
  const color = b.color || categoryColor(b.buildingCategory)
  // 建筑占多格时符号放大，最多覆盖一个世界格块（六边形中心水平间距为 √3·R）
  const span = Math.sqrt(coords.length) * SQRT3 * CELL
  const r = Math.max(CELL * 0.6, Math.min(span * 0.5, currentSubdivision() * SQRT3 * CELL * 0.42))
  // 符号底座
  c.beginPath()
  c.arc(cx, cy, r, 0, Math.PI * 2)
  c.fillStyle = hexToRgba(color, 0.95)
  c.fill()
  c.strokeStyle = 'rgba(255,250,240,0.9)'
  c.lineWidth = 1.4 / view.zoom
  c.stroke()
  // 符号
  const glyph = glyphOf(b)
  c.fillStyle = '#1a1410'
  c.font = `bold ${Math.round(r * 1.1)}px system-ui, sans-serif`
  c.textAlign = 'center'
  c.textBaseline = 'middle'
  c.fillText(glyph, cx, cy + 0.5 / view.zoom)
}

function drawInstanceOutline (c, b, color, width) {
  ;(b.cells || []).forEach((cell) => {
    const p = cellCenter(cell.col, cell.row, CELL)
    c.beginPath()
    traceCell(c, p[0], p[1], CELL)
    c.strokeStyle = color
    c.lineWidth = width / view.zoom
    c.stroke()
  })
}

function markCell (c, cell, color, width) {
  const p = cellCenter(cell[0], cell[1], CELL)
  c.beginPath()
  traceCell(c, p[0], p[1], CELL)
  c.strokeStyle = color
  c.lineWidth = width / view.zoom
  c.stroke()
}

function glyphOf (b) {
  if (b.icon) return b.icon
  const name = b.label || b.buildingName || '建'
  return name.trim().charAt(0) || '建'
}
function hexToRgba (hex, alpha) {
  const m = /^#([0-9a-f]{6})$/i.exec(hex || '')
  if (!m) return `rgba(216,180,90,${alpha})`
  const n = parseInt(m[1], 16)
  return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${alpha})`
}

function fit () {
  if (!wrapRef.value || !map.value) return
  const [extCols, extRows] = mapExtent()
  const size = gridSize(extCols, extRows, CELL)
  const w = wrapRef.value.clientWidth
  const h = wrapRef.value.clientHeight
  view.zoom = Math.min((w - 28) / size[0], (h - 28) / size[1], 3)
  view.zoom = Math.max(0.12, view.zoom)
  view.tx = (w - size[0] * view.zoom) / 2
  view.ty = (h - size[1] * view.zoom) / 2
  render()
}
function zoomAt (sx, sy, factor) {
  const wx = (sx - view.tx) / view.zoom
  const wy = (sy - view.ty) / view.zoom
  view.zoom = Math.min(4, Math.max(0.12, view.zoom * factor))
  view.tx = sx - wx * view.zoom
  view.ty = sy - wy * view.zoom
  render()
}
function pointerWorld (e) {
  const rect = canvasRef.value.getBoundingClientRect()
  const sx = e.clientX - rect.left
  const sy = e.clientY - rect.top
  return { sx, sy, x: (sx - view.tx) / view.zoom, y: (sy - view.ty) / view.zoom }
}

function instanceAtCell (cell) {
  if (!cell) return null
  const c = cells.value.find((x) => x.col === cell[0] && x.row === cell[1])
  if (!c?.instanceId) return null
  return buildings.value.find((b) => b.id === c.instanceId) || null
}

function onPointerDown (e) {
  if (!map.value || !canvasRef.value) return
  canvasRef.value.setPointerCapture(e.pointerId)
  const p = pointerWorld(e)
  if (e.button === 2 || spaceDown) {
    panning = true
    panStart = { x: p.sx, y: p.sy, tx: view.tx, ty: view.ty }
    return
  }
  if (e.button !== 0) return
  let cell = pickCell(p.x, p.y, CELL, map.value.cols, map.value.rows)
  if (cell && !cellExists(cell[0], cell[1])) cell = null
  if (!cell) return
  selected = cell
  if (mode.value === 'select') {
    const b = instanceAtCell(cell)
    selectedInstanceId.value = b ? b.id : null
    if (b) focusInstanceInList(b.id)
    render()
    return
  }
  if (mode.value === 'terrain' || mode.value === 'landform' || mode.value === 'district') {
    if (mode.value === 'terrain' && !terrainBrush.value) {
      ElMessage.warning('请先选择地形笔刷'); return
    }
    if (mode.value === 'landform' && landformBrush.value == null) {
      ElMessage.warning('请先选择地貌笔刷'); return
    }
    if (mode.value === 'district' && !selectedDistrictId.value) {
      ElMessage.warning('请先选择区划'); return
    }
    painting = true
    strokeCells = [cell]
    render()
    return
  }
  painting = true
  strokeCells = []
  if (mode.value === 'erase') {
    const b = instanceAtCell(cell)
    if (b) {
      selectedInstanceId.value = b.id
      strokeCells.push({ col: cell[0], row: cell[1] })
    }
  } else if (mode.value === 'place') {
    if (!selectedBuilding.value) { ElMessage.warning('请先在左侧建筑库选择一座建筑'); painting = false; return }
    strokeCells.push(cell)
  }
  render()
}
function onPointerMove (e) {
  if (!map.value || !canvasRef.value) return
  const p = pointerWorld(e)
  if (panning) {
    view.tx = panStart.tx + p.sx - panStart.x
    view.ty = panStart.ty + p.sy - panStart.y
    render()
    return
  }
  let cell = pickCell(p.x, p.y, CELL, map.value.cols, map.value.rows)
  if (cell && !cellExists(cell[0], cell[1])) cell = null
  if (cell && (!hover || hover[0] !== cell[0] || hover[1] !== cell[1])) {
    hover = cell
    const b = instanceAtCell(cell)
    const info = cellInfo(cell)
    const wc = worldCellOf(cell[0], cell[1])
    const parts = [`格(${cell[0]},${cell[1]})`, `世界格(${wc[0]},${wc[1]})`]
    if (info?.terrain) parts.push(terrainByCode.value[info.terrain]?.label || info.terrain)
    if (info?.landform) parts.push(landformByCode.value[info.landform]?.label || info.landform)
    if (info?.districtId) parts.push(districtByCode.value[info.districtId]?.name || '区划')
    parts.push(b ? (b.label || b.buildingName || '建筑') : '空地')
    hoverText.value = parts.join(' · ')
    tooltipText.value = hoverText.value
    tooltipStyle.value = {
      left: Math.min(p.sx + 14, (wrapRef.value?.clientWidth || 800) - 240) + 'px',
      top: Math.max(4, p.sy - 34) + 'px'
    }
  }
  if (painting && cell) {
    const paintCellMode = mode.value === 'terrain' || mode.value === 'landform' || mode.value === 'district'
    if (paintCellMode && !strokeCells.some((c) => c[0] === cell[0] && c[1] === cell[1])) {
      strokeCells.push(cell)
    } else if (mode.value === 'erase' && instanceAtCell(cell)
      && !strokeCells.some((c) => c.col === cell[0] && c.row === cell[1])) {
      strokeCells.push({ col: cell[0], row: cell[1] })
    }
    render()
  }
}
async function onPointerUp () {
  if (!painting) { panning = false; return }
  painting = false
  panning = false
  if (mode.value === 'place' && strokeCells.length) {
    await flushPlace()
  } else if (mode.value === 'erase') {
    await flushErase()
  } else if (mode.value === 'terrain' && strokeCells.length) {
    await flushTerrain()
  } else if (mode.value === 'landform' && strokeCells.length) {
    await flushLandform()
  } else if (mode.value === 'district' && strokeCells.length) {
    await flushDistrict()
  }
  strokeCells = []
  render()
}
async function flushPlace () {
  if (!map.value || !strokeCells.length) return
  const [col, row] = strokeCells[0]
  const b = selectedBuilding.value
  if (!b) return
  const name = b.name || b.label || '新建筑'
  const occupied = instanceAtCell([col, row])
  if (occupied) {
    const oldName = occupied.label || occupied.buildingName || '已有建筑'
    try {
      await ElMessageBox.confirm(`该格已有建筑「${oldName}」，是否替换为「${name}」？`, '替换建筑', {
        type: 'warning', confirmButtonText: '替换', cancelButtonText: '取消'
      })
    } catch { return }
  }
  const isCustom = !!customTemplate.value
  const payload = isCustom
    ? {
        buildingId: null,
        label: name,
        color: placeColor.value,
        icon: placeIcon.value || b.icon || name.charAt(0),
        note: '',
        cells: [{ col, row }]
      }
    : {
        buildingId: b.id,
        label: b.name,
        color: placeColor.value,
        icon: placeIcon.value || '',
        cells: [{ col, row }]
      }
  try {
    const created = await createSettlementBuilding(map.value.id, payload)
    selectedInstanceId.value = created.id
    await reloadMapData()
    if (!isCustom && hintFactionId.value && unlockHints.value[b.id] && !unlockHints.value[b.id].ok) {
      ElMessage.info('已放置（该建筑对当前阵营尚未解锁，仅作提示）')
    }
  } catch (e) { ElMessage.error('放置失败：' + (e?.response?.data?.message || e.message)) }
}
async function flushErase () {
  if (!map.value || !strokeCells.length) return
  const ids = new Set()
  strokeCells.forEach(([col, row]) => {
    const b = instanceAtCell([col, row])
    if (b) ids.add(b.id)
  })
  if (!ids.size) return
  try {
    for (const id of ids) await deleteSettlementBuilding(map.value.id, id)
    if (ids.has(selectedInstanceId.value)) selectedInstanceId.value = null
    await reloadMapData()
  } catch (e) { ElMessage.error('擦除失败：' + (e?.response?.data?.message || e.message)) }
}
async function flushTerrain () {
  if (!map.value || !terrainBrush.value) return
  try {
    await updateSettlementCells(map.value.id, {
      mode: 'TERRAIN',
      terrain: terrainBrush.value,
      cells: strokeCells.map(([col, row]) => ({ col, row }))
    })
    await reloadMapData()
  } catch (e) { ElMessage.error('地形修改失败：' + (e?.response?.data?.message || e.message)) }
}
async function flushLandform () {
  if (!map.value || landformBrush.value == null) return
  const code = landformBrush.value
  let targets = strokeCells.map(([col, row]) => ({ col, row }))
  if (code) {
    const lf = landformByCode.value[code]
    const allowed = lf?.allowedTerrains || []
    if (allowed.length) {
      targets = targets.filter(({ col, row }) => {
        const info = cellInfo([col, row])
        return !!info && allowed.includes(info.terrain)
      })
    }
  }
  if (!targets.length) {
    ElMessage.warning('所选地貌不适用于这些地形')
    return
  }
  try {
    await updateSettlementCells(map.value.id, { mode: 'LANDFORM', landform: code, cells: targets })
    await reloadMapData()
  } catch (e) { ElMessage.error('地貌修改失败：' + (e?.response?.data?.message || e.message)) }
}
async function flushDistrict () {
  if (!map.value || !selectedDistrictId.value) return
  try {
    await updateSettlementCells(map.value.id, {
      mode: districtBrush.value === 'ADD' ? 'DISTRICT_ADD' : 'DISTRICT_REMOVE',
      districtId: selectedDistrictId.value,
      cells: strokeCells.map(([col, row]) => ({ col, row }))
    })
    await reloadMapData()
  } catch (e) { ElMessage.error('区划修改失败：' + (e?.response?.data?.message || e.message)) }
}
function onWheel (e) {
  e.preventDefault()
  const p = pointerWorld(e)
  zoomAt(p.sx, p.sy, e.deltaY < 0 ? 1.12 : 1 / 1.12)
}
let deleteKeyBusy = false
function onKeyDown (e) {
  if (e.code === 'Space') spaceDown = true
  if (e.key !== 'Delete' && e.key !== 'Backspace') return
  const target = e.target
  const editing = target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.isContentEditable)
  if (editing || deleteKeyBusy || !selectedInstance.value || !map.value) return
  deleteKeyBusy = true
  e.preventDefault()
  removeBuilding(selectedInstance.value).finally(() => { deleteKeyBusy = false })
}
function onKeyUp (e) { if (e.code === 'Space') spaceDown = false }

onMounted(async () => {
  ctx = canvasRef.value.getContext('2d')
  const canvas = canvasRef.value
  canvas.addEventListener('pointerdown', onPointerDown)
  canvas.addEventListener('pointermove', onPointerMove)
  canvas.addEventListener('pointerup', onPointerUp)
  canvas.addEventListener('pointerleave', () => { tooltipText.value = ''; hover = null; render() })
  canvas.addEventListener('wheel', onWheel, { passive: false })
  document.addEventListener('keydown', onKeyDown)
  document.addEventListener('keyup', onKeyUp)
  observer = new ResizeObserver(resize)
  observer.observe(wrapRef.value)
  const [libs, facs, cat] = await Promise.all([
    listBuildings().catch(() => []),
    listFactions().catch(() => []),
    getWorldCatalog().catch(() => ({}))
  ])
  library.value = libs || []
  factions.value = facs || []
  catalog.value = cat || {}
  redrawAll()
  if (library.value.length) {
    selectedBuildingId.value = library.value[0].id
    placeColor.value = categoryColor(library.value[0].category)
  }
  await loadWorlds()
  await applyTarget()
})
watch(() => props.target, (t) => { if (t) applyTarget() })
onUnmounted(() => {
  observer?.disconnect()
  const canvas = canvasRef.value
  if (canvas) {
    canvas.removeEventListener('pointerdown', onPointerDown)
    canvas.removeEventListener('pointermove', onPointerMove)
    canvas.removeEventListener('pointerup', onPointerUp)
    canvas.removeEventListener('wheel', onWheel)
  }
  document.removeEventListener('keydown', onKeyDown)
  document.removeEventListener('keyup', onKeyUp)
})
</script>

<style scoped>
.sm-page { height: 100%; display: flex; flex-direction: column; background: var(--bg); color: var(--text); }
.sm-toolbar { flex-shrink: 0; display: flex; flex-direction: column; padding: 6px 16px; border-bottom: 1px solid var(--border); background: rgba(22,26,46,.6); }
.sm-toolbar-row { display: flex; align-items: center; gap: 10px; min-height: 34px; }
.sm-title { font-size: 15px; font-weight: 600; letter-spacing: 1px; color: var(--gold); }
.sm-world-select { width: 180px; }
.sm-source { font-size: 11px; padding: 2px 8px; border: 1px solid var(--border); border-radius: 10px; color: var(--muted); }
.sm-source.world { color: var(--gold); border-color: rgba(216,180,90,.45); background: rgba(216,180,90,.08); }
.sm-meta { font-size: 11px; color: var(--muted); }
.sm-spacer { flex: 1; }
.sm-toggle { font-size: 12px; color: var(--muted); display: inline-flex; align-items: center; gap: 4px; }
.sm-zoom { font-size: 11px; color: var(--muted); min-width: 40px; text-align: right; }
.sm-body { flex: 1; min-height: 0; display: grid; grid-template-columns: 244px minmax(0,1fr) 262px; }
.sm-panel { min-width: 0; overflow: auto; padding: 12px; background: var(--panel); }
.sm-left { border-right: 1px solid var(--border); }
.sm-right { border-left: 1px solid var(--border); }
.sm-panel h3 { margin: 14px 0 8px; font-size: 12px; font-weight: 600; color: var(--gold); letter-spacing: 1px; }
.sm-panel h3:first-child { margin-top: 0; }
.sm-panel h3 small { font-weight: 400; color: var(--muted); letter-spacing: 0; }
.sm-hint { font-size: 11px; line-height: 1.5; color: var(--muted); }
.sm-hint-inline { font-size: 11px; color: var(--muted); margin-left: 6px; }
.sm-btn-grid { display: grid; grid-template-columns: repeat(3,1fr); gap: 6px; }
.sm-btn-grid-two { grid-template-columns: repeat(2,1fr); margin-bottom: 6px; }
.sm-btn-grid-four { grid-template-columns: repeat(4,1fr); }
.sm-btn-grid-four .sm-tool { font-size: 11px; padding: 7px 2px; }
.sm-wide-btn { width: 100%; margin: 6px 0; }
.sm-tool { padding: 7px 4px; border: 1px solid var(--border); border-radius: 6px; background: rgba(255,255,255,.03); color: var(--muted); font-size: 12px; cursor: pointer; transition: .15s; }
.sm-tool:hover { color: var(--text); }
.sm-tool.on { color: var(--gold); border-color: rgba(216,180,90,.5); background: rgba(216,180,90,.12); }
.sm-search { margin-bottom: 6px; }
.sm-library-list, .sm-building-list { display: flex; flex-direction: column; gap: 5px; max-height: 320px; overflow-y: auto; }
.sm-library-item, .sm-building-item { display: flex; align-items: center; gap: 8px; width: 100%; padding: 7px 9px; border: 1px solid var(--border); border-radius: 7px; background: var(--panel-2); color: var(--text); cursor: pointer; text-align: left; transition: .15s; }
.sm-library-item:hover, .sm-building-item:hover { border-color: rgba(216,180,90,.5); }
.sm-library-item.on, .sm-building-item.on { border-color: var(--gold); background: linear-gradient(135deg, rgba(216,180,90,.14), rgba(124,140,255,.06)); }
.sm-swatch { width: 12px; height: 12px; border-radius: 50%; flex: 0 0 auto; box-shadow: 0 0 0 1px rgba(0,0,0,.35); }
.sm-swatch-empty { background: transparent !important; border: 1px dashed var(--muted); }
.sm-lib-main, .sm-bi-main { min-width: 0; flex: 1; display: flex; flex-direction: column; }
.sm-lib-name, .sm-bi-name { font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sm-lib-cat, .sm-bi-main small { font-size: 10px; color: var(--muted); }
.sm-unlock { font-size: 12px; font-weight: 700; }
.sm-unlock.ok { color: #7bd8a0; }
.sm-unlock.no { color: #e08a8a; }
.sm-field { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.sm-field label { font-size: 11px; color: var(--muted); width: 58px; flex: 0 0 58px; }
.sm-field :deep(.el-input), .sm-field :deep(.el-select) { flex: 1; min-width: 0; }
.sm-main { min-width: 0; min-height: 0; display: flex; flex-direction: column; }
.sm-canvas-wrap { position: relative; flex: 1; min-height: 0; overflow: hidden; }
.sm-canvas-wrap canvas { display: block; width: 100%; height: 100%; }
.sm-empty { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; font-size: 13px; color: var(--muted); }
.sm-tooltip { position: absolute; pointer-events: none; background: rgba(12,14,24,.92); border: 1px solid var(--border); border-radius: 6px; padding: 4px 8px; font-size: 11px; color: var(--text); white-space: nowrap; }
.sm-building-legend { position: absolute; top: 10px; right: 10px; max-width: 210px; max-height: 45%; overflow: hidden; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(12,14,24,.88); color: var(--text); pointer-events: none; box-shadow: 0 6px 18px rgba(0,0,0,.35); }
.sm-legend-title { margin-bottom: 6px; font-size: 11px; font-weight: 600; letter-spacing: 1px; color: var(--gold); }
.sm-legend-item { display: flex; align-items: center; gap: 6px; padding: 2px 0; font-size: 11px; line-height: 1.3; }
.sm-legend-icon { width: 16px; height: 16px; flex: 0 0 16px; display: inline-flex; align-items: center; justify-content: center; border-radius: 50%; border: 1px solid rgba(255,250,240,.75); color: #1a1410; font-size: 9px; font-style: normal; font-weight: 700; }
.sm-legend-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sm-legend-item small { color: var(--muted); }
.sm-status { height: 30px; flex-shrink: 0; display: flex; align-items: center; gap: 12px; padding: 0 12px; font-size: 11px; color: var(--muted); border-top: 1px solid var(--border); }
</style>
