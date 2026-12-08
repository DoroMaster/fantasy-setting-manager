<template>
  <div :class="embedded ? 'character-library-embedded' : 'app-shell character-library-shell'">
    <header v-if="!embedded" class="topbar">
      <div class="brand">
        <span class="brand-sigil">✦</span>
        <div>
          <h1>{{ config.label }}库</h1>
          <p>FANTASY CODEX · 角色{{ config.label }}志</p>
        </div>
      </div>
      <div class="topbar-meta">角色模块全局库 · 改动自动保存</div>
    </header>

    <main class="unit-body character-library-body">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>{{ config.label }}库</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value"
                     @click="creator.create()">新建{{ config.label }}</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索名称、代码或说明" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div v-for="row in filtered" :key="row.id" class="faction-item cl-node"
               :class="{ active: form && Number(form.id) === Number(row.id) }" @click="selectRow(row)">
            <span class="cl-dot" :style="{ background: row.color || '#d8b45a' }"></span>
            <div class="cl-body">
              <div class="item-title">{{ row.name }}</div>
              <div class="cl-sub">{{ traitKindName(row.kind) || row.code || `#${row.id}` }}</div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(row)" />
          </div>
          <el-empty v-if="!filtered.length && !loading" :description="search ? '没有匹配项' : `暂无${config.label}`" />
        </div>
      </aside>

      <section class="editor" v-loading="loading">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑{{ config.label }}</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <div class="section-card">
            <div class="section-title"><span class="section-icon">✦</span> 基础设定</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="名称">
                  <el-input v-model="form.name" maxlength="60" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="稳定代码">
                  <el-input v-model="form.code" maxlength="64" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="展示色值">
                  <el-color-picker v-model="form.color" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="展示顺序">
                  <el-input-number v-model="form.sortOrder" :min="0" :max="9999" size="small" @change="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="说明">
                  <el-input v-model="form.description" type="textarea" :rows="3" resize="none"
                            placeholder="解释该名称的含义与内容……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
          </div>

          <!-- 身份：社会理念影响 -->
          <div v-if="type === 'identity' && ideologyEnabled" class="section-card">
            <div class="section-title"><span class="section-icon">◇</span> 身份规则</div>
            <el-row :gutter="20">
              <el-col :span="24">
                <div class="ideology-field-heading">社会理念影响</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}影响</span>
                    <el-input-number v-model="form[effectField(item.key)]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>

          <!-- 特质：倾向、互斥与理念影响 -->
          <div v-if="type === 'trait'" class="section-card">
            <div class="section-title"><span class="section-icon">◈</span> 特质规则</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="特质倾向">
                  <el-select v-model="form.kind" style="width:100%" @change="auto.commit()">
                    <el-option v-for="kind in TRAIT_KINDS" :key="kind.value" :label="kind.label" :value="kind.value">
                      <span :style="{ color: kind.color }">{{ kind.label }}</span>
                    </el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="互斥特质">
                  <el-select v-model="form.conflictIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="选择不能同时拥有的特质" @change="auto.commit()">
                    <el-option v-for="row in otherTraits" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col v-if="ideologyEnabled" :span="24">
                <div class="ideology-field-heading">社会理念影响</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}影响</span>
                    <el-input-number v-model="form[effectField(item.key)]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </el-col>
            </el-row>
            <p class="hint-text">互斥为双向校验：任一特质声明冲突后，同一角色无法同时拥有这两项特质。</p>
          </div>

          <!-- 传奇类型：限制与理念下限 -->
          <div v-if="type === 'legend'" class="section-card">
            <div class="section-title"><span class="section-icon">♛</span> 传奇限制</div>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="限制种族">
                  <el-select v-model="form.allowedRaceIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="留空表示不限" @change="auto.commit()">
                    <el-option v-for="row in races" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="限制职业">
                  <el-select v-model="form.allowedCareerIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="留空表示不限" @change="auto.commit()">
                    <el-option v-for="row in careers" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col v-if="ideologyEnabled" :span="24">
                <div class="ideology-field-heading">社会理念下限</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}下限</span>
                    <el-input-number v-model="form[minField(item.key)]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </el-col>
            </el-row>
            <p class="hint-text">留空或 0 表示该理念不设下限；只有传奇及以上位阶的角色可以选择传奇类型。</p>
          </div>

          <!-- 理念特技：来源限制 + 理念下限与影响 -->
          <div v-if="type === 'perk'" class="section-card">
            <div class="section-title"><span class="section-icon">✧</span> 特技规则</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="允许种族">
                  <el-select v-model="form.allowedRaceIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="留空表示不限" @change="auto.commit()">
                    <el-option v-for="row in races" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="需要职业">
                  <el-select v-model="form.requiredCareerIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="留空表示不限" @change="auto.commit()">
                    <el-option v-for="row in careers" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="需要传奇类型">
                  <el-select v-model="form.requiredLegendIdList" multiple filterable collapse-tags style="width:100%"
                             placeholder="留空表示不限" @change="auto.commit()">
                    <el-option v-for="row in legends" :key="row.id" :label="row.name" :value="row.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col v-if="ideologyEnabled" :span="24">
                <div class="ideology-field-heading">社会理念下限</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="`min-${item.key}`" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}下限</span>
                    <el-input-number v-model="form[minField(item.key)]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </el-col>
              <el-col v-if="ideologyEnabled" :span="24">
                <div class="ideology-field-heading">社会理念影响</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="`effect-${item.key}`" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}影响</span>
                    <el-input-number v-model="form[effectField(item.key)]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>

          <!-- 野心：小目标、终极目标、五级理念影响 -->
          <div v-if="type === 'ambition'" class="section-card">
            <div class="section-title"><span class="section-icon">◎</span> 野心阶梯</div>
            <div class="goal-block">
              <div class="goal-head">
                <strong>小目标</strong>
                <span>每完成一次按设定经验累计声望（100 / 250 / 450 / 700 / 1000 对应 1~5 级）</span>
                <el-button size="small" :icon="Plus" @click="addSmallGoal">添加</el-button>
              </div>
              <div v-for="(goal, index) in form.smallGoalList" :key="index" class="goal-row">
                <span class="goal-index">{{ index + 1 }}</span>
                <el-input v-model="goal.name" placeholder="目标名称" @blur="auto.commit()" />
                <el-input v-model="goal.description" placeholder="目标说明" @blur="auto.commit()" />
                <el-input-number v-model="goal.experience" :min="0" :max="10000" size="small"
                                 controls-position="right" @change="auto.commit()" />
                <el-button link type="danger" :icon="Delete" @click="removeSmallGoal(index)" />
              </div>
              <el-empty v-if="!form.smallGoalList.length" description="暂无小目标" :image-size="40" />
              <div class="final-goal">
                <div class="final-goal-row">
                  <strong>终极目标</strong>
                  <el-input v-model="form.finalGoal.name" placeholder="终极目标名称" @blur="auto.commit()" />
                  <el-input v-model="form.finalGoal.description" placeholder="终极目标说明" @blur="auto.commit()" />
                  <el-input-number v-model="form.finalGoal.experience" :min="0" :max="10000" size="small"
                                   controls-position="right" @change="auto.commit()" />
                </div>
                <p class="hint-text">每次完成终极目标按设定经验累计声望；总声望达到 1000 可达 5 级「无远弗届」。</p>
              </div>
            </div>
            <div v-if="ideologyEnabled" class="ambition-level-list">
              <div v-for="(effect, index) in form.levelEffectList" :key="index" class="ambition-level-card">
                <div class="ambition-level-title">{{ ambitionLevelName(index + 1) }} · 社会理念影响</div>
                <div class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}影响</span>
                    <el-input-number v-model="effect[item.key]" :min="-10" :max="10" size="small"
                                     controls-position="right" class="ideology-field-input" @change="auto.commit()" />
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 职业 / 传奇技能树 -->
          <div v-if="type === 'career' || type === 'legend'" class="section-card">
            <div class="section-title">
              <span class="section-icon">✧</span> 技能树
              <span class="tree-count">{{ nodes.length }} 个节点</span>
              <el-button size="small" :icon="Plus" @click="addNode">新增节点</el-button>
            </div>
            <div class="tree-layout">
              <div class="tree-graph">
                <CharacterSkillGraph :nodes="nodes" :levels="{}" mode="manage"
                                     :selected-id="nodeForm?.id" @select="selectNode" />
              </div>
              <div v-if="nodeForm" class="node-editor">
                <div class="node-editor-head">
                  <strong>{{ nodeForm.id ? '编辑技能节点' : '新建技能节点' }}</strong>
                  <el-button v-if="nodeForm.id" link type="danger" :icon="Delete" @click="removeNode" />
                </div>
                <el-form-item label="节点名称">
                  <el-input v-model="nodeForm.name" @blur="saveNode" />
                </el-form-item>
                <el-form-item label="稳定代码">
                  <el-input v-model="nodeForm.code" placeholder="留空自动生成" />
                </el-form-item>
                <el-form-item label="最大等级">
                  <el-input-number v-model="nodeForm.maxLevel" :min="1" :max="5" size="small" />
                </el-form-item>
                <el-form-item label="前置技能">
                  <el-select v-model="nodeForm.preIdList" multiple collapse-tags style="width:100%"
                             placeholder="选择同树前置节点" @change="syncPreLevelMap">
                    <el-option v-for="option in nodePreOptions" :key="option.id" :label="option.name" :value="option.id" />
                  </el-select>
                </el-form-item>
                <div v-if="nodeForm.preIdList.length" class="pre-level-list">
                  <div class="pre-level-heading">前置等级需求</div>
                  <div v-for="preId in nodeForm.preIdList" :key="preId" class="pre-level-row">
                    <span class="pre-level-name" :title="preName(preId)">{{ preName(preId) }}</span>
                    <span class="pre-level-text">需 Lv</span>
                    <el-input-number v-model="nodeForm.preLevelMap[preId]" :min="1" :max="preMaxLevel(preId)"
                                     size="small" :controls="false" class="pre-level-input"
                                     @change="syncPreLevelMap" />
                    <span class="pre-level-max">/ {{ preMaxLevel(preId) }}</span>
                  </div>
                </div>
                <div v-if="ideologyEnabled" class="ideology-field-heading">每级社会理念影响</div>
                <div v-if="ideologyEnabled" class="ideology-field-list">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideology-field-row">
                    <span class="ideology-field-label" :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}影响</span>
                    <el-input-number v-model="nodeForm[effectField(item.key)]" :min="-10" :max="10" size="small"
                                     :controls="false" class="ideology-field-input" />
                  </div>
                </div>
                <el-form-item label="说明">
                  <el-input v-model="nodeForm.description" type="textarea" :rows="3" resize="none" />
                </el-form-item>
                <el-button type="primary" size="small" style="width:100%" @click="saveNode">保存节点</el-button>
                <p class="hint-text">前置节点必须在同一棵技能树内，保存时校验无环；可为每个前置节点单独设置 1 到该节点最大等级之间的等级需求。技能每升一级都会按「每级影响」累加到角色社会理念。</p>
              </div>
              <el-empty v-else class="node-empty" description="点击新增节点，或点击图中节点编辑" />
            </div>
          </div>
        </template>
        <el-empty v-else :description="`从左侧选择${config.label}，或点击「新建${config.label}」`" />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus, Search } from '@element-plus/icons-vue'
import {
  identityApi, traitApi, careerApi, legendApi, perkApi, ambitionApi,
  listCharacterSkillNodes, createCharacterSkillNode, updateCharacterSkillNode, deleteCharacterSkillNode
} from '../api/character'
import { listRaces } from '../api/race'
import CharacterSkillGraph from '../components/CharacterSkillGraph.vue'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { ideologyEnabled } from '../utils/globalConfig'
import { IDEOLOGIES } from '../utils/ideologies'
import {
  AMBITION_LEVELS, TRAIT_KINDS, ambitionLevelName, defaultLevelEffects, effectField, minField,
  n, parseGoals, parseFinalGoal, parseIds, parseLevelEffects, parsePreLevelRequirements,
  writeIds, writePreLevelRequirements
} from '../utils/characters'

const props = defineProps({
  type: { type: String, required: true },
  embedded: { type: Boolean, default: false }
})

const CONFIG = {
  identity: { label: '身份', api: identityApi },
  trait: { label: '特质', api: traitApi },
  career: { label: '职业', api: careerApi },
  legend: { label: '传奇类型', api: legendApi },
  perk: { label: '理念特技', api: perkApi },
  ambition: { label: '野心', api: ambitionApi }
}
const config = computed(() => CONFIG[props.type] || CONFIG.identity)

const loading = ref(false)
const search = ref('')
const rows = ref([])
const form = ref(null)
const races = ref([])
const careers = ref([])
const legends = ref([])
const nodes = ref([])
const nodeForm = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const filtered = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return rows.value
  return rows.value.filter((row) => [row.name, row.code, row.description]
    .some((value) => String(value || '').toLowerCase().includes(q)))
})
const otherTraits = computed(() => rows.value.filter((row) => Number(row.id) !== Number(form.value?.id)))
const traitKindName = (kind) => TRAIT_KINDS.find((item) => item.value === kind)?.label || ''
const ownerType = computed(() => props.type === 'career' ? 'CAREER' : 'LEGEND')

function toForm(row) {
  const base = {
    id: row.id,
    code: row.code || '',
    name: row.name || '',
    description: row.description || '',
    color: row.color || '#d8b45a',
    sortOrder: row.sortOrder ?? 0
  }
  if (props.type === 'identity') {
    return {
      ...base,
      effectDestruction: n(row.effectDestruction),
      effectFusion: n(row.effectFusion),
      effectOrder: n(row.effectOrder),
      effectReason: n(row.effectReason),
      effectNature: n(row.effectNature)
    }
  }
  if (props.type === 'trait') {
    return {
      ...base,
      kind: row.kind || 'NEUTRAL',
      conflictIdList: parseIds(row.conflictIds),
      effectDestruction: n(row.effectDestruction),
      effectFusion: n(row.effectFusion),
      effectOrder: n(row.effectOrder),
      effectReason: n(row.effectReason),
      effectNature: n(row.effectNature)
    }
  }
  if (props.type === 'legend') {
    return {
      ...base,
      allowedRaceIdList: parseIds(row.allowedRaceIds),
      allowedCareerIdList: parseIds(row.allowedCareerIds),
      minDestruction: row.minDestruction ?? 0,
      minFusion: row.minFusion ?? 0,
      minOrder: row.minOrder ?? 0,
      minReason: row.minReason ?? 0,
      minNature: row.minNature ?? 0
    }
  }
  if (props.type === 'perk') {
    return {
      ...base,
      allowedRaceIdList: parseIds(row.allowedRaceIds),
      requiredCareerIdList: parseIds(row.requiredCareerIds),
      requiredLegendIdList: parseIds(row.requiredLegendIds),
      minDestruction: row.minDestruction ?? 0,
      minFusion: row.minFusion ?? 0,
      minOrder: row.minOrder ?? 0,
      minReason: row.minReason ?? 0,
      minNature: row.minNature ?? 0,
      effectDestruction: n(row.effectDestruction),
      effectFusion: n(row.effectFusion),
      effectOrder: n(row.effectOrder),
      effectReason: n(row.effectReason),
      effectNature: n(row.effectNature)
    }
  }
  if (props.type === 'ambition') {
    return {
      ...base,
      smallGoalList: parseGoals(row.smallGoals),
      finalGoal: parseFinalGoal(row.finalGoal),
      levelEffectList: parseLevelEffects(row.levelEffects)
    }
  }
  return base
}

function buildPayload(value) {
  const data = { ...value }
  delete data.createdAt
  delete data.updatedAt
  if (props.type === 'trait') {
    data.conflictIds = writeIds(value.conflictIdList)
    delete data.conflictIdList
  }
  if (props.type === 'legend') {
    data.allowedRaceIds = writeIds(value.allowedRaceIdList)
    data.allowedCareerIds = writeIds(value.allowedCareerIdList)
    delete data.allowedRaceIdList
    delete data.allowedCareerIdList
  }
  if (props.type === 'perk') {
    data.allowedRaceIds = writeIds(value.allowedRaceIdList)
    data.requiredCareerIds = writeIds(value.requiredCareerIdList)
    data.requiredLegendIds = writeIds(value.requiredLegendIdList)
    delete data.allowedRaceIdList
    delete data.requiredCareerIdList
    delete data.requiredLegendIdList
  }
  if (props.type === 'ambition') {
    data.smallGoals = JSON.stringify((value.smallGoalList || []).map((goal) => ({
      name: String(goal.name || '').trim(),
      description: String(goal.description || '').trim(),
      experience: Math.min(10000, Math.max(0, n(goal.experience)))
    })).filter((goal) => goal.name))
    data.finalGoal = JSON.stringify({
      name: String(value.finalGoal?.name || '').trim(),
      description: String(value.finalGoal?.description || '').trim(),
      experience: Math.min(10000, Math.max(0, n(value.finalGoal?.experience)))
    })
    data.levelEffects = JSON.stringify((value.levelEffectList || []).slice(0, 5))
    delete data.smallGoalList
    delete data.levelEffectList
  }
  return data
}

const auto = createAutoSaver({
  label: '角色库内容',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先创建内容'
    if (!value.name || !value.name.trim()) return '名称不能为空'
    if (props.type === 'ambition' && (value.levelEffectList?.length || 0) !== 5) return '野心等级影响须为五级'
    return true
  },
  build: (value) => buildPayload(value),
  save: (payload) => config.value.api.update(payload.id, payload),
  onSaved: async (saved) => {
    await refresh()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

function newRow(type) {
  const base = { name: `未命名${CONFIG[type].label}`, description: '', color: '#d8b45a' }
  if (type === 'identity') return {
    ...base, effectDestruction: 0, effectFusion: 0, effectOrder: 0, effectReason: 0, effectNature: 0
  }
  if (type === 'trait') return { ...base, kind: 'NEUTRAL', conflictIds: '[]', effectDestruction: 0, effectFusion: 0, effectOrder: 0, effectReason: 0, effectNature: 0 }
  if (type === 'legend') return { ...base, allowedRaceIds: '[]', allowedCareerIds: '[]' }
  if (type === 'perk') return {
    ...base, allowedRaceIds: '[]', requiredCareerIds: '[]', requiredLegendIds: '[]',
    effectDestruction: 0, effectFusion: 0, effectOrder: 0, effectReason: 0, effectNature: 0
  }
  if (type === 'ambition') return {
    ...base, smallGoals: '[]',
    finalGoal: JSON.stringify({ name: '', description: '', experience: 300 }),
    levelEffects: JSON.stringify(defaultLevelEffects())
  }
  return base
}

const creator = createAutoCreator({
  label: '角色库内容',
  create: () => config.value.api.create(newRow(props.type)),
  onCreated: async (created) => {
    await refresh()
    selectById(created.id)
  }
})

function selectRow(row) {
  form.value = toForm(row)
  nodeForm.value = null
  auto.reset()
}

function selectById(id) {
  const found = rows.value.find((row) => Number(row.id) === Number(id))
  if (found) selectRow(found)
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

function addSmallGoal() {
  if (!form.value) return
  form.value.smallGoalList = [...(form.value.smallGoalList || []), { name: '', description: '', experience: 100 }]
  auto.commit()
}

function removeSmallGoal(index) {
  if (!form.value) return
  form.value.smallGoalList.splice(index, 1)
  auto.commit()
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除${config.value.label}「${row.name}」吗？角色上的相关引用会一并清理。`,
      `删除${config.value.label}`, { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  await config.value.api.remove(row.id)
  ElMessage.success('已删除')
  if (form.value && Number(form.value.id) === Number(row.id)) form.value = null
  if (props.type === 'career' || props.type === 'legend') nodeForm.value = null
  await refresh()
}

async function refresh() {
  rows.value = await config.value.api.list()
}

// ==================== 技能树节点管理 ====================

function newNodeForm() {
  return {
    id: null,
    code: '',
    name: '未命名技能',
    description: '',
    preIdList: [],
    preLevelMap: {},
    maxLevel: 1,
    effectDestruction: 0,
    effectFusion: 0,
    effectOrder: 0,
    effectReason: 0,
    effectNature: 0,
    sortOrder: nodes.value.length * 10 + 10
  }
}

function toNodeForm(node) {
  const preIdList = parseIds(node.preIds).filter((id) => Number(id) !== Number(node.id))
  const preLevelMap = parsePreLevelRequirements(node.preLevelRequirements)
  preIdList.forEach((id) => {
    if (!preLevelMap[id]) preLevelMap[id] = 1
  })
  return {
    id: node.id,
    code: node.code || '',
    name: node.name || '',
    description: node.description || '',
    preIdList,
    preLevelMap,
    maxLevel: node.maxLevel ?? 1,
    effectDestruction: n(node.effectDestruction),
    effectFusion: n(node.effectFusion),
    effectOrder: n(node.effectOrder),
    effectReason: n(node.effectReason),
    effectNature: n(node.effectNature),
    sortOrder: node.sortOrder ?? 0
  }
}

function dependsOn(nodeId, targetId, seen = new Set()) {
  if (Number(nodeId) === Number(targetId)) return true
  if (seen.has(Number(nodeId))) return false
  seen.add(Number(nodeId))
  const node = nodes.value.find((item) => Number(item.id) === Number(nodeId))
  if (!node) return false
  return parseIds(node.preIds).some((preId) => dependsOn(preId, targetId, seen))
}

const nodePreOptions = computed(() => {
  if (!nodeForm.value) return []
  return nodes.value.filter((node) =>
    Number(node.id) !== Number(nodeForm.value.id) && !dependsOn(node.id, nodeForm.value.id))
})

function preNodeOf(preId) {
  return nodes.value.find((item) => Number(item.id) === Number(preId))
}

function preName(preId) {
  return preNodeOf(preId)?.name || `#${preId}`
}

function preMaxLevel(preId) {
  return Math.max(1, n(preNodeOf(preId)?.maxLevel) || 1)
}

function syncPreLevelMap() {
  if (!nodeForm.value) return
  const source = nodeForm.value.preLevelMap || {}
  const next = {}
  parseIds(nodeForm.value.preIdList).forEach((id) => {
    const max = preMaxLevel(id)
    const value = Number(source[id])
    next[id] = Number.isFinite(value) && value > 0 ? Math.min(max, Math.floor(value)) : 1
  })
  nodeForm.value.preLevelMap = next
}

function selectNode(id) {
  const node = nodes.value.find((item) => Number(item.id) === Number(id))
  if (node) nodeForm.value = toNodeForm(node)
}

function addNode() {
  nodeForm.value = newNodeForm()
}

async function loadNodes() {
  if (!['career', 'legend'].includes(props.type) || !form.value?.id) {
    nodes.value = []
    nodeForm.value = null
    return
  }
  nodes.value = await listCharacterSkillNodes(ownerType.value, form.value.id)
  if (nodeForm.value?.id) {
    const still = nodes.value.find((node) => Number(node.id) === Number(nodeForm.value.id))
    nodeForm.value = still ? toNodeForm(still) : null
  }
}

async function saveNode() {
  if (!form.value?.id || !nodeForm.value) return
  if (!nodeForm.value.name || !nodeForm.value.name.trim()) {
    ElMessage.warning('技能节点名称不能为空')
    return
  }
  syncPreLevelMap()
  const value = nodeForm.value
  const payload = {
    ownerType: ownerType.value,
    ownerId: form.value.id,
    code: value.code || null,
    name: value.name.trim(),
    description: value.description || value.name.trim() + '的效果与来源说明。',
    preIds: writeIds((value.preIdList || []).filter((id) => Number(id) !== Number(value.id))),
    preLevelRequirements: writePreLevelRequirements(value.preLevelMap),
    maxLevel: value.maxLevel ?? 1,
    effectDestruction: n(value.effectDestruction),
    effectFusion: n(value.effectFusion),
    effectOrder: n(value.effectOrder),
    effectReason: n(value.effectReason),
    effectNature: n(value.effectNature),
    sortOrder: value.sortOrder ?? nodes.value.length * 10 + 10
  }
  try {
    if (value.id) await updateCharacterSkillNode(value.id, payload)
    else await createCharacterSkillNode(payload)
    await loadNodes()
    ElMessage.success('技能节点已保存')
  } catch (e) {
    ElMessage.error(`技能节点保存失败：${e.message}`)
  }
}

async function removeNode() {
  if (!nodeForm.value?.id) return
  try {
    await ElMessageBox.confirm(`确定删除技能节点「${nodeForm.value.name}」吗？角色上的对应加点会一并移除。`,
      '删除技能节点', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  await deleteCharacterSkillNode(nodeForm.value.id)
  nodeForm.value = null
  await loadNodes()
  ElMessage.success('技能节点已删除')
}

async function init() {
  loading.value = true
  try {
    const [list, raceRows, careerRows, legendRows] = await Promise.all([
      config.value.api.list(),
      listRaces().catch(() => []),
      careerApi.list().catch(() => []),
      legendApi.list().catch(() => [])
    ])
    rows.value = list
    races.value = raceRows
    careers.value = careerRows
    legends.value = legendRows
    if (rows.value.length) selectRow(rows.value[0])
    else form.value = null
    await loadNodes()
  } catch (e) {
    ElMessage.error(`加载${config.value.label}失败：${e.message}`)
  } finally {
    loading.value = false
  }
}

watch(() => form.value?.id, () => { loadNodes() })
watch(() => props.type, () => { search.value = ''; init() })
onMounted(init)
</script>

<style scoped>
.character-library-embedded { flex: 1; min-width: 0; min-height: 0; display: flex; }
.character-library-body {
  flex: 1; min-width: 0; min-height: 0; display: flex; gap: 20px;
  padding: 20px 28px 26px;
}
.character-library-body .unit-sidebar {
  width: 280px; border: 1px solid var(--border); border-radius: 12px;
  overflow: hidden; background: rgba(22, 26, 46, 0.7);
}
.character-library-body .faction-list { padding: 6px 8px; }
.character-library-body .faction-item { padding: 7px 10px; margin-bottom: 4px; border-radius: 8px; }
.character-library-body .item-title { font-size: 13px; margin-bottom: 0; line-height: 18px; }
.character-library-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
.character-library-body .panel-head { padding: 14px 14px 10px; }
.character-library-body .list-search { padding: 10px 10px 6px; }
.hint-text { font-size: 11px; line-height: 1.5; color: var(--muted); margin: 8px 0 0; }
.cl-node { display: flex; align-items: center; gap: 8px; }
.cl-dot { flex-shrink: 0; width: 10px; height: 10px; border-radius: 50%; box-shadow: 0 0 6px currentColor; }
.cl-body { flex: 1; min-width: 0; }
.cl-sub { font-size: 10px; color: var(--muted); margin-top: 2px; }
.tree-count { font-size: 11px; color: var(--muted); margin-left: 8px; }
.tree-layout { display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 14px; align-items: start; }
.tree-graph { min-width: 0; }
.node-editor {
  border: 1px solid var(--border); border-radius: 10px; padding: 12px;
  background: rgba(18, 22, 42, .7);
}
.node-editor .el-form-item { margin-bottom: 10px; }
.node-editor .ideology-field-list { gap: 6px; }
.node-editor .ideology-field-row { padding: 6px 3px; }
.node-editor .ideology-field-label { font-size: 11px; }
.node-editor .ideology-field-input :deep(.el-input__wrapper) { padding: 1px 4px; }
.node-editor .ideology-field-input :deep(.el-input__inner) { text-align: center; padding: 0; }
.pre-level-list {
  margin: 4px 0 12px;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.45);
}
.pre-level-heading { font-size: 11px; color: var(--muted); margin-bottom: 6px; }
.pre-level-row { display: flex; align-items: center; gap: 6px; margin-top: 5px; }
.pre-level-name {
  flex: 1; min-width: 0; font-size: 12px; color: var(--text);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.pre-level-text, .pre-level-max { flex-shrink: 0; font-size: 11px; color: var(--muted); }
.pre-level-input { flex-shrink: 0; width: 52px; }
.node-editor-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.node-empty { grid-column: 1 / -1; }
.goal-block { margin-bottom: 16px; }
.goal-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.goal-head span { color: var(--muted); font-size: 11px; }
.goal-head .el-button { margin-left: auto; }
.goal-row { display: grid; grid-template-columns: 24px 150px 1fr 100px 28px; gap: 8px; align-items: center; margin-bottom: 6px; }
.goal-index { font-size: 11px; color: var(--muted); text-align: center; }
.final-goal { margin-top: 10px; padding: 10px 12px; border: 1px dashed var(--border); border-radius: 8px; }
.final-goal-row { display: grid; grid-template-columns: 72px 150px 1fr 100px; gap: 8px; align-items: center; }
.final-goal .hint-text { margin: 6px 0 0; }
.ideology-field-heading { font-size: 12px; color: var(--muted); margin: 12px 0 8px; }
.ideology-field-list {
  width: 100%;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
}
.ideology-field-row {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 6px;
  padding: 7px 8px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.45);
}
.ideology-field-label { font-size: 12px; white-space: nowrap; }
.ideology-field-input { width: 100%; }
.ambition-level-list { display: flex; flex-direction: column; gap: 10px; }
.ambition-level-card {
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(18, 22, 42, 0.55);
}
.ambition-level-title { font-size: 12px; font-weight: 600; color: var(--text); margin-bottom: 8px; }
@media (max-width: 1200px) {
  .tree-layout { grid-template-columns: 1fr; }
  .goal-row { grid-template-columns: 20px 120px 1fr 90px 28px; }
  .final-goal-row { grid-template-columns: 72px 120px 1fr 90px; }
}
</style>
