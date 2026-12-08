<template>
  <div class="app-shell war-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">⚔</span>
        <div>
          <h1>事件</h1>
          <p>FANTASY CODEX · 事件志</p>
        </div>
      </div>
      <div class="topbar-meta">时间点关联历法 · 绝对年份统一排序 · 阵营 / 联盟 / 角色参与</div>
    </header>

    <div class="war-tabs">
      <button :class="['war-tab', { active: activeTab === 'event' }]" @click="activeTab = 'event'">事件管理</button>
      <button :class="['war-tab', { active: activeTab === 'war' }]" @click="activeTab = 'war'">战争管理</button>
      <button :class="['war-tab', { active: activeTab === 'treaty' }]" @click="activeTab = 'treaty'">合约管理</button>
      <button :class="['war-tab', { active: activeTab === 'timeline' }]" @click="activeTab = 'timeline'">全局时间轴</button>
      <span class="tab-meta">{{ wars.length }} 场战争 · {{ treaties.length }} 份合约 · {{ events.length }} 个事件</span>
    </div>

    <main class="war-body">
      <!-- ==================== 战争管理 ==================== -->
      <template v-if="activeTab === 'war'">
        <aside class="sidebar war-sidebar">
          <div class="panel-head">
            <h2>战争</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="creating" @click="createWar">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="warSearch" placeholder="搜索战争名称或代号" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list war-list" v-loading="loading">
            <div v-for="row in filteredWars" :key="row.id" class="faction-item war-list-item"
              :class="{ active: warForm && Number(warForm.id) === Number(row.id) }" @click="selectWar(row)">
              <span class="calendar-dot" :style="{ background: row.color || '#e5484d' }" />
              <div class="item-main">
                <div class="item-title">{{ row.name }}<span v-if="row.enabled === false" class="war-disabled">已停用</span></div>
                <div class="item-desc">{{ row.background || '暂无背景' }}</div>
                <div class="item-meta">
                  <span v-if="row.startYear != null">{{ absoluteYearLabel(row.startYear) }} — {{ absoluteYearLabel(row.endYear) }}</span>
                  <span>{{ (row.parties || []).length }} 方参战</span>
                </div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteWar(row)" />
            </div>
            <el-empty v-if="!filteredWars.length && !loading" description="尚无战争" />
          </div>
        </aside>

        <section class="editor" v-loading="loading">
          <template v-if="warForm">
            <div class="editor-head">
              <div>
                <h2>编辑战争</h2>
                <p>ID #{{ warForm.id }} · {{ warForm.code }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetWar">还原</el-button>
                <span class="autosave-state" :class="warAuto.status.value"><i></i>{{ autosaveText(warAuto.status.value) }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="12"><el-form-item label="战争名称"><el-input v-model="warForm.name" maxlength="120" @blur="warAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="战争代号"><el-input v-model="warForm.code" maxlength="64" @blur="warAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12">
                  <el-form-item label="标识色"><el-color-picker v-model="warForm.color" @change="warAuto.commit()" /></el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="启用"><el-switch v-model="warForm.enabled" @change="warAuto.commit()" />
                    <div class="field-hint">停用的战争不进入时间轴</div></el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="战争背景（解释这场战争为何爆发）">
                    <el-input v-model="warForm.background" type="textarea" :rows="3" resize="none" @blur="warAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12"><el-form-item label="战争结果"><el-input v-model="warForm.result" type="textarea" :rows="2" resize="none" @blur="warAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="战争影响"><el-input v-model="warForm.impact" type="textarea" :rows="2" resize="none" @blur="warAuto.commit()" /></el-form-item></el-col>
              </el-row>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⚔</span> 参战方
                <el-button size="small" text type="primary" @click="addWarParty">+ 添加参战方</el-button>
              </div>
              <div v-for="(party, i) in warForm.parties" :key="`p-${i}`" class="party-row">
                <el-select v-model="party.partyType" size="small" style="width: 100px" @change="onPartyTypeChange(party); warAuto.commit()">
                  <el-option v-for="t in PARTY_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
                <el-select v-model="party.partyId" size="small" filterable style="width: 180px" placeholder="选择主体" @change="warAuto.commit()">
                  <el-option v-for="o in (party.partyType === 'ALLIANCE' ? allianceOptions : factionOptions)" :key="o.id" :label="o.name" :value="o.id" />
                </el-select>
                <el-input v-model="party.side" size="small" placeholder="立场，如 发起方" style="width: 140px" @blur="warAuto.commit()" />
                <el-button link type="danger" :icon="Delete" @click="removeWarParty(i)" />
              </div>
              <div v-if="!warForm.parties?.length" class="field-hint">尚无参战方，点击上方按钮添加。</div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">▤</span> 重大事件年表
                <el-button size="small" text type="primary" @click="addWarEvent">+ 添加事件</el-button>
              </div>
              <div class="event-editor-list">
                <div v-for="(event, i) in sortedEvents(warForm.events)" :key="`e-${i}`" class="event-editor">
                  <div class="event-editor-head">
                    <el-select v-model="event.eventType" size="small" style="width: 130px" @change="onEventTypeChange(event)">
                      <el-option v-for="t in WAR_EVENT_TYPES" :key="t.value" :label="`${t.icon} ${t.label}`" :value="t.value" />
                    </el-select>
                    <el-select v-if="event.eventType === 'JOIN' || event.eventType === 'EXIT'"
                      :model-value="event.factionId" size="small" filterable clearable
                      style="width: 150px" placeholder="选择阵营"
                      @update:model-value="(v) => onEventFactionChange(event, v)">
                      <el-option v-for="o in factionOptions" :key="o.id" :label="o.name" :value="o.id" />
                    </el-select>
                    <el-input v-model="event.title" size="small" placeholder="事件标题" style="flex: 1" @blur="warAuto.commit()" />
                    <el-button link type="danger" :icon="Delete" @click="removeWarEvent(event)" />
                  </div>
                  <div class="event-editor-body">
                    <CalendarDateFields :prefix="`事件${i + 1}`" v-model:calendar-id="event.calendarId"
                      v-model:year="event.calendarYear" v-model:month="event.calendarMonth" v-model:day="event.calendarDay"
                      @change="warAuto.commit()" />
                    <el-input v-model="event.description" size="small" placeholder="事件内容" type="textarea" :rows="2" resize="none" @blur="warAuto.commit()" />
                  </div>
                </div>
                <div v-if="!warForm.events?.length" class="field-hint">尚无事件，点击上方按钮添加起因、战役、加入、退出、结束等事件。</div>
              </div>
            </div>
          </template>
          <el-empty v-else description="从左侧选择战争，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 合约管理 ==================== -->
      <template v-else-if="activeTab === 'treaty'">
        <aside class="sidebar war-sidebar">
          <div class="panel-head">
            <h2>合约</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="creating" @click="createTreaty">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="treatySearch" placeholder="搜索合约名称或代号" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list war-list" v-loading="loading">
            <div v-for="row in filteredTreaties" :key="row.id" class="faction-item war-list-item"
              :class="{ active: treatyForm && Number(treatyForm.id) === Number(row.id) }" @click="selectTreaty(row)">
              <span class="calendar-dot" :style="{ background: row.color || '#3b82f6' }" />
              <div class="item-main">
                <div class="item-title">{{ row.name }}<span v-if="row.enabled === false" class="war-disabled">已停用</span></div>
                <div class="item-desc">{{ row.content || '暂无内容' }}</div>
                <div class="item-meta"><span>{{ treatyDate(row, 'sign') || '未定签订时间' }}</span><span v-if="row.breakAbsoluteYear != null">已撕毁</span></div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteTreaty(row)" />
            </div>
            <el-empty v-if="!filteredTreaties.length && !loading" description="尚无合约" />
          </div>
        </aside>

        <section class="editor" v-loading="loading">
          <template v-if="treatyForm">
            <div class="editor-head">
              <div>
                <h2>编辑合约</h2>
                <p>ID #{{ treatyForm.id }} · {{ treatyForm.code }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetTreaty">还原</el-button>
                <span class="autosave-state" :class="treatyAuto.status.value"><i></i>{{ autosaveText(treatyAuto.status.value) }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="12"><el-form-item label="合约名称"><el-input v-model="treatyForm.name" maxlength="120" @blur="treatyAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="合约代号"><el-input v-model="treatyForm.code" maxlength="64" @blur="treatyAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="标识色"><el-color-picker v-model="treatyForm.color" @change="treatyAuto.commit()" /></el-form-item></el-col>
                <el-col :span="12"><el-form-item label="启用"><el-switch v-model="treatyForm.enabled" @change="treatyAuto.commit()" /></el-form-item></el-col>
                <el-col :span="24"><el-form-item label="合约内容"><el-input v-model="treatyForm.content" type="textarea" :rows="4" resize="none" @blur="treatyAuto.commit()" /></el-form-item></el-col>
              </el-row>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">▤</span> 签订与撕毁时间</div>
              <div class="date-block">
                <div class="date-block-title">签订时间</div>
                <CalendarDateFields prefix="签订" v-model:calendar-id="treatyForm.signCalendarId"
                  v-model:year="treatyForm.signCalendarYear" v-model:month="treatyForm.signCalendarMonth" v-model:day="treatyForm.signCalendarDay"
                  @change="treatyAuto.commit()" />
              </div>
              <div class="date-block">
                <div class="date-block-title">撕毁时间 <small>留空表示未撕毁</small></div>
                <CalendarDateFields prefix="撕毁" v-model:calendar-id="treatyForm.breakCalendarId"
                  v-model:year="treatyForm.breakCalendarYear" v-model:month="treatyForm.breakCalendarMonth" v-model:day="treatyForm.breakCalendarDay"
                  @change="treatyAuto.commit()" />
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">✍</span> 合约主体
                <el-button size="small" text type="primary" @click="addTreatyParty">+ 添加主体</el-button>
              </div>
              <div v-for="(party, i) in treatyForm.parties" :key="`tp-${i}`" class="party-row">
                <el-select v-model="party.partyType" size="small" style="width: 100px" @change="onPartyTypeChange(party); treatyAuto.commit()">
                  <el-option v-for="t in PARTY_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
                <el-select v-model="party.partyId" size="small" filterable style="width: 180px" placeholder="选择主体" @change="treatyAuto.commit()">
                  <el-option v-for="o in (party.partyType === 'ALLIANCE' ? allianceOptions : factionOptions)" :key="o.id" :label="o.name" :value="o.id" />
                </el-select>
                <el-input v-model="party.role" size="small" placeholder="角色，如 缔约方" style="width: 140px" @blur="treatyAuto.commit()" />
                <el-button link type="danger" :icon="Delete" @click="removeTreatyParty(i)" />
              </div>
              <div v-if="!treatyForm.parties?.length" class="field-hint">尚无合约主体。</div>
            </div>
          </template>
          <el-empty v-else description="从左侧选择合约，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 事件管理 ==================== -->
      <template v-else-if="activeTab === 'event'">
        <EventManagementSection />
      </template>

      <!-- ==================== 全局时间轴 ==================== -->
      <template v-else>
        <section class="global-timeline">
          <div class="timeline-toolbar">
            <div class="toolbar-block">
              <span class="toolbar-label">视角</span>
              <el-select v-model="timelineView" size="small" style="width: 220px">
                <el-option label="全部事件" value="ALL" />
                <el-option v-for="f in factionOptions" :key="`f-${f.id}`" :label="`阵营 · ${f.name}`" :value="`FACTION:${f.id}`" />
                <el-option v-for="a in allianceOptions" :key="`a-${a.id}`" :label="`联盟 · ${a.name}`" :value="`ALLIANCE:${a.id}`" />
              </el-select>
            </div>
            <div class="toolbar-block">
              <span class="toolbar-label">展示类型</span>
              <el-checkbox-group v-model="timelineTypes" size="small">
                <el-checkbox-button value="WAR">战争</el-checkbox-button>
                <el-checkbox-button value="TREATY">合约</el-checkbox-button>
                <el-checkbox-button value="EVENT">事件</el-checkbox-button>
              </el-checkbox-group>
            </div>
            <div class="toolbar-block grow">
              <span class="toolbar-hint">时间点关联历法，按绝对年份统一排序；可拖动游标定位年份，选择单个阵营或联盟可查看其参与的历史（含联盟成员共享）</span>
            </div>
          </div>
          <WarTimelineSection :global="timelineView === 'ALL'"
            :party-type="timelineView === 'ALL' ? 'FACTION' : timelineView.split(':')[0]"
            :party-id="timelineView === 'ALL' ? null : Number(timelineView.split(':')[1])"
            :visible-types="timelineTypes" :embed="true" />
        </section>
      </template>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Delete } from '@element-plus/icons-vue'
import {
  listWars, getWar, createWar as apiCreateWar, updateWar as apiUpdateWar, deleteWar as apiDeleteWar,
  listTreaties, getTreaty, createTreaty as apiCreateTreaty, updateTreaty as apiUpdateTreaty, deleteTreaty as apiDeleteTreaty
} from '../api/war'
import { listFactions } from '../api/faction'
import { listAlliances } from '../api/alliance'
import { listCalendars } from '../api/calendar'
import { listEvents } from '../api/event'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { absoluteYearLabel, formatCalendarDate, PARTY_TYPES, WAR_EVENT_TYPES } from '../utils/war'
import CalendarDateFields from '../components/CalendarDateFields.vue'
import WarTimelineSection from '../components/WarTimelineSection.vue'
import EventManagementSection from '../components/EventManagementSection.vue'

const activeTab = ref('event')
const loading = ref(false)
const creating = ref(false)
const wars = ref([])
const treaties = ref([])
const events = ref([])
const factions = ref([])
const alliances = ref([])
const calendars = ref([])
const warSearch = ref('')
const treatySearch = ref('')
const warForm = ref(null)
const treatyForm = ref(null)
const timelineView = ref('ALL')
const timelineTypes = ref(['WAR', 'TREATY', 'EVENT'])

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''

const factionOptions = computed(() => factions.value.map(f => ({ id: f.id, name: f.name })))
const allianceOptions = computed(() => alliances.value.map(a => ({ id: a.id, name: a.name })))
const filteredWars = computed(() => {
  const q = warSearch.value.trim().toLowerCase()
  if (!q) return wars.value
  return wars.value.filter(w => (w.name || '').toLowerCase().includes(q) || (w.code || '').toLowerCase().includes(q))
})
const filteredTreaties = computed(() => {
  const q = treatySearch.value.trim().toLowerCase()
  if (!q) return treaties.value
  return treaties.value.filter(t => (t.name || '').toLowerCase().includes(q) || (t.code || '').toLowerCase().includes(q))
})

function treatyDate(row, prefix) {
  if (prefix === 'sign') return formatCalendarDate(row.signCalendarName, row.signCalendarYear, row.signCalendarMonth, row.signCalendarDay)
  return formatCalendarDate(row.breakCalendarName, row.breakCalendarYear, row.breakCalendarMonth, row.breakCalendarDay)
}

function sortedEvents(events) {
  return [...(events || [])].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
}

async function load() {
  loading.value = true
  try {
    const [w, t, e, f, a, c] = await Promise.all([listWars(), listTreaties(), listEvents(), listFactions(), listAlliances(), listCalendars()])
    wars.value = w; treaties.value = t; events.value = e; factions.value = f; alliances.value = a; calendars.value = c
  } catch (e) {
    ElMessage.error(`加载失败：${e.message || e}`)
  } finally {
    loading.value = false
  }
}

function selectWar(row) { warForm.value = clone(row); warAuto.reset() }
function selectTreaty(row) { treatyForm.value = clone(row); treatyAuto.reset() }
function clone(value) { return JSON.parse(JSON.stringify(value || {})) }
function resetWar() {
  const row = wars.value.find(w => Number(w.id) === Number(warForm.value?.id))
  if (row) warForm.value = clone(row)
  warAuto.reset()
}
function resetTreaty() {
  const row = treaties.value.find(t => Number(t.id) === Number(treatyForm.value?.id))
  if (row) treatyForm.value = clone(row)
  treatyAuto.reset()
}

function toWarPayload(value) {
  const payload = clone(value)
  delete payload.startYear; delete payload.endYear
  for (const p of payload.parties || []) { delete p.partyName; delete p.joinAbsoluteYear; delete p.exitAbsoluteYear }
  for (const e of payload.events || []) { delete e.absoluteYear; delete e.calendarName; delete e.factionName }
  return payload
}
function toTreatyPayload(value) {
  const payload = clone(value)
  for (const p of payload.parties || []) delete p.partyName
  return payload
}

const warAuto = createAutoSaver({
  label: '战争',
  read: () => warForm.value,
  validate: (v) => (!v.name || !String(v.name).trim()) ? '战争名称不能为空' : (!v.code || !String(v.code).trim()) ? '战争代号不能为空' : true,
  build: toWarPayload,
  save: (payload) => apiUpdateWar(payload.id, payload),
  onSaved: (saved) => { const i = wars.value.findIndex(w => Number(w.id) === Number(saved.id)); if (i >= 0) wars.value.splice(i, 1, saved) },
  restore: (snapshot) => { if (snapshot?.id != null) warForm.value = clone(snapshot) }
})
const treatyAuto = createAutoSaver({
  label: '合约',
  read: () => treatyForm.value,
  validate: (v) => (!v.name || !String(v.name).trim()) ? '合约名称不能为空' : (!v.code || !String(v.code).trim()) ? '合约代号不能为空' : true,
  build: toTreatyPayload,
  save: (payload) => apiUpdateTreaty(payload.id, payload),
  onSaved: (saved) => { const i = treaties.value.findIndex(t => Number(t.id) === Number(saved.id)); if (i >= 0) treaties.value.splice(i, 1, saved) },
  restore: (snapshot) => { if (snapshot?.id != null) treatyForm.value = clone(snapshot) }
})

async function createWar() {
  creating.value = true
  try {
    const created = await apiCreateWar({ name: '新战争', code: `WAR_${Date.now()}`, background: '', result: '', impact: '', color: '#e5484d', enabled: true, sortOrder: (wars.value.length + 1) * 10, parties: [], events: [] })
    await load()
    const row = wars.value.find(w => Number(w.id) === Number(created.id))
    if (row) selectWar(row)
    ElMessage.success('战争已创建')
  } catch (e) { ElMessage.error(`创建失败：${e.message || e}`) } finally { creating.value = false }
}
async function createTreaty() {
  creating.value = true
  try {
    const created = await apiCreateTreaty({ name: '新合约', code: `TREATY_${Date.now()}`, content: '', color: '#3b82f6', enabled: true, sortOrder: (treaties.value.length + 1) * 10, parties: [] })
    await load()
    const row = treaties.value.find(t => Number(t.id) === Number(created.id))
    if (row) selectTreaty(row)
    ElMessage.success('合约已创建')
  } catch (e) { ElMessage.error(`创建失败：${e.message || e}`) } finally { creating.value = false }
}

async function handleDeleteWar(row) {
  try { await ElMessageBox.confirm(`确定删除战争「${row.name}」吗？`, '删除确认', { type: 'warning' }) } catch { return }
  try { await apiDeleteWar(row.id); if (Number(warForm.value?.id) === Number(row.id)) warForm.value = null; await load(); ElMessage.success('已删除') }
  catch (e) { ElMessage.error(`删除失败：${e.message || e}`) }
}
async function handleDeleteTreaty(row) {
  try { await ElMessageBox.confirm(`确定删除合约「${row.name}」吗？`, '删除确认', { type: 'warning' }) } catch { return }
  try { await apiDeleteTreaty(row.id); if (Number(treatyForm.value?.id) === Number(row.id)) treatyForm.value = null; await load(); ElMessage.success('已删除') }
  catch (e) { ElMessage.error(`删除失败：${e.message || e}`) }
}

function onPartyTypeChange(party) { party.partyId = null }

// JOIN/EXIT 事件：切换类型时清理关联阵营；切到该类且已有阵营时重生成标题
function onEventTypeChange(event) {
  if (event.eventType === 'JOIN' || event.eventType === 'EXIT') {
    if (event.factionId) event.title = eventFactionTitle(event)
  } else {
    event.factionId = null
  }
  warAuto.commit()
}

// 选中阵营后自动生成「XX加入战争 / XX退出战争」标题
function onEventFactionChange(event, factionId) {
  event.factionId = factionId ?? null
  if (event.factionId) event.title = eventFactionTitle(event)
  warAuto.commit()
}

function eventFactionTitle(event) {
  const faction = factions.value.find(f => Number(f.id) === Number(event.factionId))
  const name = faction?.name || ''
  if (!name) return event.title
  return event.eventType === 'JOIN' ? `${name}加入战争` : `${name}退出战争`
}
function addWarParty() { warForm.value.parties.push({ partyType: 'FACTION', partyId: null, side: '' }) }
function removeWarParty(i) { warForm.value.parties.splice(i, 1); warAuto.commit() }
function addWarEvent() { warForm.value.events.push({ eventType: 'OTHER', title: '', description: '', calendarId: null, calendarYear: null, calendarMonth: null, calendarDay: null, factionId: null }) }
function removeWarEvent(event) { warForm.value.events = warForm.value.events.filter(e => e !== event); warAuto.commit() }
function addTreatyParty() { treatyForm.value.parties.push({ partyType: 'FACTION', partyId: null, role: '' }) }
function removeTreatyParty(i) { treatyForm.value.parties.splice(i, 1); treatyAuto.commit() }

onMounted(load)
</script>

<style scoped>
.war-shell { overflow: hidden; }
.war-tabs { height: 52px; flex-shrink: 0; display: flex; align-items: stretch; gap: 4px; padding: 0 20px; border-bottom: 1px solid var(--border); background: rgba(22,26,46,0.6); }
.war-tab { appearance: none; border: none; background: transparent; color: var(--muted); padding: 0 22px; font-size: 14px; letter-spacing: 1px; cursor: pointer; position: relative; }
.war-tab:hover { color: var(--text); }
.war-tab.active { color: var(--gold); font-weight: 600; }
.war-tab.active::after { content: ''; position: absolute; left: 18px; right: 18px; bottom: 0; height: 2px; border-radius: 2px; background: var(--gold); }
.tab-meta { margin-left: auto; align-self: center; color: var(--muted); font-size: 12px; }
.war-body { flex: 1; min-height: 0; display: flex; }
.war-sidebar { width: 320px; }
.war-list-item { gap: 10px; }
.war-list-item .item-main { flex: 1; min-width: 0; }
.calendar-dot { width: 12px; height: 12px; border-radius: 50%; flex-shrink: 0; box-shadow: 0 0 10px currentColor; }
.war-disabled { font-size: 11px; color: var(--muted); border: 1px solid var(--border); border-radius: 8px; padding: 0 6px; margin-left: 6px; }
.field-hint { color: var(--muted); font-size: 12px; margin-top: 4px; }
.party-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.event-editor-list { display: flex; flex-direction: column; gap: 10px; }
.event-editor { border: 1px solid var(--border); border-radius: 8px; padding: 10px; background: rgba(29,34,57,0.4); }
.event-editor-head { display: flex; gap: 8px; align-items: center; margin-bottom: 8px; }
.event-editor-body { display: flex; flex-direction: column; gap: 8px; }
.date-block { padding: 12px 0; border-bottom: 1px dashed var(--border); }
.date-block-title { color: var(--gold); font-size: 13px; margin-bottom: 8px; }
.date-block-title small { color: var(--muted); font-size: 11px; margin-left: 8px; }
.global-timeline { flex: 1; overflow-y: auto; padding: 20px 24px 40px; }
.timeline-toolbar { display: flex; flex-wrap: wrap; gap: 24px; padding: 14px 18px; border: 1px solid var(--border); border-radius: 10px; background: var(--panel); margin-bottom: 18px; }
.toolbar-block { display: flex; align-items: center; gap: 10px; }
.toolbar-block.grow { flex: 1; min-width: 260px; }
.toolbar-label { color: var(--muted); font-size: 13px; }
.toolbar-hint { color: var(--muted); font-size: 12px; line-height: 1.5; }
</style>
