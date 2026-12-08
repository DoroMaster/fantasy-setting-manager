<template>
  <div class="calendar-date-fields">
    <div class="date-field">
      <span class="date-label">{{ prefix }}历法</span>
      <el-select :model-value="calendarId" size="small" clearable placeholder="选择历法" style="width: 168px" @update:model-value="setCalendarId">
        <el-option v-for="c in calendars" :key="c.id" :label="`${c.name}（${c.epochName || '元年'}）`" :value="c.id" />
      </el-select>
    </div>
    <div class="date-field">
      <span class="date-label">年份</span>
      <el-input-number :model-value="year" :controls="false" size="small" placeholder="可为负"
        style="width: 100px" @update:model-value="setYear" />
    </div>
    <div class="date-field">
      <span class="date-label">月</span>
      <el-input-number :model-value="month" :min="1" :max="120" :controls="false" size="small"
        style="width: 70px" @update:model-value="setMonth" />
    </div>
    <div class="date-field">
      <span class="date-label">日</span>
      <el-input-number :model-value="day" :min="1" :max="120" :controls="false" size="small"
        style="width: 70px" @update:model-value="setDay" />
    </div>
    <div v-if="absoluteYear != null" class="date-preview">= 绝对年份 <strong>{{ absoluteYearLabel(absoluteYear) }}</strong></div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { listCalendars } from '../api/calendar'
import { absoluteYearLabel } from '../utils/war'

const props = defineProps({
  prefix: { type: String, default: '' },
  calendarId: { type: [Number, String], default: null },
  year: { type: [Number, String], default: null },
  month: { type: [Number, String], default: null },
  day: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:calendarId', 'update:year', 'update:month', 'update:day', 'change'])

const calendars = ref([])
onMounted(async () => { try { calendars.value = await listCalendars() } catch { calendars.value = [] } })

const absoluteYear = computed(() => {
  if (props.calendarId == null || props.year == null) return null
  const cal = calendars.value.find(c => Number(c.id) === Number(props.calendarId))
  if (!cal) return null
  return (Number(cal.epochOffset) || 0) + Number(props.year) - 1
})

function setCalendarId(v) { emit('update:calendarId', v); emit('change') }
function setYear(v) { emit('update:year', v); emit('change') }
function setMonth(v) { emit('update:month', v); emit('change') }
function setDay(v) { emit('update:day', v); emit('change') }
</script>

<style scoped>
.calendar-date-fields { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.date-field { display: flex; align-items: center; gap: 6px; }
.date-label { color: var(--muted); font-size: 12px; white-space: nowrap; }
.date-preview { color: var(--muted); font-size: 12px; }
.date-preview strong { color: var(--gold); }
</style>
