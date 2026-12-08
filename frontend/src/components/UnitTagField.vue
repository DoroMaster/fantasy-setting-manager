<template>
  <div class="unit-tag-wrap">
    <div class="unit-tag-field" @click="openPicker">
      <template v-if="selectedTags.length || inheritedTags.length">
        <span
          v-for="tag in selectedTags"
          :key="tag.id"
          class="unit-tag-chip"
          :style="{ '--tag-color': tag.color || '#d8b45a' }"
        >
          <i class="utc-dot"></i>{{ tag.name }}
        </span>
        <span
          v-for="tag in inheritedTags"
          :key="'inherit-' + tag.id"
          class="unit-tag-chip inherited"
          :style="{ '--tag-color': tag.color || '#d8b45a' }"
          title="来自操典/图纸的固定继承标签，不可移除"
        >
          <i class="utc-dot"></i>{{ tag.name }}<span class="utc-inherit-mark">继承</span>
        </span>
      </template>
      <span v-else class="polity-field-placeholder">{{ placeholder || '点击选择单位标签' }}</span>
      <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
    </div>

    <el-dialog
      v-model="open"
      title="选择单位标签"
      width="min(900px, 94vw)"
      top="6vh"
      class="polity-picker-dialog unit-tag-picker-dialog"
    >
      <div class="utp-toolbar">
        <el-input v-model="search" clearable :prefix-icon="Search" placeholder="搜索标签名称或说明" size="small" />
        <span class="utp-meta">共 {{ sortedTags.length }} 个标签 · 已选 {{ draft.length }} 个</span>
      </div>

      <div v-if="hint" class="utp-hint">{{ hint }}</div>

      <div class="utp-main">
        <div class="utp-list">
          <div
            v-for="tag in filteredTags"
            :key="tag.id"
            class="utp-row"
            :class="{ active: draftIds.has(Number(tag.id)), inherited: inheritedSet.has(Number(tag.id)) }"
            @click="toggle(tag.id)"
          >
            <span class="utp-check" :class="{ on: draftIds.has(Number(tag.id)) || inheritedSet.has(Number(tag.id)) }">
              <el-icon v-if="draftIds.has(Number(tag.id)) || inheritedSet.has(Number(tag.id))"><Check /></el-icon>
            </span>
            <span class="utp-dot" :style="{ background: tag.color || '#d8b45a', boxShadow: `0 0 7px ${tag.color || '#d8b45a'}` }"></span>
            <div class="utp-info">
              <div class="utp-name">{{ tag.name }}</div>
              <div class="utp-desc">{{ tag.description || '暂无说明' }}</div>
            </div>
            <span v-if="inheritedSet.has(Number(tag.id))" class="utp-inherited-mark">来源继承</span>
          </div>
          <el-empty v-if="!filteredTags.length" :description="search ? '没有匹配的标签' : '暂无单位标签，请先到「单位标签」中创建'" />
        </div>

        <div class="utp-side">
          <div v-if="inheritedTags.length" class="utp-block">
            <div class="utp-block-title">继承标签（来自来源，不可移除）</div>
            <div class="utp-chips">
              <span
                v-for="tag in inheritedTags"
                :key="tag.id"
                class="utp-chip locked"
                :style="{ '--tag-color': tag.color || '#d8b45a' }"
              ><i></i>{{ tag.name }}</span>
            </div>
          </div>
          <div class="utp-block">
            <div class="utp-block-title">本次选择 <span class="utp-count">{{ draft.length }}</span></div>
            <div v-if="draftTags.length" class="utp-chips">
              <span
                v-for="tag in draftTags"
                :key="tag.id"
                class="utp-chip removable"
                :style="{ '--tag-color': tag.color || '#d8b45a' }"
                :title="'点击移除：' + tag.name"
                @click="remove(tag.id)"
              ><i></i>{{ tag.name }}<span class="utc-x">×</span></span>
            </div>
            <span v-else class="utp-side-empty">从左侧点选标签</span>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="picker-footer">
          <span class="picker-tip">单击切换选中 · 右侧点击已选标签可移除</span>
          <el-button :disabled="!draft.length" @click="clear">清空</el-button>
          <el-button @click="open = false">取消</el-button>
          <el-button type="primary" @click="confirm">确定（{{ draft.length }}）</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ArrowRight, Check, Search } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  tags: { type: Array, default: () => [] },
  placeholder: { type: String, default: '' },
  hint: { type: String, default: '' },
  inheritedIds: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'change'])

const open = ref(false)
const search = ref('')
const draft = ref([])

const sortedTags = computed(() => [...(props.tags || [])].sort((a, b) => {
  const order = (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)
  return order || String(a.name || '').localeCompare(String(b.name || ''))
}))

const filteredTags = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return sortedTags.value
  return sortedTags.value.filter((t) =>
    (t.name || '').toLowerCase().includes(q) || (t.description || '').toLowerCase().includes(q))
})

const inheritedSet = computed(() => new Set((props.inheritedIds || []).map((id) => Number(id))))
const draftIds = computed(() => new Set(draft.value.map((id) => Number(id))))
const findTag = (id) => sortedTags.value.find((t) => Number(t.id) === Number(id))
// 来源继承标签在后端单独解析，不参与「自有标签」的勾选与提交
const ownIds = (ids) => (ids || []).map(Number).filter((id) => !inheritedSet.value.has(id))
const draftTags = computed(() => ownIds(draft.value).map(findTag).filter(Boolean))
const selectedTags = computed(() => ownIds(props.modelValue).map(findTag).filter(Boolean))
const inheritedTags = computed(() => (props.inheritedIds || []).map(findTag).filter(Boolean))

function openPicker() {
  draft.value = ownIds(props.modelValue)
  search.value = ''
  open.value = true
}

function toggle(id) {
  const num = Number(id)
  if (inheritedSet.value.has(num)) return
  const next = draft.value.map((v) => Number(v))
  const idx = next.indexOf(num)
  if (idx >= 0) next.splice(idx, 1)
  else next.push(num)
  draft.value = next
}

function remove(id) {
  draft.value = draft.value.filter((v) => Number(v) !== Number(id))
}

function confirm() {
  const ids = ownIds(draft.value)
  emit('update:modelValue', ids)
  emit('change', ids)
  open.value = false
}

function clear() {
  emit('update:modelValue', [])
  emit('change', [])
  open.value = false
}
</script>

<style scoped>
.unit-tag-wrap {
  width: 100%;
}

.unit-tag-field {
  width: 100%;
  min-height: 40px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  padding: 5px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: rgba(13, 15, 28, 0.6);
  cursor: pointer;
  transition: 0.15s;
}

.unit-tag-field:hover {
  border-color: var(--gold);
  background: rgba(216, 180, 90, 0.06);
}

.unit-tag-field .polity-field-placeholder { margin-right: auto; }
.unit-tag-field .polity-field-icon { margin-left: auto; }

.unit-tag-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;
  border: 1px solid var(--tag-color);
  color: var(--tag-color);
  background: rgba(255, 255, 255, 0.05);
}

.unit-tag-chip .utc-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--tag-color);
  box-shadow: 0 0 6px var(--tag-color);
}

.unit-tag-chip.inherited {
  border-style: dashed;
  opacity: 0.85;
}

.utc-inherit-mark {
  margin-left: 3px;
  font-size: 9px;
  line-height: 12px;
  opacity: 0.75;
}

.unit-tag-inherit-hint {
  font-size: 11px;
  color: var(--muted);
}

.utp-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 0 12px;
}

.utp-toolbar .el-input { flex: 1; }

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

.utp-row:hover { background: rgba(255, 255, 255, 0.04); }

.utp-row.active {
  border-color: rgba(216, 180, 90, 0.45);
  background: rgba(216, 180, 90, 0.08);
}

.utp-row.inherited { cursor: default; }
.utp-row.inherited .utp-name { color: var(--gold); }

.utp-inherited-mark {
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
}

.utp-info { flex: 1; min-width: 0; }
.utp-name { font-size: 13px; color: var(--text); line-height: 18px; }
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

.utp-chips { display: flex; flex-wrap: wrap; gap: 6px; }

.utp-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;
  border: 1px solid var(--tag-color);
  color: var(--tag-color);
  background: rgba(255, 255, 255, 0.05);
}

.utp-chip i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--tag-color);
  box-shadow: 0 0 6px var(--tag-color);
}

.utp-chip.locked { opacity: 0.65; cursor: default; }
.utp-chip.removable { cursor: pointer; }
.utp-chip.removable:hover { background: rgba(255, 255, 255, 0.12); }

.utc-x { font-size: 13px; line-height: 12px; opacity: 0.8; }

.utp-side-empty {
  font-size: 12px;
  color: var(--muted);
}

@media (max-width: 760px) {
  .utp-main { flex-direction: column; height: auto; }
  .utp-list { height: 46vh; }
  .utp-side { width: 100%; max-height: 30vh; }
}
</style>
