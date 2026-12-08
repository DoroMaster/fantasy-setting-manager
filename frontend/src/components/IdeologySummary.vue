<template>
  <div class="ideology-summary" :title="tooltip">
    <span class="sum-label">{{ label }}</span>
    <span
      v-for="item in items"
      :key="item.key"
      class="sum-chip"
    >
      <span class="sum-name">{{ item.label }}</span>
      <strong :style="item.style">{{ signed(item.value) }}</strong>
    </span>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { IDEOLOGIES, ideologyValueStyle } from '../utils/ideologies'

const props = defineProps({
  values: { type: Object, default: () => ({}) },
  label: { type: String, default: '社会理念' },
  title: { type: String, default: '' }
})

function signed(input) {
  const value = Number(input) || 0
  return value > 0 ? '+' + value : String(value)
}

const items = computed(() => IDEOLOGIES.map((item) => {
  const value = Number(props.values?.[item.key]) || 0
  return { ...item, value, style: ideologyValueStyle(item, value) }
}))
const tooltip = computed(() => props.title || `${props.label}：毁灭 / 融合 / 秩序 / 理性 / 自然`)
</script>

<style scoped>
.ideology-summary {
  margin-left: auto;
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  gap: 5px;
  white-space: nowrap;
  font-size: 11px;
  font-weight: 400;
  letter-spacing: 0;
}
.sum-label {
  color: var(--muted);
  font-size: 10px;
}
.sum-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 6px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(255, 255, 255, .03);
}
.sum-name {
  color: var(--muted);
}
.sum-chip strong {
  font-size: 12px;
  font-weight: 700;
}
@media (max-width: 1200px) {
  .ideology-summary { flex-wrap: wrap; justify-content: flex-end; }
}
</style>
