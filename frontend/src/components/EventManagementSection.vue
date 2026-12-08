<template>
  <div class="event-management" v-loading="loading">
    <aside class="event-sidebar">
      <div class="panel-head">
        <h2>事件</h2>
        <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value" @click="creator.create()">新建</el-button>
      </div>
      <div class="list-search">
        <el-input v-model="search" placeholder="搜索事件名称或代号" clearable size="small" :prefix-icon="Search" />
      </div>
      <div class="event-list">
        <button v-for="row in filtered" :key="row.id" class="event-list-item"
          :class="{ active: Number(form?.id) === Number(row.id) }" @click="select(row)">
          <span class="event-dot" :style="{ background: row.color || '#a78bfa' }" />
          <span class="item-main">
            <strong>{{ row.name }}</strong>
            <small>{{ row.code }}<span v-if="row.absoluteYear != null"> · {{ absoluteYearLabel(row.absoluteYear) }}</span></small>
          </span>
          <el-button link type="danger" size="small" :icon="Delete" @click.stop="remove(row)" />
        </button>
        <div v-if="!filtered.length" class="list-empty">暂无事件</div>
      </div>
    </aside>

    <section class="event-editor">
      <template v-if="form">
        <div class="editor-head">
          <div>
            <h2>{{ form.name || '未命名事件' }}</h2>
            <small>事件代号 {{ form.code }} · 修改后自动保存</small>
          </div>
          <span class="save-status">{{ autosaveText(auto.status.value) }}</span>
        </div>

        <div class="editor-body">
          <div class="form-grid">
            <label class="field">
              <span>名称</span>
              <el-input v-model="form.name" size="small" placeholder="事件名称" @blur="auto.commit()" />
            </label>
            <label class="field">
              <span>代号</span>
              <el-input v-model="form.code" size="small" placeholder="全局唯一" @blur="auto.commit()" />
            </label>
            <label class="field">
              <span>标识色</span>
              <el-color-picker v-model="form.color" size="small" @change="auto.commit()" />
            </label>
            <label class="field">
              <span>显示顺序</span>
              <el-input-number v-model="form.sortOrder" :controls="false" size="small" @change="auto.commit()" />
            </label>
            <label class="field inline">
              <span>启用</span>
              <el-switch v-model="form.enabled" size="small" @change="auto.commit()" />
            </label>
          </div>

          <div class="date-block">
            <div class="date-block-title">发生时间<small>时间点关联历法，按绝对年份统一排序</small></div>
            <CalendarDateFields v-model:calendar-id="form.calendarId" v-model:year="form.calendarYear"
              v-model:month="form.calendarMonth" v-model:day="form.calendarDay" @change="auto.commit()" />
          </div>

          <label class="field description-field">
            <span>事件说明</span>
            <el-input v-model="form.description" type="textarea" :rows="3" size="small"
              placeholder="说明这一事件本身的由来与经过" @blur="auto.commit()" />
          </label>

          <div class="party-section">
            <div class="party-head">
              <strong>参与者</strong>
              <el-button link type="primary" size="small" :icon="Plus" @click="addParty">添加参与者</el-button>
            </div>
            <div v-for="(party, i) in form.parties" :key="`ep-${i}`" class="party-row">
              <el-select v-model="party.partyType" size="small" style="width: 110px" @change="onPartyTypeChange(party)">
                <el-option v-for="t in PARTY_TYPES" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <el-select v-model="party.partyId" size="small" filterable style="width: 210px" placeholder="选择参与者"
                @change="auto.commit()">
                <el-option v-for="o in optionsFor(party.partyType)" :key="o.id" :label="o.name" :value="o.id" />
              </el-select>
              <el-input v-model="party.role" size="small" placeholder="角色 / 立场，如 发起者" style="width: 190px"
                @blur="auto.commit()" />
              <el-button link type="danger" :icon="Delete" @click="removeParty(i)" />
            </div>
            <div v-if="!form.parties?.length" class="field-hint">尚无参与者。</div>
          </div>
        </div>
      </template>
      <el-empty v-else description="从左侧选择事件，或点击「新建」" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Delete } from '@element-plus/icons-vue'
import {
  listEvents, createEvent as apiCreateEvent, updateEvent as apiUpdateEvent, deleteEvent as apiDeleteEvent
} from '../api/event'
import { listFactions } from '../api/faction'
import { listAlliances } from '../api/alliance'
import { listCharacters } from '../api/character'
import { listCalendars } from '../api/calendar'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { absoluteYearLabel } from '../utils/war'
import CalendarDateFields from './CalendarDateFields.vue'

const PARTY_TYPES = [
  { value: 'FACTION', label: '阵营' },
  { value: 'ALLIANCE', label: '联盟' },
  { value: 'CHARACTER', label: '角色' }
]

const loading = ref(false)
const rows = ref([])
const factions = ref([])
const alliances = ref([])
const characters = ref([])
const calendars = ref([])
const search = ref('')
const form = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const factionOptions = computed(() => factions.value.map(o => ({ id: o.id, name: o.name })))
const allianceOptions = computed(() => alliances.value.map(o => ({ id: o.id, name: o.name })))
const characterOptions = computed(() => characters.value.map(o => ({ id: o.id, name: o.name })))
const filtered = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return rows.value
  return rows.value.filter(r => (r.name || '').toLowerCase().includes(q) || (r.code || '').toLowerCase().includes(q))
})

function optionsFor(type) {
  if (type === 'ALLIANCE') return allianceOptions.value
  if (type === 'CHARACTER') return characterOptions.value
  return factionOptions.value
}
function clone(value) { return JSON.parse(JSON.stringify(value || {})) }

function toPayload(value) {
  const payload = clone(value)
  delete payload.absoluteYear
  delete payload.calendarName
  for (const party of payload.parties || []) delete party.partyName
  return payload
}

const auto = createAutoSaver({
  label: '事件',
  read: () => form.value,
  validate: (v) => (!v.name || !String(v.name).trim()) ? '事件名称不能为空'
    : (!v.code || !String(v.code).trim()) ? '事件代号不能为空' : true,
  build: toPayload,
  save: (payload) => apiUpdateEvent(payload.id, payload),
  onSaved: (saved) => {
    const i = rows.value.findIndex(r => Number(r.id) === Number(saved.id))
    if (i >= 0) rows.value.splice(i, 1, saved)
  },
  restore: (snapshot) => { if (snapshot?.id != null) form.value = clone(snapshot) }
})

const creator = createAutoCreator({
  label: '事件',
  create: () => apiCreateEvent({
    name: '新事件', code: `EVENT_${Date.now()}`, description: '', color: '#a78bfa',
    enabled: true, sortOrder: (rows.value.length + 1) * 10,
    calendarId: null, calendarYear: null, calendarMonth: null, calendarDay: null, parties: []
  }),
  onCreated: async (created) => {
    await load()
    const row = rows.value.find(r => Number(r.id) === Number(created.id))
    if (row) select(row)
  }
})

async function load() {
  loading.value = true
  try {
    const [e, f, a, ch, c] = await Promise.all([listEvents(), listFactions(), listAlliances(), listCharacters(), listCalendars()])
    rows.value = e
    factions.value = f
    alliances.value = a
    characters.value = ch
    calendars.value = c
  } catch (error) {
    ElMessage.error(`事件加载失败：${error.message || error}`)
  } finally {
    loading.value = false
  }
}

function select(row) { form.value = clone(row); auto.reset() }
function reset() {
  const row = rows.value.find(r => Number(r.id) === Number(form.value?.id))
  if (row) form.value = clone(row)
  auto.reset()
}
function addParty() {
  form.value.parties = form.value.parties || []
  form.value.parties.push({ partyType: 'FACTION', partyId: null, role: '' })
  auto.commit()
}
function removeParty(i) { form.value.parties.splice(i, 1); auto.commit() }
function onPartyTypeChange(party) { party.partyId = null; auto.commit() }

async function remove(row) {
  try { await ElMessageBox.confirm(`确定删除事件「${row.name}」吗？`, '删除确认', { type: 'warning' }) } catch { return }
  try {
    await apiDeleteEvent(row.id)
    if (Number(form.value?.id) === Number(row.id)) form.value = null
    await load()
    ElMessage.success('已删除')
  } catch (error) { ElMessage.error(`删除失败：${error.message || error}`) }
}

onMounted(load)
</script>

<style scoped>
.event-management { flex: 1; min-height: 0; display: flex; }
.event-sidebar { width: 320px; border-right: 1px solid var(--border); padding: 16px; display: flex; flex-direction: column; gap: 12px; }
.panel-head { display: flex; align-items: center; justify-content: space-between; }
.panel-head h2 { font-size: 16px; margin: 0; }
.event-list { flex: 1; min-height: 0; overflow-y: auto; display: flex; flex-direction: column; gap: 6px; }
.event-list-item { display: flex; align-items: center; gap: 10px; width: 100%; text-align: left; cursor: pointer; padding: 10px; border: 1px solid var(--border); border-radius: 8px; background: var(--panel); color: var(--text); }
.event-list-item.active { border-color: var(--gold); background: rgba(216, 180, 90, 0.08); }
.event-list-item .item-main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.event-list-item strong { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.event-list-item small { color: var(--muted); font-size: 11px; }
.event-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; box-shadow: 0 0 8px currentColor; }
.list-empty { color: var(--muted); font-size: 12px; text-align: center; padding: 24px 0; }
.event-editor { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.editor-head { display: flex; justify-content: space-between; align-items: center; padding: 16px 20px; border-bottom: 1px solid var(--border); }
.editor-head h2 { margin: 0 0 4px; font-size: 17px; }
.editor-head small { color: var(--muted); font-size: 11px; }
.save-status { color: var(--gold); font-size: 12px; }
.editor-body { flex: 1; overflow-y: auto; padding: 18px 20px 40px; display: flex; flex-direction: column; gap: 16px; }
.form-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 12px; }
.field { display: flex; flex-direction: column; gap: 5px; }
.field.inline { flex-direction: row; align-items: center; gap: 12px; }
.field > span { color: var(--muted); font-size: 12px; }
.date-block { padding: 12px 0; border-bottom: 1px dashed var(--border); }
.date-block-title { color: var(--gold); font-size: 13px; margin-bottom: 8px; }
.date-block-title small { color: var(--muted); font-size: 11px; margin-left: 8px; }
.field-hint { color: var(--muted); font-size: 12px; margin-top: 4px; }
.party-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.party-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
</style>
