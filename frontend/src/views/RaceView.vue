<template>
  <div class="app-shell race-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">⚜</span>
        <div>
          <h1>种族设定</h1>
          <p>FANTASY CODEX · 种族志</p>
        </div>
      </div>
      <div class="topbar-meta">亚种须保留主种族至少一项特性 · 特性产生五大社会理念</div>
    </header>

    <div class="race-tabs">
      <button :class="['race-tab-btn', { active: activeTab === 'race' }]" @click="activeTab = 'race'">种族列表</button>
      <button :class="['race-tab-btn', { active: activeTab === 'trait' }]" @click="activeTab = 'trait'">种族特性</button>
      <button :class="['race-tab-btn', { active: activeTab === 'portrait' }]" @click="activeTab = 'portrait'">模板管理</button>
      <button :class="['race-tab-btn', { active: activeTab === 'universal' }]" @click="activeTab = 'universal'">通用部件库</button>
      <span class="race-tabs-meta">{{ races.length }} 个种族 · {{ traits.length }} 项特性 · {{ portraitTemplates.length }} 套模板</span>
    </div>

    <main class="race-body">
      <!-- ==================== 种族管理 ==================== -->
      <template v-if="activeTab === 'race'">
        <aside class="sidebar race-sidebar">
          <div class="panel-head">
            <h2>种族</h2>
            <div class="head-tools">
              <el-button link size="small" @click="toggleExpandAll(false)">收起</el-button>
              <el-button link size="small" @click="toggleExpandAll(true)">展开</el-button>
              <el-button type="primary" size="small" :icon="Plus" :loading="raceCreating" @click="raceCreator.create()">新建</el-button>
            </div>
          </div>
          <div class="list-search">
            <el-input v-model="raceSearch" placeholder="搜索种族名称或描述" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list race-tree-list" v-loading="loading">
            <div
              v-for="row in raceTreeRows"
              :key="row.race.id"
              class="faction-item race-item race-tree-item"
              :class="{ active: raceForm && raceForm.id === row.race.id, 'tree-child': row.depth > 0 }"
              :style="{ marginLeft: row.depth * 14 + 'px' }"
              @click="selectRace(row.race)"
            >
              <button
                v-if="row.hasChildren"
                class="tree-toggle"
                :aria-label="collapsedRaceIds.has(row.race.id) ? '展开亚种' : '折叠亚种'"
                @click.stop="toggleExpand(row.race.id)"
              >{{ collapsedRaceIds.has(row.race.id) ? '▸' : '▾' }}</button>
              <span v-else class="tree-toggle tree-toggle-empty"></span>
              <div class="tree-item-content">
                <div class="item-title">
                  {{ row.race.name }}
                  <span v-if="row.depth > 0" class="race-tag subspecies">亚种</span>
                  <span v-else class="race-tag main">主种族</span>
                  <span v-if="row.childCount" class="tree-child-count">{{ row.childCount }} 亚种</span>
                </div>
                <div class="item-desc">{{ row.race.description || '暂无描述' }}</div>
                <div class="item-meta">
                  <span v-if="row.depth > 0" class="race-parent">↳ {{ row.race.parentName || '未知主种族' }}</span>
                  <span class="race-gender-tag">{{ genderLimitLabel(row.race.genderLimit) }}</span>
                  <span class="dev-badge">{{ (row.race.traitIds || []).length }} 项特性</span>
                </div>
                <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteRace(row.race)" />
              </div>
            </div>
            <el-empty v-if="!raceTreeRows.length && !loading" :description="raceSearch ? '没有匹配的种族' : '尚无种族'" />
          </div>
        </aside>

        <section class="editor">
          <template v-if="raceForm">
            <div class="editor-head">
              <div>
                <h2>编辑种族</h2>
                <p>ID #{{ raceForm.id }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetRace">还原</el-button>
                <span class="autosave-state" :class="raceAutoStatus"><i></i>{{ raceStatusText }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="6">
                  <el-form-item label="种族名称">
                    <el-input v-model="raceForm.name" maxlength="50" @blur="raceAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="性别限制">
                    <el-select
                      v-model="raceForm.genderLimit"
                      style="width: 100%"
                      @change="raceAuto.commit()"
                    >
                      <el-option v-for="g in GENDER_LIMITS" :key="g.value" :label="g.label" :value="g.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="主种族（亚种归属）">
                    <el-select
                      v-model="raceForm.parentId"
                      filterable
                      clearable
                      placeholder="留空表示主种族"
                      style="width: 100%"
                      @change="raceAuto.commit()"
                    >
                      <el-option v-for="r in parentOptions" :key="r.value" :label="r.label" :value="r.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="特性数量">
                    <div class="race-static-count">{{ (raceForm.traitIds || []).length }} 项</div>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="描述">
                    <el-input v-model="raceForm.description" type="textarea" :rows="3" resize="none" placeholder="描述这个种族的起源、外貌与文化" @blur="raceAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
              <div v-if="raceForm.parentId" class="race-hint" :class="keptCount > 0 ? 'ok' : 'warn'">
                <template v-if="keptCount > 0">
                  ✓ 已保留 {{ keptCount }} 项主种族「{{ raceForm.parentName }}」的特性，满足亚种约束。
                </template>
                <template v-else>
                  ⚠ 亚种必须保留至少一个主种族的特性，当前未保留任何「{{ raceForm.parentName }}」的特性。
                </template>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">◉</span> 角色形象
                <small>绑定模板后，该种族的角色可选择头部与身体服饰组合头像</small>
              </div>
              <el-row :gutter="20">
                <el-col :span="16">
                  <el-form-item label="形象模板">
                    <el-select
                      v-model="raceForm.portraitTemplateId"
                      clearable
                      filterable
                      placeholder="未绑定（亚种将自动使用主种族模板）"
                      style="width: 100%"
                      @change="raceAuto.commit()"
                    >
                      <el-option v-for="t in portraitTemplates" :key="t.id" :label="t.name" :value="t.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="模板管理">
                    <el-button size="small" @click="activeTab = 'portrait'">管理头部与身体服饰</el-button>
                  </el-form-item>
                </el-col>
              </el-row>
              <div class="race-hint">模板可复用于多个种族；亚种未单独绑定时，会自动继承主种族的模板。</div>
            </div>

            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">✧</span> 种族特性
                <small>点击特性卡片可跳转到特性管理编辑</small>
              </div>
              <el-select
                v-model="raceForm.traitIds"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                placeholder="选择该种族拥有的特性"
                style="width: 100%"
                @change="raceAuto.commit()"
              >
                <el-option v-for="t in traits" :key="t.id" :label="t.name" :value="t.id">
                  <span>{{ t.name }}</span>
                  <span class="option-type">{{ traitTypeLabel(t.type) }}</span>
                </el-option>
              </el-select>

              <div v-if="conflictPairs.length" class="race-hint error">
                ⚠ 互斥冲突：{{ conflictPairs.map(p => `「${p[0]}」与「${p[1]}」`).join('、') }}，不能同时赋予同一种族。
              </div>

              <div class="trait-chip-grid">
                <div
                  v-for="trait in selectedRaceTraits"
                  :key="trait.id"
                  class="trait-chip"
                  @click="jumpToTrait(trait)"
                >
                  <div class="chip-head">
                    <strong>{{ trait.name }}</strong>
                    <span class="chip-type">{{ traitTypeLabel(trait.type) }}</span>
                  </div>
                  <div class="chip-desc">{{ trait.description || '暂无说明' }}</div>
                  <div v-if="ideologyEnabled" class="chip-effects">
                    <span
                      v-for="item in IDEOLOGIES"
                      :key="item.key"
                      v-show="trait[item.key]"
                      :style="ideologyValueStyle(item, trait[item.key])"
                    >{{ item.label }} {{ trait[item.key] > 0 ? '+' : '' }}{{ trait[item.key] }}</span>
                    <span v-if="effectSum(trait) === 0" class="chip-zero">无理念倾向</span>
                  </div>
                </div>
                <el-empty v-if="!selectedRaceTraits.length" description="尚未选择特性" :image-size="60" />
              </div>
            </div>

            <div v-if="children.length" class="section-card">
              <div class="section-title"><span class="section-icon">⌁</span> 亚种 <small>{{ children.length }} 个</small></div>
              <div class="child-list">
                <span v-for="child in children" :key="child.id" class="child-chip" @click="selectRaceById(child.id)">
                  {{ child.name }} ↗
                </span>
              </div>
            </div>
          </template>
          <el-empty v-else description="从左侧选择种族，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 种族特性 ==================== -->
      <template v-else-if="activeTab === 'trait'">
        <aside class="sidebar race-sidebar">
          <div class="panel-head">
            <h2>种族特性</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="traitCreating" @click="traitCreator.create()">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="traitSearch" placeholder="搜索特性名称或说明" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list" v-loading="loading">
            <div
              v-for="trait in filteredTraits"
              :key="trait.id"
              class="faction-item trait-item"
              :class="{ active: traitForm && traitForm.id === trait.id }"
              @click="selectTrait(trait)"
            >
              <div class="item-title">
                {{ trait.name }}
                <span class="race-tag trait">{{ traitTypeLabel(trait.type) }}</span>
              </div>
              <div class="item-desc">{{ trait.description || '暂无说明' }}</div>
              <div class="item-meta">
                <span class="dev-badge">理念 {{ effectSum(trait) > 0 ? '+' : '' }}{{ effectSum(trait) }}</span>
                <span v-if="(trait.exclusiveIds || []).length" class="race-exclusive">互斥 {{ trait.exclusiveIds.length }}</span>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteTrait(trait)" />
            </div>
            <el-empty v-if="!filteredTraits.length && !loading" :description="traitSearch ? '没有匹配的特性' : '尚无种族特性'" />
          </div>
        </aside>

        <section class="editor">
          <template v-if="traitForm">
            <div class="editor-head">
              <div>
                <h2>编辑种族特性</h2>
                <p>ID #{{ traitForm.id }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetTrait">还原</el-button>
                <span class="autosave-state" :class="traitAutoStatus"><i></i>{{ traitStatusText }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="特性名称">
                    <el-input v-model="traitForm.name" maxlength="50" @blur="traitAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="特性类型">
                    <el-select v-model="traitForm.type" style="width: 100%" @change="traitAuto.commit()">
                      <el-option v-for="t in TRAIT_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="理念总值">
                    <div class="race-static-count" :class="effectSum(traitForm) === 0 ? '' : 'has-value'">
                      {{ effectSum(traitForm) > 0 ? '+' : '' }}{{ effectSum(traitForm) }}
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="描述">
                    <el-input v-model="traitForm.description" type="textarea" :rows="3" resize="none" placeholder="描述这项特性带来的影响" @blur="traitAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div v-if="ideologyEnabled" class="section-card">
              <div class="section-title">
                <span class="section-icon">✧</span> 产生的社会理念
                <small>每项 -10 ~ 10，负数表示逆向倾向</small>
              </div>
              <div class="race-ideology-grid">
                <div v-for="item in IDEOLOGIES" :key="item.key" class="race-ideology-item" :style="{ '--accent': item.color, '--glow': item.glow }">
                  <span class="race-ideology-label">{{ item.label }}</span>
                  <el-input-number
                    v-model="traitForm[item.key]"
                    :min="IDEOLOGY_MIN"
                    :max="IDEOLOGY_MAX"
                    :controls="false"
                    style="width: 100%"
                    @change="traitAuto.commit()"
                  />
                </div>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">⊘</span> 互斥特性
                <small>互斥关系双向生效，同一种族不可同时拥有两者</small>
              </div>
              <el-select
                v-model="traitForm.exclusiveIds"
                multiple
                filterable
                collapse-tags
                collapse-tags-tooltip
                placeholder="选择与之互斥的特性"
                style="width: 100%"
                @change="traitAuto.commit()"
              >
                <el-option
                  v-for="t in exclusiveOptions"
                  :key="t.id"
                  :label="t.name"
                  :value="t.id"
                />
              </el-select>
              <div class="readonly-note">
                互斥关系自动双向维护：设置「{{ traitForm.name }}」互斥某特性后，对方也会同步显示互斥。删除特性时，若它是某亚种保留的最后一项主种族特性，将被阻止。
              </div>
              <div v-if="usedByRaces.length" class="race-used-by">
                <span class="used-by-label">拥有该特性的种族：</span>
                <span v-for="r in usedByRaces" :key="r.id" class="child-chip" @click="jumpToRace(r)">{{ r.name }}</span>
              </div>
            </div>
          </template>
          <el-empty v-else description="从左侧选择特性，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 模板管理 ==================== -->
      <template v-else-if="activeTab === 'portrait'">
        <section class="editor portrait-editor">
          <div class="editor-head">
            <div>
              <h2>形象模板管理</h2>
              <p>模板可复用于多个种族；在「种族列表」选中种族后，可在模板中点击「绑定到此种族」</p>
            </div>
          </div>
          <PortraitTemplatePanel
            :race="raceForm"
            @bound="onPortraitBound"
            @changed="loadPortraitTemplates"
          />
        </section>
      </template>

      <!-- ==================== 通用部件库 ==================== -->
      <template v-else-if="activeTab === 'universal'">
        <section class="editor race-editor">
          <PortraitUniversalPanel />
        </section>
      </template>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, Search } from '@element-plus/icons-vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  listRaces, createRace, updateRace, deleteRace,
  listRaceTraits, createRaceTrait, updateRaceTrait, deleteRaceTrait
} from '../api/race'
import { IDEOLOGIES, IDEOLOGY_MIN, IDEOLOGY_MAX, ideologyValueStyle } from '../utils/ideologies'
import { ideologyEnabled } from '../utils/globalConfig'
import PortraitTemplatePanel from '../components/PortraitTemplatePanel.vue'
import PortraitUniversalPanel from '../components/PortraitUniversalPanel.vue'
import { listPortraitTemplates } from '../api/portrait'

const TRAIT_TYPES = [
  { value: 'ENVIRONMENT', label: '环境适应' },
  { value: 'TOLERANCE', label: '身体耐受' },
  { value: 'MOTION', label: '行动机能' },
  { value: 'COGNITION', label: '认知机能' },
  { value: 'PHYSIOLOGY', label: '生理异能' },
  { value: 'ARCANE', label: '魔力亲和' }
]
const traitTypeLabel = (code) => TRAIT_TYPES.find((t) => t.value === code)?.label || code || '未分类'

const GENDER_LIMITS = [
  { value: 'BOTH', label: '男女两性' },
  { value: 'MALE_ONLY', label: '只有男性' },
  { value: 'FEMALE_ONLY', label: '只有女性' },
  { value: 'HERMAPHRODITE', label: '双性别' },
  { value: 'NONE', label: '无性别' }
]
const genderLimitLabel = (code) => GENDER_LIMITS.find((g) => g.value === code)?.label || '男女两性'

const activeTab = ref('race')
const races = ref([])
const traits = ref([])
const loading = ref(false)
const raceSearch = ref('')
const traitSearch = ref('')
const raceForm = ref(null)
const traitForm = ref(null)
const portraitTemplates = ref([])

async function loadPortraitTemplates () {
  try { portraitTemplates.value = await listPortraitTemplates() } catch (e) { ElMessage.error(e.message) }
}

function onPortraitBound (id) {
  if (!raceForm.value) return
  raceForm.value.portraitTemplateId = id
  raceAuto.commit()
  activeTab.value = 'race'
  ElMessage.success('已绑定到当前种族')
}

function clone(value) {
  return JSON.parse(JSON.stringify(value ?? null))
}

function effectSum(trait) {
  if (!trait) return 0
  return IDEOLOGIES.reduce((sum, item) => sum + (Number(trait[item.key]) || 0), 0)
}

// ==================== 种族自动保存 ====================
const raceAuto = createAutoSaver({
  label: '种族',
  read: () => raceForm.value,
  validate: (value) => {
    if (!value?.id) return '请先创建种族'
    if (!value.name || !value.name.trim()) return '种族名称不能为空'
    if (value.parentId) {
      const parent = races.value.find((r) => r.id === value.parentId)
      const kept = (value.traitIds || []).filter((id) => (parent?.traitIds || []).includes(id))
      if (!kept.length) return '亚种必须保留至少一个主种族的特性'
    }
    const selected = (value.traitIds || []).map((id) => traits.value.find((t) => t.id === id)).filter(Boolean)
    for (let i = 0; i < selected.length; i++) {
      for (let j = i + 1; j < selected.length; j++) {
        if ((selected[i].exclusiveIds || []).includes(selected[j].id)) {
          return `特性「${selected[i].name}」与「${selected[j].name}」互斥，不能同时赋予同一种族`
        }
      }
    }
    return true
  },
  build: (value) => {
    const payload = { ...value }
    delete payload.traits
    delete payload.parentName
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateRace(payload.id, payload),
  onSaved: () => loadRaces(raceForm.value?.id),
  restore: (snapshot) => {
    if (raceForm.value?.id) raceForm.value = { ...snapshot }
  }
})

const raceCreator = createAutoCreator({
  label: '种族',
  create: () => createRace({ name: '未命名种族', description: '', parentId: null, genderLimit: 'BOTH', traitIds: [] }),
  onCreated: async (created) => {
    await loadRaces(created.id)
    raceAuto.reset()
  }
})

// ==================== 特性自动保存 ====================
const traitAuto = createAutoSaver({
  label: '种族特性',
  read: () => traitForm.value,
  validate: (value) => {
    if (!value?.id) return '请先创建种族特性'
    if (!value.name || !value.name.trim()) return '特性名称不能为空'
    if (!value.type) return '请选择特性类型'
    for (const item of IDEOLOGIES) {
      const num = Number(value[item.key]) || 0
      if (num < IDEOLOGY_MIN || num > IDEOLOGY_MAX) {
        return `${item.label}理念值必须在 ${IDEOLOGY_MIN} 到 ${IDEOLOGY_MAX} 之间`
      }
    }
    if ((value.exclusiveIds || []).includes(value.id)) return '特性不能与自己互斥'
    return true
  },
  build: (value) => {
    const payload = { ...value }
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => {
    const { id, ...body } = payload
    return updateRaceTrait(id, body)
  },
  onSaved: () => loadTraits(traitForm.value?.id),
  restore: (snapshot) => {
    if (traitForm.value?.id) traitForm.value = { ...snapshot }
  }
})

const traitCreator = createAutoCreator({
  label: '种族特性',
  create: () => createRaceTrait({
    name: '未命名特性', type: 'ENVIRONMENT', description: '',
    destruction: 0, fusion: 0, order: 0, reason: 0, nature: 0, exclusiveIds: []
  }),
  onCreated: async (created) => {
    await loadTraits(created.id)
    traitAuto.reset()
  }
})

// 模板内的自动保存状态（computed 会在模板中自动解包为字符串）
const raceAutoStatus = computed(() => raceAuto.status.value)
const traitAutoStatus = computed(() => traitAuto.status.value)
const raceStatusText = computed(() => AUTOSAVE_STATUS_TEXT[raceAutoStatus.value] || '')
const traitStatusText = computed(() => AUTOSAVE_STATUS_TEXT[traitAutoStatus.value] || '')
const raceCreating = computed(() => raceCreator.creating.value)
const traitCreating = computed(() => traitCreator.creating.value)

// ==================== 派生数据 ====================
// 种族树：默认全部展开；parentId 指向不存在节点的种族按根节点处理，避免数据异常导致丢失
const collapsedRaceIds = ref(new Set())

const raceTreeRows = computed(() => {
  const all = races.value
  const knownIds = new Set(all.map((r) => r.id))
  const byId = new Map(all.map((r) => [r.id, r]))
  const q = raceSearch.value.trim().toLowerCase()
  let source = all
  if (q) {
    // 命中项连同祖先链一起显示，保证树路径完整；搜索时忽略折叠状态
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
        race,
        depth,
        hasChildren: childList.length > 0,
        childCount: childList.length
      })
      if (childList.length && (q || !collapsedRaceIds.value.has(race.id))) {
        walk(race.id, depth + 1)
      }
    }
  }
  walk('ROOT', 0)
  return rows
})

// 特性列表：按名称/说明即时过滤
const filteredTraits = computed(() => {
  const q = traitSearch.value.trim().toLowerCase()
  if (!q) return traits.value
  return traits.value.filter((t) =>
    (t.name || '').toLowerCase().includes(q) ||
    (t.description || '').toLowerCase().includes(q)
  )
})

function toggleExpand(id) {
  const next = new Set(collapsedRaceIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  collapsedRaceIds.value = next
}

function toggleExpandAll(expand) {
  collapsedRaceIds.value = expand
    ? new Set()
    : new Set(races.value.map((r) => r.id))
}

const parentOptions = computed(() => races.value
  .filter((r) => r.id !== raceForm.value?.id)
  .map((r) => ({ value: r.id, label: r.name })))

const children = computed(() => races.value.filter((r) => r.parentId === raceForm.value?.id))

const parentRaceTraits = computed(() => {
  const parent = races.value.find((r) => r.id === raceForm.value?.parentId)
  return parent?.traitIds || []
})

const keptCount = computed(() =>
  (raceForm.value?.traitIds || []).filter((id) => parentRaceTraits.value.includes(id)).length)

const selectedRaceTraits = computed(() =>
  (raceForm.value?.traitIds || []).map((id) => traits.value.find((t) => t.id === id)).filter(Boolean))

const conflictPairs = computed(() => {
  const result = []
  const selected = selectedRaceTraits.value
  for (let i = 0; i < selected.length; i++) {
    for (let j = i + 1; j < selected.length; j++) {
      if ((selected[i].exclusiveIds || []).includes(selected[j].id)
        || (selected[j].exclusiveIds || []).includes(selected[i].id)) {
        result.push([selected[i].name, selected[j].name])
      }
    }
  }
  return result
})

const exclusiveOptions = computed(() => traits.value.filter((t) => t.id !== traitForm.value?.id))

const usedByRaces = computed(() =>
  races.value.filter((r) => (r.traitIds || []).includes(traitForm.value?.id)))

// ==================== 加载与交互 ====================
async function loadRaces(keepId) {
  loading.value = true
  try {
    races.value = await listRaces()
    if (keepId != null) {
      const target = races.value.find((r) => r.id === keepId)
      raceForm.value = target ? clone(target) : null
    }
  } catch (e) {
    ElMessage.error('加载种族列表失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function loadTraits(keepId) {
  loading.value = true
  try {
    traits.value = await listRaceTraits()
    if (keepId != null) {
      const target = traits.value.find((t) => t.id === keepId)
      traitForm.value = target ? clone(target) : null
    }
  } catch (e) {
    ElMessage.error('加载种族特性失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function selectRace(race) {
  raceForm.value = clone(race)
  raceAuto.reset()
}

function selectRaceById(id) {
  const race = races.value.find((r) => r.id === id)
  if (race) selectRace(race)
}

function resetRace() {
  const target = races.value.find((r) => r.id === raceForm.value?.id)
  raceForm.value = target ? clone(target) : null
  raceAuto.reset()
}

function selectTrait(trait) {
  traitForm.value = clone(trait)
  traitAuto.reset()
}

function resetTrait() {
  const target = traits.value.find((t) => t.id === traitForm.value?.id)
  traitForm.value = target ? clone(target) : null
  traitAuto.reset()
}

function jumpToTrait(trait) {
  activeTab.value = 'trait'
  selectTrait(trait)
}

function jumpToRace(race) {
  activeTab.value = 'race'
  selectRace(race)
}

async function handleDeleteRace(race) {
  const kids = races.value.filter((r) => r.parentId === race.id)
  if (kids.length) {
    ElMessage.warning(`种族「${race.name}」下有 ${kids.length} 个亚种，请先调整亚种的主种族归属`)
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除种族「${race.name}」吗？其特性关联会一并清除。`, '删除种族', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteRace(race.id)
    ElMessage.success('种族已删除')
    if (raceForm.value?.id === race.id) raceForm.value = null
    await loadRaces(raceForm.value?.id)
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

async function handleDeleteTrait(trait) {
  try {
    await ElMessageBox.confirm(`确定删除特性「${trait.name}」吗？所有种族的该特性与互斥关系会一并清除。`, '删除种族特性', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteRaceTrait(trait.id)
    ElMessage.success('种族特性已删除')
    if (traitForm.value?.id === trait.id) traitForm.value = null
    await Promise.all([loadTraits(traitForm.value?.id), loadRaces(raceForm.value?.id)])
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

onMounted(async () => {
  await Promise.all([loadRaces(), loadTraits(), loadPortraitTemplates()])
})
</script>

<style scoped>
.race-shell {
  min-height: 0;
}

.race-tabs {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 28px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.race-tab-btn {
  background: transparent;
  border: 1px solid transparent;
  color: var(--muted);
  padding: 6px 18px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: 0.15s;
}

.race-tab-btn:hover {
  color: var(--text);
}

.race-tab-btn.active {
  color: var(--gold);
  border-color: rgba(216, 180, 90, 0.4);
  background: rgba(216, 180, 90, 0.08);
}

.race-tabs-meta {
  margin-left: auto;
  font-size: 12px;
  color: var(--muted);
}

.race-body {
  flex: 1;
  min-height: 0;
  display: flex;
  padding: 20px 28px 26px;
  gap: 20px;
}

.race-sidebar {
  width: 280px;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(22, 26, 46, 0.7);
}

.race-body .editor {
  padding: 0 4px;
}

/* 面向大量条目：列表紧凑化，编辑区获得更多空间 */
.race-body .faction-list { padding: 8px 10px; }
.race-body .faction-item { padding: 10px 14px; margin-bottom: 6px; }
.race-body .item-title { font-size: 14px; margin-bottom: 3px; }
.race-body .item-meta { margin-top: 7px; }
.head-tools { display: flex; align-items: center; gap: 2px; }

.race-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
}

.race-tag.main {
  border: 1px solid #3b82f6;
  color: #7db0ff;
}

.race-tag.subspecies {
  border: 1px solid #d8b45a;
  color: #d8b45a;
}

.race-tag.trait {
  border: 1px solid var(--border);
  color: var(--muted);
}

.race-parent {
  font-size: 11px;
  color: var(--gold);
  margin-right: 8px;
}

.race-exclusive {
  margin-left: 8px;
  font-size: 11px;
  color: #e5484d;
}

.race-gender-tag {
  margin-right: 8px;
  padding: 1px 6px;
  border: 1px solid rgba(155, 138, 224, 0.4);
  border-radius: 10px;
  font-size: 10px;
  color: #b8a8f0;
}

.race-static-count {
  height: 32px;
  display: flex;
  align-items: center;
  font-size: 13px;
  color: var(--muted);
}

.race-static-count.has-value {
  color: var(--gold);
  font-weight: 600;
}

.race-hint {
  margin-top: 14px;
  padding: 9px 12px;
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.5;
}

.race-hint.ok {
  border: 1px solid rgba(107, 201, 138, 0.4);
  background: rgba(107, 201, 138, 0.08);
  color: #6bc98a;
}

.race-hint.warn {
  border: 1px solid rgba(229, 161, 58, 0.45);
  background: rgba(229, 161, 58, 0.08);
  color: #e5a13a;
}

.race-hint.error {
  border: 1px solid rgba(229, 72, 77, 0.5);
  background: rgba(229, 72, 77, 0.08);
  color: #e5484d;
}

.option-type {
  float: right;
  font-size: 11px;
  color: var(--muted);
}

.trait-chip-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.trait-chip {
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.5);
  cursor: pointer;
  transition: border-color 0.15s, transform 0.15s;
}

.trait-chip:hover {
  border-color: var(--gold);
  transform: translateY(-2px);
}

.chip-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.chip-head strong {
  font-size: 14px;
  color: var(--text);
}

.chip-type {
  padding: 1px 6px;
  border: 1px solid var(--border);
  border-radius: 10px;
  font-size: 10px;
  color: var(--muted);
}

.chip-desc {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  margin-bottom: 8px;
}

.chip-effects {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
  font-size: 11px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.chip-effects .chip-zero {
  color: var(--muted);
  font-weight: 400;
}

.race-ideology-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
}

.race-ideology-item {
  padding: 12px;
  border: 1px solid var(--border);
  border-top: 2px solid var(--accent);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.5);
  text-align: center;
}

.race-ideology-label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--accent);
  text-shadow: var(--glow);
}

.race-ideology-item .el-input-number :deep(.el-input__inner) {
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.race-used-by {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 12px;
}

.used-by-label {
  color: var(--muted);
  margin-right: 8px;
}

.child-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.child-chip {
  padding: 4px 10px;
  border: 1px solid rgba(216, 180, 90, 0.35);
  border-radius: 14px;
  background: rgba(216, 180, 90, 0.08);
  color: var(--gold);
  font-size: 12px;
  cursor: pointer;
  transition: background 0.15s;
}

.child-chip:hover {
  background: rgba(216, 180, 90, 0.18);
}

/* ==================== 种族树状列表 ==================== */
.race-tree-list .faction-item {
  padding: 9px 10px 9px 8px;
}

.race-tree-item {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  transition: margin-left 0.15s, border-color 0.2s, background 0.2s;
}

.race-tree-item.tree-child::before {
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

.tree-toggle:hover:not(.tree-toggle-empty) {
  background: rgba(216, 180, 90, 0.14);
}

.tree-toggle-empty {
  cursor: default;
}

.tree-item-content {
  position: relative;
  flex: 1;
  min-width: 0;
}

.tree-child-count {
  margin-left: 6px;
  padding: 1px 6px;
  border: 1px solid var(--border);
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  color: var(--muted);
  vertical-align: middle;
}

@media (max-width: 1100px) {
  .race-ideology-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .race-body {
    flex-direction: column;
  }
  .race-sidebar {
    width: 100%;
    max-height: 320px;
  }
}
</style>
