<template>
  <div class="app-shell calendar-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">◷</span>
        <div>
          <h1>历法</h1>
          <p>FANTASY CODEX · 纪元统称志</p>
        </div>
      </div>
      <div class="topbar-meta">统一绝对时间轴 · 各历法以元年偏移定位 · 改动自动保存</div>
    </header>

    <div class="calendar-tabs">
      <button :class="['calendar-tab', { active: activeTab === 'manage' }]" @click="activeTab = 'manage'">
        历法管理
      </button>
      <button :class="['calendar-tab', { active: activeTab === 'timeline' }]" @click="activeTab = 'timeline'">
        历法时间轴
      </button>
      <span class="tab-meta">{{ calendars.length }} 套历法 · 时间轴口径：绝对年份 = 历法年份 + 元年偏移 − 1</span>
    </div>

    <main class="calendar-body">
      <!-- ==================== 历法管理 ==================== -->
      <template v-if="activeTab === 'manage'">
        <aside class="sidebar calendar-sidebar">
          <div class="panel-head">
            <h2>历法</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">
              新建
            </el-button>
          </div>
          <div class="list-search">
            <el-input v-model="search" placeholder="搜索历法名称或代号" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list calendar-list" v-loading="loading">
            <div
              v-for="row in filteredCalendars"
              :key="row.id"
              class="faction-item calendar-list-item"
              :class="{ active: form && Number(form.id) === Number(row.id) }"
              @click="selectCalendar(row)"
            >
              <span class="calendar-dot" :style="{ background: row.color || '#d8b45a' }" />
              <div class="item-main">
                <div class="item-title">
                  {{ row.name }}
                  <span v-if="row.enabled === false" class="calendar-disabled">已停用</span>
                </div>
                <div class="item-desc">{{ row.description || '暂无说明' }}</div>
                <div class="item-meta calendar-meta">
                  <span class="calendar-type-tag">{{ calendarTypeLabel(row.calendarType) }}</span>
                  <span class="epoch-badge">{{ row.epochName || '元年' }}</span>
                  <span>偏移 {{ formatOffset(row.epochOffset) }}</span>
                  <span v-if="yearAliasOf(row, 1)" class="alias-badge">元年 {{ yearAliasOf(row, 1) }}</span>
                </div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(row)" />
            </div>
            <el-empty v-if="!filteredCalendars.length && !loading" :description="search ? '没有匹配的历法' : '尚无历法'" />
          </div>
        </aside>

        <section class="editor" v-loading="loading">
          <template v-if="form">
            <div class="editor-head">
              <div>
                <h2>编辑历法</h2>
                <p>ID #{{ form.id }} · {{ form.code }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="reset">还原</el-button>
                <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◷</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="历法名称">
                    <el-input v-model="form.name" maxlength="50" @blur="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="历法代号">
                    <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="历法类型">
                    <el-select v-model="form.calendarType" style="width: 100%" @change="auto.commit()">
                      <el-option v-for="t in CALENDAR_TYPES" :key="t.value" :label="t.label" :value="t.value">
                        <span>{{ t.label }}</span>
                        <span class="type-option-hint">{{ t.hint }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明（解释这项名称的含义与内容）">
                    <el-input
                      v-model="form.description"
                      type="textarea"
                      :rows="3"
                      resize="none"
                      placeholder="解释该历法名称的含义、纪年方式与内容……"
                      @blur="auto.commit()"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⌖</span> 纪元与时间轴定位</div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="纪元名称">
                    <el-input v-model="form.epochName" maxlength="30" placeholder="如 公元、精灵纪元" @blur="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="元年偏移（绝对年份）">
                    <el-input-number v-model="form.epochOffset" :min="-100000" :max="100000" :step="1" :controls="false"
                      style="width: 100%" @change="auto.commit()" />
                    <div class="field-hint">该历法第 1 年对应的绝对年份；越小代表元年越早，可为负</div>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="轴标识色">
                    <el-color-picker v-model="form.color" @change="auto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
              <div class="conversion-preview">
                <div class="preview-title">换算预览</div>
                <div class="preview-lines">
                  <div>本历法 <strong>{{ form.epochName || '元年' }} 1 年</strong> = 绝对年份 <strong>{{ previewFirstAbsolute }}</strong></div>
                  <div>绝对年份 <strong>0</strong> = 本历法 <strong>{{ formatYear(form, yearOf(form, 0)) }}</strong></div>
                  <div v-if="yearAliasOf(form, 1)">元年别称：<strong>{{ yearAliasOf(form, 1) }}</strong> · 首月别称：<strong>{{ monthAliasOf(form, 1) }}</strong></div>
                </div>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">❋</span> 别称命名</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="年份别称模式">
                    <el-select v-model="form.yearAliasMode" style="width: 100%" @change="onYearAliasModeChange">
                      <el-option v-for="m in YEAR_ALIAS_MODES" :key="m.value" :label="m.label" :value="m.value">
                        <span>{{ m.label }}</span>
                        <span class="type-option-hint">{{ m.hint }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="本历法 1 年的别称">
                    <el-input :model-value="yearAliasOf(form, 1) || '（未设置）'" readonly />
                  </el-form-item>
                </el-col>
              </el-row>

              <div v-if="form.yearAliasMode === 'SEXAGENARY' || form.yearAliasMode === 'EARTHLY_BRANCH'" class="alias-preset-preview">
                <span class="preset-label">{{ yearAliasModeLabel(form.yearAliasMode) }}循环（{{ presetYearAliases(form.yearAliasMode).length }} 年一轮）：</span>
                <span class="preset-value">{{ presetYearAliases(form.yearAliasMode).slice(0, 12).join(' · ') }} …</span>
              </div>

              <template v-if="form.yearAliasMode === 'CUSTOM'">
                <div class="alias-toolbar">
                  <span class="alias-section-label">自定义年份循环（{{ customYearAliases.length }} 项）</span>
                  <el-button size="small" text type="primary" @click="addYearAlias">+ 添加一项</el-button>
                  <el-button size="small" text @click="importSexagenaryToCustom">从六十甲子导入</el-button>
                </div>
                <div class="alias-grid">
                  <div v-for="(alias, i) in customYearAliases" :key="`y-${i}`" class="alias-cell">
                    <span class="alias-index">第 {{ i + 1 }} 年</span>
                    <el-input :model-value="alias" size="small" placeholder="如 龙腾"
                      @update:model-value="(v) => setYearAlias(i, v)" @blur="auto.commit()" />
                    <el-button link type="danger" :icon="Delete" @click="removeYearAlias(i)" />
                  </div>
                  <div v-if="!customYearAliases.length" class="alias-empty">尚无自定义年份别称，点击「添加一项」或「从六十甲子导入」</div>
                </div>
              </template>

              <div class="alias-toolbar">
                <span class="alias-section-label">月份别称（{{ monthAliasCount }} 个月）</span>
                <el-button size="small" text type="primary" @click="fillMonthAliases">填充常用月令</el-button>
                <el-button size="small" text @click="clearMonthAliases">清空</el-button>
              </div>
              <div class="field-hint">留空的月份显示为「第 N 月」；月份别称按第 1 月至第 N 月顺序排列</div>
              <div class="alias-grid">
                <div v-for="i in monthAliasCount" :key="`m-${i}`" class="alias-cell">
                  <span class="alias-index">{{ i }} 月</span>
                  <el-input :model-value="monthAliases[i - 1] || ''" size="small" placeholder="如 霜月"
                    @update:model-value="(v) => setMonthAlias(i - 1, v)" @blur="auto.commit()" />
                </div>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">▦</span> 纪年构造</div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="每年月数">
                    <el-input-number v-model="form.monthsPerYear" :min="1" :max="100" size="small" @change="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="每月天数">
                    <el-input-number v-model="form.daysPerMonth" :min="1" :max="100" size="small" @change="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="每年天数">
                    <el-input :model-value="daysPerYear" readonly />
                    <div class="field-hint">= 每年月数 × 每月天数</div>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="展示顺序">
                    <el-input-number v-model="form.sortOrder" :min="0" :max="9999" size="small" @change="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="16">
                  <el-form-item label="启用">
                    <el-switch v-model="form.enabled" @change="auto.commit()" />
                    <div class="field-hint">停用的历法不出现在时间轴中</div>
                  </el-form-item>
                </el-col>
              </el-row>
              <div class="editor-actions">
                <el-button type="danger" size="small" plain @click="handleDelete(form)">删除历法</el-button>
              </div>
            </div>
          </template>
          <el-empty v-else description="从左侧选择历法，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 历法时间轴 ==================== -->
      <template v-else>
        <section class="timeline-wrap" v-loading="loading">
          <div class="timeline-toolbar">
            <div class="toolbar-block">
              <span class="toolbar-label">观测绝对年份</span>
              <el-input-number v-model="observedYear" :min="axisMin" :max="axisMax" :step="step" :controls="false"
                style="width: 130px" @change="onObservedChange" />
            </div>
            <div class="toolbar-block">
              <span class="toolbar-label">快捷定位</span>
              <el-select v-model="focusId" size="small" style="width: 200px" placeholder="跳转到某历法元年">
                <el-option v-for="c in timelineCalendars" :key="c.id" :label="`${c.name}（${calendarTypeLabel(c.calendarType)}） · ${c.epochName || '元年'}`" :value="c.id" />
              </el-select>
            </div>
            <div class="toolbar-block grow">
              <span class="toolbar-hint">横轴为绝对年份（正数为公元后，负数为公元前）；◆ 为历法元年，竖线为观测年份。<strong>可直接拖动竖线或点击轴上任意位置</strong>实时换算</span>
            </div>
          </div>

          <div class="timeline-chart-scroll">
            <svg ref="svgRef" :viewBox="`0 0 ${chartWidth} ${chartHeight}`"
              :class="['timeline-svg', { dragging: dragging }]"
              role="img" aria-label="历法关系时间轴"
              @pointerdown="beginDrag" @pointermove="onDragMove"
              @pointerup="endDrag" @pointercancel="endDrag">
              <defs>
                <linearGradient id="cursorGradient" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#d8b45a" stop-opacity="0.15" />
                  <stop offset="100%" stop-color="#d8b45a" stop-opacity="0" />
                </linearGradient>
              </defs>

              <!-- 顶部绝对年份刻度轴 -->
              <g class="axis-group">
                <line :x1="padLeft" :y1="axisY" :x2="chartWidth - padRight" :y2="axisY" class="axis-line" />
                <g v-for="tick in ticks" :key="tick.year">
                  <line :x1="xOf(tick.year)" :y1="axisY - 6" :x2="xOf(tick.year)" :y2="axisY + 6" class="axis-tick" />
                  <text :x="xOf(tick.year)" :y="axisY - 14" text-anchor="middle" class="axis-label">{{ tick.label }}</text>
                </g>
                <text :x="padLeft - 12" :y="axisY + 4" text-anchor="end" class="axis-title">绝对年份</text>
              </g>

              <!-- 观测年份竖线（可拖动） -->
              <g class="cursor-group" :class="{ active: dragging }">
                <rect :x="xOf(observedYear) - 14" :y="axisY + 8" width="28" :height="chartHeight - axisY - 8" fill="url(#cursorGradient)" />
                <line :x1="xOf(observedYear)" :y1="axisY + 6" :x2="xOf(observedYear)" :y2="chartHeight - 16" class="cursor-line" />
                <g :transform="`translate(${xOf(observedYear)}, ${axisY - 30})`">
                  <rect x="-34" y="-13" width="68" height="22" rx="11" class="cursor-badge-bg" />
                  <text y="2" text-anchor="middle" class="cursor-badge-text">{{ absoluteLabel(observedYear) }}</text>
                </g>
                <!-- 拖动把手 -->
                <g :transform="`translate(${xOf(observedYear)}, ${axisY - 30})`" class="cursor-handle">
                  <circle cx="-40" cy="0" r="10" class="handle-grip" />
                  <text x="-40" y="4" text-anchor="middle" class="handle-icon">‹</text>
                  <circle cx="40" cy="0" r="10" class="handle-grip" />
                  <text x="40" y="4" text-anchor="middle" class="handle-icon">›</text>
                </g>
              </g>

              <!-- 各历法轨道 -->
              <g v-for="(row, index) in laneRows" :key="row.id" class="lane-group">
                <text :x="padLeft - 12" :y="row.y + 4" text-anchor="end" class="lane-name" :fill="row.color">{{ row.name }}</text>
                <line :x1="padLeft" :y1="row.y" :x2="chartWidth - padRight" :y2="row.y" class="lane-line" />

                <!-- 元年标记 -->
                <g :transform="`translate(${xOf(row.epochOffset)}, ${row.y})`">
                  <path d="M0,-8 L8,0 L0,8 L-8,0 Z" :fill="row.color" class="epoch-marker" />
                  <text y="-14" text-anchor="middle" class="epoch-label" :fill="row.color">{{ row.epochName }}</text>
                  <text y="22" text-anchor="middle" class="epoch-offset-label">{{ formatOffset(row.epochOffset) }}</text>
                </g>

                <!-- 观测年份在该历法的对应点 -->
                <g :transform="`translate(${xOf(observedYear)}, ${row.y})`">
                  <circle r="5" class="observe-dot" :fill="row.color" />
                  <g transform="translate(12, -6)">
                    <rect x="0" y="0" :width="row.labelWidth" height="18" rx="9" class="year-badge-bg" :stroke="row.color" />
                    <text :x="row.labelWidth / 2" y="13" text-anchor="middle" class="year-badge-text" :fill="row.color">
                      {{ row.badgeText }}
                    </text>
                  </g>
                </g>
              </g>

              <text :x="padLeft" :y="chartHeight - 4" class="chart-footnote">◆ = 历法元年位置　● = 当前观测年份在各历法的对应年份　拖动竖线 / 点击轴面可改变观测年份　换算：历法年份 = 绝对年份 − 偏移 + 1</text>
            </svg>
          </div>

          <!-- 换算对照表 -->
          <div class="conversion-table-wrap">
            <div class="conversion-table-title">观测年份换算对照</div>
            <table class="conversion-table">
              <thead>
                <tr>
                  <th>历法</th>
                  <th>类型</th>
                  <th>纪元</th>
                  <th>元年偏移</th>
                  <th>对应年份</th>
                  <th>年份别称</th>
                  <th>相对基准</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in laneRows" :key="row.id">
                  <td><span class="calendar-dot" :style="{ background: row.color }" /> {{ row.name }}</td>
                  <td><span class="calendar-type-tag">{{ row.typeLabel }}</span></td>
                  <td>{{ row.epochName }}</td>
                  <td>{{ formatOffset(row.epochOffset) }}</td>
                  <td><strong>{{ row.yearText }}</strong></td>
                  <td><span v-if="row.yearAlias" class="alias-badge">{{ row.yearAlias }}</span><span v-else class="muted-dash">—</span></td>
                  <td>{{ row.relationText }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Delete } from '@element-plus/icons-vue'
import {
  listCalendars, getCalendar, createCalendar, updateCalendar, deleteCalendar
} from '../api/calendar'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  absoluteOf, yearOf, formatYear, absoluteLabel, CALENDAR_TYPES, calendarTypeLabel,
  YEAR_ALIAS_MODES, yearAliasModeLabel, presetYearAliases, parseAliases,
  monthAliasOf, yearAliasOf
} from '../utils/calendars'

const activeTab = ref('manage')
const loading = ref(false)
const search = ref('')
const calendars = ref([])
const form = ref(null)
const observedYear = ref(0)
const focusId = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''

const filteredCalendars = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return calendars.value
  return calendars.value.filter((c) =>
    (c.name || '').toLowerCase().includes(q)
    || (c.code || '').toLowerCase().includes(q)
    || calendarTypeLabel(c.calendarType).includes(q)
    || parseAliases(c.monthAliases).some((a) => a.includes(q))
    || parseAliases(c.yearAliases).some((a) => a.includes(q))
  )
})

const daysPerYear = computed(() => {
  const months = Number(form.value?.monthsPerYear) || 0
  const days = Number(form.value?.daysPerMonth) || 0
  return months * days
})

const previewFirstAbsolute = computed(() => absoluteOf(form.value || {}, 1))

const monthAliasCount = computed(() => {
  const n = Number(form.value?.monthsPerYear) || 12
  return Math.min(100, Math.max(1, n))
})
const monthAliases = computed(() => parseAliases(form.value?.monthAliases))
const customYearAliases = computed(() =>
  form.value?.yearAliasMode === 'CUSTOM' ? parseAliases(form.value?.yearAliases) : []
)

function setMonthAlias(index, value) {
  const list = parseAliases(form.value?.monthAliases)
  while (list.length < monthAliasCount.value) list.push('')
  list[index] = value
  form.value.monthAliases = JSON.stringify(list)
}

function setYearAlias(index, value) {
  const list = parseAliases(form.value?.yearAliases)
  while (list.length <= index) list.push('')
  list[index] = value
  form.value.yearAliases = JSON.stringify(list)
}

function addYearAlias() {
  const list = parseAliases(form.value?.yearAliases)
  list.push('')
  form.value.yearAliases = JSON.stringify(list)
  auto.commit()
}

function removeYearAlias(index) {
  const list = parseAliases(form.value?.yearAliases)
  list.splice(index, 1)
  form.value.yearAliases = JSON.stringify(list)
  auto.commit()
}

function onYearAliasModeChange() {
  auto.commit()
}

function fillMonthAliases() {
  // 常用奇幻月令模板：按 1..N 月循环填充，用户可在下方逐月改写
  const template = ['霜月', '雾月', '寒月', '雪月', '冰月', '风月', '花月', '雨月', '雷月', '炎月', '星月', '朔月']
  const list = Array.from({ length: monthAliasCount.value }, (_, i) => template[i % template.length])
  form.value.monthAliases = JSON.stringify(list)
  auto.commit()
}

function clearMonthAliases() {
  form.value.monthAliases = '[]'
  auto.commit()
}

function importSexagenaryToCustom() {
  form.value.yearAliases = JSON.stringify(presetYearAliases('SEXAGENARY'))
  auto.commit()
}

function formatOffset(offset) {
  const value = Number(offset) || 0
  return value > 0 ? `+${value}` : String(value)
}

function toPayload(value) {
  const payload = { ...value }
  delete payload.daysPerYear
  return payload
}

async function load() {
  loading.value = true
  try {
    calendars.value = await listCalendars()
  } catch (e) {
    ElMessage.error(`历法加载失败：${e.message || e}`)
  } finally {
    loading.value = false
  }
}

function selectCalendar(row) {
  form.value = { ...row }
  auto.reset()
}

function reset() {
  if (form.value?.id != null) {
    const row = calendars.value.find((c) => Number(c.id) === Number(form.value.id))
    if (row) form.value = { ...row }
  }
  auto.reset()
}

const auto = createAutoSaver({
  label: '历法',
  read: () => form.value,
  validate: (value) => {
    if (!value.name || !String(value.name).trim()) return '历法名称不能为空'
    if (!value.code || !String(value.code).trim()) return '历法代号不能为空'
    return true
  },
  build: (value) => toPayload(value),
  save: (payload) => updateCalendar(payload.id, payload),
  onSaved: (saved) => {
    const idx = calendars.value.findIndex((c) => Number(c.id) === Number(saved.id))
    if (idx >= 0) calendars.value.splice(idx, 1, saved)
  },
  restore: (snapshot) => {
    if (snapshot?.id != null) form.value = { ...snapshot }
  }
})

const creator = createAutoCreator({
  label: '历法',
  create: async () => {
    const created = await createCalendar({
      name: '新历法',
      code: `CALENDAR_${Date.now()}`,
      description: '',
      calendarType: 'SOLAR',
      epochName: '元年',
      epochOffset: 0,
      monthsPerYear: 12,
      daysPerMonth: 30,
      monthAliases: '[]',
      yearAliasMode: 'NONE',
      yearAliases: '[]',
      color: '#d8b45a',
      sortOrder: (calendars.value.length + 1) * 10,
      enabled: true
    })
    await load()
    return created
  },
  onCreated: (created) => {
    const row = calendars.value.find((c) => Number(c.id) === Number(created.id))
    if (row) selectCalendar(row)
  }
})

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除历法「${row.name}」吗？此操作不可撤销。`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteCalendar(row.id)
    ElMessage.success('历法已删除')
    if (form.value && Number(form.value.id) === Number(row.id)) form.value = null
    await load()
  } catch (e) {
    ElMessage.error(`删除失败：${e.message || e}`)
  }
}

// ============ 时间轴 ============
const timelineCalendars = computed(() => calendars.value.filter((c) => c.enabled !== false))

const chartWidth = 1180
const padLeft = 128
const padRight = 120
const axisY = 64
const laneHeight = 72
const chartHeight = computed(() => axisY + 44 + Math.max(timelineCalendars.value.length, 1) * laneHeight + 44)

// 拖动期间冻结轴范围，避免观测年份变化导致刻度与映射抖动
const dragAxis = ref(null)
const axisMin = computed(() => {
  if (dragAxis.value) return dragAxis.value.min
  const offsets = timelineCalendars.value.map((c) => Number(c.epochOffset) || 0)
  const values = [...offsets, Number(observedYear.value) || 0]
  const min = Math.min(...values)
  return Math.floor((min - 100) / 100) * 100
})
const axisMax = computed(() => {
  if (dragAxis.value) return dragAxis.value.max
  const offsets = timelineCalendars.value.map((c) => Number(c.epochOffset) || 0)
  const values = [...offsets, Number(observedYear.value) || 0]
  const max = Math.max(...values)
  return Math.ceil((max + 100) / 100) * 100
})
const step = computed(() => {
  const span = axisMax.value - axisMin.value
  if (span <= 600) return 100
  if (span <= 1500) return 200
  if (span <= 4000) return 500
  if (span <= 12000) return 1000
  return 2000
})
const ticks = computed(() => {
  const result = []
  const start = Math.ceil(axisMin.value / step.value) * step.value
  for (let y = start; y <= axisMax.value; y += step.value) {
    result.push({ year: y, label: absoluteLabel(y) })
  }
  return result
})

function xOf(year) {
  const min = axisMin.value
  const max = axisMax.value
  const ratio = (Number(year) - min) / (max - min || 1)
  return padLeft + ratio * (chartWidth - padLeft - padRight)
}

// ============ 时间轴拖动交互 ============
const svgRef = ref(null)
const dragging = ref(false)

/** 屏幕指针横坐标 -> SVG 内部 x（考虑 viewBox 缩放与滚动） */
function clientXToSvgX(clientX) {
  const svg = svgRef.value
  if (!svg) return null
  const ctm = svg.getScreenCTM()
  if (!ctm) return null
  const point = svg.createSVGPoint()
  point.x = clientX
  point.y = 0
  const local = point.matrixTransform(ctm.inverse())
  return local.x
}

/** 根据指针位置更新观测年份，并限制在轴范围内 */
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
  // 冻结当前轴范围，避免拖动时刻度跳动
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

const laneRows = computed(() => {
  const obs = Number(observedYear.value) || 0
  const base = timelineCalendars.value[0]
  return timelineCalendars.value.map((c, index) => {
    const y = axisY + 44 + index * laneHeight + laneHeight / 2
    const year = yearOf(c, obs)
    const yearText = formatYear(c, year)
    const yearAlias = yearAliasOf(c, year)
    const badgeText = yearAlias ? `${yearText} · ${yearAlias}` : yearText
    const offset = Number(c.epochOffset) || 0
    const relation = offset === (base ? Number(base.epochOffset) || 0 : 0)
      ? '基准历法'
      : `${offset < (base ? Number(base.epochOffset) || 0 : 0) ? '早' : '晚'} ${Math.abs(offset - (base ? Number(base.epochOffset) || 0 : 0))} 年`
    return {
      id: c.id,
      name: c.name,
      color: c.color || '#d8b45a',
      epochName: c.epochName || '元年',
      epochOffset: offset,
      typeLabel: calendarTypeLabel(c.calendarType),
      y,
      yearText,
      yearAlias,
      badgeText,
      relationText: relation,
      labelWidth: Math.max(96, badgeText.length * 12 + 16)
    }
  })
})

function onObservedChange() {
  if (observedYear.value == null) observedYear.value = 0
}

watch(focusId, (id) => {
  if (id == null) return
  const cal = timelineCalendars.value.find((c) => Number(c.id) === Number(id))
  if (cal) observedYear.value = Number(cal.epochOffset) || 0
})

const timelineInitialized = ref(false)
watch(() => activeTab.value, (tab) => {
  if (tab === 'timeline' && !timelineInitialized.value && timelineCalendars.value.length) {
    const sorted = [...timelineCalendars.value].sort((a, b) => (Number(a.epochOffset) || 0) - (Number(b.epochOffset) || 0))
    observedYear.value = Number(sorted[0].epochOffset) || 0
    timelineInitialized.value = true
  }
})

onMounted(load)
</script>

<style scoped>
.calendar-shell {
  overflow: hidden;
}

.calendar-tabs {
  height: 52px;
  flex-shrink: 0;
  display: flex;
  align-items: stretch;
  gap: 4px;
  padding: 0 20px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.calendar-tab {
  appearance: none;
  border: none;
  background: transparent;
  color: var(--muted);
  padding: 0 22px;
  font-size: 14px;
  letter-spacing: 1px;
  cursor: pointer;
  position: relative;
}

.calendar-tab:hover {
  color: var(--text);
}

.calendar-tab.active {
  color: var(--gold);
  font-weight: 600;
}

.calendar-tab.active::after {
  content: '';
  position: absolute;
  left: 18px;
  right: 18px;
  bottom: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--gold);
}

.tab-meta {
  margin-left: auto;
  align-self: center;
  color: var(--muted);
  font-size: 12px;
}

.calendar-body {
  flex: 1;
  min-height: 0;
  display: flex;
}

.calendar-sidebar {
  width: 320px;
}

.calendar-list-item {
  gap: 10px;
}

.calendar-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: 0 0 10px currentColor;
}

.calendar-list-item .item-main {
  flex: 1;
  min-width: 0;
}

.calendar-disabled {
  font-size: 11px;
  color: var(--muted);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 0 6px;
  margin-left: 6px;
}

.calendar-meta {
  display: flex;
  gap: 10px;
  align-items: center;
}

.epoch-badge {
  color: var(--gold);
}

.calendar-type-tag {
  display: inline-block;
  padding: 1px 7px;
  border-radius: 8px;
  font-size: 11px;
  color: var(--accent);
  background: rgba(59, 130, 246, 0.12);
  border: 1px solid rgba(59, 130, 246, 0.35);
  white-space: nowrap;
}

.type-option-hint {
  float: right;
  color: var(--muted);
  font-size: 12px;
  margin-left: 18px;
}

.field-hint {
  color: var(--muted);
  font-size: 12px;
  margin-top: 4px;
  line-height: 1.4;
}

.alias-badge {
  display: inline-block;
  padding: 1px 7px;
  border-radius: 8px;
  font-size: 11px;
  color: var(--gold);
  background: rgba(216, 180, 90, 0.12);
  border: 1px solid rgba(216, 180, 90, 0.35);
  white-space: nowrap;
}

.muted-dash {
  color: var(--muted);
}

.alias-preset-preview {
  margin-top: 4px;
  padding: 10px 14px;
  border: 1px dashed var(--border);
  border-radius: 8px;
  background: rgba(216, 180, 90, 0.05);
  font-size: 12px;
  line-height: 1.6;
}

.preset-label {
  color: var(--muted);
}

.preset-value {
  color: var(--gold);
}

.alias-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.alias-section-label {
  color: var(--gold);
  font-size: 13px;
  letter-spacing: 1px;
}

.alias-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 8px 12px;
  max-height: 230px;
  overflow-y: auto;
  padding-right: 6px;
}

.alias-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.alias-index {
  flex: 0 0 52px;
  color: var(--muted);
  font-size: 12px;
  white-space: nowrap;
}

.alias-empty {
  color: var(--muted);
  font-size: 12px;
  grid-column: 1 / -1;
}

.conversion-preview {
  margin-top: 18px;
  padding: 14px 16px;
  border: 1px dashed var(--border);
  border-radius: 8px;
  background: rgba(59, 130, 246, 0.05);
}

.preview-title {
  color: var(--gold);
  font-size: 13px;
  margin-bottom: 8px;
  letter-spacing: 1px;
}

.preview-lines {
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: var(--muted);
  font-size: 13px;
}

.preview-lines strong {
  color: var(--text);
}

.editor-actions {
  margin-top: 16px;
  display: flex;
  gap: 10px;
}

/* 时间轴 */
.timeline-wrap {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 20px 24px 40px;
}

.timeline-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 24px;
  padding: 14px 18px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: var(--panel);
  margin-bottom: 18px;
}

.toolbar-block {
  display: flex;
  align-items: center;
  gap: 10px;
}

.toolbar-block.grow {
  flex: 1;
  min-width: 260px;
}

.toolbar-label {
  color: var(--muted);
  font-size: 13px;
  white-space: nowrap;
}

.toolbar-hint {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.timeline-chart-scroll {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: linear-gradient(180deg, rgba(29, 34, 57, 0.6), rgba(13, 15, 28, 0.6));
  padding: 12px 8px 8px;
}

.timeline-svg {
  width: 100%;
  min-width: 900px;
  display: block;
  cursor: ew-resize;
  touch-action: none;
  user-select: none;
}

.timeline-svg.dragging {
  cursor: grabbing;
}

.cursor-group {
  cursor: grab;
}

.cursor-handle {
  cursor: grab;
}

.cursor-handle .handle-grip {
  fill: var(--panel);
  stroke: var(--gold);
  stroke-width: 1.5;
}

.cursor-group.active .handle-grip {
  fill: var(--gold);
}

.cursor-handle .handle-icon {
  fill: var(--gold);
  font-size: 14px;
  font-weight: 700;
  pointer-events: none;
}

.cursor-group.active .handle-icon {
  fill: #161a2e;
}

.axis-line,
.lane-line {
  stroke: var(--border);
  stroke-width: 1;
}

.axis-tick {
  stroke: var(--muted);
  stroke-width: 1;
}

.axis-label,
.epoch-offset-label {
  fill: var(--muted);
  font-size: 11px;
}

.axis-title,
.lane-name {
  font-size: 13px;
  font-weight: 600;
}

.cursor-line {
  stroke: var(--gold);
  stroke-width: 2;
  stroke-dasharray: 5 4;
}

.cursor-badge-bg {
  fill: #d8b45a;
}

.cursor-badge-text {
  fill: #161a2e;
  font-size: 12px;
  font-weight: 700;
}

.epoch-marker {
  stroke: rgba(255, 255, 255, 0.5);
  stroke-width: 1;
}

.epoch-label {
  font-size: 12px;
  font-weight: 600;
}

.observe-dot {
  stroke: rgba(255, 255, 255, 0.7);
  stroke-width: 1.5;
}

.year-badge-bg {
  fill: rgba(13, 15, 28, 0.92);
  stroke-width: 1;
}

.year-badge-text {
  font-size: 11px;
  font-weight: 600;
}

.chart-footnote {
  fill: var(--muted);
  font-size: 11px;
}

.conversion-table-wrap {
  margin-top: 22px;
}

.conversion-table-title {
  color: var(--gold);
  font-size: 14px;
  letter-spacing: 1px;
  margin-bottom: 10px;
}

.conversion-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.conversion-table th,
.conversion-table td {
  padding: 10px 14px;
  text-align: left;
  border-bottom: 1px solid var(--border);
}

.conversion-table th {
  color: var(--muted);
  font-weight: 500;
  background: var(--panel);
}

.conversion-table td strong {
  color: var(--gold);
}
</style>
