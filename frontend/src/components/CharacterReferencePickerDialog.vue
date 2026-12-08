<template>
  <el-dialog
    :model-value="open"
    :title="title"
    width="min(900px, 94vw)"
    top="6vh"
    class="polity-picker-dialog character-ref-picker"
    @update:model-value="close"
  >
    <div class="utp-toolbar">
      <el-input v-model="keyword" clearable :prefix-icon="Search" placeholder="搜索名称或说明" size="small" />
      <span class="utp-meta">共 {{ items.length }} 项 · 已选 {{ draft.length }} 项<span v-if="max > 0"> · 上限 {{ max }} 项</span></span>
    </div>

    <div class="utp-hint">
      {{ multiple ? '单击切换选中，右侧点击已选项目可移除' : (clearable ? '单击选择，再次点击当前项可取消' : '单击选择一项') }}
      <span v-if="hint" class="utp-hint-extra">{{ hint }}</span>
    </div>

    <div class="utp-main">
      <div class="utp-list">
        <div
          v-for="item in filtered"
          :key="item.id"
          class="utp-row"
          :class="{ active: isSelected(item.id), disabled: isDisabled(item.id) }"
          :style="{ '--chip-color': item.color || '#d8b45a' }"
          @click="select(item.id)"
        >
          <span class="utp-check" :class="{ on: isSelected(item.id) }">
            <el-icon v-if="isSelected(item.id)"><Check /></el-icon>
          </span>
          <span class="utp-dot"></span>
          <div class="utp-info">
            <div class="utp-name">{{ item.name }}</div>
            <div class="utp-desc">{{ item.subtitle || item.description || '暂无说明' }}</div>
          </div>
          <span v-if="isDisabled(item.id)" class="utp-disabled-mark">{{ atLimit ? '已达上限' : '互斥' }}</span>
        </div>
        <el-empty v-if="!filtered.length" :description="keyword ? '没有匹配的选项' : '暂无可选项'" />
      </div>

      <div class="utp-side">
        <div class="utp-block">
          <div class="utp-block-title">本次选择 <span class="utp-count">{{ draft.length }}</span></div>
          <div v-if="selectedItems.length" class="utp-chips">
            <span
              v-for="item in selectedItems"
              :key="item.id"
              class="utp-chip removable"
              :style="{ '--chip-color': item.color || '#d8b45a' }"
              title="点击移除"
              @click="remove(item.id)"
            ><i></i>{{ item.name }}<span class="utc-x">×</span></span>
          </div>
          <span v-else class="utp-side-empty">{{ multiple ? '从左侧点选项目' : '从左侧选择一项' }}</span>
        </div>
        <div v-if="!clearable" class="utp-block">
          <div class="utp-block-title">选择规则</div>
          <div class="utp-rule">此项必选且唯一，需保留一项后才能确定。</div>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="picker-footer">
        <span class="picker-tip">
          {{ multiple ? '单击切换选中 · 右侧点击已选项目可移除' : (clearable ? '可单击当前项取消选择' : '必选且唯一') }}
        </span>
        <el-button v-if="clearable" :disabled="!draft.length" @click="clear">清空</el-button>
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :disabled="!multiple && !clearable && !draft.length" @click="confirm">
          确定（{{ draft.length }}）
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Check, Search } from '@element-plus/icons-vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '选择' },
  items: { type: Array, default: () => [] },
  multiple: { type: Boolean, default: false },
  clearable: { type: Boolean, default: false },
  selected: { type: [Array, Number, String], default: () => [] },
  disabledIds: { type: Array, default: () => [] },
  max: { type: Number, default: 0 },
  hint: { type: String, default: '' }
})

const emit = defineEmits(['update:open', 'save'])

const keyword = ref('')
const draft = ref([])

watch(() => props.open, (open) => {
  if (!open) return
  keyword.value = ''
  const ids = props.multiple
    ? (Array.isArray(props.selected) ? props.selected : [])
    : (props.selected == null || props.selected === '' ? [] : [props.selected])
  draft.value = ids.map(Number).filter((id) => Number.isFinite(id) && id > 0)
}, { immediate: true })

const filtered = computed(() => {
  const q = keyword.value.trim().toLowerCase()
  if (!q) return props.items
  return props.items.filter((item) =>
    [item.name, item.subtitle, item.description]
      .some((value) => String(value || '').toLowerCase().includes(q)))
})

const selectedItems = computed(() => {
  const ids = new Set(draft.value.map(Number))
  return props.items.filter((item) => ids.has(Number(item.id)))
})

const atLimit = computed(() => props.max > 0 && draft.value.length >= props.max)

const disabledSet = computed(() => {
  const ids = new Set((props.disabledIds || []).map(Number))
  const selected = draft.value.map(Number)
  selected.forEach((id) => {
    const item = props.items.find((entry) => Number(entry.id) === id)
    ;(item?.conflictIds || []).forEach((conflict) => ids.add(Number(conflict)))
  })
  // 达到上限后禁用所有未选项；已选项自身始终可点，便于移除
  props.items.forEach((item) => {
    if (atLimit.value && !selected.includes(Number(item.id))) ids.add(Number(item.id))
  })
  selected.forEach((id) => ids.delete(id))
  return ids
})

function isSelected(id) {
  return draft.value.map(Number).includes(Number(id))
}

function isDisabled(id) {
  return disabledSet.value.has(Number(id)) && !isSelected(id)
}

function select(id) {
  if (!isDisabled(id)) toggle(id)
}

function toggle(id) {
  const value = Number(id)
  if (isDisabled(value)) return
  if (props.multiple) {
    draft.value = isSelected(value)
      ? draft.value.filter((item) => Number(item) !== value)
      : [...draft.value, value]
    return
  }
  // 单选：再次点击可取消（仅允许清空时）
  draft.value = isSelected(value) && props.clearable ? [] : [value]
}

function remove(id) {
  draft.value = draft.value.filter((item) => Number(item) !== Number(id))
}

function clear() {
  draft.value = []
}

function close() {
  emit('update:open', false)
}

function confirm() {
  emit('save', props.multiple ? [...draft.value] : (draft.value[0] ?? null))
  emit('update:open', false)
}
</script>

<style scoped>
.utp-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 0 12px;
}

.utp-toolbar .el-input {
  flex: 1;
}

.utp-meta {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--muted);
}

.utp-hint {
  font-size: 12px;
  color: var(--muted);
  line-height: 1.5;
  padding: 0 0 10px;
}

.utp-hint-extra {
  display: block;
  color: var(--gold);
}

.utp-main {
  display: flex;
  gap: 12px;
  height: 52vh;
  min-height: 340px;
}

.utp-list {
  flex: 1;
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.5);
  overflow-y: auto;
  padding: 6px;
}

.utp-row {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 9px 10px;
  margin-bottom: 4px;
  border: 1px solid transparent;
  border-radius: 8px;
  cursor: pointer;
  transition: 0.15s;
}

.utp-row:hover {
  background: rgba(255, 255, 255, 0.04);
}

.utp-row.active {
  border-color: rgba(216, 180, 90, 0.45);
  background: rgba(216, 180, 90, 0.08);
}

.utp-row.disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.utp-row.disabled:hover {
  background: transparent;
}

.utp-disabled-mark {
  flex-shrink: 0;
  margin-top: 2px;
  padding: 1px 6px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 10px;
  line-height: 15px;
  color: var(--muted);
}

.utp-check {
  flex-shrink: 0;
  width: 16px;
  height: 16px;
  margin-top: 2px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--border);
  border-radius: 4px;
  color: #0d0f1c;
  font-size: 11px;
}

.utp-check.on {
  background: var(--gold);
  border-color: var(--gold);
}

.utp-dot {
  flex-shrink: 0;
  width: 9px;
  height: 9px;
  margin-top: 5px;
  border-radius: 50%;
  background: var(--chip-color, var(--gold));
  box-shadow: 0 0 7px var(--chip-color, var(--gold));
}

.utp-info {
  flex: 1;
  min-width: 0;
}

.utp-name {
  font-size: 13px;
  color: var(--text);
  line-height: 18px;
}

.utp-desc {
  font-size: 11px;
  color: var(--muted);
  line-height: 16px;
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.utp-side {
  width: 280px;
  flex-shrink: 0;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(22, 26, 46, 0.6);
  padding: 12px;
  overflow-y: auto;
}

.utp-block + .utp-block {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--border);
}

.utp-block-title {
  font-size: 12px;
  color: var(--muted);
  margin-bottom: 8px;
}

.utp-count {
  margin-left: 4px;
  padding: 0 6px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.08);
}

.utp-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.utp-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;
  border: 1px solid var(--chip-color, var(--gold));
  color: var(--chip-color, var(--gold));
  background: rgba(255, 255, 255, 0.05);
}

.utp-chip i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--chip-color, var(--gold));
  box-shadow: 0 0 6px var(--chip-color, var(--gold));
}

.utp-chip.removable {
  cursor: pointer;
}

.utp-chip.removable:hover {
  background: rgba(255, 255, 255, 0.12);
}

.utc-x {
  font-size: 13px;
  line-height: 12px;
  opacity: 0.8;
}

.utp-side-empty,
.utp-rule {
  font-size: 12px;
  color: var(--muted);
  line-height: 1.5;
}

.picker-footer {
  display: flex;
  align-items: center;
  gap: 8px;
}

.picker-tip {
  margin-right: auto;
  font-size: 11px;
  color: var(--muted);
}

@media (max-width: 760px) {
  .utp-main {
    flex-direction: column;
    height: auto;
  }
  .utp-list {
    height: 46vh;
  }
  .utp-side {
    width: 100%;
    max-height: 30vh;
  }
}
</style>
