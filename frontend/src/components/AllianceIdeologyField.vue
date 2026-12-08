<template>
  <div class="alliance-ideology-field">
    <div v-if="disabled" class="aif-locked">联盟 1 级尚未开放原则槽位，提升团结度到 40 以上升至 2 级后即可设置。</div>

    <template v-else>
      <div class="aif-card-grid">
        <div v-for="entry in selectedIdeologies" :key="entry.ideologyId" class="aif-card"
          :style="{ '--skill-color': colorOf(entry) }" @click="openPicker">
          <span class="aif-card-remove" title="移除该理念" @click.stop="removeSelected(entry.ideologyId)">×</span>
          <div class="aif-card-head">
            <i class="aif-dot"></i>
            <span class="aif-card-name">{{ entry.ideologyName || nameOf(entry.ideologyId) }}</span>
            <span class="aif-card-badge">Lv.{{ entry.level || 1 }}</span>
          </div>
          <div class="aif-card-desc">{{ entry.description || '暂无说明' }}</div>
          <div class="aif-card-purpose">适用目的：{{ restrictionLabel(findIdeology(entry.ideologyId) || entry) }}</div>
          <div class="aif-card-effect">{{ effectAt(entry, entry.level) }}</div>
        </div>
        <div v-if="!atMax" class="aif-card add" @click="openPicker">
          <span class="aif-add-icon">＋</span>
          <span>{{ selectedIdeologies.length ? '添加原则' : (placeholder || '点击添加联盟原则') }}</span>
        </div>
        <div v-else class="aif-card full">
          <span class="aif-add-icon">✦</span>
          <span>槽位已满（{{ selectedIdeologies.length }}/{{ maxSelected }}）</span>
        </div>
      </div>

      <el-dialog v-model="open" :title="dialogTitle" width="min(860px, 94vw)" top="6vh"
        class="polity-picker-dialog alliance-ideology-dialog">
        <div class="aif-toolbar">
          <el-input v-model="search" clearable :prefix-icon="Search" placeholder="搜索联盟原则名称或说明" size="small" />
          <span class="aif-meta">共 {{ sortedIdeologies.length }} 项 · 已选 {{ draft.length }}/{{ maxSelected }}</span>
        </div>
        <div v-if="hint" class="aif-hint">{{ hint }}</div>

        <div class="aif-main">
          <div class="aif-list">
            <div v-for="item in filteredIdeologies" :key="item.id" class="aif-row"
              :class="{ active: draftIds.has(Number(item.id)), disabled: isDisabled(item.id) }"
              @click="toggle(item.id)">
              <span class="aif-check" :class="{ on: draftIds.has(Number(item.id)) }">
                <el-icon v-if="draftIds.has(Number(item.id))"><Check /></el-icon>
              </span>
              <span class="aif-dot" :style="{ background: colorOf(item), boxShadow: `0 0 7px ${colorOf(item)}` }"></span>
              <div class="aif-info">
                <div class="aif-name">{{ item.name }}</div>
                <div class="aif-desc">{{ item.description || '暂无说明' }}</div>
                <div class="aif-effect">{{ item.effectList?.[0] || '暂无效果说明' }}</div>
                <div class="aif-purpose" :class="{ mismatch: !purposeAllowed(item) }">
                  适用目的：{{ restrictionLabel(item) }}
                </div>
              </div>
              <span v-if="isDisabled(item.id)" class="aif-disabled-mark">
                {{ disabledReason(item.id) }}
              </span>
            </div>
            <el-empty v-if="!filteredIdeologies.length"
              :description="search ? '没有匹配的联盟原则' : '暂无联盟原则，请先到「联盟原则库」创建'" />
          </div>

          <div class="aif-side">
            <div class="aif-block-title">本次选择 <span class="aif-count">{{ draft.length }}</span></div>
            <div v-if="draftRows.length" class="aif-side-list">
              <div v-for="entry in draftRows" :key="entry.ideologyId" class="aif-side-row"
                :style="{ '--skill-color': colorOf(entry) }">
                <div class="aif-side-head">
                  <i class="aif-dot"></i>
                  <span class="aif-side-name">{{ entry.ideologyName }}</span>
                  <span class="aif-side-remove" title="移除" @click="remove(entry.ideologyId)">×</span>
                </div>
                <div class="aif-side-level">
                  <span>等级</span>
                  <el-select v-model="entry.level" size="small" style="width: 88px">
                    <el-option v-for="n in 5" :key="n" :label="`Lv.${n}`" :value="n" />
                  </el-select>
                </div>
                <div class="aif-side-effect">{{ effectAt(entry, entry.level) }}</div>
              </div>
            </div>
            <span v-else class="aif-side-empty">从左侧点选理念</span>
          </div>
        </div>

        <template #footer>
          <div class="picker-footer">
            <span class="picker-tip">单击切换选中 · 右侧可调整等级或移除</span>
            <el-button :disabled="!draft.length" @click="clear">清空</el-button>
            <el-button @click="open = false">取消</el-button>
            <el-button type="primary" @click="confirm">确定（{{ draft.length }}）</el-button>
          </div>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { Check, Search } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: Array, default: () => [] },
  ideologies: { type: Array, default: () => [] },
  maxSelected: { type: Number, default: -1 },
  allowedPurposeCodes: { type: Array, default: () => [] },
  purposes: { type: Array, default: () => [] },
  placeholder: { type: String, default: '' },
  hint: { type: String, default: '' },
  dialogTitle: { type: String, default: '选择联盟原则' }
})

const emit = defineEmits(['update:modelValue', 'change'])

const open = ref(false)
const search = ref('')
const draft = ref([])

const PALETTE = ['#d8b45a', '#8b5cf6', '#3b82f6', '#22c55e', '#e5484d', '#a855f7']
const disabled = computed(() => props.maxSelected === 0)
const atMax = computed(() => props.maxSelected >= 0 && draft.value.length >= props.maxSelected)
const sortedIdeologies = computed(() => [...(props.ideologies || [])].sort((a, b) => {
  const order = (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)
  return order || String(a.name || '').localeCompare(String(b.name || ''))
}))
const filteredIdeologies = computed(() => {
  const key = search.value.trim().toLowerCase()
  if (!key) return sortedIdeologies.value
  return sortedIdeologies.value.filter((item) =>
    (item.name || '').toLowerCase().includes(key) ||
    (item.description || '').toLowerCase().includes(key))
})

const findIdeology = (id) => sortedIdeologies.value.find((item) => Number(item.id) === Number(id))
const hasItems = (value) => Array.isArray(value) && value.length > 0

function codeList(value) {
  if (Array.isArray(value)) return value
  if (typeof value === 'string' && value.trim()) {
    try {
      const parsed = JSON.parse(value)
      return Array.isArray(parsed) ? parsed : []
    } catch {
      return []
    }
  }
  return []
}

function restrictionCodes(item) {
  const fromList = codeList(item?.purposeCodeList)
  return fromList.length ? fromList : codeList(item?.purposeCodes)
}

function purposeAllowed(item) {
  const limits = restrictionCodes(item)
  if (!limits.length) return true
  const allowed = props.allowedPurposeCodes || []
  return limits.some((code) => allowed.includes(code))
}

function restrictionLabel(item) {
  const limits = restrictionCodes(item)
  if (!limits.length) return '不限目的'
  return limits
    .map((code) => props.purposes.find((purpose) => purpose.code === code)?.name || code)
    .join(' / ')
}

/** 统一补齐展示字段；空数组不能当作有效效果来源，否则会盖掉全局原则库的五级说明 */
function enrichSelection(item) {
  const ideology = findIdeology(item.ideologyId)
  const effects = hasItems(item.effects)
    ? item.effects
    : (hasItems(ideology?.effects) ? ideology.effects : (ideology?.effectList || []))
  return {
    ...item,
    ideologyId: item.ideologyId,
    level: item.level || 1,
    ideologyName: item.ideologyName || ideology?.name || `理念 #${item.ideologyId}`,
    description: item.description || ideology?.description || '',
    purposeCodeList: item.purposeCodeList || ideology?.purposeCodeList || [],
    effects
  }
}

const draftIds = computed(() => new Set(draft.value.map((item) => Number(item.ideologyId))))
// 直接返回 draft 中的对象引用，弹窗里的等级下拉才能写回 draft
const draftRows = computed(() => draft.value)
const selectedIdeologies = computed(() => (props.modelValue || []).map(enrichSelection))

function colorOf(item) {
  const index = sortedIdeologies.value.findIndex((row) => Number(row.id) === Number(item?.ideologyId))
  return PALETTE[(index < 0 ? 0 : index) % PALETTE.length]
}

function nameOf(id) {
  return findIdeology(id)?.name || `理念 #${id}`
}

function effectAt(entry, level) {
  const effects = entry?.effects || []
  const index = Number(level || 1) - 1
  return effects[index] || (effects.length ? effects[effects.length - 1] : '暂无效果说明')
}

function disabledReason(id) {
  if (atMax.value && !draftIds.value.has(Number(id))) return '槽位已满'
  const item = findIdeology(id)
  if (item && !purposeAllowed(item) && !draftIds.value.has(Number(id))) return '目的不符'
  return ''
}

function isDisabled(id) {
  return Boolean(disabledReason(id))
}

function openPicker() {
  if (disabled.value) return
  draft.value = (props.modelValue || []).map((item) => enrichSelection(item))
  search.value = ''
  open.value = true
}

function toggle(id) {
  if (isDisabled(id)) return
  const num = Number(id)
  const idx = draft.value.findIndex((item) => Number(item.ideologyId) === num)
  if (idx >= 0) {
    draft.value.splice(idx, 1)
  } else {
    draft.value.push(enrichSelection({ ideologyId: num, level: 1 }))
  }
}

function remove(id) {
  const num = Number(id)
  draft.value = draft.value.filter((item) => Number(item.ideologyId) !== num)
}

function removeSelected(id) {
  const next = (props.modelValue || [])
    .filter((item) => Number(item.ideologyId) !== Number(id))
    .map((item) => ({ ...item }))
  emit('update:modelValue', next)
  emit('change', next)
}

function confirm() {
  const next = draft.value.map((item) => enrichSelection(item))
  emit('update:modelValue', next)
  emit('change', next)
  open.value = false
}

function clear() {
  emit('update:modelValue', [])
  emit('change', [])
  open.value = false
}
</script>

<style scoped>
.alliance-ideology-field { width: 100%; }
.aif-locked {
  padding: 12px 14px;
  border: 1px dashed var(--border);
  border-radius: 8px;
  color: var(--muted);
  font-size: 11px;
}

.aif-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
  gap: 10px;
}
.aif-card {
  position: relative;
  min-height: 100px;
  padding: 11px 12px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--skill-color, #d8b45a);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.6);
  cursor: pointer;
  transition: 0.15s;
}
.aif-card:hover {
  border-color: var(--skill-color, #d8b45a);
  background: rgba(216, 180, 90, 0.06);
  transform: translateY(-1px);
}
.aif-card-head { display: flex; align-items: center; gap: 7px; padding-right: 16px; }
.aif-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--skill-color, #d8b45a);
  box-shadow: 0 0 6px var(--skill-color, #d8b45a);
}
.aif-card-name { font-size: 13px; color: var(--text); font-weight: 500; }
.aif-card-badge {
  flex-shrink: 0;
  margin-left: auto;
  padding: 0 5px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 10px;
  line-height: 15px;
  color: var(--muted);
}
.aif-card-desc {
  margin-top: 6px;
  font-size: 11px;
  line-height: 1.45;
  color: var(--muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.aif-card-purpose {
  margin-top: 5px;
  font-size: 10px;
  line-height: 1.4;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.aif-card-effect {
  margin-top: 3px;
  font-size: 10px;
  line-height: 1.4;
  color: var(--skill-color, #d8b45a);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.aif-card-remove {
  position: absolute;
  top: 5px;
  right: 7px;
  font-size: 15px;
  line-height: 16px;
  color: var(--muted);
  opacity: 0.75;
}
.aif-card-remove:hover { color: #f56c6c; opacity: 1; }
.aif-card.add,
.aif-card.full {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border-style: dashed;
  border-left-style: dashed;
  border-left-color: var(--border);
  color: var(--muted);
  font-size: 12px;
}
.aif-card.add:hover {
  border-color: var(--gold);
  border-left-color: var(--gold);
  color: var(--gold);
  transform: none;
}
.aif-card.full { cursor: default; opacity: 0.7; }
.aif-add-icon { font-size: 20px; line-height: 22px; }

.aif-toolbar { display: flex; align-items: center; gap: 12px; padding: 4px 0 12px; }
.aif-toolbar .el-input { flex: 1; }
.aif-meta { flex-shrink: 0; font-size: 12px; color: var(--muted); }
.aif-hint { font-size: 12px; color: var(--muted); line-height: 1.5; padding: 0 0 10px; }
.aif-main { display: flex; gap: 12px; height: 52vh; min-height: 340px; }
.aif-list {
  flex: 1;
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.5);
  overflow-y: auto;
  padding: 6px;
}
.aif-row {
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
.aif-row:hover { background: rgba(255, 255, 255, 0.04); }
.aif-row.active { border-color: rgba(216, 180, 90, 0.45); background: rgba(216, 180, 90, 0.08); }
.aif-row.disabled { opacity: 0.45; cursor: not-allowed; }
.aif-row.disabled:hover { background: transparent; }
.aif-disabled-mark {
  flex-shrink: 0;
  margin-top: 2px;
  padding: 1px 6px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 10px;
  line-height: 15px;
  color: var(--muted);
}
.aif-check {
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
.aif-check.on { background: var(--gold); border-color: var(--gold); }
.aif-info { flex: 1; min-width: 0; }
.aif-name { font-size: 13px; color: var(--text); line-height: 18px; }
.aif-desc { font-size: 11px; color: var(--muted); line-height: 16px; margin-top: 2px; }
.aif-effect { font-size: 10px; color: var(--gold); line-height: 15px; margin-top: 2px; opacity: 0.85; }
.aif-purpose { font-size: 10px; color: var(--muted); line-height: 15px; margin-top: 2px; }
.aif-purpose.mismatch { color: #f56c6c; }

.aif-side {
  width: 280px;
  flex-shrink: 0;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(22, 26, 46, 0.6);
  padding: 12px;
  overflow-y: auto;
}
.aif-block-title { font-size: 12px; color: var(--muted); margin-bottom: 8px; }
.aif-count { margin-left: 4px; padding: 0 6px; border-radius: 8px; background: rgba(255, 255, 255, 0.08); }
.aif-side-list { display: flex; flex-direction: column; gap: 8px; }
.aif-side-row {
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--skill-color, #d8b45a);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.5);
}
.aif-side-head { display: flex; align-items: center; gap: 6px; }
.aif-side-name { font-size: 12px; color: var(--text); }
.aif-side-remove { margin-left: auto; cursor: pointer; color: var(--muted); }
.aif-side-remove:hover { color: #f56c6c; }
.aif-side-level { display: flex; align-items: center; gap: 8px; margin-top: 6px; font-size: 11px; color: var(--muted); }
.aif-side-effect { margin-top: 5px; font-size: 10px; color: var(--muted); line-height: 1.45; }
.aif-side-empty { font-size: 12px; color: var(--muted); }

@media (max-width: 760px) {
  .aif-main { flex-direction: column; height: auto; }
  .aif-list { height: 46vh; }
  .aif-side { width: 100%; max-height: 30vh; }
}
</style>
