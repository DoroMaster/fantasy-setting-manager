<template>
  <div :class="embedded ? 'value-embedded' : 'app-shell value-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">⚖</span>
        <div>
          <h1>价值观编辑</h1>
          <p>FANTASY CODEX · 价值尺度志</p>
        </div>
      </div>
      <div class="topbar-meta">每条轴五档尺度 · 五项理念增减合计为 0</div>
    </header>

    <main class="workspace">
      <!-- 左侧：价值观轴列表 -->
      <aside class="sidebar value-sidebar">
        <div class="panel-head">
          <h2>价值观轴</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="axisCreating" @click="handleCreate">新建</el-button>
        </div>
        <div class="faction-list" v-loading="loading">
          <div
            v-for="axis in axes"
            :key="axis.id"
            class="faction-item value-axis-item"
            :class="{ active: form && form.id === axis.id }"
            @click="selectAxis(axis)"
          >
            <div class="item-title">
              {{ axis.name }}
              <span class="value-category" :class="axis.category !== 'COMMON' ? 'specific' : ''">
                {{ CATEGORY_LABELS[axis.category] || '通用' }}
              </span>
            </div>
            <div class="item-desc">{{ axis.description || '暂无说明' }}</div>
            <div class="item-meta">
              <span class="dev-badge">{{ axis.leftName }} ↔ {{ axis.rightName }}</span>
              <span v-if="axis.enabled === false" class="value-disabled">已停用</span>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(axis)" />
          </div>
          <el-empty v-if="!axes.length && !loading" description="尚无价值观轴" />
        </div>
      </aside>

      <!-- 右侧：编辑区 -->
      <section class="editor">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑价值观轴</h2>
              <p>ID #{{ form.id }} · {{ form.code }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="handleCancel">还原</el-button>
              <span class="autosave-state" :class="axisAuto.status"><i></i>{{ axisStatusText }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="轴名称">
                  <el-input v-model="form.name" maxlength="50" @blur="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="轴代号">
                  <el-input v-model="form.code" maxlength="64" @blur="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="类别">
                  <el-select v-model="form.category" style="width: 100%" @change="onCategoryChange">
                    <el-option label="通用（所有场景可选）" value="COMMON" />
                    <el-option label="文化特有（阵营以该文化为主流文化时开放）" value="CULTURE" />
                    <el-option label="信仰特有（阵营以该信仰为官方信仰时开放）" value="FAITH" />
                    <el-option label="联盟目的特有（采用该目的的联盟可选）" value="ALLIANCE_PURPOSE" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="时代限制">
                  <el-select v-model="form.era" style="width: 100%" placeholder="选择时代" @change="axisAuto.commit()">
                    <el-option v-for="e in eras" :key="e.code" :label="`${e.name}（门槛 ${e.threshold}）`" :value="e.code" />
                  </el-select>
                  <div class="scope-hint">阵营时代不足时不可选择该轴</div>
                </el-form-item>
              </el-col>
              <el-col v-if="form.category === 'CULTURE'" :span="8">
                <el-form-item label="所属文化">
                  <el-select v-model="form.cultureId" filterable style="width: 100%" placeholder="选择文化" @change="axisAuto.commit()">
                    <el-option v-for="c in cultures" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                  <div class="scope-hint">当阵营将该文化设为主流文化时，这条轴才对阵营开放。</div>
                </el-form-item>
              </el-col>
              <el-col v-if="form.category === 'FAITH'" :span="8">
                <el-form-item label="所属信仰">
                  <el-select v-model="form.faithId" filterable style="width: 100%" placeholder="选择信仰" @change="axisAuto.commit()">
                    <el-option v-for="f in faiths" :key="f.id" :label="f.name" :value="f.id" />
                  </el-select>
                  <div class="scope-hint">当阵营将该信仰设为官方信仰时，这条轴才对阵营开放。</div>
                </el-form-item>
              </el-col>
              <el-col v-if="form.category === 'ALLIANCE_PURPOSE'" :span="8">
                <el-form-item label="所属联盟目的">
                  <el-select v-model="form.purposeId" filterable style="width: 100%" placeholder="选择联盟目的" @change="axisAuto.commit()">
                    <el-option v-for="p in alliancePurposes" :key="p.id" :label="p.name" :value="p.id" />
                  </el-select>
                  <div class="scope-hint">只有采用该目的的联盟才能在「联盟价值观」中选择这条轴。</div>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="左端倾向">
                  <el-input v-model="form.leftName" maxlength="30" @blur="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="右端倾向">
                  <el-input v-model="form.rightName" maxlength="30" @blur="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="说明">
                  <el-input v-model="form.description" placeholder="这条轴表达的相对关系" @blur="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="展示顺序">
                  <el-input-number v-model="form.sortOrder" :min="0" :max="999" style="width: 100%" @change="axisAuto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="6">
                <el-form-item label="启用">
                  <div class="value-switch"><el-switch v-model="form.enabled" @change="axisAuto.commit()" /></div>
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <div class="section-card">
            <div class="section-title">
              <span class="section-icon">✧</span> 五档尺度
              <small>每项增减必须在 -10 ~ 10，五项合计为 0</small>
              <div class="total-badge">
                <span>尺度数量</span>
                <strong>{{ form.options.length }}</strong>
              </div>
            </div>

            <div class="value-scale-legend">
              <span v-for="level in scaleLevelList" :key="level.code">
                <strong>{{ level.label }}</strong> · {{ level.hint }}
              </span>
            </div>
            <div class="value-scale-grid">
              <div
                v-for="(option, index) in form.options"
                :key="option.id || option.code"
                class="value-scale-card"
                :class="['level-' + scaleLevel(option.code).label, { invalid: ideologyEnabled && vectorSum(option) !== 0 }]"
              >
                <div class="value-scale-head">
                  <span class="value-scale-index">{{ index + 1 }}</span>
                  <el-input v-model="option.name" size="small" class="value-scale-name-input" @blur="saveOption(option)" />
                  <span class="value-scale-level">{{ scaleLevel(option.code).label }}</span>
                </div>
                <el-input
                  v-model="option.description"
                  type="textarea"
                  :rows="2"
                  size="small"
                  resize="none"
                  class="value-scale-explain"
                  placeholder="说明这一档尺度代表什么倾向"
                  @blur="saveOption(option)"
                />
                <div v-if="ideologyEnabled" class="value-scale-inputs">
                  <label v-for="item in IDEOLOGIES" :key="item.key" :style="{ '--accent': item.color, '--glow': item.glow }">
                    <span>{{ item.label }}</span>
                    <el-input-number
                      v-model="option[item.key]"
                      :min="-10"
                      :max="10"
                      :controls="false"
                      size="small"
                      class="value-scale-number"
                      @change="saveOption(option)"
                    />
                  </label>
                </div>
                <div v-if="ideologyEnabled" class="value-scale-foot">
                  <span>五项合计</span>
                  <strong :class="vectorSum(option) === 0 ? 'valid' : 'invalid'">{{ vectorSum(option) }}</strong>
                  <span
                    class="scale-autosave-hint"
                    :class="currentOption?.id === option.id ? optionAuto.status : ''"
                  >{{ currentOption?.id === option.id ? (AUTOSAVE_STATUS_TEXT[optionAuto.status] || '失焦即保存') : '失焦即保存' }}</span>
                </div>
              </div>
            </div>
            <div class="readonly-note">
              极端与一般应为相反倾向，中立档全为 0。文本框失焦或数值变化后自动保存；文化 / 信仰特有轴在对应页面生效，联盟目的特有轴在采用该目的的联盟「联盟价值观」中生效。
            </div>
          </div>
        </template>

        <el-empty v-else description="从左侧选择价值观轴，或点击「新建」" />
      </section>
    </main>

  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  listValueAxes, createValueAxis, updateValueAxis, deleteValueAxis, updateValueOption
} from '../api/value'
import { listCultures } from '../api/culture'
import { listFaiths } from '../api/faith'
import { listAlliancePurposes } from '../api/alliance'
import { listEras } from '../api/era'
import { ERAS as eraFallback } from '../utils/eras'
import { IDEOLOGIES } from '../utils/ideologies'
import { ideologyEnabled } from '../utils/globalConfig'
import {
  CATEGORY_LABELS, SCALE_LEVELS, buildSymmetricOptions,
  emptyVector, scaleLevel, vectorSum
} from '../utils/values'

defineProps({
  embedded: { type: Boolean, default: false }
})

const axes = ref([])
const cultures = ref([])
const faiths = ref([])
const alliancePurposes = ref([])
const eras = ref(eraFallback)
const loading = ref(false)
const form = ref(null)
const currentOption = ref(null)

// 轴信息与五档尺度统一自动保存：文本框失焦、选择变更即提交
const axisAuto = createAutoSaver({
  label: '价值观轴',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先创建价值观轴'
    if (!value.name || !value.code || !value.leftName || !value.rightName) return '轴名称、代号与两端倾向必须填写'
    if (value.category === 'CULTURE' && !value.cultureId) return '文化特有轴必须指定所属文化'
    if (value.category === 'FAITH' && !value.faithId) return '信仰特有轴必须指定所属信仰'
    if (value.category === 'ALLIANCE_PURPOSE' && !value.purposeId) return '联盟目的特有轴必须指定所属联盟目的'
    return true
  },
  build: (value) => {
    const payload = { ...value }
    delete payload.options
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateValueAxis(payload.id, payload),
  onSaved: () => loadAxes(form.value?.id),
  restore: (snapshot) => {
    if (form.value?.id) form.value = { ...snapshot }
  }
})

const optionAuto = createAutoSaver({
  label: '尺度',
  read: () => currentOption.value,
  validate: (value) => {
    if (!value) return '请先选择尺度'
    if (!ideologyEnabled.value) return true
    return vectorSum(value) === 0 ? true : '五项增减合计必须为 0，请调整后再离开输入框'
  },
  build: (value) => ({
    id: value.id,
    name: value.name,
    description: value.description,
    destruction: value.destruction,
    fusion: value.fusion,
    order: value.order,
    reason: value.reason,
    nature: value.nature
  }),
  save: (payload) => {
    const { id, ...body } = payload
    return updateValueOption(form.value.id, id, body)
  },
  onSaved: () => loadAxes(form.value?.id),
  restore: (snapshot) => {
    if (currentOption.value) Object.assign(currentOption.value, snapshot)
  }
})

// 新建轴立即落库：默认零值五档，创建后用编辑区自动保存逐项完善
const axisCreator = createAutoCreator({
  label: '价值观轴',
  create: () => createValueAxis(emptyAxis()),
  onCreated: async (created) => {
    await loadAxes(created.id)
    axisAuto.reset()
    optionAuto.reset()
  }
})

const axisStatusText = computed(() => AUTOSAVE_STATUS_TEXT[axisAuto.status.value] || '')
const axisCreating = computed(() => axisCreator.creating.value)

const scaleLevelList = computed(() => Object.entries(SCALE_LEVELS).map(([code, level]) => ({ code, ...level })))

function emptyAxis() {
  const seed = {
    name: '未命名价值观轴',
    code: `NEW_AXIS_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`.toUpperCase(),
    description: '',
    category: 'COMMON',
    era: 'TRIBE',
    cultureId: null,
    faithId: null,
    purposeId: null,
    leftName: '左端',
    rightName: '右端',
    sortOrder: axes.value.length + 1,
    enabled: true
  }
  return { ...seed, options: buildSymmetricOptions(seed, emptyVector()) }
}

function clone(value) {
  return JSON.parse(JSON.stringify(value))
}

async function loadAxes(keepId) {
  loading.value = true
  try {
    axes.value = await listValueAxes()
    const target = axes.value.find((axis) => axis.id === keepId)
    form.value = target ? clone(target) : null
  } catch (e) {
    ElMessage.error('加载价值观轴失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function selectAxis(axis) {
  form.value = clone(axis)
  axisAuto.reset()
  optionAuto.reset()
}

function handleCancel() {
  const target = axes.value.find((axis) => axis.id === form.value?.id)
  form.value = target ? clone(target) : null
  axisAuto.reset()
  optionAuto.reset()
}

function onCategoryChange() {
  const category = form.value.category
  if (category !== 'CULTURE') form.value.cultureId = null
  if (category !== 'FAITH') form.value.faithId = null
  if (category !== 'ALLIANCE_PURPOSE') form.value.purposeId = null
  axisAuto.commit()
}

function saveOption(option) {
  currentOption.value = option
  optionAuto.commit()
}

function handleCreate() {
  axisCreator.create()
}

async function handleDelete(axis) {
  try {
    await ElMessageBox.confirm(
      `确定删除价值观轴「${axis.name}」吗？阵营、文化与联盟对该轴的选择也会一并清除。`,
      '删除价值观轴',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deleteValueAxis(axis.id)
    ElMessage.success('价值观轴已删除')
    if (form.value?.id === axis.id) form.value = null
    await loadAxes(form.value?.id)
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

onMounted(async () => {
  try {
    const list = await listEras()
    if (Array.isArray(list) && list.length) eras.value = list
  } catch { /* 沿用内置时代兜底常量 */ }
  await loadAxes()
  try {
    const [cultureRows, faithRows, purposeRows] = await Promise.all([
      listCultures(), listFaiths(), listAlliancePurposes()
    ])
    cultures.value = cultureRows || []
    faiths.value = faithRows || []
    alliancePurposes.value = purposeRows || []
  } catch (e) {
    ElMessage.error('加载价值观适用范围列表失败：' + e.message)
  }
})
</script>

<style scoped>
.scope-hint { margin-top: 6px; font-size: 10px; color: var(--muted); line-height: 1.5; }
.value-embedded { height: 100%; min-height: 0; display: flex; }
.value-embedded .workspace { flex: 1; min-height: 0; }
</style>
