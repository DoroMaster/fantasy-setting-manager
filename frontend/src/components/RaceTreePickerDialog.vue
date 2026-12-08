<template>
  <el-dialog
    :model-value="open"
    :title="title"
    width="min(560px, 94vw)"
    top="8vh"
    class="race-tree-picker-dialog"
    :close-on-click-modal="false"
    @update:model-value="close"
  >
    <div class="picker-toolbar">
      <el-input v-model="search" clearable size="small" :placeholder="`搜索${entityLabel}名称或描述`" :prefix-icon="Search" />
      <div class="toolbar-buttons">
        <el-button link size="small" @click="toggleExpandAll(false)">收起</el-button>
        <el-button link size="small" @click="toggleExpandAll(true)">展开</el-button>
      </div>
    </div>

    <div class="picker-tree">
      <div
        v-for="row in treeRows"
        :key="row.item.id"
        class="picker-node"
        :class="{ active: isSelected(row.item.id), disabled: isDisabled(row.item.id), 'tree-child': row.depth > 0 }"
        :style="{ marginLeft: row.depth * 16 + 'px' }"
        @click="onNodeClick(row.item.id)"
        @dblclick="onNodeDoubleClick"
      >
        <button
          v-if="row.hasChildren"
          type="button"
          class="tree-toggle"
          :aria-label="collapsed.has(row.item.id) ? `展开${childLabel}` : `折叠${childLabel}`"
          @click.stop="toggleExpand(row.item.id)"
        >{{ collapsed.has(row.item.id) ? '▸' : '▾' }}</button>
        <span v-else class="tree-toggle tree-toggle-empty"></span>

        <span v-if="multiple" class="node-check" :class="{ checked: isSelected(row.item.id) }">
          {{ isSelected(row.item.id) ? '✓' : '' }}
        </span>
        <span v-else class="node-radio" :class="{ checked: isSelected(row.item.id) }"></span>

        <div class="node-info">
          <div class="node-name">
            {{ row.item.name }}
            <span class="node-tag" :class="row.depth > 0 ? 'sub' : 'main'">{{ row.depth > 0 ? childLabel : rootLabel }}</span>
            <span v-if="row.childCount" class="node-count">{{ row.childCount }} 个{{ childLabel }}</span>
          </div>
          <div class="node-desc">{{ row.item.description || '暂无描述' }}</div>
        </div>
      </div>
      <el-empty v-if="!treeRows.length" :description="search ? `没有匹配的${entityLabel}` : `尚无${entityLabel}`" :image-size="60" />
    </div>

    <template #footer>
      <div class="picker-footer">
        <span class="picker-tip">{{ multiple ? `已选 ${draftIds.length} 项 · 点击行切换选择` : '单击选中 · 双击直接确认' }}</span>
        <el-button v-if="canClear" size="small" @click="clearSelection">清空</el-button>
        <el-button size="small" @click="close">取消</el-button>
        <el-button size="small" type="primary" :disabled="!multiple && !draftId" @click="confirm">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '选择种族' },
  races: { type: Array, default: () => [] },
  // 通用树形实体（文化等）；未传时回退到 races，保持种族场景兼容
  entities: { type: Array, default: () => [] },
  entityLabel: { type: String, default: '种族' },
  rootLabel: { type: String, default: '主种族' },
  childLabel: { type: String, default: '亚种' },
  mode: { type: String, default: 'single' }, // single=单选 / multiple=多选
  selectedId: { type: [Number, String], default: null },
  selectedIds: { type: Array, default: () => [] },
  disabledIds: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:open', 'selected'])

const items = computed(() => (props.entities && props.entities.length ? props.entities : props.races))
const multiple = computed(() => props.mode === 'multiple')
const search = ref('')
const collapsed = ref(new Set())
const draftId = ref(null)
const draftIds = ref([])

// 每次打开时重置草稿状态：不直接修改外部数据，取消即丢弃
watch(() => props.open, (open) => {
  if (!open) return
  search.value = ''
  collapsed.value = new Set()
  draftId.value = props.selectedId ?? null
  draftIds.value = [...(props.selectedIds || [])]
})

const disabledSet = computed(() => new Set((props.disabledIds || []).map(Number)))
const isDisabled = (id) => disabledSet.value.has(Number(id))
const canClear = computed(() => multiple.value ? draftIds.value.length > 0 : draftId.value != null)

// 与列表页树形排列一致：命中项连同祖先链一起显示，搜索时忽略折叠状态
const treeRows = computed(() => {
  const all = items.value || []
  const knownIds = new Set(all.map((r) => r.id))
  const byId = new Map(all.map((r) => [r.id, r]))
  const q = search.value.trim().toLowerCase()
  let source = all
  if (q) {
    const visible = new Set()
    for (const race of all) {
      if (!((race.name || '').toLowerCase().includes(q) ||
            (race.description || '').toLowerCase().includes(q))) continue
      let cur = race
      const guard = new Set()
      while (cur && !guard.has(cur.id)) {
        guard.add(cur.id)
        visible.add(cur.id)
        cur = cur.parentId != null && knownIds.has(cur.parentId) ? byId.get(cur.parentId) : null
      }
    }
    source = all.filter((r) => visible.has(r.id))
  }
  const childrenMap = new Map()
  for (const race of source) {
    const parentKey = race.parentId != null && knownIds.has(race.parentId) ? race.parentId : 'ROOT'
    if (!childrenMap.has(parentKey)) childrenMap.set(parentKey, [])
    childrenMap.get(parentKey).push(race)
  }
  childrenMap.forEach((list) => list.sort((a, b) => a.id - b.id))

  const rows = []
  const visited = new Set()
  function walk(parentKey, depth) {
    for (const race of childrenMap.get(parentKey) || []) {
      if (visited.has(race.id)) continue
      visited.add(race.id)
      const childList = childrenMap.get(race.id) || []
      rows.push({
        item: race,
        depth,
        hasChildren: childList.length > 0,
        childCount: childList.length
      })
      if (childList.length && (q || !collapsed.value.has(race.id))) {
        walk(race.id, depth + 1)
      }
    }
  }
  walk('ROOT', 0)
  return rows
})

function isSelected(id) {
  const n = Number(id)
  return multiple.value
    ? draftIds.value.some((x) => Number(x) === n)
    : draftId.value != null && Number(draftId.value) === n
}

function onNodeClick(id) {
  if (isDisabled(id)) return
  if (multiple.value) {
    const n = Number(id)
    draftIds.value = draftIds.value.some((x) => Number(x) === n)
      ? draftIds.value.filter((x) => Number(x) !== n)
      : [...draftIds.value, id]
  } else {
    draftId.value = id
  }
}

function onNodeDoubleClick() {
  if (!multiple.value && draftId.value) confirm()
}

function toggleExpand(id) {
  const next = new Set(collapsed.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  collapsed.value = next
}

function toggleExpandAll(expand) {
  collapsed.value = expand
    ? new Set()
    : new Set((items.value || []).map((r) => r.id))
}

function clearSelection() {
  if (multiple.value) draftIds.value = []
  else draftId.value = null
}

function confirm() {
  if (multiple.value) {
    emit('selected', [...draftIds.value])
  } else {
    const entity = (items.value || []).find((r) => Number(r.id) === Number(draftId.value))
    if (entity) emit('selected', entity)
  }
  emit('update:open', false)
}

function close() { emit('update:open', false) }
</script>

<style scoped>
.picker-toolbar { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.picker-toolbar .el-input { flex: 1; }
.toolbar-buttons { display: flex; gap: 4px; flex-shrink: 0; }
.picker-tree {
  max-height: 52vh;
  min-height: 180px;
  overflow-y: auto;
  padding: 6px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(13, 15, 28, .5);
}
.picker-node {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 6px;
  padding: 8px;
  margin-bottom: 4px;
  border: 1px solid transparent;
  border-radius: 7px;
  cursor: pointer;
  transition: background .15s, border-color .15s;
}
.picker-node:hover:not(.disabled) { background: rgba(216, 180, 90, .06); }
.picker-node.active { background: rgba(216, 180, 90, .12); border-color: rgba(216, 180, 90, .5); }
.picker-node.disabled { opacity: .4; cursor: not-allowed; }
.picker-node.tree-child::before {
  content: '';
  position: absolute;
  left: -9px;
  top: 24px;
  width: 8px;
  height: 1px;
  background: var(--border);
}
.tree-toggle {
  flex: 0 0 16px;
  width: 16px;
  height: 20px;
  display: grid;
  place-items: center;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--gold);
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  border-radius: 4px;
}
.tree-toggle:hover:not(.tree-toggle-empty) { background: rgba(216, 180, 90, .14); }
.tree-toggle-empty { cursor: default; }
.node-check, .node-radio {
  flex: 0 0 16px;
  width: 16px;
  height: 16px;
  margin-top: 2px;
  display: grid;
  place-items: center;
  border: 1px solid var(--border);
  border-radius: 4px;
  font-size: 11px;
  color: #0f1222;
  background: transparent;
}
.node-radio { border-radius: 50%; }
.node-check.checked { background: var(--gold); border-color: var(--gold); font-weight: 700; }
.node-radio.checked {
  background: var(--gold);
  border-color: var(--gold);
  box-shadow: inset 0 0 0 3px rgba(13, 15, 28, .9);
}
.node-info { flex: 1; min-width: 0; }
.node-name { font-size: 13px; line-height: 1.4; }
.node-tag {
  margin-left: 6px;
  padding: 0 5px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 10px;
  font-weight: 400;
  color: var(--muted);
  vertical-align: middle;
}
.node-tag.main { color: var(--gold); border-color: rgba(216, 180, 90, .45); }
.node-count { margin-left: 6px; font-size: 10px; color: var(--muted); }
.node-desc {
  margin-top: 3px;
  font-size: 11px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.picker-footer { display: flex; align-items: center; gap: 8px; }
.picker-tip { flex: 1; text-align: left; font-size: 11px; color: var(--muted); }
</style>
