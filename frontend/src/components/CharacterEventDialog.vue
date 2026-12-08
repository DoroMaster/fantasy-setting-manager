<template>
  <el-dialog v-model="visible" :title="isEdit ? '编辑事件' : '为角色添加事件'" width="640px"
    :close-on-click-modal="false" destroy-on-close>
    <el-form :model="draft" label-width="76px" size="small">
      <el-form-item label="事件名称" required>
        <el-input v-model="draft.name" placeholder="例如：阿尔文的远征" maxlength="60" />
      </el-form-item>
      <el-form-item label="代号" required>
        <el-input v-model="draft.code" placeholder="全局唯一，留空自动生成" />
      </el-form-item>
      <el-form-item label="发生时间">
        <CalendarDateFields v-model:calendar-id="draft.calendarId" v-model:year="draft.calendarYear"
          v-model:month="draft.calendarMonth" v-model:day="draft.calendarDay" />
      </el-form-item>
      <el-form-item label="标识色">
        <el-color-picker v-model="draft.color" />
      </el-form-item>
      <el-form-item label="事件说明">
        <el-input v-model="draft.description" type="textarea" :rows="3" maxlength="500"
          placeholder="说明这一事件本身的由来与经过" />
      </el-form-item>

      <el-form-item label="参与者">
        <div class="party-section">
          <div v-for="(party, i) in draft.parties" :key="`ce-p-${i}`" class="party-row">
            <el-select v-model="party.partyType" size="small" style="width: 100px" :disabled="isCurrent(party)"
              @change="onPartyTypeChange(party)">
              <el-option v-for="t in PARTY_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
            <el-select v-model="party.partyId" size="small" filterable style="width: 200px" placeholder="选择参与者"
              :disabled="isCurrent(party)">
              <el-option v-for="o in optionsFor(party.partyType)" :key="o.id" :label="o.name" :value="o.id" />
            </el-select>
            <el-input v-model="party.role" size="small" placeholder="身份 / 立场" style="width: 130px" />
            <el-button v-if="!isCurrent(party)" link type="danger" size="small" :icon="Delete"
              @click="removeParty(i)" />
            <span v-else class="fixed-hint">当前角色</span>
          </div>
          <el-button link type="primary" size="small" :icon="Plus" @click="addParty">添加参与者</el-button>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button size="small" @click="visible = false">取消</el-button>
      <el-button type="primary" size="small" :loading="saving" @click="submit">{{ isEdit ? '保存' : '添加' }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Delete, Plus } from '@element-plus/icons-vue'
import { createEvent, updateEvent } from '../api/event'
import { listFactions } from '../api/faction'
import { listAlliances } from '../api/alliance'
import { listCharacters } from '../api/character'
import { listCalendars } from '../api/calendar'
import CalendarDateFields from './CalendarDateFields.vue'

const PARTY_TYPES = [
  { value: 'FACTION', label: '阵营' },
  { value: 'ALLIANCE', label: '联盟' },
  { value: 'CHARACTER', label: '角色' }
]

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  characterId: { type: [Number, String], default: null },
  characterName: { type: String, default: '' },
  event: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = ref(false)
const saving = ref(false)
const factions = ref([])
const alliances = ref([])
const characters = ref([])
const calendars = ref([])
const draft = ref(emptyDraft())

const isEdit = computed(() => !!(props.event && props.event.id))
const factionOptions = computed(() => factions.value.map(o => ({ id: o.id, name: o.name })))
const allianceOptions = computed(() => alliances.value.map(o => ({ id: o.id, name: o.name })))
const characterOptions = computed(() => characters.value.map(o => ({ id: o.id, name: o.name })))

function emptyDraft() {
  return {
    id: null, name: '', code: '', description: '', color: '#a78bfa', enabled: true,
    calendarId: null, calendarYear: null, calendarMonth: null, calendarDay: null,
    parties: []
  }
}
function isCurrent(party) {
  return party.partyType === 'CHARACTER' && Number(party.partyId) === Number(props.characterId)
}
function optionsFor(type) {
  if (type === 'ALLIANCE') return allianceOptions.value
  if (type === 'CHARACTER') return characterOptions.value
  return factionOptions.value
}
function currentParty() {
  return { partyType: 'CHARACTER', partyId: Number(props.characterId), role: '', partyName: props.characterName }
}

watch(() => props.modelValue, (v) => {
  visible.value = v
  if (!v) return
  loadOptions()
  const d = emptyDraft()
  if (props.event && props.event.id) {
    Object.assign(d, JSON.parse(JSON.stringify(props.event)))
    d.parties = Array.isArray(d.parties) ? d.parties.map(p => ({ ...p })) : []
    if (!d.parties.some(isCurrent)) d.parties.unshift(currentParty())
  } else {
    d.parties.push(currentParty())
  }
  draft.value = d
})
watch(visible, (v) => { if (!v) emit('update:modelValue', false) })

async function loadOptions() {
  try {
    const [f, a, ch, c] = await Promise.all([listFactions(), listAlliances(), listCharacters(), listCalendars()])
    factions.value = f || []
    alliances.value = a || []
    characters.value = ch || []
    calendars.value = c || []
  } catch { /* 选项加载失败不阻断编辑 */ }
}

function addParty() {
  draft.value.parties.push({ partyType: 'FACTION', partyId: null, role: '' })
}
function removeParty(i) { draft.value.parties.splice(i, 1) }
function onPartyTypeChange(party) { party.partyId = null }

function buildPayload() {
  const src = draft.value
  const name = String(src.name || '').trim()
  if (!name) { ElMessage.warning('请填写事件名称'); return null }
  let code = String(src.code || '').trim()
  if (!code) code = `EVT_CHAR_${props.characterId}_${Date.now()}`
  const parties = (src.parties || [])
    .filter(p => p.partyId != null)
    .map(p => ({
      partyType: p.partyType,
      partyId: Number(p.partyId),
      role: p.role || '',
      ...(p.sortOrder != null ? { sortOrder: p.sortOrder } : {})
    }))
  return {
    name, code,
    description: src.description || '',
    color: src.color || '#a78bfa',
    enabled: src.enabled !== false,
    calendarId: src.calendarId,
    calendarYear: src.calendarYear,
    calendarMonth: src.calendarMonth,
    calendarDay: src.calendarDay,
    parties
  }
}

async function submit() {
  const payload = buildPayload()
  if (!payload) return
  saving.value = true
  try {
    if (isEdit.value) await updateEvent(draft.value.id, payload)
    else await createEvent(payload)
    ElMessage.success(isEdit.value ? '事件已保存' : '事件已添加')
    visible.value = false
    emit('saved')
  } catch (error) {
    ElMessage.error(`保存失败：${error.message || error}`)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.party-section { display: flex; flex-direction: column; gap: 8px; width: 100%; }
.party-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.fixed-hint { color: var(--muted); font-size: 11px; }
</style>
