<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">✦</span>
        <div>
          <h1>奇幻设定管理器</h1>
          <p>FANTASY CODEX · 阵营志</p>
        </div>
      </div>
      <div class="topbar-meta">世界建构控制台 · 第一卷</div>
    </header>

    <main class="workspace">
      <!-- 左侧：阵营列表 -->
      <aside class="sidebar">
        <div class="panel-head">
          <h2>阵营列表</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="factionCreating" @click="handleCreate">新建</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="factionSearch" placeholder="搜索阵营名称或简介" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list" v-loading="loading">
          <div
            v-for="f in filteredFactions"
            :key="f.id"
            class="faction-item"
            :class="{ active: current && current.id === f.id }"
            @click="selectFaction(f)"
          >
            <div class="item-title">{{ f.name }}</div>
            <div class="item-desc">{{ f.description || '暂无描述' }}</div>
            <div class="item-meta">
              <span class="dev-badge">社会发展度 {{ f.socialDevelopment }}</span>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(f)" />
          </div>
          <el-empty v-if="!filteredFactions.length && !loading" :description="factionSearch ? '没有匹配的阵营' : '尚无阵营，创建一个吧'" />
        </div>
      </aside>

      <!-- 右侧：编辑区 -->
      <section class="editor faction-editor">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑阵营</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="handleCancel">关闭</el-button>
              <span class="autosave-state" :class="auto.status"><i></i>{{ autoStatusText }}</span>
            </div>
          </div>

          <el-form :model="form" label-position="top" class="edit-form">
            <el-tabs v-model="activeSection" class="faction-section-tabs"
                     :class="{ 'unit-tabs-active': activeSection === 'unit' }">
              <el-tab-pane name="basic">
                <template #label>基础设定</template>
            <!-- 基本信息 -->
            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="阵营名称" prop="name">
                    <el-input v-model="form.name" placeholder="例如：苍穹议会" maxlength="50" @blur="auto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="阵营简介">
                    <el-input v-model="form.description" placeholder="用一句话描述这个阵营" @blur="auto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 政体 -->
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">⚜</span> 政体
                <small>组织形态 · 权力制度 · 议政制度</small>
              </div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="组织形态">
                    <div class="polity-field" @click="openPicker('organizationForm', 'ORGANIZATION_FORM', '选择组织形态')">
                      <span v-if="form.organizationForm" class="polity-field-name">{{ form.organizationForm }}</span>
                      <span v-else class="polity-field-placeholder">点击从组织形态图谱中选择</span>
                      <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                    </div>
                    <div v-if="form.organizationForm && !form.organizationFormId" class="legacy-hint">
                      旧值：{{ form.organizationForm }}（点击可建立关联）
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="权力制度">
                    <div class="polity-field" @click="openPicker('powerSystem', 'POWER_SYSTEM', '选择权力制度')">
                      <span v-if="form.powerSystem" class="polity-field-name">{{ form.powerSystem }}</span>
                      <span v-else class="polity-field-placeholder">点击从权力制度图谱中选择</span>
                      <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                    </div>
                    <div v-if="form.powerSystem && !form.powerSystemId" class="legacy-hint">
                      旧值：{{ form.powerSystem }}（点击可建立关联）
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="议政制度">
                    <div class="polity-field" @click="openPicker('councilSystem', 'COUNCIL_SYSTEM', '选择议政制度')">
                      <span v-if="form.councilSystem" class="polity-field-name">{{ form.councilSystem }}</span>
                      <span v-else class="polity-field-placeholder">点击从议政制度图谱中选择</span>
                      <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                    </div>
                    <div v-if="form.councilSystem && !form.councilSystemId" class="legacy-hint">
                      旧值：{{ form.councilSystem }}（点击可建立关联）
                    </div>
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 社会发展：五维模式展示理念明细，直录模式直接录入数值 -->
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">✧</span> 社会发展
                <small>{{ ideologyEnabled ? '五项有效理念由政体、科技、价值观与联盟共同决定，此处仅作展示' : '当前为直录模式，社会发展度直接录入' }}</small>
                <span v-if="form" class="era-chip" :style="{ '--era-color': eraColor(factionEra) }">
                  当前时代：<b>{{ eraName(factionEra) }}</b><span class="era-range">{{ eraRange(factionEra) }}</span>
                </span>
                <div class="total-badge">
                  <span>社会发展度</span>
                  <strong>{{ developmentTotal }}</strong>
                </div>
              </div>
              <div class="progress-track" title="按全局配置的时代阈值推导当前时代">
                <div class="progress-fill" :style="{ width: Math.min(100, Math.max(0, developmentTotal) / 100 * 100) + '%' }"></div>
              </div>
              <template v-if="ideologyEnabled">
              <div class="development-layout">
                <div class="radar-panel">
                  <svg class="radar-svg" viewBox="0 0 260 260" role="img" aria-label="五项有效理念五维图">
                    <g class="radar-grid">
                      <polygon v-for="(poly, index) in radarGrid" :key="'grid-' + index" :points="poly" />
                      <line
                        v-for="axis in radarAxes"
                        :key="'axis-' + axis.key"
                        :x1="radarCenter"
                        :y1="radarCenter"
                        :x2="axis.x"
                        :y2="axis.y"
                      />
                      <polygon class="radar-zero" :points="radarZeroRing" />
                    </g>
                    <polygon class="radar-area" :points="radarData.points" />
                    <circle
                      v-for="point in radarData.items"
                      :key="'point-' + point.key"
                      :cx="point.x"
                      :cy="point.y"
                      r="4.5"
                      :fill="point.color"
                      stroke="rgba(255,255,255,.85)"
                      stroke-width="1.2"
                    >
                      <title>{{ point.label }} {{ point.value }}</title>
                    </circle>
                    <text
                      v-for="point in radarData.items"
                      :key="'label-' + point.key"
                      class="radar-label"
                      :x="point.labelX"
                      :y="point.labelY"
                      :text-anchor="point.anchor"
                      :fill="point.labelColor"
                      stroke="rgba(13,15,28,.9)"
                      stroke-width="3"
                      paint-order="stroke fill"
                    >{{ point.label }} {{ point.value }}</text>
                  </svg>
                  <div class="radar-caption">虚线为零值基准，越向外表示该理念越强</div>
                </div>
                <div class="ideology-grid ideology-readonly development-values">
                  <div
                    v-for="item in ideologyFields"
                    :key="item.key"
                    class="ideology-item"
                    :style="{ '--accent': item.color, '--glow': item.glow }"
                  >
                    <div class="ideology-head">
                      <span class="ideology-name">{{ item.label }}</span>
                      <strong class="effective-value">{{ combinedIdeology[item.key] }}</strong>
                    </div>
                    <div class="readonly-track">
                      <div
                        class="readonly-polity"
                        :style="{ width: Math.min(100, Math.max(0, polityContribution[item.key]) * 5) + '%' }"
                      ></div>
                      <div
                        class="readonly-value"
                        :style="{ width: Math.min(100, Math.max(0, valueContribution[item.key]) * 5) + '%' }"
                      ></div>
                      <div
                        class="readonly-bonus"
                        :style="{ width: Math.min(100, Math.max(0, techState.bonus[item.key] || 0) * 5) + '%', background: item.color, boxShadow: item.glow }"
                      ></div>
                      <div
                        class="readonly-alliance"
                        :style="{ width: Math.min(100, Math.max(0, allianceContribution[item.key]) * 5) + '%' }"
                      ></div>
                    </div>
                    <div class="source-formula">
                      <span class="source-part source-polity">政体 <b>{{ signed(polityContribution[item.key]) }}</b></span>
                      <span class="source-op">+</span>
                      <span class="source-part source-value">价值观 <b>{{ signed(valueContribution[item.key]) }}</b></span>
                      <span class="source-op">+</span>
                      <span class="source-part source-tech">科技 <b>{{ signed(techState.bonus[item.key] || 0) }}</b></span>
                      <span class="source-op">+</span>
                      <span class="source-part source-alliance">联盟 <b>{{ signed(allianceContribution[item.key]) }}</b></span>
                    </div>
                  </div>
                </div>
              </div>
              <div class="development-legend">
                <span><i class="legend-swatch polity"></i>政体贡献</span>
                <span><i class="legend-swatch value"></i>价值观增减</span>
                <span><i class="legend-swatch tech"></i>科技产出（按理念配色）</span>
                <span><i class="legend-swatch alliance"></i>联盟加成</span>
              </div>
              <div class="readonly-note">每项理念 = 政体贡献 + 价值观增减 + 科技产出 + 联盟加成；社会发展度为五项有效理念之和。进度条按来源分段，负值不计入条宽。</div>
              </template>
              <div v-else class="direct-development">
                <el-form-item label="社会发展度（直录）">
                  <el-input-number
                    v-model="form.manualSocialDevelopment"
                    :min="0" :max="1000" :step="1"
                    controls-position="right"
                    @change="auto.commit()"
                  />
                </el-form-item>
                <p class="direct-hint">关闭社会理念后，政体、科技、价值观与联盟不再参与发展度计算；时代仍按全局配置的阈值推导。原五维数据保留，重新开启后自动恢复计算口径。</p>
              </div>
            </div>

              </el-tab-pane>
              <el-tab-pane name="culture">
                <template #label>文化<span v-if="cultureCount" class="tab-count">{{ cultureCount }}</span></template>
                <FactionCultureSection
                  :faction-id="form?.id"
                  @count-change="cultureCount = $event"
                  @cultures-change="onCulturesChanged"
                />
              </el-tab-pane>
              <el-tab-pane name="faith">
                <template #label>信仰<span v-if="faithCount" class="tab-count">{{ faithCount }}</span></template>
                <FactionFaithSection
                  :faction-id="form?.id"
                  @count-change="faithCount = $event"
                  @faiths-change="onFaithChanged"
                />
              </el-tab-pane>
              <el-tab-pane name="values">
                <template #label>价值观<span v-if="valueProgress.total" class="tab-count">{{ valueProgress.done }}/{{ valueProgress.total }}</span></template>
            <!-- 价值观：每条轴一张卡片，左右两列分布，卡内五档可选 -->
            <div class="section-card values-section">
              <div class="section-title">
                <span class="section-icon">⚖</span> 价值观
                <small>一条价值观轴一张紧凑卡片；每条轴选一档，五档增减合计为 0</small>
                <IdeologySummary v-if="ideologyEnabled" :values="valueContribution" label="价值观理念" />
                <span v-else class="mode-badge">直录模式：理念增减不参与社会发展度</span>
                <div class="total-badge">
                  <span>已选择</span>
                  <strong>{{ valueProgress.done }}/{{ valueProgress.total }}</strong>
                </div>
                <span class="autosave-state value-save-state" :class="valueAuto.status"><i></i>{{ valueStatusText }}</span>
              </div>
              <div class="values-scale-legend">
                <span
                  v-for="level in scaleLevelList"
                  :key="level.code"
                ><strong>{{ level.label }}</strong> · {{ level.hint }}</span>
              </div>

              <div v-if="availableValueAxes.length" class="value-axis-grid">
                <article
                  v-for="axis in availableValueAxes"
                  :key="axis.id"
                  class="value-axis-card"
                  :class="{ chosen: !!valueDraft[axis.id] }"
                >
                  <div class="vac-head">
                    <div class="vac-title">
                      <strong>{{ axis.name }}</strong>
                      <span class="va-tag" :class="{ specific: axis.category !== 'COMMON' }">
                        {{ CATEGORY_LABELS[axis.category] || '通用' }}
                      </span>
                      <span class="va-tag era-tag" :class="{ locked: !eraAllows(axis) }">
                        {{ eraName(axis.era || 'TRIBE') }}时代
                      </span>
                    </div>
                    <p class="vac-desc">{{ axis.description || '暂无轴说明' }}</p>
                    <div class="vac-direction">
                      <span>{{ axis.leftName }}</span><span>↔</span><span>{{ axis.rightName }}</span>
                    </div>
                    <div v-if="scaleRestrictionText(axis)" class="vac-restriction">
                      ⚠ {{ scaleRestrictionText(axis) }}
                    </div>
                  </div>
                  <div class="vac-scales">
                    <button
                      v-for="option in axis.options || []"
                      :key="option.id"
                      type="button"
                      class="vac-scale"
                      :class="[levelClass(option.code), {
                        active: valueDraft[axis.id] === option.id,
                        locked: !isOptionAllowed(axis, option)
                      }]"
                      :disabled="!isOptionAllowed(axis, option)"
                      :title="isOptionAllowed(axis, option)
                        ? (option.description || '暂无说明')
                        : (scaleRestrictionText(axis) || '该尺度超出主流 / 官方文化或主流 / 国教派系允许的范围')"
                      @click="chooseValue(axis, option)"
                    >
                      <span class="vac-scale-level" :class="levelClass(option.code)">{{ scaleLevel(option.code).label }}</span>
                      <strong class="vac-scale-name">{{ option.name }}</strong>
                      <span class="vac-scale-bar">
                        <span :style="{ width: scaleLevel(option.code).strength / 2 * 100 + '%' }"></span>
                      </span>
                    </button>
                  </div>
                  <div class="vac-explain">
                    <template v-if="chosenOptionOf(axis)">
                      <span class="vac-explain-label">当前尺度 · {{ chosenOptionOf(axis).name }}</span>
                      <span class="vac-explain-text">{{ chosenOptionOf(axis).description || '暂无说明' }}</span>
                      <div class="vac-effect-row">
                        <span class="vac-effect-title">产生的社会理念</span>
                        <span
                          v-for="v in optionEffects(chosenOptionOf(axis))"
                          :key="v.key"
                          class="vac-effect"
                          :style="ideologyValueStyle(v, v.value)"
                        >{{ v.label }} {{ signed(v.value) }}</span>
                        <span v-if="!optionEffects(chosenOptionOf(axis)).length" class="muted">中立尺度，不产生理念增减</span>
                      </div>
                    </template>
                    <span v-else class="muted">点击上方任一尺度完成选择，说明与理念增减会显示在这里</span>
                  </div>
                </article>
              </div>
              <el-empty v-else description="暂无可用价值观轴" />

              <div class="readonly-note">
                五档从「极端 A → 一般 A → 中立 → 一般 B → 极端 B」表示同一对立关系上的倾向强度，点击档位即保存；说明文字解释每档代表什么。所选尺度会并入上方社会发展的五项有效理念。
              </div>
            </div>

              </el-tab-pane>
              <el-tab-pane name="tech" class="tech-pane">
                <template #label>科技<span v-if="selectedTechNames.length" class="tab-count">{{ selectedTechNames.length }}</span></template>
            <!-- 科技树：原弹窗内容直接内嵌到主页面 -->
            <div class="section-card tech-section">
              <div class="section-title">
                <span class="section-icon">⌬</span> 科技树
                <small>点击节点研发或取消，科技按其设定的理念产出结算，解锁受阵营有效理念限制</small>
                <span class="autosave-state" :class="techAuto.status"><i></i>{{ techStatusText }}</span>
                <IdeologySummary :values="techState.bonus" label="科技理念" />
              </div>
              <div v-if="basicSaving" class="tech-hint">阵营设定正在保存，请稍候再研发科技</div>
              <FactionTechSection
                :nodes="techNodes"
                :trees="techTrees"
                :selected-ids="form ? form.techIds || [] : []"
                :base="polityContribution"
                :disabled="!form?.id || basicSaving"
                @selected="onTechsPicked"
              />
            </div>

              </el-tab-pane>
              <el-tab-pane name="race">
                <template #label>种族<span v-if="raceCount" class="tab-count">{{ raceCount }}</span></template>
            <!-- 种族构成 -->
            <FactionRaceSection :faction-id="form?.id" @count-change="raceCount = $event" />
              </el-tab-pane>
              <el-tab-pane name="diplomacy">
                <template #label>外交<span v-if="diplomacyCount" class="tab-count">{{ diplomacyCount }}</span></template>
                <FactionDiplomacySection
                  :faction-id="form?.id"
                  :stance-id="form?.diplomacyStanceId"
                  @stance-change="onDiplomacyStanceChanged"
                  @count-change="diplomacyCount = $event"
                />
              </el-tab-pane>
              <el-tab-pane name="alliance">
                <template #label>联盟<span v-if="allianceCount" class="tab-count">{{ allianceCount }}</span></template>
                <FactionAllianceSection
                  :faction-id="form?.id"
                  @count-change="allianceCount = $event"
                  @bonus-change="onAllianceBonusChanged"
                />
              </el-tab-pane>
              <el-tab-pane name="war">
                <template #label>事件</template>
                <WarTimelineSection :party-type="'FACTION'" :party-id="form?.id" :embed="true" />
              </el-tab-pane>
              <el-tab-pane name="unit">
                <template #label>单位库<span v-if="unitCount" class="tab-count">{{ unitCount }}</span></template>
                <FactionUnitSection :faction-id="form?.id" @count-change="unitCount = $event" />
              </el-tab-pane>
              <el-tab-pane name="equipment">
                <template #label>装备库<span v-if="equipmentCount" class="tab-count">{{ equipmentCount }}</span></template>
                <FactionEquipmentSection :faction-id="form?.id" @count-change="equipmentCount = $event" />
              </el-tab-pane>
            </el-tabs>
          </el-form>
        </template>

        <el-empty v-else description="从左侧选择阵营，或点击「新建」开始铸造" />
      </section>
    </main>

    <!-- 政体图谱选择弹窗 -->
    <PolityPickerDialog
      v-model:open="pickerOpen"
      :type="pickerConfig.type"
      :title="pickerConfig.title"
      :current-id="pickerConfig.currentId"
      :effective="techState.effective"
      :faction-era="eraOf(form?.socialDevelopment || 0)"
      :researched-tech-ids="form?.techIds || []"
      :tech-nodes="techNodes"
      @selected="onPolityPicked"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, ArrowRight, Search } from '@element-plus/icons-vue'
import { listFactions, getFaction, createFaction, updateFaction, deleteFaction, setFactionTechs } from '../api/faction'
import { listPolityNodes } from '../api/polity'
import { listTechNodes, listTechTrees } from '../api/tech'
import { listAvailableValueAxes, setFactionValues } from '../api/value'
import PolityPickerDialog from '../components/PolityPickerDialog.vue'
import FactionTechSection from '../components/FactionTechSection.vue'
import FactionRaceSection from '../components/FactionRaceSection.vue'
import FactionCultureSection from '../components/FactionCultureSection.vue'
import FactionFaithSection from '../components/FactionFaithSection.vue'
import FactionDiplomacySection from '../components/FactionDiplomacySection.vue'
import FactionAllianceSection from '../components/FactionAllianceSection.vue'
import WarTimelineSection from '../components/WarTimelineSection.vue'
import FactionUnitSection from '../components/FactionUnitSection.vue'
import FactionEquipmentSection from '../components/FactionEquipmentSection.vue'
import IdeologySummary from '../components/IdeologySummary.vue'
import { IDEOLOGIES, ideologyValueStyle } from '../utils/ideologies'
import { eraOf, eraIndexOf, eraName, eraRange, eraColor } from '../utils/eras'
import { simulateTechs, TECH_KEYS } from '../utils/techTree'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { ideologyEnabled } from '../utils/globalConfig'
import {
  CATEGORY_LABELS, SCALE_LEVELS, scaleLevel,
  valueContribution as sumValueContribution,
  valueProgress as calcValueProgress
} from '../utils/values'

const factions = ref([])
const current = ref(null)
const form = ref(null)
const loading = ref(false)
const factionSearch = ref('')
const activeSection = ref('basic')
const raceCount = ref(0)
const cultureCount = ref(0)
const faithCount = ref(0)
const diplomacyCount = ref(0)
const allianceCount = ref(0)
const allianceBonusOverride = ref(null)
const unitCount = ref(0)
const equipmentCount = ref(0)

// 列表随数据量增长：按名称/简介即时过滤，不改变原始列表与当前选中
const filteredFactions = computed(() => {
  const q = factionSearch.value.trim().toLowerCase()
  if (!q) return factions.value
  return factions.value.filter((f) =>
    (f.name || '').toLowerCase().includes(q) ||
    (f.description || '').toLowerCase().includes(q)
  )
})

// 政体 DAG 选择弹窗状态
const pickerOpen = ref(false)
const pickerConfig = ref({ field: '', type: '', title: '', currentId: null })

// 政体节点缓存（三类图谱），用于实时计算政体理念贡献
const polityNodes = ref({ ORGANIZATION_FORM: [], POWER_SYSTEM: [], COUNCIL_SYSTEM: [] })

// 科技树状态：图谱直接内嵌在「科技」标签页
const techNodes = ref([])
const techTrees = ref([])
const formSnapshot = ref('')

// 价值观状态：一条轴一张卡片、左右两列展示；点击档位即按轴自动保存
const valueAxes = ref([])
const valueDraft = ref({})

// 统一自动保存：文本框失焦 / 选择项确认后立即提交
const auto = createAutoSaver({
  label: '阵营设定',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先铸造阵营，再编辑设定'
    return (value.name || '').trim() ? true : '阵营名称不能为空'
  },
  save: (payload) => updateFaction(payload.id, payload),
  onSaved: (saved) => {
    current.value = saved
    form.value = { ...saved }
    formSnapshot.value = JSON.stringify(saved)
    allianceBonusOverride.value = null
    loadFactions()
    resetValueDraft()
  },
  restore: (snapshot) => {
    if (form.value?.id) form.value = { ...snapshot }
  }
})

const valueAuto = createAutoSaver({
  label: '价值观',
  read: () => (form.value?.id ? draftIds.value : null),
  validate: (ids) => (form.value?.id && ids?.length) ? true : '请先铸造阵营并选择一档尺度',
  save: (ids) => setFactionValues(form.value.id, ids),
  onSaved: (saved) => {
    Object.assign(form.value, saved)
    current.value = saved
    formSnapshot.value = JSON.stringify(saved)
    loadFactions()
    resetValueDraft()
  }
})

// 科技研发纳入统一自动保存：点击节点后按整棵树立即提交
const techAuto = createAutoSaver({
  label: '科技树',
  read: () => (form.value?.id ? (form.value.techIds || []) : null),
  validate: (ids) => (form.value?.id && Array.isArray(ids)) ? true : '请先创建阵营',
  save: (ids) => setFactionTechs(form.value.id, ids),
  onSaved: (saved) => {
    Object.assign(form.value, saved)
    current.value = saved
    formSnapshot.value = JSON.stringify(saved)
    loadFactions()
  },
  restore: (snapshot) => {
    if (form.value?.id) form.value.techIds = [...snapshot]
  }
})

const factionCreator = createAutoCreator({
  label: '阵营',
  create: () => createFaction(emptyForm()),
  onCreated: async (created) => {
    await loadFactions()
    selectFaction(created)
  }
})

const autoStatusText = computed(() => AUTOSAVE_STATUS_TEXT[auto.status.value] || '')
const valueStatusText = computed(() => AUTOSAVE_STATUS_TEXT[valueAuto.status.value] || '')
const techStatusText = computed(() => AUTOSAVE_STATUS_TEXT[techAuto.status.value] || '')
const basicSaving = computed(() => auto.saving.value)
const factionCreating = computed(() => factionCreator.creating.value)

const ideologyFields = IDEOLOGIES
const scaleLevelList = Object.entries(SCALE_LEVELS).map(([code, level]) => ({ code, ...level }))

// 阵营引用的三个政体节点，其五项理念值累加即为政体贡献
const polityContribution = computed(() => {
  const result = {}
  for (const key of TECH_KEYS) result[key] = 0
  const ids = [
    form.value?.organizationFormId,
    form.value?.powerSystemId,
    form.value?.councilSystemId
  ].filter((id) => id != null)
  const seen = new Set()
  for (const type of Object.keys(polityNodes.value)) {
    for (const node of polityNodes.value[type]) {
      if (!ids.some((id) => Number(id) === Number(node.id)) || seen.has(Number(node.id))) continue
      seen.add(Number(node.id))
      for (const key of TECH_KEYS) result[key] += Number(node[key]) || 0
    }
  }
  return result
})

// 以政体贡献为起点叠加科技产出（与后端校验同构）
const techState = computed(() => simulateTechs(techNodes.value, form.value?.techIds || [], polityContribution.value))

// 后端按「通用轴 + 主流文化特有的轴」返回，前端直接展示，不再自行按阵营过滤
const availableValueAxes = computed(() => valueAxes.value)

const draftIds = computed(() => Object.values(valueDraft.value).map(Number))
const valueContribution = computed(() => sumValueContribution(availableValueAxes.value, draftIds.value))
const valueProgress = computed(() => calcValueProgress(availableValueAxes.value, draftIds.value))

// 联盟加成来自后端阵营计算属性；联盟标签页刷新后可由子组件覆盖，避免停留在旧数据
const ALLIANCE_FIELD = {
  destruction: 'allianceDestruction',
  fusion: 'allianceFusion',
  order: 'allianceOrder',
  reason: 'allianceReason',
  nature: 'allianceNature'
}
const allianceContribution = computed(() => {
  const result = {}
  for (const key of TECH_KEYS) {
    const override = allianceBonusOverride.value?.[key]
    const fieldValue = form.value?.[ALLIANCE_FIELD[key]]
    result[key] = Number(override ?? fieldValue ?? 0)
  }
  return result
})

function onAllianceBonusChanged(bonus) {
  allianceBonusOverride.value = bonus
}

// 五项有效理念 = 政体贡献 + 科技产出 + 价值观增减 + 联盟加成，与后端 getSocialDevelopment 同构
const combinedIdeology = computed(() => {
  const result = {}
  for (const key of TECH_KEYS) {
    result[key] = (techState.value.effective[key] || 0)
      + (valueContribution.value[key] || 0)
      + (allianceContribution.value[key] || 0)
  }
  return result
})
const effectiveTotal = computed(() => TECH_KEYS.reduce(
  (sum, key) => sum + (combinedIdeology.value[key] || 0), 0))
const developmentTotal = computed(() => ideologyEnabled.value
  ? effectiveTotal.value
  : (Number(form.value?.manualSocialDevelopment) || 0))

// 五维图：以 0 为虚线基准，按当前最强/最弱理念自适应刻度
const radarCenter = 130
const radarRadius = 84
const radarExtent = computed(() => {
  const values = TECH_KEYS.map((key) => combinedIdeology.value[key] || 0)
  return { min: Math.min(0, ...values), max: Math.max(10, ...values) }
})
function radarPoint(index, ratio) {
  const angle = -Math.PI / 2 + index * Math.PI * 2 / TECH_KEYS.length
  return {
    x: radarCenter + Math.cos(angle) * radarRadius * ratio,
    y: radarCenter + Math.sin(angle) * radarRadius * ratio
  }
}
function radarRatio(value) {
  const { min, max } = radarExtent.value
  return (value - min) / (max - min || 1)
}
function radarPolygon(ratio) {
  return TECH_KEYS.map((_, index) => {
    const point = radarPoint(index, ratio)
    return `${point.x.toFixed(2)},${point.y.toFixed(2)}`
  }).join(' ')
}
const radarGrid = computed(() => [0.25, 0.5, 0.75, 1].map(radarPolygon))
const radarZeroRing = computed(() => radarPolygon(radarRatio(0)))
const radarAxes = computed(() => IDEOLOGIES.map((item, index) => ({ ...item, ...radarPoint(index, 1) })))
const radarData = computed(() => {
  const items = IDEOLOGIES.map((item, index) => {
    const value = combinedIdeology.value[item.key] || 0
    const point = radarPoint(index, radarRatio(value))
    const label = radarPoint(index, 1.22)
    return {
      ...item,
      value,
      x: point.x,
      y: point.y,
      labelX: label.x,
      labelY: label.y,
      anchor: label.x > radarCenter + 4 ? 'start' : (label.x < radarCenter - 4 ? 'end' : 'middle'),
      labelColor: item.key === 'fusion' ? '#cfd3dc' : item.color
    }
  })
  return {
    items,
    points: items.map((item) => `${item.x.toFixed(2)},${item.y.toFixed(2)}`).join(' ')
  }
})

function chosenOptionOf(axis) {
  return (axis.options || []).find((option) => valueDraft.value[axis.id] === option.id)
}

/** 主流 / 官方文化与主流 / 国教派系在该轴上的选择取交集决定可选尺度；白名单为空表示五档全开 */
// 阵营当前时代由社会发展度推导
const factionEra = computed(() => eraOf(developmentTotal.value))

function eraAllows(axis) {
  return eraIndexOf(axis?.era || 'TRIBE') <= eraIndexOf(factionEra.value)
}

function isOptionAllowed(axis, option) {
  if (!eraAllows(axis)) return false
  const ids = axis?.allowedOptionIds
  return !ids || !ids.length || ids.map(Number).includes(Number(option?.id))
}

function scaleRestrictionText(axis) {
  if (!eraAllows(axis)) {
    return `属于${eraName(axis.era || 'TRIBE')}时代，阵营当前为${eraName(factionEra.value)}时代，尚不可选`
  }
  const ids = axis?.allowedOptionIds
  if (!ids || !ids.length) return ''
  const names = (axis.options || [])
    .filter((option) => ids.map(Number).includes(Number(option.id)))
    .map((option) => `${scaleLevel(option.code).label}·${option.name}`)
  return names.length ? `受主流 / 官方文化或主流 / 国教派系尺度限制，仅可选：${names.join('、')}` : ''
}

/** 数值展示：正值显式带 +，零值显示 0 */
function signed(value) {
  const num = Number(value) || 0
  return num > 0 ? '+' + num : String(num)
}

/** 选中尺度产生的五项社会理念（仅非零，保留理念配色） */
function optionEffects(option) {
  return IDEOLOGIES
    .map((item) => ({ ...item, value: Number(option?.[item.key]) || 0 }))
    .filter((item) => item.value !== 0)
}

function levelClass(code) {
  const label = scaleLevel(code).label
  return label === '极端' ? 'extreme' : (label === '中立' ? 'neutral' : 'moderate')
}

function chooseValue(axis, option) {
  if (!isOptionAllowed(axis, option)) {
    ElMessage.warning(scaleRestrictionText(axis) || '该尺度超出主流 / 官方文化或主流 / 国教派系允许的范围')
    return
  }
  valueDraft.value = { ...valueDraft.value, [axis.id]: option.id }
  // 点击档位即按轴提交，后端只替换该轴，其他轴保持不变
  valueAuto.commit()
}

/** 切换阵营或保存后，用后端已保存的选择重建草稿 */
function resetValueDraft() {
  const draft = {}
  const ids = new Set((form.value?.valueIds || []).map(Number))
  for (const axis of availableValueAxes.value) {
    const option = (axis.options || []).find((item) => ids.has(Number(item.id)))
    if (option) draft[axis.id] = option.id
  }
  valueDraft.value = draft
}

const selectedTechNames = computed(() => {
  const ids = form.value?.techIds || []
  return ids
    .map((id) => techNodes.value.find((n) => Number(n.id) === Number(id))?.name)
    .filter(Boolean)
})

function emptyForm() {
  return {
    name: '未命名阵营',
    description: '',
    organizationForm: '',
    powerSystem: '',
    councilSystem: '',
    organizationFormId: null,
    powerSystemId: null,
    councilSystemId: null,
    destruction: 0,
    fusion: 0,
    order: 0,
    reason: 0,
    nature: 0
  }
}

// 打开对应类型的政体图谱选择弹窗
function openPicker(field, type, title) {
  pickerConfig.value = {
    field,
    type,
    title,
    currentId: form.value[field + 'Id']
  }
  pickerOpen.value = true
}

// 弹窗选中节点后立即保存，无需再点「保存设定」
function onPolityPicked(node) {
  const field = pickerConfig.value.field
  form.value[field] = node.name
  form.value[field + 'Id'] = node.id
  auto.commit()
}

async function loadPolityNodes() {
  try {
    const [org, power, council] = await Promise.all([
      listPolityNodes('ORGANIZATION_FORM'),
      listPolityNodes('POWER_SYSTEM'),
      listPolityNodes('COUNCIL_SYSTEM')
    ])
    polityNodes.value = {
      ORGANIZATION_FORM: org,
      POWER_SYSTEM: power,
      COUNCIL_SYSTEM: council
    }
  } catch (e) {
    ElMessage.error('加载政体图谱失败：' + e.message)
  }
}

async function loadTechNodes() {
  try {
    const [nodes, trees] = await Promise.all([listTechNodes(), listTechTrees()])
    techNodes.value = nodes
    techTrees.value = trees
  } catch (e) {
    ElMessage.error('加载科技树失败：' + e.message)
  }
}

// 内嵌图谱点击节点后交给统一自动保存器，后端会重新校验前置与理念限制
function onTechsPicked(ids) {
  if (!form.value?.id) return
  form.value.techIds = [...ids]
  techAuto.commit()
}

async function loadValueAxes(factionId) {
  try {
    valueAxes.value = await listAvailableValueAxes(factionId)
    resetValueDraft()
  } catch (e) {
    ElMessage.error('加载价值观轴失败：' + e.message)
  }
}

// 文化 / 信仰归属变化后，特有轴可能增减，刷新阵营详情与可用轴
async function refreshAfterScopeChange() {
  if (!form.value?.id) return
  try {
    const saved = await getFaction(form.value.id)
    // 只同步价值观选择相关字段，避免覆盖基础设定里尚未落库的编辑
    Object.assign(form.value, {
      valueIds: saved.valueIds,
      valueDestruction: saved.valueDestruction,
      valueFusion: saved.valueFusion,
      valueOrder: saved.valueOrder,
      valueReason: saved.valueReason,
      valueNature: saved.valueNature
    })
    await loadValueAxes(saved.id)
  } catch (e) {
    ElMessage.error('刷新价值观轴失败：' + e.message)
  }
}
const onCulturesChanged = refreshAfterScopeChange

// 信仰构成（主流 / 国教）变化后刷新可用轴与档位白名单
async function onFaithChanged(config) {
  faithCount.value = (config?.faiths || []).length
  await refreshAfterScopeChange()
}

function onDiplomacyStanceChanged(saved) {
  if (!saved || !form.value || form.value.id !== saved.id) return
  form.value.diplomacyStanceId = saved.diplomacyStanceId
  current.value = saved
  formSnapshot.value = JSON.stringify(saved)
  loadFactions()
}

async function loadFactions() {
  loading.value = true
  try {
    factions.value = await listFactions()
  } catch (e) {
    ElMessage.error('加载阵营列表失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function selectFaction(faction) {
  current.value = faction
  form.value = { ...faction }
  formSnapshot.value = JSON.stringify(faction)
  auto.reset()
  valueAuto.reset()
  techAuto.reset()
  faithCount.value = 0
  allianceCount.value = 0
  allianceBonusOverride.value = null
  unitCount.value = 0
  equipmentCount.value = 0
  // 可用轴取决于该阵营的主流 / 官方文化与主流 / 国教派系，切换阵营后重新拉取
  await loadValueAxes(faction.id)
}

// 新建即落库并拿到真实 ID，编辑器随后完全走自动保存
function handleCreate() {
  factionCreator.create()
}

function handleCancel() {
  current.value = null
  form.value = null
  formSnapshot.value = ''
  auto.reset()
  valueAuto.reset()
  techAuto.reset()
  valueDraft.value = {}
  allianceCount.value = 0
  allianceBonusOverride.value = null
}

async function handleDelete(faction) {
  try {
    await ElMessageBox.confirm(
      `确定要删除阵营「${faction.name}」吗？此操作不可撤销。`,
      '删除阵营',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deleteFaction(faction.id)
    ElMessage.success('阵营已删除')
    if (current.value && current.value.id === faction.id) {
      current.value = null
      form.value = null
    }
    await loadFactions()
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

onMounted(() => {
  loadFactions()
  loadPolityNodes()
  loadTechNodes()
  loadValueAxes()
})
</script>

<style scoped>
/* 面向大量阵营：侧栏收窄、列表项紧凑，编辑区获得更多空间 */
.sidebar { width: 280px; }
.faction-list { padding: 8px 10px; }
.faction-item { padding: 10px 14px; margin-bottom: 6px; }
.item-title { font-size: 14px; margin-bottom: 3px; }
.item-meta { margin-top: 7px; }

/* 社会发展栏的当前时代徽标：按时代配色，附带发展度区间 */
.era-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border: 1px solid var(--era-color);
  border-radius: 12px;
  background: rgba(255, 255, 255, .04);
  color: var(--era-color);
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0;
  white-space: nowrap;
}
.era-chip b { font-size: 13px; }
.era-range {
  padding-left: 6px;
  border-left: 1px solid var(--era-color);
  color: var(--muted);
  font-size: 11px;
}

/* 编辑区改为 flex 三段：标题与标签栏固定，仅标签内容滚动 */
.faction-editor {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0;
}
.faction-editor > .editor-head {
  flex-shrink: 0;
  padding: 20px 32px 14px;
  margin-bottom: 0;
  border-bottom: 1px solid var(--border);
}
.faction-editor > .editor-head h2 { font-size: 20px; }
.faction-editor :deep(.el-form) {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}
.faction-editor .faction-section-tabs {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}
.faction-section-tabs :deep(.el-tabs__header) {
  flex-shrink: 0;
  margin-bottom: 0;
  padding: 0 32px;
}
.faction-section-tabs :deep(.el-tabs__nav-wrap::after) { background: var(--border); }
.faction-section-tabs :deep(.el-tabs__content) {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 32px 24px;
}
/* 单位库：标签内容区交给单位列表与编辑器各自滚动 */
.faction-section-tabs.unit-tabs-active :deep(.el-tabs__content) {
  display: flex;
  overflow: hidden;
}
.faction-section-tabs.unit-tabs-active :deep(.el-tab-pane) {
  width: 100%;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}
@media (max-width: 1100px) {
  .faction-section-tabs.unit-tabs-active :deep(.el-tabs__content) { display: block; overflow-y: auto; }
}
.tab-count {
  margin-left: 6px; font-size: 10px; color: var(--muted);
  background: rgba(255, 255, 255, .06); border-radius: 10px; padding: 1px 6px;
}

/* 价值观：三列紧凑卡片，减少纵向占用以一屏显示更多轴 */
.faction-section-tabs :deep(.values-section) { padding: 14px 16px; margin-bottom: 12px; }
.faction-section-tabs :deep(.values-section .section-title),
.faction-section-tabs :deep(.tech-section .section-title) { flex-wrap: wrap; margin-bottom: 10px; }
/* 理念合计已占据右侧留白，统计徽标紧随其后即可 */
.faction-section-tabs :deep(.values-section .section-title .total-badge) { margin-left: 12px; }
.faction-section-tabs :deep(.values-scale-legend) { padding: 6px 9px; margin-top: 0; gap: 3px 10px; font-size: 10px; }
.faction-section-tabs :deep(.value-axis-grid) {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 8px;
}
.faction-section-tabs :deep(.vac-head) { padding: 8px 10px 6px; }
.faction-section-tabs :deep(.vac-title strong) { font-size: 12px; }
.faction-section-tabs :deep(.vac-desc) {
  margin: 3px 0;
  font-size: 10px;
  line-height: 1.35;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}
.faction-section-tabs :deep(.vac-direction) { font-size: 10px; }
.faction-section-tabs :deep(.vac-restriction) { margin-top: 3px; font-size: 9px; line-height: 1.35; }
.faction-section-tabs :deep(.vac-scales) { grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 4px; padding: 8px; }
.faction-section-tabs :deep(.vac-scale) { gap: 3px; padding: 6px 3px; }
.faction-section-tabs :deep(.vac-scale-name) { font-size: 10px; }
.faction-section-tabs :deep(.vac-explain) { padding: 6px 9px; font-size: 10px; line-height: 1.4; }
.faction-section-tabs :deep(.vac-explain-text) {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}
.faction-section-tabs :deep(.vac-effect-row) { margin-top: 4px; gap: 2px 6px; }
.faction-section-tabs :deep(.values-section .readonly-note) { margin-top: 10px; }
.direct-development { padding: 8px 0 4px; }
.direct-development .el-form-item { margin-bottom: 8px; }
.direct-hint { margin: 4px 0 0; font-size: 12px; color: var(--muted-foreground); }
.mode-badge { font-size: 11px; padding: 2px 8px; border-radius: 999px; background: var(--status-warning-surface); color: var(--status-warning); }

/* 科技标签：内容撑满标签页剩余高度，画布自适应，页面不产生滚动条 */
.faction-section-tabs :deep(.tech-pane) {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.faction-section-tabs :deep(.tech-pane .tech-section) {
  flex: 1;
  min-height: 0;
  margin-bottom: 0;
  display: flex;
  flex-direction: column;
}
.faction-section-tabs :deep(.tech-pane .faction-tech-section) { flex: 1; min-height: 0; }
@media (max-width: 1400px) {
  .faction-section-tabs :deep(.value-axis-grid) { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 1000px) {
  .faction-section-tabs :deep(.value-axis-grid) { grid-template-columns: minmax(0, 1fr); }
}
</style>
