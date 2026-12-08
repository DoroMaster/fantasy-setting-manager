<template>
  <div class="unit-skill-wrap">
    <div v-if="isCard" class="usf-card-grid">
      <div v-for="skill in selectedSkills" :key="skill.id" class="usf-skill-card"
           :style="{ '--skill-color': skill.color || '#8b5cf6' }" @click="openPicker">
        <span class="usf-card-remove" title="移除该技能" @click.stop="removeSelected(skill.id)">×</span>
        <div class="usf-card-head">
          <i class="usf-dot"></i>
          <span class="usf-card-name">{{ skill.name }}</span>
          <span v-if="badge" class="usf-card-badge">{{ badge }}</span>
        </div>
        <div class="usf-card-desc">{{ skill.description || '暂无说明' }}</div>
      </div>
      <div class="usf-skill-card add" @click="openPicker">
        <span class="usf-card-add-icon">＋</span>
        <span>{{ selectedSkills.length ? '添加技能' : (placeholder || '点击添加技能') }}</span>
      </div>
    </div>
    <div v-else class="unit-skill-field" @click="openPicker">
      <template v-if="selectedSkills.length">
        <span v-for="skill in selectedSkills" :key="skill.id" class="usf-chip"
              :style="{ '--skill-color': skill.color || '#8b5cf6' }">
          <i class="usf-dot"></i>{{ skill.name }}
        </span>
      </template>
      <span v-else class="polity-field-placeholder">{{ placeholder || '点击选择单位技能' }}</span>
      <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
    </div>

    <el-dialog v-model="open" :title="dialogTitle" width="min(860px, 94vw)" top="6vh"
               class="polity-picker-dialog unit-skill-picker-dialog">
      <div class="usf-toolbar">
        <el-input v-model="search" clearable :prefix-icon="Search" placeholder="搜索技能名称或说明" size="small" />
        <span class="usf-meta">共 {{ sortedSkills.length }} 个技能 · 已选 {{ draft.length }} 个</span>
      </div>
      <div v-if="hint" class="usf-hint">{{ hint }}</div>

      <div class="usf-main">
        <div class="usf-list">
          <div v-for="skill in filteredSkills" :key="skill.id" class="usf-row"
               :class="{ active: draftIds.has(Number(skill.id)), disabled: isDisabled(skill.id) }"
               @click="toggle(skill.id)">
            <span class="usf-check" :class="{ on: draftIds.has(Number(skill.id)) }">
              <el-icon v-if="draftIds.has(Number(skill.id))"><Check /></el-icon>
            </span>
            <span class="usf-dot" :style="{ background: skill.color || '#8b5cf6', boxShadow: `0 0 7px ${skill.color || '#8b5cf6'}` }"></span>
            <div class="usf-info">
              <div class="usf-name">{{ skill.name }}</div>
              <div class="usf-desc">{{ skill.description || '暂无说明' }}</div>
            </div>
            <span v-if="isDisabled(skill.id)" class="usf-disabled-mark">
              {{ atMax && !draftIds.has(Number(skill.id)) ? '槽位已满' : '不满足限制' }}
            </span>
          </div>
          <el-empty v-if="!filteredSkills.length" :description="search ? '没有匹配的技能' : '暂无单位技能，请先到「单位与装备 · 技能」中创建'" />
        </div>

        <div class="usf-side">
          <div class="usf-block-title">本次选择 <span class="usf-count">{{ draft.length }}</span></div>
          <div v-if="draftSkills.length" class="usf-chips">
            <span v-for="skill in draftSkills" :key="skill.id" class="usf-chip removable"
                  :style="{ '--skill-color': skill.color || '#8b5cf6' }" :title="'点击移除：' + skill.name"
                  @click="remove(skill.id)">{{ skill.name }}<span class="usf-x">×</span></span>
          </div>
          <span v-else class="usf-side-empty">从左侧点选技能</span>
        </div>
      </div>

      <template #footer>
        <div class="picker-footer">
          <span class="picker-tip">单击切换选中 · 右侧点击已选技能可移除</span>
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
  skills: { type: Array, default: () => [] },
  placeholder: { type: String, default: '' },
  hint: { type: String, default: '' },
  variant: { type: String, default: 'field' },
  dialogTitle: { type: String, default: '选择单位技能' },
  badge: { type: String, default: '固有' },
  maxSelected: { type: Number, default: -1 }, // -1 表示不限
  disabledIds: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'change'])

const open = ref(false)
const search = ref('')
const draft = ref([])
const isCard = computed(() => props.variant === 'card')

const sortedSkills = computed(() => [...(props.skills || [])].sort((a, b) => {
  const order = (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)
  return order || String(a.name || '').localeCompare(String(b.name || ''))
}))
const filteredSkills = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return sortedSkills.value
  return sortedSkills.value.filter((s) =>
    (s.name || '').toLowerCase().includes(q) || (s.description || '').toLowerCase().includes(q))
})
const draftIds = computed(() => new Set(draft.value.map((id) => Number(id))))
const disabledSet = computed(() => new Set((props.disabledIds || []).map(Number)))
// -1 表示不限；0 表示不允许选择任何项
const atMax = computed(() => props.maxSelected >= 0 && draft.value.length >= props.maxSelected)
function isDisabled(id) {
  const num = Number(id)
  if (draftIds.value.has(num)) return false
  return disabledSet.value.has(num) || atMax.value
}
const findSkill = (id) => sortedSkills.value.find((s) => Number(s.id) === Number(id))
const draftSkills = computed(() => draft.value.map(findSkill).filter(Boolean))
const selectedSkills = computed(() => (props.modelValue || []).map(findSkill).filter(Boolean))

function openPicker() {
  draft.value = (props.modelValue || []).map(Number)
  search.value = ''
  open.value = true
}

function toggle(id) {
  if (isDisabled(id)) return
  const num = Number(id)
  const next = draft.value.map((v) => Number(v))
  const idx = next.indexOf(num)
  if (idx >= 0) next.splice(idx, 1)
  else next.push(num)
  draft.value = next
}

function remove(id) {
  draft.value = draft.value.filter((v) => Number(v) !== Number(id))
}

function removeSelected(id) {
  const next = (props.modelValue || []).map(Number).filter((v) => v !== Number(id))
  emit('update:modelValue', next)
  emit('change', next)
}

function confirm() {
  const ids = draft.value.map(Number)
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
.unit-skill-wrap { width: 100%; }
.unit-skill-field {
  width: 100%; min-height: 40px; display: flex; align-items: center; flex-wrap: wrap; gap: 6px;
  padding: 5px 10px; border: 1px solid var(--border); border-radius: 6px;
  background: rgba(13, 15, 28, 0.6); cursor: pointer; transition: 0.15s;
}
.unit-skill-field:hover { border-color: var(--gold); background: rgba(216, 180, 90, 0.06); }
.unit-skill-field .polity-field-placeholder { margin-right: auto; }
.unit-skill-field .polity-field-icon { margin-left: auto; }

.usf-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 10px;
}
.usf-skill-card {
  position: relative;
  min-height: 86px;
  padding: 11px 12px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--skill-color);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.6);
  cursor: pointer;
  transition: 0.15s;
}
.usf-skill-card:hover {
  border-color: var(--skill-color);
  background: rgba(216, 180, 90, 0.06);
  transform: translateY(-1px);
}
.usf-card-head { display: flex; align-items: center; gap: 7px; padding-right: 14px; }
.usf-skill-card .usf-dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  margin-top: 0;
  border-radius: 50%;
  background: var(--skill-color);
  box-shadow: 0 0 6px var(--skill-color);
}
.usf-card-name { font-size: 13px; color: var(--text); font-weight: 500; }
.usf-card-badge {
  flex-shrink: 0;
  margin-left: auto;
  padding: 0 5px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 10px;
  line-height: 15px;
  color: var(--muted);
}
.usf-card-desc {
  margin-top: 6px;
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.usf-card-remove {
  position: absolute;
  top: 5px;
  right: 7px;
  font-size: 15px;
  line-height: 16px;
  color: var(--muted);
  opacity: 0.75;
}
.usf-card-remove:hover { color: #f56c6c; opacity: 1; }
.usf-skill-card.add {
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
.usf-skill-card.add:hover {
  border-color: var(--gold);
  border-left-color: var(--gold);
  color: var(--gold);
  transform: none;
}
.usf-card-add-icon { font-size: 20px; line-height: 22px; }

.usf-chip {
  display: inline-flex; align-items: center; gap: 5px; padding: 2px 8px;
  border-radius: 10px; font-size: 12px; line-height: 18px;
  border: 1px solid var(--skill-color); color: var(--skill-color);
  background: rgba(255, 255, 255, 0.05);
}
.usf-chip .usf-dot {
  width: 6px; height: 6px; border-radius: 50%;
  background: var(--skill-color); box-shadow: 0 0 6px var(--skill-color);
}
.usf-toolbar { display: flex; align-items: center; gap: 12px; padding: 4px 0 12px; }
.usf-toolbar .el-input { flex: 1; }
.usf-meta { flex-shrink: 0; font-size: 12px; color: var(--muted); }
.usf-hint { font-size: 12px; color: var(--muted); line-height: 1.5; padding: 0 0 10px; }
.usf-main { display: flex; gap: 12px; height: 52vh; min-height: 340px; }
.usf-list {
  flex: 1; min-width: 0; border: 1px solid var(--border); border-radius: 10px;
  background: rgba(13, 15, 28, 0.5); overflow-y: auto; padding: 6px;
}
.usf-row {
  display: flex; align-items: flex-start; gap: 9px; padding: 9px 10px; margin-bottom: 4px;
  border: 1px solid transparent; border-radius: 8px; cursor: pointer; transition: 0.15s;
}
.usf-row:hover { background: rgba(255, 255, 255, 0.04); }
.usf-row.active { border-color: rgba(216, 180, 90, 0.45); background: rgba(216, 180, 90, 0.08); }
.usf-row.disabled { opacity: 0.45; cursor: not-allowed; }
.usf-row.disabled:hover { background: transparent; }
.usf-disabled-mark {
  flex-shrink: 0; margin-top: 2px; padding: 1px 6px; border: 1px solid var(--border);
  border-radius: 8px; font-size: 10px; line-height: 15px; color: var(--muted);
}
.usf-check {
  flex-shrink: 0; width: 16px; height: 16px; margin-top: 2px; display: inline-flex;
  align-items: center; justify-content: center; border: 1px solid var(--border);
  border-radius: 4px; color: #0d0f1c; font-size: 11px;
}
.usf-check.on { background: var(--gold); border-color: var(--gold); }
.usf-dot { flex-shrink: 0; width: 9px; height: 9px; margin-top: 5px; border-radius: 50%; }
.usf-info { flex: 1; min-width: 0; }
.usf-name { font-size: 13px; color: var(--text); line-height: 18px; }
.usf-desc {
  font-size: 11px; color: var(--muted); line-height: 16px; margin-top: 2px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.usf-side {
  width: 260px; flex-shrink: 0; border: 1px solid var(--border); border-radius: 10px;
  background: rgba(22, 26, 46, 0.6); padding: 12px; overflow-y: auto;
}
.usf-block-title { font-size: 12px; color: var(--muted); margin-bottom: 8px; }
.usf-count { margin-left: 4px; padding: 0 6px; border-radius: 8px; background: rgba(255, 255, 255, 0.08); }
.usf-chips { display: flex; flex-wrap: wrap; gap: 6px; }
.usf-chip.removable { cursor: pointer; }
.usf-chip.removable:hover { background: rgba(255, 255, 255, 0.12); }
.usf-x { font-size: 13px; line-height: 12px; opacity: 0.8; }
.usf-side-empty { font-size: 12px; color: var(--muted); }
@media (max-width: 760px) {
  .usf-main { flex-direction: column; height: auto; }
  .usf-list { height: 46vh; }
  .usf-side { width: 100%; max-height: 30vh; }
}
</style>
