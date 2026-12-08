<template>
  <div v-if="shown.length" class="unlock-refs">
    <div class="unlock-refs-title">可解锁</div>
    <div
      v-for="(item, index) in shown"
      :key="index"
      class="unlock-ref-row"
      :class="`unlock-ref-${item.kind}`"
      :title="item.title"
    >
      <span class="unlock-ref-kind">{{ item.kindLabel }}</span>
      <span class="unlock-ref-name">{{ item.name }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  drills: { type: Array, default: () => [] },
  blueprints: { type: Array, default: () => [] },
  enhancements: { type: Array, default: () => [] }
})

const allItems = computed(() => [
  ...(props.drills || []).map((item) => ({
    kind: 'drill',
    kindLabel: '操典',
    name: item.name,
    title: `训练操典：${item.name}`
  })),
  ...(props.blueprints || []).map((item) => ({
    kind: 'blueprint',
    kindLabel: '图纸',
    name: item.name,
    title: `制造图纸：${item.name}`
  })),
  ...(props.enhancements || []).map((item) => ({
    kind: 'enhancement',
    kindLabel: '强化',
    name: item.name,
    title: `装备强化：${item.name}`
  }))
])

const shown = computed(() => {
  const rows = allItems.value
  if (rows.length <= 3) return rows
  return [
    ...rows.slice(0, 3),
    {
      kind: 'more',
      kindLabel: '更多',
      name: `还有 ${rows.length - 3} 项`,
      title: rows.map((r) => r.title).join('\n')
    }
  ]
})
</script>

<style scoped>
.unlock-refs {
  margin-top: 6px;
  padding-top: 5px;
  border-top: 1px dashed rgba(216, 180, 90, 0.35);
}

.unlock-refs-title {
  font-size: 9px;
  color: var(--gold, #d8b45a);
  letter-spacing: 1px;
  margin-bottom: 3px;
}

.unlock-ref-row {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 10px;
  line-height: 1.5;
  white-space: nowrap;
  overflow: hidden;
}

.unlock-ref-kind {
  flex-shrink: 0;
  font-size: 9px;
  padding: 0 3px;
  border-radius: 3px;
  background: rgba(216, 180, 90, 0.16);
  color: #e8c978;
}

.unlock-ref-blueprint .unlock-ref-kind {
  background: rgba(96, 165, 250, 0.16);
  color: #8ab6f5;
}

.unlock-ref-enhancement .unlock-ref-kind {
  background: rgba(52, 211, 153, 0.16);
  color: #7ee7bd;
}

.unlock-ref-more .unlock-ref-kind {
  background: rgba(148, 163, 184, 0.16);
  color: #aab3c8;
}

.unlock-ref-name {
  overflow: hidden;
  text-overflow: ellipsis;
  color: #c9cee0;
}
</style>
