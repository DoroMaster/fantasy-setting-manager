<template>
  <div class="eef-field">
    <div v-if="selectedRows.length" class="eef-cards">
      <div v-for="row in selectedRows" :key="row.id" class="eef-card"
           :class="{ invalid: row.unavailableReason }" :style="{ '--eef-color': row.color || '#d8b45a' }">
        <span class="eef-dot"></span>
        <div class="eef-card-body">
          <div class="eef-card-title">
            <strong>{{ row.name }}</strong>
            <span v-if="row.unavailableReason" class="eef-badge warn">{{ row.unavailableReason }}</span>
            <span v-else class="eef-badge">{{ enhancementTypeName(row.enhancementType) }}</span>
          </div>
          <div class="eef-card-desc">{{ row.description || '暂无说明' }}</div>
          <div class="eef-card-scope">适用：{{ enhancementAllowedCategories(row).join('、') || '未配置' }}</div>
        </div>
        <el-button class="eef-remove" link type="danger" :icon="Close" @click="remove(row.id)" />
      </div>
    </div>
    <el-button size="small" plain :icon="Plus" @click="openPicker">
      {{ selectedRows.length ? (multiple ? '调整次要强化' : '更换主要强化') : placeholder }}
    </el-button>

    <el-dialog v-model="pickerOpen" :title="dialogTitle" width="min(620px, 92vw)" append-to-body>
      <div class="eef-picker-head">
        <el-input v-model="search" size="small" clearable placeholder="搜索强化名称或说明" :prefix-icon="Search" />
        <span class="eef-picker-count">{{ multiple ? '可多选' : '仅可选一项' }} · {{ selectableRows.length }} 项可用</span>
      </div>
      <div class="eef-picker-list">
        <button
          v-for="row in selectableRows"
          :key="row.id"
          type="button"
          class="eef-pick-item"
          :class="{ selected: draft.includes(Number(row.id)) }"
          :style="{ '--eef-color': row.color || '#d8b45a' }"
          @click="toggle(row.id)"
        >
          <span class="eef-pick-mark">{{ draft.includes(Number(row.id)) ? '✓' : '' }}</span>
          <span class="eef-pick-body">
            <strong>{{ row.name }}</strong>
            <small>{{ row.description || '暂无说明' }}</small>
            <em>适用：{{ enhancementAllowedCategories(row).join('、') }}</em>
          </span>
        </button>
        <el-empty v-if="!selectableRows.length" description="当前装备类别下没有已解锁的可用强化" :image-size="50" />
      </div>
      <template #footer>
        <el-button @click="pickerOpen = false">取消</el-button>
        <el-button type="primary" @click="confirm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { Close, Plus, Search } from '@element-plus/icons-vue'
import { enhancementAllowedCategories, enhancementTypeName, isEnhancementApplicable } from '../utils/units'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  enhancements: { type: Array, default: () => [] },
  type: { type: String, default: 'SECONDARY' },
  category: { type: String, default: '' },
  availableIds: { type: Array, default: null },
  multiple: { type: Boolean, default: true },
  placeholder: { type: String, default: '点击选择强化' },
  dialogTitle: { type: String, default: '选择装备强化' }
})
const emit = defineEmits(['update:modelValue', 'change'])

const pickerOpen = ref(false)
const search = ref('')
const draft = ref([])

const selectedIds = computed(() => (props.modelValue || []).map(Number).filter((id) => Number.isFinite(id)))
const byId = computed(() => Object.fromEntries((props.enhancements || []).map((e) => [Number(e.id), e])))

function isUnlocked(row) {
  return !props.availableIds || props.availableIds.map(Number).includes(Number(row.id))
}

function canSelect(row) {
  return row.enhancementType === props.type
    && isEnhancementApplicable(row, props.category)
    && isUnlocked(row)
}

const selectableRows = computed(() => {
  const q = search.value.trim().toLowerCase()
  return (props.enhancements || [])
    .filter(canSelect)
    .filter((row) => !q || (row.name || '').toLowerCase().includes(q)
      || (row.description || '').toLowerCase().includes(q))
})

const selectedRows = computed(() => selectedIds.value.map((id) => {
  const row = byId.value[id]
  if (!row) return null
  let unavailableReason = ''
  if (row.enhancementType !== props.type) unavailableReason = '类型不符'
  else if (!isEnhancementApplicable(row, props.category)) unavailableReason = '类别不符'
  else if (!isUnlocked(row)) unavailableReason = '尚未解锁'
  return { ...row, unavailableReason }
}).filter(Boolean))

function openPicker() {
  search.value = ''
  const usable = selectedIds.value.filter((id) => byId.value[id] && canSelect(byId.value[id]))
  draft.value = props.multiple ? usable : usable.slice(0, 1)
  pickerOpen.value = true
}

function toggle(id) {
  const value = Number(id)
  if (!props.multiple) {
    draft.value = draft.value[0] === value ? [] : [value]
    return
  }
  draft.value = draft.value.includes(value)
    ? draft.value.filter((item) => item !== value)
    : [...draft.value, value]
}

function confirm() {
  const invalidIds = selectedIds.value.filter((id) => !byId.value[id] || !canSelect(byId.value[id]))
  const next = [...new Set([...invalidIds, ...draft.value])]
  emit('update:modelValue', next)
  emit('change', next)
  pickerOpen.value = false
}

function remove(id) {
  const next = selectedIds.value.filter((item) => item !== Number(id))
  emit('update:modelValue', next)
  emit('change', next)
}
</script>

<style scoped>
.eef-field { display: flex; flex-direction: column; align-items: flex-start; gap: 8px; width: 100%; }
.eef-cards { display: flex; flex-wrap: wrap; gap: 8px; width: 100%; }
.eef-card {
  position: relative; display: flex; gap: 8px; min-width: 220px; max-width: 360px; flex: 1 1 240px;
  padding: 8px 28px 8px 10px; border: 1px solid var(--border); border-radius: 8px;
  background: rgba(29, 34, 57, 0.55);
}
.eef-card.invalid { border-color: #f59e0b; }
.eef-dot { flex: 0 0 auto; width: 9px; height: 9px; margin-top: 4px; border-radius: 50%; background: var(--eef-color); box-shadow: 0 0 6px var(--eef-color); }
.eef-card-body { flex: 1; min-width: 0; }
.eef-card-title { display: flex; align-items: center; gap: 6px; font-size: 13px; }
.eef-card-desc, .eef-card-scope { font-size: 11px; line-height: 1.5; color: var(--muted); margin-top: 2px; }
.eef-badge { font-size: 10px; color: var(--eef-color); border: 1px solid var(--eef-color); border-radius: 6px; padding: 0 4px; }
.eef-badge.warn { color: #f59e0b; border-color: #f59e0b; }
.eef-remove { position: absolute; top: 2px; right: 2px; }
.eef-picker-head { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.eef-picker-count { font-size: 11px; color: var(--muted); white-space: nowrap; }
.eef-picker-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 8px; max-height: 420px; overflow-y: auto; }
.eef-pick-item {
  display: flex; gap: 8px; text-align: left; padding: 9px 10px; cursor: pointer;
  border: 1px solid var(--border); border-radius: 8px; background: rgba(29, 34, 57, 0.5); color: inherit;
}
.eef-pick-item:hover { border-color: var(--eef-color); }
.eef-pick-item.selected { border-color: var(--eef-color); box-shadow: 0 0 0 1px var(--eef-color) inset; }
.eef-pick-mark { flex: 0 0 16px; color: var(--eef-color); font-weight: 700; }
.eef-pick-body { display: flex; flex-direction: column; min-width: 0; }
.eef-pick-body strong { font-size: 13px; }
.eef-pick-body small, .eef-pick-body em { font-size: 11px; color: var(--muted); font-style: normal; line-height: 1.5; }
</style>
