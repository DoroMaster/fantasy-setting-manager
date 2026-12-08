<template>
  <div class="war-timeline-section" v-loading="loading">
    <div v-if="!hideTitle" class="section-title">
      <span class="section-icon">⚔</span> {{ global ? '全局事件时间轴' : '事件时间轴' }}
      <small v-if="global">全部事件</small>
      <small v-else-if="partyName">{{ partyName }} 参与的历史事件</small>
      <el-button link size="small" @click="load">刷新</el-button>
      <el-button v-if="!embed" link type="primary" size="small" @click="goToModule">前往事件模块</el-button>
    </div>

    <div v-if="!global && !partyId" class="readonly-note">请先选择主体后再查看事件。</div>
    <template v-else>
      <div v-if="!loading && !visibleEntryCount" class="timeline-empty">
        <div class="empty-mark">⚔</div>
        <div>{{ visibleTypes?.length ? '当前筛选类型下无记录' : (global ? '尚无事件记录' : '该主体尚无事件记录') }}</div>
        <small>{{ visibleTypes?.length ? '请调整上方的类型筛选，或在该类型下添加内容。' : (global ? '在「事件」模块中新建战争、合约或事件后即可在此按时间轴查看。' : '为该主体添加参战方、合约主体或事件参与者后即可在此按时间轴查看。') }}</small>
      </div>

      <template v-else>
        <!-- 工具条：观测年份 + 拖动提示（与历法时间轴一致） -->
        <div class="timeline-toolbar">
          <div class="toolbar-block">
            <span class="toolbar-label">观测绝对年份</span>
            <el-input-number :model-value="observedYear" :min="axisMin" :max="axisMax" :controls="false"
              size="small" style="width: 110px" @update:model-value="(v) => observedYear = Number(v) || 0" />
          </div>
          <div class="toolbar-block grow">
            <span class="toolbar-hint">横轴为绝对年份（正数为公元后，负数为公元前）。<strong>可直接拖动竖线或点击轴面</strong>定位年份，邻近事件会高亮。</span>
          </div>
          <el-button v-if="hideTitle" link size="small" @click="load">刷新</el-button>
        </div>

        <!-- 时间轴 -->
        <div ref="chartScrollRef" class="timeline-chart-scroll">
          <svg ref="svgRef" :viewBox="`0 0 ${chartWidth} ${chartHeight}`"
            :class="['timeline-svg', { dragging: dragging }]" role="img" aria-label="战争与合约时间轴"
            @pointerdown="beginDrag" @pointermove="onDragMove" @pointerup="endDrag" @pointercancel="endDrag">
            <defs>
              <linearGradient id="warCursorGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="#d8b45a" stop-opacity="0.15" />
                <stop offset="100%" stop-color="#d8b45a" stop-opacity="0" />
              </linearGradient>
            </defs>

            <!-- 顶部绝对年份刻度轴（游标徽标与刻度标签分两层，避免重叠） -->
            <g class="axis-group">
              <line :x1="padLeft" :y1="axisY" :x2="chartWidth - padRight" :y2="axisY" class="axis-line" />
              <g v-for="tick in ticks" :key="tick.year">
                <line :x1="xOf(tick.year)" :y1="axisY - 4" :x2="xOf(tick.year)" :y2="axisY + 4" class="axis-tick" />
                <text :x="xOf(tick.year)" :y="axisY - 6" text-anchor="middle" class="axis-label">{{ tick.label }}</text>
              </g>
              <text :x="padLeft - 12" :y="axisY + 3" text-anchor="end" class="axis-title">绝对年份</text>
            </g>

            <!-- 观测年份竖线（可拖动） -->
            <g class="cursor-group" :class="{ active: dragging }">
              <rect :x="xOf(observedYear) - 12" :y="axisY + 6" width="24" :height="chartHeight - axisY - 6" fill="url(#warCursorGradient)" />
              <line :x1="xOf(observedYear)" :y1="axisY + 4" :x2="xOf(observedYear)" :y2="chartHeight - 12" class="cursor-line" />
              <g :transform="`translate(${xOf(observedYear)}, 10)`">
                <rect x="-26" y="-9" width="52" height="18" rx="9" class="cursor-badge-bg" />
                <text y="3" text-anchor="middle" class="cursor-badge-text">{{ absoluteYearLabel(observedYear) }}</text>
              </g>
              <g :transform="`translate(${xOf(observedYear)}, 10)`" class="cursor-handle">
                <circle cx="-32" cy="0" r="8" class="handle-grip" />
                <text x="-32" y="4" text-anchor="middle" class="handle-icon">‹</text>
                <circle cx="32" cy="0" r="8" class="handle-grip" />
                <text x="32" y="4" text-anchor="middle" class="handle-icon">›</text>
              </g>
            </g>

            <!-- 各主体区间：时间不重叠的战争/合约/事件共享一行 -->
            <g v-for="row in rows" :key="row.index" class="lane-group">
              <g v-for="seg in row.segments" :key="seg.key" class="segment-group">
                <line v-if="seg.endX > seg.startX" :x1="seg.startX" :y1="row.y" :x2="seg.endX" :y2="row.y"
                  class="lane-line" :stroke="seg.color" />
                <g v-for="point in seg.points" :key="point.key" :transform="`translate(${point.x}, ${row.y})`">
                  <title>{{ seg.name }} · {{ point.yearText }} · {{ point.short }}</title>
                  <circle r="4" class="observe-dot" :fill="seg.color" />
                </g>
                <g :transform="`translate(${seg.labelX}, ${row.y})`">
                  <text y="-9" text-anchor="middle" class="segment-name" :fill="seg.color">{{ seg.name }}</text>
                  <text y="17" text-anchor="middle" class="segment-years">{{ seg.yearRange }}</text>
                </g>
              </g>
            </g>

            <text :x="padLeft" :y="chartHeight - 3" class="chart-footnote">● = 事件点　线段 = 战争/合约起止跨度　同一行内主体时间互不重叠　竖线为观测年份（可拖动 / 点击轴面）　横轴为绝对年份（负数=公元前）</text>
          </svg>
        </div>

        <!-- 事件清单（按主体开始时间升序，同一主体的事件聚集） -->
        <div class="event-list">
          <div v-for="entry in sortedEntries" :key="entry.key" class="event-item"
            :class="{ near: isNear(entry) }" :style="{ '--event-color': entry.color }"
            role="button" tabindex="0" :title="`点击定位到 ${absoluteYearLabel(entry.year)}`"
            @click="focusYear(entry.year)" @keydown.enter.prevent="focusYear(entry.year)">
            <div class="event-head">
              <span class="event-year-badge">{{ absoluteYearLabel(entry.year) }}</span>
              <span class="event-type-tag">{{ entryTypeLabel(entry.type) }}</span>
            </div>
            <div class="event-title">
              <strong>{{ entry.name }}</strong>
              <span class="event-relation">{{ entry.relation }}</span>
            </div>
            <div class="event-desc">{{ entry.description }}</div>
            <div class="event-date">{{ entry.dateLabel }}</div>
          </div>
        </div>

        <!-- 事件概览（按开始时间升序） -->
        <div class="overview-grid">
          <div v-for="war in sortedOverviewWars" :key="`w-${war.id}`" class="overview-card war-card">
            <header><span class="overview-mark">⚔</span><strong>{{ war.name }}</strong></header>
            <p>{{ war.background || '暂无背景' }}</p>
            <div class="overview-meta">
              <span>参战方：{{ (war.parties || []).map(p => p.partyName).join('、') || '未设置' }}</span>
              <span>结果：{{ war.result || '未记录' }}</span>
              <span>影响：{{ war.impact || '未记录' }}</span>
            </div>
          </div>
          <div v-for="treaty in sortedOverviewTreaties" :key="`t-${treaty.id}`" class="overview-card treaty-card">
            <header><span class="overview-mark">✍</span><strong>{{ treaty.name }}</strong></header>
            <p>{{ treaty.content || '暂无内容' }}</p>
            <div class="overview-meta">
              <span>主体：{{ (treaty.parties || []).map(p => p.partyName).join('、') || '未设置' }}</span>
              <span>签订：{{ treatyDate(treaty, 'sign') || '未记录' }}</span>
              <span v-if="treatyDate(treaty, 'break')">撕毁：{{ treatyDate(treaty, 'break') }}</span>
            </div>
          </div>
          <div v-for="event in sortedOverviewEvents" :key="`e-${event.id}`" class="overview-card event-card">
            <header><span class="overview-mark">◆</span><strong>{{ event.name }}</strong></header>
            <p>{{ event.description || '暂无说明' }}</p>
            <div class="overview-meta">
              <span>参与者：{{ (event.parties || []).map(p => p.partyName).join('、') || '未设置' }}</span>
              <span>时间：{{ formatCalendarDate(event.calendarName, event.calendarYear, event.calendarMonth, event.calendarDay) || '未记录' }}</span>
            </div>
          </div>
        </div>
      </template>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { getGlobalWarTimeline, getWarTimeline } from '../api/war'
import { navigate } from '../utils/moduleNav'
import { absoluteYearLabel, formatCalendarDate } from '../utils/war'

const props = defineProps({
  global: { type: Boolean, default: false },
  partyType: { type: String, default: 'FACTION' },
  partyId: { type: [Number, String], default: null },
  embed: { type: Boolean, default: false },
  hideTitle: { type: Boolean, default: false },
  // 类型筛选：传入类型数组（WAR/TREATY/EVENT）只展示这些类型；null=全部，空数组=不展示任何类型
  visibleTypes: { type: Array, default: null }
})

const loading = ref(false)
const timeline = ref(null)
const partyName = computed(() => timeline.value?.partyName || '')

// 按选中类型过滤后的时间轴：轴、行、清单、概览统一使用这份数据
const filteredTimeline = computed(() => {
  const t = timeline.value
  if (!t) return null
  const types = props.visibleTypes
  if (!types) return t
  const set = new Set(types)
  return {
    ...t,
    entries: (t.entries || []).filter(e => set.has(e.type)),
    wars: set.has('WAR') ? (t.wars || []) : [],
    treaties: set.has('TREATY') ? (t.treaties || []) : [],
    events: set.has('EVENT') ? (t.events || []) : []
  }
})
const visibleEntryCount = computed(() => filteredTimeline.value?.entries?.length || 0)

const chartWidth = 1000
const padLeft = 120
const padRight = 80
const axisY = 34
const axisTopPad = 26
const rowHeight = 42
const bottomPad = 22

// ============ 轴范围与刻度（与历法时间轴同口径） ============
const observedYear = ref(0)
const observedInitialized = ref(false)
const dragAxis = ref(null)

const eventYears = computed(() => (filteredTimeline.value?.entries || [])
  .map(e => Number(e.year)).filter(Number.isFinite))

/**
 * 事件清单排序：以主体（战争/合约/事件）为单位，按「开始时间」（最早事件年份）升序；
 * 同一主体的多条事件按各自年份升序聚集在一起，与时间轴主体的排布口径一致。
 */
const sortedEntries = computed(() => {
  const list = filteredTimeline.value?.entries || []
  // 1) 每个主体的开始时间 = 其所有事件中最早（最小）的绝对年份
  const startOf = new Map()
  for (const e of list) {
    const key = `${e.type}-${e.id}`
    const y = Number(e.year)
    if (!startOf.has(key) || (Number.isFinite(y) && y < startOf.get(key))) {
      startOf.set(key, Number.isFinite(y) ? y : Infinity)
    }
  }
  // 2) 排序：先按主体开始时间，再按同一主体内的事件年份（稳定排序保留同年原始次序）
  return list.map((e, i) => ({ e, i })).sort((a, b) => {
    const sa = startOf.get(`${a.e.type}-${a.e.id}`)
    const sb = startOf.get(`${b.e.type}-${b.e.id}`)
    if (sa !== sb) return sa - sb
    const ya = Number(a.e.year), yb = Number(b.e.year)
    if (ya !== yb) return ya - yb
    return a.i - b.i
  }).map(x => x.e)
})

// 概览卡片按开始时间升序（战争=startYear，合约=签订年份，事件=发生年份）
function startYearOrInfinity(v) {
  return Number.isFinite(Number(v)) ? Number(v) : Infinity
}
const sortedOverviewWars = computed(() =>
  [...(filteredTimeline.value?.wars || [])].sort((a, b) => startYearOrInfinity(a.startYear) - startYearOrInfinity(b.startYear)))
const sortedOverviewTreaties = computed(() =>
  [...(filteredTimeline.value?.treaties || [])].sort((a, b) => startYearOrInfinity(a.signAbsoluteYear) - startYearOrInfinity(b.signAbsoluteYear)))
const sortedOverviewEvents = computed(() =>
  [...(filteredTimeline.value?.events || [])].sort((a, b) => startYearOrInfinity(a.absoluteYear) - startYearOrInfinity(b.absoluteYear)))

const axisMin = computed(() => {
  if (dragAxis.value) return dragAxis.value.min
  const values = [...eventYears.value, Number(observedYear.value) || 0]
  const min = values.length ? Math.min(...values) : 0
  return Math.floor((min - 100) / 100) * 100
})
const axisMax = computed(() => {
  if (dragAxis.value) return dragAxis.value.max
  const values = [...eventYears.value, Number(observedYear.value) || 0]
  const max = values.length ? Math.max(...values) : 100
  return Math.ceil((max + 100) / 100) * 100
})
const step = computed(() => {
  // 按可用像素宽度反推刻度步长，保证相邻年份标签始终留有余量
  const span = Math.max(1, axisMax.value - axisMin.value)
  const plotWidth = chartWidth - padLeft - padRight
  const minGap = 76
  const required = span * minGap / plotWidth
  const candidates = [100, 200, 500, 1000, 2000, 5000, 10000, 20000, 50000, 100000, 200000, 500000]
  return candidates.find(s => s >= required) || Math.ceil(required / 500000) * 500000
})
const ticks = computed(() => {
  const result = []
  const start = Math.ceil(axisMin.value / step.value) * step.value
  for (let y = start; y <= axisMax.value; y += step.value) result.push({ year: y, label: absoluteYearLabel(y) })
  return result
})
const chartHeight = computed(() => {
  const n = rows.value.length || 1
  return axisY + axisTopPad + n * rowHeight + bottomPad
})

function xOf(year) {
  const min = axisMin.value
  const max = axisMax.value
  const ratio = (Number(year) - min) / (max - min || 1)
  return padLeft + ratio * (chartWidth - padLeft - padRight)
}

// ============ 拖动交互（与历法时间轴一致） ============
const svgRef = ref(null)
const chartScrollRef = ref(null)
const dragging = ref(false)

function clientXToSvgX(clientX) {
  const svg = svgRef.value
  if (!svg) return null
  const ctm = svg.getScreenCTM()
  if (!ctm) return null
  const point = svg.createSVGPoint()
  point.x = clientX
  point.y = 0
  return point.matrixTransform(ctm.inverse()).x
}

function observeFromClientX(clientX) {
  const x = clientXToSvgX(clientX)
  if (x == null) return
  const min = axisMin.value
  const max = axisMax.value
  const ratio = (x - padLeft) / (chartWidth - padLeft - padRight)
  const year = Math.round(min + ratio * (max - min))
  observedYear.value = Math.min(max, Math.max(min, year))
}

function beginDrag(event) {
  if (event.button != null && event.button !== 0) return
  dragAxis.value = { min: axisMin.value, max: axisMax.value }
  dragging.value = true
  try { svgRef.value?.setPointerCapture(event.pointerId) } catch { /* 忽略不支持的浏览器 */ }
  observeFromClientX(event.clientX)
  event.preventDefault()
}
function onDragMove(event) {
  if (!dragging.value) return
  observeFromClientX(event.clientX)
  event.preventDefault()
}
function endDrag(event) {
  if (!dragging.value) return
  dragging.value = false
  dragAxis.value = null
  try { svgRef.value?.releasePointerCapture(event.pointerId) } catch { /* 忽略 */ }
}

/** 点击事件卡片：游标跳到对应年份，并把轴滚到可见位置 */
function focusYear(year) {
  const y = Number(year)
  if (!Number.isFinite(y)) return
  observedYear.value = Math.min(axisMax.value, Math.max(axisMin.value, y))
  const el = chartScrollRef.value
  if (!el) return
  const target = (xOf(observedYear.value) / chartWidth) * el.scrollWidth - el.clientWidth / 2
  const left = Math.max(0, target)
  if (typeof el.scrollTo === 'function') el.scrollTo({ left, behavior: 'smooth' })
  else el.scrollLeft = left
}

function entryTypeLabel(type) {
  return { WAR: '战争', TREATY: '合约', EVENT: '事件' }[type] || '事件'
}

function isNear(entry) {
  return Math.abs(Number(entry.year) - (Number(observedYear.value) || 0)) <= 10
}

/**
 * 时间轴行：区间贪心分行（不重叠的主体共享一行）
 * 每个战争/合约/事件按「最早～最晚事件」占一段横向区间：
 * 单年事件为圆点，跨年主体为线段；按区间起点排序后，
 * 贪心放入第一个「标签/线段不会与上一个主体重叠」的行。
 */
const rows = computed(() => {
  const list = filteredTimeline.value?.entries || []
  // 1) 按主体（战争/合约/事件）分组
  const groups = new Map()
  for (const entry of list) {
    const key = `${entry.type}-${entry.id}`
    if (!groups.has(key)) {
      groups.set(key, { key, name: entry.name, color: entry.color || '#d8b45a', points: [] })
    }
    groups.get(key).points.push({
      key: `${key}-${entry.year}-${entry.description}`,
      year: Number(entry.year),
      yearText: absoluteYearLabel(entry.year),
      short: (entry.description || '').slice(0, 12)
    })
  }

  // 2) 每个主体算横向区间、标签宽度与年份范围
  const segments = [...groups.values()].map(g => {
    const points = g.points
      .filter(p => Number.isFinite(p.year))
      .map(p => ({ ...p, x: xOf(p.year) }))
      .sort((a, b) => a.x - b.x)
    if (!points.length) return null
    const xs = points.map(p => p.x)
    const startX = Math.min(...xs)
    const endX = Math.max(...xs)
    const years = points.map(p => p.year)
    const minY = Math.min(...years)
    const maxY = Math.max(...years)
    const yearRange = minY === maxY ? absoluteYearLabel(minY) : `${absoluteYearLabel(minY)} ~ ${absoluteYearLabel(maxY)}`
    return {
      ...g,
      points,
      startX,
      endX,
      labelX: (startX + endX) / 2,
      yearRange,
      labelW: Math.max(g.name.length * 11 + 16, yearRange.length * 7 + 12, 36)
    }
  }).filter(Boolean)

  // 3) 按区间起点排序，贪心放入第一个不与现存主体重叠的行
  segments.sort((a, b) => a.startX - b.startX || a.endX - b.endX)
  const lanes = []
  const gap = 8
  for (const seg of segments) {
    let target = null
    for (const lane of lanes) {
      const last = lane.segments[lane.segments.length - 1]
      // 区间本身相交，或两者标签在像素上会遮挡，都不能同行
      const rangeOverlap = seg.startX < last.endX
      const need = last.labelX + last.labelW / 2 + gap + seg.labelW / 2
      if (!rangeOverlap && seg.labelX >= need) { target = lane; break }
    }
    if (!target) { target = { segments: [] }; lanes.push(target) }
    target.segments.push(seg)
  }

  // 4) 计算每行纵坐标
  lanes.forEach((lane, i) => {
    lane.index = i
    lane.y = axisY + axisTopPad + i * rowHeight + rowHeight / 2
  })
  return lanes
})

function treatyDate(treaty, prefix) {
  const map = {
    sign: [treaty.signCalendarName, treaty.signCalendarYear, treaty.signCalendarMonth, treaty.signCalendarDay],
    break: [treaty.breakCalendarName, treaty.breakCalendarYear, treaty.breakCalendarMonth, treaty.breakCalendarDay]
  }[prefix]
  return map ? formatCalendarDate(...map) : ''
}

async function load() {
  if (!props.global && !props.partyId) { timeline.value = null; return }
  loading.value = true
  try {
    timeline.value = props.global
      ? await getGlobalWarTimeline()
      : await getWarTimeline(props.partyType, props.partyId)
    if (!observedInitialized.value && timeline.value?.entries?.length) {
      const years = eventYears.value
      observedYear.value = years.length ? Math.min(...years) : 0
      observedInitialized.value = true
    }
  } catch (e) {
    timeline.value = null
  } finally {
    loading.value = false
  }
}

function goToModule() {
  navigate('war')
}

watch(() => [props.global, props.partyType, props.partyId], () => {
  observedInitialized.value = false
  load()
})
onMounted(load)
</script>

<style scoped>
.war-timeline-section {
  padding: 12px;
}

.readonly-note {
  color: var(--muted);
  font-size: 13px;
  padding: 24px 8px;
}

.timeline-empty {
  text-align: center;
  padding: 40px 20px;
  color: var(--muted);
}
.timeline-empty .empty-mark { font-size: 36px; margin-bottom: 10px; }
.timeline-empty small { display: block; margin-top: 8px; }

/* 工具条（与历法时间轴一致） */
.timeline-toolbar {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}
.toolbar-block { display: flex; align-items: center; gap: 8px; }
.toolbar-block.grow { flex: 1; min-width: 260px; }
.toolbar-label { color: var(--muted); font-size: 11px; }
.toolbar-hint { color: var(--muted); font-size: 11px; line-height: 1.4; }
.toolbar-hint strong { color: var(--gold); font-weight: 600; }

/* 图表容器（与历法时间轴一致的渐变背景） */
.timeline-chart-scroll {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: linear-gradient(180deg, rgba(29, 34, 57, 0.6), rgba(13, 15, 28, 0.6));
  padding: 8px 6px 4px;
  margin-bottom: 12px;
}
.timeline-svg {
  width: 100%;
  min-width: 820px;
  display: block;
  cursor: ew-resize;
  touch-action: none;
  user-select: none;
}
.timeline-svg.dragging { cursor: grabbing; }
.cursor-group { cursor: grab; }
.cursor-handle { cursor: grab; }
.cursor-handle .handle-grip {
  fill: var(--panel);
  stroke: var(--gold);
  stroke-width: 1.5;
}
.cursor-group.active .handle-grip { fill: var(--gold); }
.cursor-handle .handle-icon {
  fill: var(--gold);
  font-size: 12px;
  font-weight: 700;
  pointer-events: none;
}
.cursor-group.active .handle-icon { fill: #161a2e; }
.axis-line { stroke: var(--border); stroke-width: 1; }
.lane-line { stroke-width: 2; stroke-linecap: round; opacity: 0.8; }
.axis-tick { stroke: var(--muted); stroke-width: 1; }
.axis-label { fill: var(--muted); font-size: 10px; }
.axis-title { font-size: 11px; font-weight: 600; }
.cursor-line { stroke: var(--gold); stroke-width: 1.5; stroke-dasharray: 4 3; }
.cursor-badge-bg { fill: #d8b45a; }
.cursor-badge-text { fill: #161a2e; font-size: 10px; font-weight: 700; }
.observe-dot { stroke: rgba(255, 255, 255, 0.7); stroke-width: 1.2; }
.segment-name { font-size: 10px; font-weight: 600; }
.segment-years { fill: var(--muted); font-size: 9px; }
.chart-footnote { fill: var(--muted); font-size: 10px; }

/* 事件清单：多列卡片 */
.event-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 8px;
  margin-bottom: 12px;
}
.event-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--event-color);
  background: var(--panel);
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s, box-shadow 0.15s, border-color 0.15s, transform 0.15s;
}
.event-item:hover { transform: translateY(-1px); border-color: var(--event-color); }
.event-item:focus-visible { outline: 2px solid var(--gold); outline-offset: 2px; }
.event-item.near {
  background: rgba(216, 180, 90, 0.1);
  border-color: var(--gold);
  box-shadow: inset 0 0 0 1px var(--gold);
}
.event-head { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.event-year-badge {
  padding: 1px 7px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.05);
  color: var(--event-color);
  font-weight: 700;
  font-size: 11px;
}
.event-title {
  display: flex; align-items: baseline; gap: 6px; flex-wrap: wrap;
  min-width: 0; font-size: 12px;
}
.event-title strong { min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.event-type-tag {
  font-size: 10px; padding: 1px 6px; border-radius: 8px;
  color: var(--event-color); border: 1px solid var(--event-color);
  line-height: 1.4;
}
.event-relation { color: var(--muted); font-size: 11px; }
.event-desc {
  color: var(--text); font-size: 12px; line-height: 1.45;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical;
  overflow: hidden;
}
.event-date { color: var(--muted); font-size: 10px; }

/* 概览卡片 */
.overview-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 12px; }
.overview-card { padding: 14px; border: 1px solid var(--border); border-radius: 10px; background: var(--panel); }
.overview-card header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.overview-mark { color: var(--gold); font-size: 16px; }
.overview-card p { color: var(--muted); font-size: 12px; line-height: 1.6; margin: 0 0 8px; }
.overview-meta { display: flex; flex-direction: column; gap: 4px; color: var(--muted); font-size: 12px; }
</style>
