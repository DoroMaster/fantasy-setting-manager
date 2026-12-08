<template>
  <div class="section-card faction-race-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">⚜</span> 种族构成
      <small>主体种族 + 次要种族，按比例绘制饼图；未列入的种族采用预设权利</small>
      <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再配置种族构成。</div>

    <template v-else>
      <!-- 构成编辑：先主体、后次要，均通过树形弹窗选择 -->
      <div v-if="!config.mainRaceId" class="selection-hint">请先选择主体种族，再添加次要种族。</div>
      <div class="race-picker-bar">
        <div class="picker-field main-field">
          <div class="field-label">主体种族</div>
          <div class="picker-trigger main-trigger" :class="{ placeholder: !config.mainRaceId }" @click="mainPickerOpen = true">
            <span class="field-mark">◆</span>
            <span class="field-text">{{ config.mainRaceId ? mainRaceName : '选择主体种族' }}</span>
            <span class="trigger-arrow">▾</span>
          </div>
        </div>
        <div class="picker-field minor-field">
          <div class="field-label">次要种族（可多选）</div>
          <div
            class="picker-trigger"
            :class="{ placeholder: !minorityIds.length, disabled: !config.mainRaceId }"
            @click="openMinorityPicker"
          >
            <span class="field-mark">◇</span>
            <span v-if="!config.mainRaceId" class="field-text">请先选择主体种族</span>
            <span v-else-if="!minorityIds.length" class="field-text">点击选择次要种族</span>
            <span v-else class="trigger-tags">
              <template v-for="(m, i) in config.minorities" :key="m.raceId">
                <span v-if="i < 3" class="trigger-tag">{{ m.raceName || m.raceId }}</span>
              </template>
              <span v-if="config.minorities.length > 3" class="trigger-more">+{{ config.minorities.length - 3 }}</span>
            </span>
            <span class="field-count">{{ minorityIds.length }} 个</span>
            <span class="trigger-arrow">▾</span>
          </div>
        </div>
      </div>

      <!-- 树形种族选择弹窗：排列方式与种族管理页一致 -->
      <RaceTreePickerDialog
        :open="mainPickerOpen"
        title="选择主体种族"
        mode="single"
        :races="races"
        :selected-id="config.mainRaceId"
        :disabled-ids="minorityIds"
        @update:open="mainPickerOpen = $event"
        @selected="onMainSelected"
      />
      <RaceTreePickerDialog
        :open="minorityPickerOpen"
        title="选择次要种族"
        mode="multiple"
        :races="races"
        :selected-ids="minorityIds"
        :disabled-ids="config.mainRaceId ? [config.mainRaceId] : []"
        @update:open="minorityPickerOpen = $event"
        @selected="onMinoritiesSelected"
      />

      <!-- 饼图 + 比例表 -->
      <div class="race-composition">
        <div class="pie-panel">
          <svg class="pie-svg" viewBox="0 0 200 200" role="img" aria-label="种族人口占比饼图">
            <circle v-for="(seg, i) in pieSegments" :key="'bg-' + i" cx="100" cy="100" r="70"
              fill="none" :stroke="seg.color" stroke-width="30"
              :stroke-dasharray="`${seg.dash} ${circumference - seg.dash}`"
              :stroke-dashoffset="-seg.offset" transform="rotate(-90 100 100)" />
            <circle cx="100" cy="100" r="52" fill="rgba(13,15,28,.85)" />
            <text x="100" y="94" text-anchor="middle" class="pie-center-label">已分配</text>
            <text x="100" y="118" text-anchor="middle" class="pie-center-value">{{ config.assignedRatio }}%</text>
          </svg>
          <div class="pie-caption">{{ config.otherRatio > 0 ? '其余 ' + config.otherRatio + '% 为其他种族' : '占比合计 100%' }}</div>
        </div>
        <div class="ratio-table">
          <div class="ratio-row main-row">
            <span class="ratio-swatch" :style="{ background: MAIN_COLOR }"></span>
            <span class="ratio-name">{{ mainRaceName || '主体种族' }}</span>
            <span class="ratio-role">主体</span>
            <el-slider :model-value="config.mainRatio ?? 0" :min="0" :max="100" :show-tooltip="false"
              class="ratio-slider" @input="(v) => onRatioInput('main', null, v)" @change="onRatioCommit" />
            <span class="ratio-value">{{ config.mainRatio ?? 0 }}%</span>
          </div>
          <div v-for="entry in config.minorities || []" :key="entry.raceId" class="ratio-row">
            <span class="ratio-swatch" :style="{ background: colorFor(entry.raceId) }"></span>
            <span class="ratio-name">{{ entry.raceName || entry.raceId }}</span>
            <span class="ratio-role">次要</span>
            <el-slider :model-value="entry.ratio ?? 0" :min="0" :max="100" :show-tooltip="false"
              class="ratio-slider" @input="(v) => onRatioInput('minority', entry.raceId, v)" @change="onRatioCommit" />
            <span class="ratio-value">{{ entry.ratio ?? 0 }}%</span>
          </div>
          <div class="ratio-row other-row">
            <span class="ratio-swatch" :style="{ background: OTHER_COLOR }"></span>
            <span class="ratio-name">其他种族</span>
            <span class="ratio-role">预设</span>
            <span class="ratio-value">{{ config.otherRatio }}%</span>
          </div>
          <div v-if="ratioHint" class="ratio-hint" :class="ratioHint.kind">{{ ratioHint.text }}</div>
        </div>
      </div>

      <!-- 种族权利配置 -->
      <div class="race-rights-config">
        <el-tabs v-model="rightsScope" class="rights-scope-tabs">
          <el-tab-pane label="主体种族" name="main" />
          <el-tab-pane label="次要种族" name="minority" />
          <el-tab-pane label="预设次要种族权利" name="preset" />
        </el-tabs>

        <template v-if="rightsScope === 'minority'">
          <div v-if="(config.minorities || []).length" class="minority-tabs">
            <button
              v-for="entry in config.minorities"
              :key="entry.raceId"
              type="button"
              class="minority-tab"
              :class="{ active: Number(activeMinorityId) === Number(entry.raceId) }"
              @click="selectMinority(entry.raceId)"
            >
              <span class="tab-dot" :style="{ background: colorFor(entry.raceId) }"></span>
              <span class="tab-name">{{ entry.raceName || entry.raceId }}</span>
              <span class="tab-ratio">{{ entry.ratio || 0 }}%</span>
            </button>
          </div>
          <el-empty v-else description="请先在上方添加次要种族" :image-size="50" />
          <div v-if="activeMinorityId" class="minority-preset-bar">
            <div class="preset-copy-actions">
              <el-button type="primary" plain size="small" :loading="presetSaving" @click="copyMinorityToPreset">
                次要 → 预设：复制当前权利
              </el-button>
              <el-button type="success" plain size="small" :loading="presetApplying" @click="copyPresetToMinority">
                预设 → 次要：应用预设
              </el-button>
            </div>
            <span>「次要 → 预设」覆盖预设供未列入的种族使用；「预设 → 次要」用预设覆盖「{{ activeMinorityName }}」当前的权利设置。</span>
          </div>
        </template>

        <div v-if="currentScopeReady" class="rights-grid">
          <div
            v-for="right in availableRights"
            :key="right.id"
            class="right-config-card"
            :class="{ locked: !isRightUnlocked(right) }"
          >
            <div class="rc-head">
              <strong>{{ right.name }}</strong>
              <span v-if="!isRightUnlocked(right)" class="rc-locked-tag">未解锁</span>
            </div>
            <p class="rc-desc">{{ right.description || '暂无说明' }}</p>
            <el-select
              :model-value="currentChoices[right.id] ?? null"
              clearable
              placeholder="不设置"
              style="width:100%"
              :disabled="!isRightUnlocked(right)"
              @change="(v) => onChoiceChange(right.id, v)"
            >
              <el-option v-for="opt in right.options || []" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
            <div v-if="chosenOptionDesc(right)" class="rc-chosen-desc">{{ chosenOptionDesc(right) }}</div>
          </div>
          <el-empty v-if="!availableRights.length" description="尚未配置种族权利，请到「社会发展 → 政体」添加" :image-size="50" />
        </div>
        <div class="readonly-note" v-if="currentScopeReady">
          选中档位后自动保存并解锁后续权利。解锁关系在「社会发展 → 政体 → 种族权利」中配置。
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getFactionRaces, saveFactionRaces, saveFactionRaceRights } from '../api/faction'
import { listRaces } from '../api/race'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import RaceTreePickerDialog from './RaceTreePickerDialog.vue'

const props = defineProps({ factionId: [Number, String] })
const emit = defineEmits(['count-change'])

const MAIN_COLOR = '#d8b45a'
const OTHER_COLOR = '#5b6382'
const PALETTE = ['#3b82f6', '#22c55e', '#e5484d', '#8b5cf6', '#06b6d4', '#f59e0b', '#ec4899', '#84cc16']

const races = ref([])
const config = ref(emptyConfig())
const raceCount = computed(() =>
  (config.value.mainRaceId ? 1 : 0) + (config.value.minorities || []).length
)
watch(raceCount, (count) => emit('count-change', count), { immediate: true })
const loading = ref(false)
const rightsScope = ref('main')
const activeMinorityId = ref(null)
const presetSaving = ref(false)
const presetApplying = ref(false)
const choicesDraft = ref({})
const mainPickerOpen = ref(false)
const minorityPickerOpen = ref(false)

function emptyConfig() {
  return {
    factionId: null, mainRaceId: null, mainRaceName: null, mainRatio: 100,
    mainRights: {}, minorities: [], presetRights: {},
    assignedRatio: 0, otherRatio: 100, availableRights: []
  }
}
function clone(value) { return JSON.parse(JSON.stringify(value ?? null)) }

const mainRaceName = computed(() => config.value.mainRaceName
  || races.value.find((r) => r.id === config.value.mainRaceId)?.name || '主体种族')
const minorityIds = computed(() => (config.value.minorities || []).map((m) => m.raceId))

// 由主体/次要比例统一推导合计与剩余，避免增删种族后数值不一致
function recalculateRatios() {
  const assigned = (config.value.mainRatio || 0)
    + (config.value.minorities || []).reduce((s, m) => s + (m.ratio || 0), 0)
  config.value.assignedRatio = assigned
  config.value.otherRatio = Math.max(0, 100 - assigned)
}

const ratioHint = computed(() => {
  if (!config.value.mainRaceId) return null
  const assigned = config.value.assignedRatio || 0
  // 允许不凑满 100%；未分配部分自动归为「其他种族」，但合计不能超过 100%
  if (assigned > 100) return { kind: 'error', text: `占比合计 ${assigned}%，已超过 100%，请下调。` }
  if (assigned === 100) return { kind: 'ok', text: '种族占比合计 100%。' }
  return { kind: 'info', text: `种族占比合计 ${assigned}%，其余 ${100 - assigned}% 计为其他种族（无需填满）。` }
})

const circumference = 2 * Math.PI * 70

const pieSegments = computed(() => {
  const segs = []
  const total = Math.max(100, config.value.assignedRatio || 0)
  let offset = 0
  const add = (ratio, color) => {
    if (!ratio || ratio <= 0) return
    const dash = ratio / total * circumference
    segs.push({ dash, offset, color })
    offset += dash
  }
  add(config.value.mainRatio || 0, MAIN_COLOR)
  for (const entry of config.value.minorities || []) add(entry.ratio, colorFor(entry.raceId))
  add(config.value.otherRatio || 0, OTHER_COLOR)
  return segs
})

function colorFor(raceId) {
  const idx = (Number(raceId) - 1) % PALETTE.length
  return PALETTE[idx < 0 ? 0 : idx]
}

const sectionAuto = createAutoSaver({
  label: '阵营种族',
  read: () => (props.factionId ? config.value : null),
  validate: (value) => {
    if (!props.factionId) return '请先创建阵营'
    if (!value.mainRaceId) return '请选择主体种族'
    if ((value.assignedRatio || 0) > 100) return '种族占比之和不能超过 100'
    return true
  },
  build: (value) => ({
    mainRaceId: value.mainRaceId,
    mainRatio: value.mainRatio || 0,
    minorities: (value.minorities || []).map((m) => ({ raceId: m.raceId, ratio: m.ratio || 0 }))
  }),
  save: (payload) => saveFactionRaces(props.factionId, payload),
  onSaved: (saved) => applyConfig(saved),
  restore: (snapshot) => { config.value = clone(snapshot) }
})

const rightsAuto = createAutoSaver({
  label: '种族权利',
  read: () => (props.factionId && currentScopeReady.value ? choicesDraft.value : null),
  validate: () => true,
  build: (value) => ({ raceId: currentRaceId.value, choices: value }),
  save: (payload) => saveFactionRaceRights(props.factionId, payload),
  onSaved: (saved) => applyConfig(saved),
  restore: () => {}
})

const sectionStatus = computed(() => sectionAuto.status.value)
const sectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[sectionAuto.status.value] || '')

const currentRaceId = computed(() => {
  if (rightsScope.value === 'main') return config.value.mainRaceId
  if (rightsScope.value === 'preset') return 0
  return activeMinorityId.value
})
const currentScopeReady = computed(() => {
  if (rightsScope.value === 'main') return !!config.value.mainRaceId
  if (rightsScope.value === 'preset') return true
  return !!activeMinorityId.value
})
const availableRights = computed(() => config.value.availableRights || [])
const activeMinorityName = computed(() =>
  (config.value.minorities || []).find((m) => Number(m.raceId) === Number(activeMinorityId.value))?.raceName
    || races.value.find((r) => Number(r.id) === Number(activeMinorityId.value))?.name
    || '当前次要种族'
)
const currentChoices = computed(() => {
  if (rightsScope.value === 'main') return choicesDraft.value
  if (rightsScope.value === 'preset') return choicesDraft.value
  return choicesDraft.value
})

// 解锁链：从根权利出发，按已选档位的 unlockRightIds 迭代扩散
const unlockedRightIds = computed(() => {
  const rights = availableRights.value
  const optionMap = {}
  for (const right of rights) for (const opt of right.options || []) optionMap[opt.id] = opt
  const unlockable = new Set()
  for (const opt of Object.values(optionMap)) {
    const ids = parseUnlock(opt.unlockRightIds)
    ids.forEach((id) => unlockable.add(id))
  }
  const reachable = new Set()
  for (const right of rights) if (!unlockable.has(right.id)) reachable.add(right.id)
  let changed = true
  while (changed) {
    changed = false
    for (const choice of Object.values(choicesDraft.value)) {
      if (choice == null) continue
      const opt = optionMap[choice]
      if (!opt) continue
      for (const id of parseUnlock(opt.unlockRightIds)) {
        // 注意：JS 的 Set.add() 返回 Set 本身（永远 truthy），不能用返回值判断是否新增
        if (!reachable.has(id)) {
          reachable.add(id)
          changed = true
        }
      }
    }
  }
  return reachable
})

function isRightUnlocked(right) { return unlockedRightIds.value.has(right.id) }
function parseUnlock(json) {
  if (!json) return []
  try {
    const v = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(v) ? v.map(Number) : []
  } catch { return [] }
}
function chosenOptionDesc(right) {
  const id = choicesDraft.value[right.id]
  if (id == null) return ''
  return (right.options || []).find((o) => o.id === id)?.description || ''
}

function applyConfig(saved) {
  if (!saved) return
  config.value = { ...emptyConfig(), ...clone(saved) }
  if (config.value.mainRaceId && (config.value.mainRatio == null || config.value.mainRatio === 0)) {
    config.value.mainRatio = 100
  }
  recalculateRatios()
  resetRightsDraft()
}

function resetRightsDraft() {
  if (rightsScope.value === 'main') choicesDraft.value = { ...(config.value.mainRights || {}) }
  else if (rightsScope.value === 'preset') choicesDraft.value = { ...(config.value.presetRights || {}) }
  else {
    const entry = (config.value.minorities || []).find((m) => Number(m.raceId) === Number(activeMinorityId.value))
    choicesDraft.value = { ...(entry?.rights || {}) }
  }
  rightsAuto.reset()
}

function onMainChange(id) {
  config.value.mainRaceId = id
  // 首次选中主体种族时默认 100%；清空主体则连带清空次要种族
  if (id && (config.value.mainRatio == null || config.value.mainRatio === 0)) {
    config.value.mainRatio = 100
  }
  if (!id) {
    config.value.minorities = []
    config.value.mainRatio = 0
    activeMinorityId.value = null
    recalculateRatios()
    // 主体为空时不提交，避免校验失败回滚本地清空状态
    return
  }
  recalculateRatios()
  sectionAuto.commit()
}

function onMinoritiesChange(ids) {
  if (!config.value.mainRaceId) return
  const keep = (config.value.minorities || []).filter((m) => ids.includes(m.raceId))
  const existing = new Set(keep.map((m) => m.raceId))
  for (const id of ids) {
    // 次要种族默认 0%，由滑块调整
    if (!existing.has(id)) keep.push({ raceId: id, raceName: races.value.find((r) => r.id === id)?.name, ratio: 0, rights: {} })
  }
  config.value.minorities = keep
  // 当前选中的次要种族被移除时，自动切到第一个，避免权利配置区无内容
  if (!keep.some((m) => Number(m.raceId) === Number(activeMinorityId.value))) {
    activeMinorityId.value = keep[0]?.raceId || null
    resetRightsDraft()
  }
  recalculateRatios()
  sectionAuto.commit()
}

function selectMinority(raceId) {
  activeMinorityId.value = raceId
  resetRightsDraft()
}

// 树形弹窗选择回调
function onMainSelected(race) {
  onMainChange(race.id)
}

function openMinorityPicker() {
  if (!config.value.mainRaceId) return
  minorityPickerOpen.value = true
}

function onMinoritiesSelected(ids) {
  onMinoritiesChange(ids)
}

// 拖动时实时更新数值与饼图，松手后统一提交保存；上限为 100 减去其他种族已占比例
function onRatioInput(scope, raceId, value) {
  const others = (scope === 'minority' ? (config.value.mainRatio || 0) : 0)
    + (config.value.minorities || []).reduce(
      (sum, m) => sum + (scope === 'minority' && Number(m.raceId) === Number(raceId) ? 0 : (m.ratio || 0)),
      0
    )
  const ratio = Math.max(0, Math.min(Number(value) || 0, Math.max(0, 100 - others)))
  if (scope === 'main') {
    config.value.mainRatio = ratio
  } else {
    const entry = (config.value.minorities || []).find((m) => Number(m.raceId) === Number(raceId))
    if (entry) entry.ratio = ratio
  }
  recalculateRatios()
}

function onRatioCommit() {
  sectionAuto.commit()
}

function onChoiceChange(rightId, optionId) {
  if (optionId == null || optionId === '') delete choicesDraft.value[rightId]
  else choicesDraft.value = { ...choicesDraft.value, [rightId]: optionId }
  rightsAuto.commit()
}

function normalizeChoices(value) {
  const choices = {}
  for (const [rightId, optionId] of Object.entries(value || {})) {
    if (optionId != null && optionId !== '') choices[rightId] = optionId
  }
  return choices
}

// 次要 → 预设：把当前次要种族的权利设置复制为预设（raceId=0）
async function copyMinorityToPreset() {
  if (!props.factionId || !activeMinorityId.value) return
  const name = activeMinorityName.value
  try {
    await ElMessageBox.confirm(
      `将「${name}」当前的权利设置复制到预设次要种族权利？原有预设会被覆盖。`,
      '次要 → 预设',
      { confirmButtonText: '确 定', cancelButtonText: '取 消', type: 'warning' }
    )
    presetSaving.value = true
    // 先确保当前次要种族已有的改动已落库，避免复制后被返回的服务端配置覆盖
    if (rightsScope.value === 'minority') await rightsAuto.commit()
    const saved = await saveFactionRaceRights(props.factionId, {
      raceId: 0,
      choices: normalizeChoices(choicesDraft.value)
    })
    applyConfig(saved)
    ElMessage.success(`已将「${name}」的权利设置复制到预设`)
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('复制到预设失败：' + e.message)
  } finally {
    presetSaving.value = false
  }
}

// 预设 → 次要：用预设权利覆盖当前次要种族的权利设置
async function copyPresetToMinority() {
  if (!props.factionId || !activeMinorityId.value) return
  const name = activeMinorityName.value
  const choices = normalizeChoices(config.value.presetRights)
  const count = Object.keys(choices).length
  try {
    await ElMessageBox.confirm(
      count
        ? `将预设次要种族权利（${count} 项）复制到「${name}」？该种族原有权利设置会被覆盖。`
        : `当前预设未设置任何权利档位。继续将清空「${name}」的权利设置。`,
      '预设 → 次要',
      { confirmButtonText: '确 定', cancelButtonText: '取 消', type: 'warning' }
    )
    presetApplying.value = true
    const saved = await saveFactionRaceRights(props.factionId, {
      raceId: activeMinorityId.value,
      choices
    })
    applyConfig(saved)
    ElMessage.success(`已将预设次要种族权利复制到「${name}」`)
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('应用预设失败：' + e.message)
  } finally {
    presetApplying.value = false
  }
}

watch(() => props.factionId, (id) => load(id), { immediate: true })
watch(rightsScope, () => resetRightsDraft())

async function load(id) {
  if (!id) { config.value = emptyConfig(); return }
  loading.value = true
  try {
    const [cfg, raceList] = await Promise.all([getFactionRaces(id), listRaces()])
    races.value = raceList
    config.value = { ...emptyConfig(), ...cfg }
    if (config.value.mainRaceId && (config.value.mainRatio == null || config.value.mainRatio === 0)) {
      config.value.mainRatio = 100
    }
    recalculateRatios()
    activeMinorityId.value = (config.value.minorities || [])[0]?.raceId || null
    resetRightsDraft()
    sectionAuto.reset()
  } catch (e) {
    ElMessage.error('加载种族构成失败：' + e.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.race-composition { display: flex; gap: 24px; align-items: center; margin: 6px 0 18px; }
.pie-panel { flex: 0 0 200px; text-align: center; }
.pie-svg { width: 180px; height: 180px; }
.pie-center-label { font-size: 11px; fill: #8f97b5; }
.pie-center-value { font-size: 22px; font-weight: 700; fill: #d8b45a; }
.pie-caption { font-size: 11px; color: var(--muted); margin-top: 2px; }
.ratio-table { flex: 1; min-width: 0; }
.ratio-row { display: flex; align-items: center; gap: 10px; padding: 3px 10px; margin-bottom: 5px; border: 1px solid var(--border); border-radius: 7px; background: rgba(15,18,34,.5); font-size: 12px; }
.ratio-swatch { width: 10px; height: 10px; border-radius: 3px; flex-shrink: 0; }
.ratio-name { flex: 0 0 96px; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ratio-role { font-size: 10px; color: var(--muted); }
.ratio-slider { flex: 1; min-width: 80px; }
.ratio-value { flex: 0 0 44px; text-align: right; color: var(--gold); font-weight: 600; }
.selection-hint { margin-bottom: 10px; font-size: 11px; color: #e5a13a; }
.race-picker-bar { display: flex; gap: 20px; margin: 10px 0 18px; }
.picker-field { min-width: 0; }
.picker-field.main-field { flex: 0 0 32%; }
.picker-field.minor-field { flex: 1; }
.field-label { margin-bottom: 7px; font-size: 11px; color: var(--muted); letter-spacing: .5px; }
.picker-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 42px;
  padding: 0 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: linear-gradient(180deg, rgba(28, 32, 55, .75), rgba(15, 18, 34, .6));
  font-size: 13px;
  cursor: pointer;
  transition: border-color .15s, box-shadow .15s, background .15s;
}
.picker-trigger:hover:not(.disabled) { border-color: rgba(216, 180, 90, .6); box-shadow: 0 0 0 2px rgba(216, 180, 90, .08); }
.picker-trigger.main-trigger { border-color: rgba(216, 180, 90, .45); }
.picker-trigger.placeholder { color: var(--muted); }
.picker-trigger.disabled { opacity: .55; cursor: not-allowed; }
.field-mark { flex: 0 0 auto; font-size: 12px; color: #6b74a8; }
.main-trigger .field-mark { color: #d8b45a; }
.field-text { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.field-count { flex: 0 0 auto; font-size: 10px; color: var(--muted); }
.trigger-arrow { flex: 0 0 auto; color: var(--gold); font-size: 12px; }
.trigger-tags { display: flex; align-items: center; gap: 4px; flex-wrap: wrap; flex: 1; min-width: 0; }
.trigger-tag { padding: 2px 7px; border: 1px solid rgba(216, 180, 90, .35); border-radius: 8px; color: var(--gold); font-size: 11px; background: rgba(216, 180, 90, .08); }
.trigger-more { font-size: 11px; color: var(--muted); }
.ratio-hint { margin-top: 8px; font-size: 11px; padding: 7px 10px; border-radius: 6px; line-height: 1.5; }
.ratio-hint.ok { color: #6bc98a; background: rgba(107,201,138,.08); border: 1px solid rgba(107,201,138,.3); }
.ratio-hint.info { color: var(--muted); background: rgba(91,99,130,.1); border: 1px solid var(--border); }
.ratio-hint.error { color: #e5484d; background: rgba(229,72,77,.08); border: 1px solid rgba(229,72,77,.3); }

.race-rights-config { margin-top: 10px; }
.rights-scope-tabs .el-tabs__item { color: var(--muted); }
.rights-scope-tabs .el-tabs__item.is-active { color: var(--gold); }
.rights-scope-tabs .el-tabs__active-bar { background-color: var(--gold); }
.minority-tabs { display: flex; flex-wrap: wrap; gap: 8px; margin: 6px 0 14px; }
.minority-tab { display: inline-flex; align-items: center; gap: 7px; padding: 6px 12px; border: 1px solid var(--border); border-radius: 16px; background: rgba(15, 18, 34, .5); color: var(--muted); font-size: 12px; cursor: pointer; transition: border-color .15s, color .15s, background .15s; }
.minority-tab:hover { border-color: rgba(216, 180, 90, .5); color: var(--text); }
.minority-tab.active { border-color: var(--gold); color: var(--gold); background: rgba(216, 180, 90, .12); }
.tab-dot { flex: 0 0 8px; width: 8px; height: 8px; border-radius: 50%; }
.tab-ratio { font-size: 10px; opacity: .7; }
.minority-preset-bar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin: -4px 0 14px; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); font-size: 11px; color: var(--muted); line-height: 1.5; }
.preset-copy-actions { display: inline-flex; gap: 8px; flex-wrap: wrap; }
.rights-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 12px; }
.right-config-card { padding: 12px 14px; border: 1px solid var(--border); border-top: 2px solid #3b82f6; border-radius: 9px; background: rgba(13,15,28,.5); }
.right-config-card.locked { opacity: .55; border-top-color: var(--border); }
.rc-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 5px; }
.rc-head strong { font-size: 13px; }
.rc-locked-tag { font-size: 10px; color: #e5a13a; border: 1px solid #e5a13a; border-radius: 8px; padding: 0 5px; }
.rc-desc { font-size: 11px; line-height: 1.5; color: var(--muted); margin: 0 0 8px; }
.rc-chosen-desc { margin-top: 6px; font-size: 10px; color: #6bc98a; line-height: 1.4; }
</style>
