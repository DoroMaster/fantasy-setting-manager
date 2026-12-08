<template>
  <el-dialog
    :model-value="open"
    title="选择价值观"
    width="min(1120px, 94vw)"
    top="6vh"
    class="character-value-dialog"
    @update:model-value="close"
  >
    <div class="value-dialog-body" v-loading="loading">
      <div class="values-scale-legend">
        <span v-for="level in scaleLevelList" :key="level.code">
          <strong>{{ level.label }}</strong> · {{ level.hint }}
        </span>
      </div>

      <div v-if="!axes.length && !loading" class="value-empty">
        当前角色的文化与信仰没有开放任何价值观轴。
      </div>

      <section v-for="group in groups" :key="group.key" class="value-group">
        <div class="value-group-head">
          <span class="value-group-title">{{ group.title }}</span>
          <span class="value-group-desc">{{ group.desc }}</span>
          <span class="value-group-count">{{ group.axes.length }} 条轴 · 已选 {{ group.done }}/{{ group.axes.length }}</span>
        </div>
        <div class="value-axis-grid">
          <article
            v-for="axis in group.axes"
            :key="axis.id"
            class="value-axis-card"
            :class="{ chosen: !!draft[axis.id] }"
          >
            <div class="vac-head">
              <div class="vac-title">
                <strong>{{ axis.name }}</strong>
                <span class="va-tag" :class="tagClass(axis)">{{ group.tag }}</span>
              </div>
              <p class="vac-desc">{{ axis.description || '暂无轴说明' }}</p>
              <div class="vac-direction">
                <span>{{ axis.leftName }}</span><span>↔</span><span>{{ axis.rightName }}</span>
              </div>
              <div v-if="restrictionText(axis)" class="vac-restriction">
                ⚠ {{ restrictionText(axis) }}
              </div>
            </div>
            <div class="vac-scales">
              <button
                v-for="option in axis.options || []"
                :key="option.id"
                type="button"
                class="vac-scale"
                :class="[levelClass(option.code), {
                  active: draft[axis.id] === option.id,
                  locked: !optionAllowed(axis, option)
                }]"
                :disabled="!optionAllowed(axis, option)"
                :title="optionAllowed(axis, option)
                  ? (option.description || '暂无说明')
                  : (restrictionText(axis) || '该档位超出所属文化 / 信仰允许的范围')"
                @click="choose(axis, option)"
              >
                <span class="vac-scale-level" :class="levelClass(option.code)">{{ scaleLevel(option.code).label }}</span>
                <strong class="vac-scale-name">{{ option.name }}</strong>
                <span class="vac-scale-bar">
                  <span :style="{ width: scaleLevel(option.code).strength / 2 * 100 + '%' }"></span>
                </span>
              </button>
            </div>
            <div class="vac-explain">
              <template v-if="chosenOption(axis)">
                <span class="vac-explain-label">当前尺度 · {{ chosenOption(axis).name }}</span>
                <span class="vac-explain-text">{{ chosenOption(axis).description || '暂无说明' }}</span>
                <div class="vac-effect-row">
                  <span class="vac-effect-title">产生的社会理念</span>
                  <span
                    v-for="v in optionEffects(chosenOption(axis))"
                    :key="v.key"
                    class="vac-effect"
                    :style="ideologyValueStyle(v, v.value)"
                  >{{ v.label }} {{ signed(v.value) }}</span>
                  <span v-if="!optionEffects(chosenOption(axis)).length" class="muted">中立尺度，不产生理念增减</span>
                </div>
              </template>
              <span v-else class="muted">点击上方任一档位完成选择，说明与理念增减会显示在这里</span>
            </div>
          </article>
        </div>
      </section>

    </div>

    <template #footer>
      <span class="dialog-summary">已选 {{ chosenCount }} / {{ axes.length }} 条轴</span>
      <el-button @click="close">取消</el-button>
      <el-button type="primary" @click="confirm">保存选择</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { IDEOLOGIES, ideologyValueStyle } from '../utils/ideologies'
import { SCALE_LEVELS, scaleLevel } from '../utils/values'

const props = defineProps({
  open: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  axes: { type: Array, default: () => [] },
  selections: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['update:open', 'save'])

const draft = ref({})

watch(() => props.open, (open) => {
  if (!open) return
  draft.value = { ...(props.selections || {}) }
}, { immediate: true })

const scaleLevelList = Object.entries(SCALE_LEVELS).map(([code, level]) => ({ code, ...level }))

const groups = computed(() => {
  const axes = props.axes || []
  const common = axes.filter((axis) => axis.category === 'COMMON')
  const culture = axes.filter((axis) => axis.category === 'CULTURE')
  const faith = axes.filter((axis) => axis.category === 'FAITH')
  return [
    { key: 'common', title: '通用价值观', tag: '通用', desc: '所有角色都可以选择的价值倾向', axes: common },
    { key: 'culture', title: '所属文化特色价值观', tag: '文化特有', desc: '来自角色所属文化，价值倾向受文化尺度约束', axes: culture },
    { key: 'faith', title: '所属信仰特色价值观', tag: '信仰特有', desc: '来自角色所属信仰，价值倾向受信仰尺度约束', axes: faith }
  ].filter((group) => group.axes.length)
    .map((group) => ({ ...group, done: group.axes.filter((axis) => draft.value[axis.id]).length }))
})

const chosenCount = computed(() => (props.axes || []).filter((axis) => draft.value[axis.id]).length)

function tagClass(axis) {
  if (axis.category === 'FAITH') return 'faith'
  if (axis.category === 'CULTURE') return 'specific'
  return ''
}

function chosenOption(axis) {
  return (axis.options || []).find((option) => draft.value[axis.id] === option.id)
}

function optionAllowed(axis, option) {
  const ids = axis.allowedOptionIds
  return !ids || !ids.length || ids.map(Number).includes(Number(option.id))
}

function restrictionText(axis) {
  const ids = axis.allowedOptionIds
  if (!ids || !ids.length) return ''
  const names = (axis.options || [])
    .filter((option) => ids.map(Number).includes(Number(option.id)))
    .map((option) => `${scaleLevel(option.code).label}·${option.name}`)
  return names.length ? `受所属文化 / 信仰尺度限制，仅可选：${names.join('、')}` : ''
}

function levelClass(code) {
  const label = scaleLevel(code).label
  return label === '极端' ? 'extreme' : (label === '中立' ? 'neutral' : 'moderate')
}

function optionEffects(option) {
  return IDEOLOGIES
    .map((item) => ({ ...item, value: Number(option?.[item.key]) || 0 }))
    .filter((item) => item.value !== 0)
}

function signed(value) {
  const num = Number(value) || 0
  return num > 0 ? '+' + num : String(num)
}

function choose(axis, option) {
  if (!optionAllowed(axis, option)) {
    ElMessage.warning(restrictionText(axis) || '该档位超出所属文化 / 信仰允许的范围')
    return
  }
  const next = { ...draft.value }
  if (next[axis.id] === option.id) delete next[axis.id]
  else next[axis.id] = option.id
  draft.value = next
}

function close() {
  emit('update:open', false)
}

function confirm() {
  emit('save', { selections: { ...draft.value } })
  emit('update:open', false)
}
</script>

<style scoped>
.value-dialog-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.value-group {
  margin-bottom: 14px;
}

.value-group-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 8px;
  padding-bottom: 5px;
  border-bottom: 1px solid var(--border);
}

.value-group-title {
  font-size: 13px;
  color: var(--gold);
}

.value-group-desc {
  font-size: 10px;
  color: var(--muted);
}

.value-group-count {
  margin-left: auto;
  font-size: 10px;
  color: var(--muted);
}

.value-axis-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 8px;
}

.vac-title .va-tag.faith {
  border-color: #a855f7;
  color: #c99bff;
}

.value-empty {
  padding: 24px 0;
  text-align: center;
  color: var(--muted);
  font-size: 12px;
}

.dialog-summary {
  float: left;
  font-size: 11px;
  color: var(--muted);
  line-height: 32px;
}

@media (max-width: 900px) {
  .value-axis-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
