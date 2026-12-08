<template>
  <el-dialog v-model="visible" title="为角色添加事件" width="520px" :close-on-click-modal="false" destroy-on-close>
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
        <div class="participant-line">
          <span class="participant-badge">角色</span>
          <span class="participant-name">{{ characterName }}</span>
          <el-input v-model="draft.role" placeholder="在事件中的身份，如 发起者" style="width: 190px" />
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button size="small" @click="visible = false">取消</el-button>
      <el-button type="primary" size="small" :loading="saving" @click="submit">添加</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createEvent } from '../api/event'
import { listCalendars } from '../api/calendar'
import CalendarDateFields from './CalendarDateFields.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  characterId: { type: [Number, String], default: null },
  characterName: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue', 'created'])

const visible = ref(false)
const saving = ref(false)
const calendars = ref([])
const draft = ref(emptyDraft())

function emptyDraft() {
  return {
    name: '', code: '', description: '', color: '#a78bfa',
    calendarId: null, calendarYear: null, calendarMonth: null, calendarDay: null, role: ''
  }
}

watch(() => props.modelValue, (v) => {
  visible.value = v
  if (v) { draft.value = emptyDraft(); loadCalendars() }
})
watch(visible, (v) => { if (!v) emit('update:modelValue', false) })

async function loadCalendars() {
  try { calendars.value = await listCalendars() } catch { /* 忽略，日期可留空 */ }
}

async function submit() {
  const name = String(draft.value.name || '').trim()
  if (!name) { ElMessage.warning('请填写事件名称'); return }
  if (props.characterId == null) { ElMessage.warning('请先保存角色'); return }
  let code = String(draft.value.code || '').trim()
  if (!code) code = `EVT_CHAR_${props.characterId}_${Date.now()}`
  saving.value = true
  try {
    const created = await createEvent({
      name,
      code,
      description: draft.value.description || '',
      color: draft.value.color || '#a78bfa',
      enabled: true,
      calendarId: draft.value.calendarId,
      calendarYear: draft.value.calendarYear,
      calendarMonth: draft.value.calendarMonth,
      calendarDay: draft.value.calendarDay,
      parties: [{
        partyType: 'CHARACTER',
        partyId: Number(props.characterId),
        role: draft.value.role || ''
      }]
    })
    ElMessage.success('事件已添加')
    visible.value = false
    emit('created', created)
  } catch (error) {
    ElMessage.error(`添加失败：${error.message || error}`)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.participant-line { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.participant-badge {
  font-size: 11px; padding: 1px 7px; border-radius: 8px;
  color: var(--gold); border: 1px solid var(--gold);
}
.participant-name { font-size: 12px; color: var(--text); }
</style>
