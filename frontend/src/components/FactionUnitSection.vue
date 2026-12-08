<template>
  <div class="section-card faction-unit-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">⚔</span> {{ isFocused ? '阵营单位' : '单位库' }}
      <small>{{ isFocused ? `所属阵营：${factionName || '—'} · 内容以阵营单位库为准` : '操典派生 · 图纸制造 · 原生录入，三类单位统一管理' }}</small>
      <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再管理单位库。</div>

    <template v-else>
      <div class="unit-layout" :class="{ 'focus-layout': isFocused }">
        <aside v-if="!isFocused" class="unit-list-panel">
          <div class="list-panel-head">
            <strong>单位列表</strong>
            <span class="unit-count">共 {{ units.length }} 个<span v-if="typeFilter"> · {{ selectedTypeLabel }}</span></span>
          </div>
          <div class="unit-toolbar">
            <el-button type="primary" size="small" :icon="Plus" @click="createUnit('NATIVE')">新建原生单位</el-button>
            <el-button size="small" :icon="MagicStick" :disabled="!drills.length" @click="openDeriveDialog">操典派生</el-button>
            <el-button size="small" :icon="MagicStick" :disabled="!craftableUnitBlueprints.length" @click="openCraftDialog">图纸制造</el-button>
            <el-button size="small" type="success" plain :icon="Download" :disabled="!globalUnits.length" @click="openImportDialog">从单位库加入</el-button>
          </div>

          <div class="unit-type-filter">
            <el-radio-group v-model="typeFilter" size="small">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button v-for="t in UNIT_TYPES" :key="t.value" :label="t.value">{{ t.label }}</el-radio-button>
            </el-radio-group>
          </div>

          <div class="unit-grid">
            <div v-for="unit in filteredUnits" :key="unit.id"
                 class="unit-card" :class="[unit.type.toLowerCase(), { active: editForm && editForm.id === unit.id }]"
                 @click="selectUnit(unit)">
              <div class="unit-card-head">
                <span class="unit-name">{{ unit.name }}</span>
                <span class="unit-type-tag" :class="unit.type.toLowerCase()">{{ unitTypeName(unit.type) }}</span>
                <span class="unit-rank-tag" :style="unitRankStyle(unit.rank)">{{ unitRankName(unit.rank) }}</span>
              </div>
              <div class="unit-card-meta">
                <span v-if="unit.raceName">{{ unit.raceName }}</span>
                <span v-if="unit.model">型号：{{ unit.model }}</span>
                <span v-if="unit.type === 'DRILL' && unit.drillId" class="source-chip source-drill">操典：{{ drillNameMap[unit.drillId] || `#${unit.drillId}` }}</span>
                <span v-if="unit.sourceUnitId" class="source-chip">单位库导入</span>
              </div>
              <div class="unit-card-desc">{{ unit.description || abilityText(unit) || '暂无说明' }}</div>
              <el-button class="unit-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(unit)" />
            </div>
            <el-empty v-if="!filteredUnits.length" description="单位库为空，可新建原生单位或用操典/图纸产出" />
          </div>
        </aside>

        <section class="unit-editor-panel">
          <div class="unit-editor-scroll">
            <!-- 单位编辑区 -->
          <div v-if="editForm" class="unit-editor">
        <div class="editor-mini-head">
          <strong>{{ editingExisting ? '编辑单位' : '新建单位' }} · {{ unitTypeName(editForm.type) }}</strong>
          <span class="autosave-state" :class="sectionStatus"><i></i>{{ sectionStatusText }}</span>
        </div>
        <el-form class="unit-editor-form" label-width="96px" @submit.prevent>
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="单位名称">
              <el-input v-model="editForm.name" @blur="unitAuto.commit()" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item>
              <template #label>单位位阶<small class="field-label-hint">展示定位</small></template>
              <el-select v-model="editForm.rank" style="width:100%" @change="unitAuto.commit()">
                <el-option v-for="r in UNIT_RANKS" :key="r.value" :label="r.label" :value="r.value">
                  <span :style="{ color: r.color }">{{ r.label }}</span>
                  <span class="hint-text" style="margin:0"> · {{ r.desc }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="editForm.type !== 'CRAFTED'" :span="8">
            <el-form-item label="所属种族">
              <el-select v-model="editForm.raceId" filterable clearable style="width:100%" @change="unitAuto.commit()">
                <el-option v-for="r in raceOptions" :key="r.id" :label="r.name" :value="r.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="editForm.type === 'DRILL'" :span="8">
            <el-form-item label="关联操典">
              <el-input :model-value="associatedDrill ? associatedDrill.name : `操典 #${editForm.drillId}`" disabled />
            </el-form-item>
          </el-col>
          <el-col v-if="editForm.type === 'CRAFTED'" :span="24">
            <el-form-item label="关联图纸">
              <el-input :model-value="associatedBlueprint ? associatedBlueprint.name : `图纸 #${editForm.blueprintId}`" disabled />
            </el-form-item>
          </el-col>
          <el-col v-if="editForm.type === 'CRAFTED'" :span="8">
            <el-form-item label="型号">
              <el-input v-model="editForm.model" placeholder="按需求调整型号" @blur="unitAuto.commit()" />
            </el-form-item>
          </el-col>
          <el-col v-if="inheritedTagNames.length" :span="24">
            <el-form-item>
              <template #label>继承标签<small class="field-label-hint">来自来源，不可移除</small></template>
              <div class="inherited-tags">
                <span v-for="(name, idx) in inheritedTagNames" :key="idx" class="inherited-tag">{{ name }}</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>单位标签<small class="field-label-hint">可多选</small></template>
              <UnitTagField
                v-model="editForm.tagList"
                :tags="unitTags"
                :inherited-ids="editForm.inheritedTagIds || []"
                placeholder="点击选择标签；操典单位与制造单位还会固定继承来源标签"
                hint="以下标签来自单位来源，无法在此移除；此处仅管理单位自身附加的标签。"
                @change="syncUnitArrays('tagList', 'tagIds')"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>配置装备<small v-if="sourceCategories" class="field-label-hint">按{{ sourceLabelOfEdit }}可配置装备类型</small></template>
              <div class="equip-picker">
                <div class="equip-picker-head">
                  <span>已选择 {{ editForm.equipList.length }} 件装备</span>
                  <span class="equip-picker-tip">点击卡片选择或取消</span>
                </div>
                <div class="equip-picker-groups">
                  <div v-for="(group, gi) in editorEquipGroups" :key="`${group.type}-${gi}`"
                       class="equip-group" :class="{ 'invalid-group': group.invalidGroup }">
                    <div class="equip-group-head">
                      <strong>{{ group.type }}</strong>
                      <span v-if="group.categories.length">可用类别：{{ group.categories.join('、') }}</span>
                      <span v-else>{{ group.invalidGroup ? '点击卡片移除' : '未配置可用类别' }}</span>
                    </div>
                    <div class="equip-picker-grid">
                      <div v-for="eq in group.equipments" :key="eq.id" class="equip-card"
                           :class="{ selected: isEquipSelected(editForm.equipList, eq.id), invalid: eq.invalidCategory }"
                           @click="toggleEditorEquip(eq.id)">
                        <div class="equip-card-head">
                          <span class="equip-name">{{ eq.name }}</span>
                          <span v-if="eq.source === 'BLUEPRINT'" class="source-tag">图纸</span>
                          <span v-if="eq.invalidCategory" class="invalid-tag">类别不符</span>
                          <span v-else-if="isEquipSelected(editForm.equipList, eq.id)" class="selected-tag">已配置</span>
                        </div>
                        <div class="equip-card-meta">
                          <span v-if="eq.category">{{ eq.category }}</span>
                          <span v-if="eq.slot">{{ eq.slot }}</span>
                          <span v-if="eq.material">{{ eq.material }}</span>
                          <span v-if="eq.quality">{{ eq.quality }}</span>
                        </div>
                        <div class="equip-card-desc">{{ eq.description || '暂无说明' }}</div>
                      </div>
                      <div v-if="!group.equipments.length && !group.invalidGroup" class="equip-group-empty">该类型下暂无可用装备</div>
                    </div>
                  </div>
                  <el-empty v-if="!editorEquipGroups.length" description="暂无可配置装备" :image-size="50" />
                </div>
                <p v-if="sourceCategories" class="hint-text">按{{ sourceLabelOfEdit }}「可配置装备类型」分组展示，仅列出对应「使用X类别」内的阵营装备；已配置但不符类别的装备可点击移除。</p>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="固有技能">
              <UnitSkillField v-model="editForm.skillList" :skills="unitSkills"
                              variant="card" placeholder="点击添加技能"
                              hint="该单位固定拥有的技能。" @change="unitAuto.commit()" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item>
              <template #label>特有能力<small class="field-label-hint">技能库选择</small></template>
              <UnitSkillField v-model="editForm.abilityList" :skills="unitSkills"
                              variant="card" dialog-title="选择特有能力" badge="特有"
                              placeholder="点击添加特有能力"
                              hint="该单位独有的特有能力。" @change="unitAuto.commit()" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="单位说明">
              <el-input v-model="editForm.description" type="textarea" :rows="2" resize="none" @blur="unitAuto.commit()" />
            </el-form-item>
          </el-col>
        </el-row>
          <div v-if="sourceLabel" class="source-note">
            来源：{{ sourceLabel }}<small class="field-label-hint">来源不可手动更改</small>
          </div>
        </el-form>
          </div>
            <el-empty v-else description="从左侧选择单位，或新建 / 派生 / 制造单位" />
          </div>
        </section>
      </div>

      <!-- 操典派生弹窗 -->
      <el-dialog v-model="deriveOpen" title="由训练操典派生单位" width="560px">
        <el-form label-position="top">
          <el-form-item label="选择训练操典">
            <el-select v-model="deriveForm.drillId" filterable style="width:100%" @change="onDerillChange">
              <el-option v-for="d in drills" :key="d.id" :label="d.name" :value="d.id" />
            </el-select>
          </el-form-item>
          <div v-if="deriveDrill" class="derive-preview">
            <div>{{ drillCategoryText }}</div>
            <div>技能：{{ (parseStringArray(deriveDrill.skills) || []).join('、') || '无' }}</div>
            <div v-if="deriveDrill.description" class="craft-desc">{{ deriveDrill.description }}</div>
          </div>
          <el-form-item>
            <template #label>派生种族<small class="field-label-hint">须为阵营种族</small></template>
            <el-select v-model="deriveForm.raceId" filterable style="width:100%">
              <el-option v-for="r in raceOptions" :key="r.id" :label="r.name" :value="r.id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <template #label>配置装备<small class="field-label-hint">按操典可配置装备类型分组</small></template>
            <div class="equip-picker">
              <div class="equip-picker-head">
                <span>已选择 {{ deriveForm.equipmentIds.length }} 件装备</span>
                <span class="equip-picker-tip">点击卡片选择或取消</span>
              </div>
              <div class="equip-picker-groups">
                <div v-for="(group, gi) in deriveEquipGroups" :key="`${group.type}-${gi}`" class="equip-group">
                  <div class="equip-group-head">
                    <strong>{{ group.type }}</strong>
                    <span v-if="group.categories.length">可用类别：{{ group.categories.join('、') }}</span>
                    <span v-else>未配置可用类别</span>
                  </div>
                  <div class="equip-picker-grid dialog-grid">
                    <div v-for="eq in group.equipments" :key="eq.id" class="equip-card"
                         :class="{ selected: isEquipSelected(deriveForm.equipmentIds, eq.id) }"
                         @click="toggleDeriveEquip(eq.id)">
                      <div class="equip-card-head">
                        <span class="equip-name">{{ eq.name }}</span>
                        <span v-if="eq.source === 'BLUEPRINT'" class="source-tag">图纸</span>
                        <span v-if="isEquipSelected(deriveForm.equipmentIds, eq.id)" class="selected-tag">已配置</span>
                      </div>
                      <div class="equip-card-meta">
                        <span v-if="eq.category">{{ eq.category }}</span>
                        <span v-if="eq.slot">{{ eq.slot }}</span>
                        <span v-if="eq.material">{{ eq.material }}</span>
                        <span v-if="eq.quality">{{ eq.quality }}</span>
                      </div>
                      <div class="equip-card-desc">{{ eq.description || '暂无说明' }}</div>
                    </div>
                    <div v-if="!group.equipments.length" class="equip-group-empty">该类型下暂无可用装备</div>
                  </div>
                </div>
                <el-empty v-if="!deriveEquipGroups.length" description="暂无可配置装备" :image-size="50" />
              </div>
              <p class="hint-text">按操典「可配置装备类型」分组展示，仅列出对应「使用X类别」内的阵营装备。</p>
            </div>
          </el-form-item>
          <el-form-item>
            <template #label>单位名称<small class="field-label-hint">留空自动生成：种族名 + 操典名</small></template>
            <el-input v-model="deriveForm.name" />
          </el-form-item>
          <el-form-item>
            <template #label>单位位阶<small class="field-label-hint">默认核心，创建后可调整</small></template>
            <el-select v-model="deriveForm.rank" style="width:100%">
              <el-option v-for="r in UNIT_RANKS" :key="r.value" :label="r.label" :value="r.value" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="deriveOpen = false">取消</el-button>
          <el-button type="primary" :loading="deriving" @click="submitDerive">派生单位</el-button>
        </template>
      </el-dialog>

      <!-- 图纸制造弹窗 -->
      <el-dialog v-model="craftOpen" title="由单位图纸制造单位" width="560px">
        <el-form label-position="top">
          <el-form-item label="选择单位制造图纸">
            <el-select v-model="craftForm.blueprintId" filterable style="width:100%" @change="onCraftBlueprintChange">
              <el-option v-for="bp in craftableUnitBlueprints" :key="bp.id" :label="bp.name" :value="bp.id" />
            </el-select>
          </el-form-item>
          <div v-if="craftBlueprint" class="derive-preview">
            <div>产出：{{ craftBlueprint.outputName || craftBlueprint.name }}</div>
            <div>{{ blueprintCategoryText }}</div>
            <div>消耗：{{ resourceSummary(craftBlueprint.resources) }}</div>
            <div v-if="craftBlueprint.description" class="craft-desc">{{ craftBlueprint.description }}</div>
          </div>
          <el-form-item>
            <template #label>型号<small class="field-label-hint">留空用图纸产出名</small></template>
            <el-input v-model="craftForm.model" />
          </el-form-item>
          <el-form-item>
            <template #label>单位名称<small class="field-label-hint">留空自动生成</small></template>
            <el-input v-model="craftForm.name" />
          </el-form-item>
          <el-form-item>
            <template #label>单位位阶<small class="field-label-hint">默认核心，创建后可调整</small></template>
            <el-select v-model="craftForm.rank" style="width:100%">
              <el-option v-for="r in UNIT_RANKS" :key="r.value" :label="r.label" :value="r.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <template #label>配置装备<small class="field-label-hint">按图纸可配置装备类型分组</small></template>
            <div class="equip-picker">
              <div class="equip-picker-head">
                <span>已选择 {{ craftForm.equipmentIds.length }} 件装备</span>
                <span class="equip-picker-tip">点击卡片选择或取消</span>
              </div>
              <div class="equip-picker-groups">
                <div v-for="(group, gi) in craftEquipGroups" :key="`${group.type}-${gi}`"
                     class="equip-group" :class="{ 'invalid-group': group.invalidGroup }">
                  <div class="equip-group-head">
                    <strong>{{ group.type }}</strong>
                    <span v-if="group.categories.length">可用类别：{{ group.categories.join('、') }}</span>
                    <span v-else>{{ group.invalidGroup ? '点击卡片移除' : '未配置可用类别' }}</span>
                  </div>
                  <div class="equip-picker-grid dialog-grid">
                    <div v-for="eq in group.equipments" :key="eq.id" class="equip-card"
                         :class="{ selected: isEquipSelected(craftForm.equipmentIds, eq.id), invalid: eq.invalidCategory }"
                         @click="toggleCraftEquip(eq.id)">
                      <div class="equip-card-head">
                        <span class="equip-name">{{ eq.name }}</span>
                        <span v-if="eq.source === 'BLUEPRINT'" class="source-tag">图纸</span>
                        <span v-if="eq.invalidCategory" class="invalid-tag">类别不符</span>
                        <span v-else-if="isEquipSelected(craftForm.equipmentIds, eq.id)" class="selected-tag">已配置</span>
                      </div>
                      <div class="equip-card-meta">
                        <span v-if="eq.category">{{ eq.category }}</span>
                        <span v-if="eq.slot">{{ eq.slot }}</span>
                        <span v-if="eq.material">{{ eq.material }}</span>
                        <span v-if="eq.quality">{{ eq.quality }}</span>
                      </div>
                      <div class="equip-card-desc">{{ eq.description || '暂无说明' }}</div>
                    </div>
                    <div v-if="!group.equipments.length && !group.invalidGroup" class="equip-group-empty">该类型下暂无可用装备</div>
                  </div>
                </div>
                <el-empty v-if="!craftEquipGroups.length" description="暂无可配置装备" :image-size="50" />
              </div>
              <p v-if="craftBlueprint" class="hint-text">按图纸「可配置装备类型」分组展示；切换图纸会清空已选装备。</p>
            </div>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="craftOpen = false">取消</el-button>
          <el-button type="primary" :loading="crafting" @click="submitCraft">制造单位</el-button>
        </template>
      </el-dialog>

      <!-- 单位库导入弹窗 -->
      <el-dialog v-model="importOpen" title="从单位库加入单位" width="720px">
        <div class="import-tip">仅可加入满足时代、科技与种族需求的单位；当前可加入 {{ importEligibleCount }} 项，已加入的单位会标记为「已导入」。</div>
        <div class="import-list">
          <div v-for="row in importRows" :key="row.unit.id" class="import-row"
               :class="{ unavailable: !row.check.available, imported: row.imported }">
            <div class="import-row-main">
              <div class="import-row-title">
                <strong>{{ row.unit.name }}</strong>
                <span class="unit-type-tag" :class="row.unit.type?.toLowerCase()">{{ unitTypeName(row.unit.type) }}</span>
                <span class="unit-rank-tag" :style="unitRankStyle(row.unit.rank)">{{ unitRankName(row.unit.rank) }}</span>
                <span class="import-era">{{ eraName(row.unit.era) }}</span>
                <span v-if="row.imported" class="import-state imported">已导入</span>
                <span v-else-if="!row.check.available" class="import-state locked">需求不满足</span>
              </div>
              <div class="import-row-desc">{{ row.unit.description || '暂无说明' }}</div>
              <div class="import-row-req">{{ unitRequirement(row.unit, techNameMap, raceNameMap) }}</div>
              <div v-if="!row.check.available" class="import-row-reasons">未满足：{{ row.check.reasons.join('；') }}</div>
            </div>
            <el-button size="small" type="primary" :disabled="!row.check.available || row.imported" :loading="importingId === row.unit.id"
                       @click="submitImport(row.unit)">加入</el-button>
          </div>
          <el-empty v-if="!importRows.length" description="单位库为空，请先在「单位与装备」页面添加单位" />
        </div>
        <template #footer>
          <el-button @click="importOpen = false">关闭</el-button>
        </template>
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, MagicStick, Download } from '@element-plus/icons-vue'
import {
  getFactionUnits, createFactionUnit, updateFactionUnit, deleteFactionUnit,
  deriveFactionUnit, craftFactionUnit,
  getFactionEquipments, getFactionResources,
  listDrills, listBlueprints, listAvailableBlueprintIds, listUnits, importFactionUnit
} from '../api/unit'
import { getFaction, getFactionRaces } from '../api/faction'
import { listTechNodes } from '../api/tech'
import { listUnitTags } from '../api/unitTag'
import { listUnitSkills } from '../api/unitSkill'
import UnitTagField from './UnitTagField.vue'
import UnitSkillField from './UnitSkillField.vue'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  UNIT_TYPES, unitTypeName, UNIT_RANKS, unitRankName, unitRankIndex, unitRankStyle,
  eraName, unitRequirement, unitAvailability,
  parseStringArray, parseIdArray, parseResources, resourceSummary, parseCategoryArray, parseCategoryMap,
  drillAllowedCategories, blueprintAllowedCategories, equipmentGroupsBySource
} from '../utils/units'

const props = defineProps({
  factionId: [Number, String],
  focusUnitId: { type: [Number, String], default: null }
})
const emit = defineEmits(['count-change'])

const isFocused = computed(() => props.focusUnitId != null)
const factionName = ref('')
const loading = ref(false)
const units = ref([])
const equipments = ref([])
const raceOptions = ref([])
const drills = ref([])
const unitBlueprints = ref([])
const availableUnitBlueprintIds = ref([])
const craftableUnitBlueprints = computed(() => {
  const ids = new Set(availableUnitBlueprintIds.value.map(Number))
  return unitBlueprints.value.filter((bp) => ids.has(Number(bp.id)))
})
const unitTags = ref([])
const unitSkills = ref([])
const resourceRows = ref([])
const typeFilter = ref('')
const editForm = ref(null)

const deriveOpen = ref(false)
const deriving = ref(false)
const deriveForm = ref({ drillId: null, raceId: null, equipmentIds: [], name: '', rank: 'CORE' })
const craftOpen = ref(false)
const crafting = ref(false)
const craftForm = ref({ blueprintId: null, model: '', name: '', equipmentIds: [], rank: 'CORE' })

const importOpen = ref(false)
const importingId = ref(null)
const globalUnits = ref([])
const factionEra = ref('TRIBE')
const factionTechIds = ref([])
const techNameMap = computed(() => Object.fromEntries(techNodesForImport.value.map((n) => [n.id, n.name])))
const techNodesForImport = ref([])
const raceNameMap = computed(() => Object.fromEntries(raceOptions.value.map((r) => [r.id, r.name])))
const tagNameMap = computed(() => Object.fromEntries(unitTags.value.map((t) => [t.id, t.name])))

// 技能引用：优先 skill_ids；历史仅存名称的数据按名称匹配技能库回填
function skillIdsOf(row) {
  const ids = parseIdArray(row?.skillIds)
  if (ids.length) return ids
  return parseStringArray(row?.skills)
    .map((name) => unitSkills.value.find((s) => s.name === name)?.id)
    .filter((id) => id != null)
    .map(Number)
}

function skillNamesOf(ids) {
  return (ids || [])
    .map((id) => unitSkills.value.find((s) => Number(s.id) === Number(id))?.name)
    .filter(Boolean)
}

// 特有能力引用：优先 ability_skill_ids；历史名称列按技能库回填
function abilityIdsOf(row) {
  const ids = parseIdArray(row?.abilitySkillIds)
  if (ids.length) return ids
  return parseStringArray(row?.abilities)
    .map((name) => unitSkills.value.find((s) => s.name === name)?.id)
    .filter((id) => id != null)
    .map(Number)
}

function abilityText(row) {
  const names = parseStringArray(row?.abilities)
  return names.length ? names.join('、') : (row?.abilities || '')
}
const inheritedTagNames = computed(() => (editForm.value?.inheritedTagIds || []).map(
  (id) => tagNameMap.value[id] || `标签 #${id}`
))
const sourceLabel = computed(() => {
  const form = editForm.value
  if (!form) return ''
  if (form.sourceUnitId != null) {
    const name = globalUnits.value.find((u) => Number(u.id) === Number(form.sourceUnitId))?.name
    return `全局单位库 · ${name || `#${form.sourceUnitId}`}`
  }
  if (form.drillId != null) {
    const name = drills.value.find((d) => Number(d.id) === Number(form.drillId))?.name
    return `训练操典 · ${name || `#${form.drillId}`}`
  }
  if (form.blueprintId != null) {
    const name = unitBlueprints.value.find((b) => Number(b.id) === Number(form.blueprintId))?.name
    return `制造图纸 · ${name || `#${form.blueprintId}`}`
  }
  return ''
})
const importRows = computed(() => globalUnits.value.map((unit) => ({
  unit,
  imported: units.value.some((u) => u.sourceUnitId === unit.id),
  check: unitAvailability(unit, factionEra.value, factionTechIds.value, raceOptions.value.map((r) => r.id))
})))
const importEligibleCount = computed(() => importRows.value.filter((r) => r.check.available && !r.imported).length)

const sectionStatus = computed(() => unitAuto.status.value)
const sectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[sectionStatus.value] || '')
const unitCount = computed(() => units.value.length)
const selectedTypeLabel = computed(() => unitTypeName(typeFilter.value))
const editingExisting = computed(() => !!editForm.value?.id)
const filteredUnits = computed(() => {
  // 按位阶由低到高排序：核心 → 精英 → 冠军 → 传奇 → 神话；同位阶保持原顺序
  const sorted = [...units.value].sort((a, b) =>
    unitRankIndex(a.rank) - unitRankIndex(b.rank) || Number(a.id) - Number(b.id))
  if (!typeFilter.value) return sorted
  return sorted.filter((u) => u.type === typeFilter.value)
})
const deriveDrill = computed(() => drills.value.find((d) => d.id === deriveForm.value.drillId))
const craftBlueprint = computed(() => unitBlueprints.value.find((b) => b.id === craftForm.value.blueprintId))
const drillNameMap = computed(() => Object.fromEntries(drills.value.map((d) => [d.id, d.name])))

// 来源操典 / 图纸决定可用装备类别：操典单位受操典限制，制造单位受图纸限制
const associatedDrill = computed(() => {
  const form = editForm.value
  if (!form || form.type !== 'DRILL' || form.drillId == null) return null
  return drills.value.find((d) => Number(d.id) === Number(form.drillId)) || null
})
const associatedBlueprint = computed(() => {
  const form = editForm.value
  if (!form || form.type !== 'CRAFTED' || form.blueprintId == null) return null
  return unitBlueprints.value.find((b) => Number(b.id) === Number(form.blueprintId)) || null
})
const associatedDrillCategories = computed(() => drillAllowedCategories(associatedDrill.value))
const associatedBlueprintCategories = computed(() => blueprintAllowedCategories(associatedBlueprint.value))
const sourceCategories = computed(() => associatedDrill.value
  ? associatedDrillCategories.value
  : associatedBlueprint.value ? associatedBlueprintCategories.value : null)
const sourceLabelOfEdit = computed(() => associatedDrill.value ? '操典' : associatedBlueprint.value ? '制造图纸' : '')
// 装备按来源的「可配置装备类型」分组；已选但类别不符的历史装备单独成组，便于点击移除
function withInvalidGroup(groups, selectedIds) {
  const allowedIds = new Set(groups.flatMap((g) => g.equipments).map((eq) => Number(eq.id)))
  const invalid = equipments.value
    .filter((eq) => selectedIds.has(Number(eq.id)) && !allowedIds.has(Number(eq.id)))
    .map((eq) => ({ ...eq, invalidCategory: true }))
  if (invalid.length) {
    groups.push({ type: '类别不符（已选）', categories: [], equipments: invalid, invalidGroup: true })
  }
  return groups
}
const editorEquipGroups = computed(() => withInvalidGroup(
  equipmentGroupsBySource(associatedDrill.value || associatedBlueprint.value, equipments.value),
  new Set((editForm.value?.equipList || []).map(Number))
))
const deriveEquipGroups = computed(() => equipmentGroupsBySource(deriveDrill.value, equipments.value))
const craftEquipGroups = computed(() => withInvalidGroup(
  equipmentGroupsBySource(craftBlueprint.value, equipments.value),
  new Set((craftForm.value.equipmentIds || []).map(Number))
))

function isEquipSelected(list, id) {
  return (list || []).some((selected) => Number(selected) === Number(id))
}

function toggleEquip(list, id) {
  const index = (list || []).findIndex((selected) => Number(selected) === Number(id))
  if (index >= 0) list.splice(index, 1)
  else list.push(Number(id))
}

function toggleEditorEquip(id) {
  toggleEquip(editForm.value.equipList, id)
  syncUnitArrays('equipList', 'equipmentIds')
}

function toggleDeriveEquip(id) {
  toggleEquip(deriveForm.value.equipmentIds, id)
}

function toggleCraftEquip(id) {
  toggleEquip(craftForm.value.equipmentIds, id)
}

// 派生预览按可配置装备类型动态展示使用类别
const drillCategoryText = computed(() => {
  const drill = deriveDrill.value
  if (!drill) return ''
  const slots = parseStringArray(drill.equipSlots)
  const map = parseCategoryMap(drill.equipCategoryMap, {
    '武器': parseCategoryArray(drill.weaponType),
    '护甲': parseCategoryArray(drill.armorType)
  })
  Object.keys(map).forEach((name) => { if (!slots.includes(name)) delete map[name] })
  const parts = Object.entries(map)
    .filter(([, list]) => Array.isArray(list) && list.length)
    .map(([type, list]) => `${type}：${list.join('、')}`)
  return parts.length ? parts.join(' · ') : '类别：未指定'
})

// 制造预览同样按图纸配置的类型展示
const blueprintCategoryText = computed(() => {
  const bp = craftBlueprint.value
  if (!bp) return ''
  const slots = parseStringArray(bp.equipSlots)
  const map = parseCategoryMap(bp.equipCategoryMap)
  Object.keys(map).forEach((name) => { if (!slots.includes(name)) delete map[name] })
  const parts = Object.entries(map)
    .filter(([, list]) => Array.isArray(list) && list.length)
    .map(([type, list]) => `${type}：${list.join('、')}`)
  return parts.length ? parts.join(' · ') : '类别：未指定'
})

watch(unitCount, (n) => emit('count-change', n), { immediate: true })

const unitAuto = createAutoSaver({
  label: '单位',
  read: () => editForm.value,
  validate: (v) => {
    if (!props.factionId) return '请先选择阵营'
    if (!v?.id) return '请先新建单位'
    if (!v.name || !v.name.trim()) return '单位名称不能为空'
    return true
  },
  build: (v) => {
    const payload = { ...v }
    payload.skillIds = JSON.stringify(v.skillList)
    payload.skills = JSON.stringify(skillNamesOf(v.skillList))
    payload.abilitySkillIds = JSON.stringify(v.abilityList)
    payload.abilities = JSON.stringify(skillNamesOf(v.abilityList))
    payload.equipmentIds = JSON.stringify(v.equipList)
    payload.tagIds = JSON.stringify(v.tagList || [])
    delete payload.skillList
    delete payload.abilityList
    delete payload.equipList
    delete payload.tagList
    delete payload.inheritedTagIds
    delete payload.raceName
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateFactionUnit(props.factionId, payload.id, payload),
  onSaved: () => loadUnits(),
  restore: (snapshot) => { editForm.value = { ...snapshot } }
})

watch([() => props.factionId, () => props.focusUnitId], ([id]) => load(id), { immediate: true })

async function load(id) {
  if (!id) {
    units.value = []
    equipments.value = []
    raceOptions.value = []
    unitBlueprints.value = []
    availableUnitBlueprintIds.value = []
    resourceRows.value = []
    globalUnits.value = []
    factionName.value = ''
    editForm.value = null
    return
  }
  loading.value = true
  try {
    const [unitRows, eqRows, raceConfig, drillRows, bpRows, availableIds, resRows, globalRows, faction, techRows, tagRows, skillRows] = await Promise.all([
      getFactionUnits(id), getFactionEquipments(id),
      getFactionRaces(id).catch(() => ({})),
      listDrills().catch(() => []),
      listBlueprints('UNIT').catch(() => []),
      listAvailableBlueprintIds(id, 'UNIT').catch(() => []),
      getFactionResources(id).catch(() => []),
      listUnits().catch(() => []),
      getFaction(id).catch(() => ({})),
      listTechNodes().catch(() => []),
      listUnitTags().catch(() => []),
      listUnitSkills().catch(() => [])
    ])
    equipments.value = eqRows
    resourceRows.value = resRows
    drills.value = drillRows
    unitBlueprints.value = bpRows
    availableUnitBlueprintIds.value = availableIds
    globalUnits.value = globalRows
    factionName.value = faction.name || ''
    factionEra.value = faction.era || 'TRIBE'
    factionTechIds.value = faction.techIds || []
    techNodesForImport.value = techRows
    unitTags.value = tagRows
    unitSkills.value = skillRows
    raceOptions.value = buildRaceOptions(raceConfig)
    const names = new Map(raceOptions.value.map((r) => [r.id, r.name]))
    units.value = unitRows.map((u) => ({ ...u, raceName: names.get(u.raceId) }))
    if (isFocused.value) {
      const focused = units.value.find((u) => Number(u.id) === Number(props.focusUnitId))
      editForm.value = focused ? toEditForm(focused) : null
      unitAuto.reset()
    } else {
      editForm.value = null
    }
  } catch (e) {
    ElMessage.error('加载单位库失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function buildRaceOptions(config) {
  const rows = []
  if (config.mainRaceId) rows.push({ id: config.mainRaceId, name: config.mainRaceName || ('种族 #' + config.mainRaceId) })
  for (const m of config.minorities || []) {
    rows.push({ id: m.raceId, name: m.raceName || ('种族 #' + m.raceId) })
  }
  return rows
}

async function loadUnits() {
  if (!props.factionId) return
  const rows = await getFactionUnits(props.factionId)
  const names = new Map(raceOptions.value.map((r) => [r.id, r.name]))
  units.value = rows.map((u) => ({ ...u, raceName: names.get(u.raceId) }))
  if (editForm.value?.id) {
    const found = units.value.find((u) => u.id === editForm.value.id)
    if (found) editForm.value = toEditForm(found)
  }
}

function toEditForm(unit) {
  return {
    ...unit,
    rank: unit.rank || 'CORE',
    skillList: skillIdsOf(unit),
    abilityList: abilityIdsOf(unit),
    equipList: parseIdArray(unit.equipmentIds),
    tagList: parseIdArray(unit.tagIds)
  }
}

function selectUnit(unit) {
  editForm.value = toEditForm(unit)
  unitAuto.reset()
}

function syncUnitArrays(listKey, field) {
  editForm.value[field] = JSON.stringify(editForm.value[listKey])
  unitAuto.commit()
}

async function createUnit(type) {
  if (!props.factionId) return
  try {
    const created = await createFactionUnit(props.factionId, {
      name: '未命名单位', type, rank: 'CORE', description: '', era: 'TRIBE', raceId: null,
      equipmentIds: '[]', skills: '[]', skillIds: '[]', abilities: '[]', abilitySkillIds: '[]', tagIds: '[]', model: ''
    })
    await loadUnits()
    selectUnit(units.value.find((u) => u.id === created.id) || created)
    ElMessage.success('单位已创建（ID #' + created.id + '），修改后自动保存')
  } catch (e) {
    ElMessage.error('新建单位失败：' + e.message)
  }
}

async function handleDelete(unit) {
  try {
    await ElMessageBox.confirm(`确定删除单位「${unit.name}」吗？此操作不可撤销。`, '删除单位', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteFactionUnit(props.factionId, unit.id)
    if (editForm.value?.id === unit.id) editForm.value = null
    await loadUnits()
    ElMessage.success('单位已删除')
  } catch (e) {
    ElMessage.error('删除单位失败：' + e.message)
  }
}

// ==================== 操典派生 ====================
function openDeriveDialog() {
  deriveForm.value = {
    drillId: drills.value[0]?.id ?? null,
    raceId: raceOptions.value[0]?.id ?? null,
    equipmentIds: [], name: '', rank: 'CORE'
  }
  deriveOpen.value = true
}

function onDerillChange() {
  deriveForm.value.name = ''
  deriveForm.value.equipmentIds = []
}

async function submitDerive() {
  if (!deriveForm.value.drillId) { ElMessage.warning('请选择训练操典'); return }
  if (!deriveForm.value.raceId) { ElMessage.warning('请选择派生种族'); return }
  deriving.value = true
  try {
    const created = await deriveFactionUnit(props.factionId, deriveForm.value)
    deriveOpen.value = false
    await loadUnits()
    selectUnit(units.value.find((u) => u.id === created.id) || created)
    ElMessage.success('操典单位已派生并加入单位库')
  } catch (e) {
    ElMessage.error('派生失败：' + e.message)
  } finally {
    deriving.value = false
  }
}

// ==================== 从单位库加入 ====================
function openImportDialog() {
  importOpen.value = true
}

async function submitImport(unit) {
  importingId.value = unit.id
  try {
    const created = await importFactionUnit(props.factionId, unit.id)
    await loadUnits()
    selectUnit(units.value.find((u) => u.id === created.id) || created)
    ElMessage.success(`单位「${unit.name}」已加入阵营单位库`)
  } catch (e) {
    ElMessage.error('导入失败：' + e.message)
  } finally {
    importingId.value = null
  }
}

// ==================== 图纸制造 ====================
async function openCraftDialog() {
  try {
    // 每次打开都按阵营当前状态刷新，避免在其它标签研发科技/采用政体后列表过期
    availableUnitBlueprintIds.value = await listAvailableBlueprintIds(props.factionId, 'UNIT')
  } catch (e) {
    ElMessage.error('加载可用图纸失败：' + e.message)
    return
  }
  if (!craftableUnitBlueprints.value.length) {
    ElMessage.warning('当前阵营暂无可用的单位制造图纸（需满足图纸时代与解锁需求）')
    return
  }
  craftForm.value = {
    blueprintId: craftableUnitBlueprints.value[0].id,
    model: '', name: '', equipmentIds: [], rank: 'CORE'
  }
  craftOpen.value = true
}

function onCraftBlueprintChange() {
  craftForm.value.model = ''
  craftForm.value.name = ''
  // 不同图纸可用装备类别不同，换图纸时清空已选装备避免提交类别不符的数据
  craftForm.value.equipmentIds = []
}

async function submitCraft() {
  if (!craftForm.value.blueprintId) { ElMessage.warning('请选择单位制造图纸'); return }
  crafting.value = true
  try {
    const created = await craftFactionUnit(props.factionId, craftForm.value)
    craftOpen.value = false
    await loadUnits()
    await getFactionResources(props.factionId).then((res) => { resourceRows.value = res })
    selectUnit(units.value.find((u) => u.id === created.id) || created)
    ElMessage.success('制造单位已加入单位库，资源库存已扣除')
  } catch (e) {
    ElMessage.error('制造失败：' + e.message)
  } finally {
    crafting.value = false
  }
}
</script>

<style scoped>
.faction-unit-section {
  height: 100%; min-height: 0; margin-bottom: 0;
  display: flex; flex-direction: column;
}
.faction-unit-section :deep(.section-title) { flex-shrink: 0; }
.unit-layout {
  flex: 1; min-height: 0; overflow: hidden;
  display: grid; grid-template-columns: 280px minmax(0, 1fr); gap: 14px;
}
.unit-layout.focus-layout { grid-template-columns: minmax(0, 1fr); }
.unit-list-panel {
  display: flex; flex-direction: column; min-width: 0; min-height: 0;
  overflow: hidden; height: 100%;
  border: 1px solid var(--border); border-radius: 10px;
  padding: 10px; background: rgba(13,15,28,.35);
}
.list-panel-head {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 12px; font-weight: 600; margin-bottom: 8px;
}
.unit-count { font-size: 11px; color: var(--muted); font-weight: 400; }
.unit-toolbar { display: grid; grid-template-columns: 1fr 1fr; gap: 6px; margin-bottom: 8px; }
.unit-toolbar .el-button { width: 100%; margin: 0; }
.unit-type-filter { margin-bottom: 8px; }
.unit-type-filter :deep(.el-radio-group) { display: flex; width: 100%; }
.unit-type-filter :deep(.el-radio-button) { flex: 1; }
.unit-type-filter :deep(.el-radio-button__inner) { width: 100%; padding: 6px 3px; }
.unit-grid { display: flex; flex-direction: column; gap: 6px; flex: 1; min-height: 0; overflow-y: auto; padding-right: 4px; }
.unit-card {
  position: relative; border: 1px solid var(--border); border-radius: 8px;
  padding: 8px 10px; cursor: pointer; background: rgba(29,34,57,.5); transition: .15s;
}
.unit-card:hover { border-color: var(--gold); }
.unit-card.active { border-color: var(--gold); box-shadow: 0 0 0 1px var(--gold) inset; }
.unit-card-head { display: flex; align-items: center; gap: 6px; }
.unit-name { font-weight: 600; font-size: 13px; }
.unit-type-tag { font-size: 10px; padding: 1px 6px; border-radius: 8px; border: 1px solid var(--border); }
.unit-type-tag.dril { color: #d8b45a; border-color: rgba(216,180,90,.5); }
.unit-type-tag.crafted { color: #3b82f6; border-color: rgba(59,130,246,.5); }
.unit-type-tag.native { color: #22c55e; border-color: rgba(34,197,94,.5); }
.unit-rank-tag {
  padding: 1px 6px; border-radius: 8px; font-size: 10px; font-weight: 600;
  border: 1px solid var(--border); white-space: nowrap;
}
.unit-card-meta { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 5px; }
.unit-card-meta span { font-size: 10px; color: var(--muted); background: rgba(255,255,255,.06); padding: 1px 5px; border-radius: 6px; }
.unit-card-desc { font-size: 11px; color: var(--muted); margin-top: 5px; line-height: 1.4; }
.unit-delete { position: absolute; top: 4px; right: 4px; }
.unit-editor-panel {
  min-width: 0; min-height: 0; height: 100%; overflow: hidden;
  display: flex; flex-direction: column;
  border: 1px solid var(--border); border-radius: 10px;
  padding: 12px 14px; background: rgba(13,15,28,.2);
}
.unit-editor-scroll { flex: 1; min-height: 0; overflow-y: auto; padding-right: 6px; }
.unit-editor { min-width: 0; }
.editor-mini-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
@media (max-width: 1100px) {
  .faction-unit-section { height: auto; }
  .unit-layout { display: block; overflow: visible; }
  .unit-list-panel { height: auto; }
  .unit-grid { max-height: 320px; }
  .unit-editor-panel { height: auto; overflow: visible; }
  .unit-editor-scroll { overflow: visible; }
}
.inherited-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.inherited-tag {
  font-size: 11px; padding: 2px 8px; border-radius: 10px;
  color: #d8b45a; border: 1px solid rgba(216,180,90,.45); background: rgba(216,180,90,.08);
}
.source-note { font-size: 11px; color: var(--muted); }
.hint-text { font-size: 11px; color: var(--muted); margin: 4px 0 0; }
.equip-picker { width: 100%; }
.equip-picker-head {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  font-size: 11px; color: var(--muted); margin-bottom: 6px;
}
.equip-picker-tip { color: var(--muted); opacity: .8; }
/* 分组区不单独滚动，由编辑区 / 弹窗自身的滚动容器统一承载 */
.equip-picker-groups {
  display: flex; flex-direction: column; gap: 8px;
}
.equip-group {
  border: 1px solid var(--border); border-radius: 8px;
  padding: 8px; background: rgba(13,15,28,.25);
}
.equip-group.invalid-group { border-color: rgba(229,72,77,.45); }
.equip-group-head {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  font-size: 11px; color: var(--muted); margin-bottom: 6px;
}
.equip-group-head strong { font-size: 12px; color: var(--gold); }
.invalid-group .equip-group-head strong { color: #e5484d; }
.equip-group-empty { font-size: 11px; color: var(--muted); padding: 4px 0; }
.equip-picker-grid {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(180px, 1fr)); gap: 8px;
}
.equip-picker-grid.dialog-grid { grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); }
.equip-card {
  position: relative; border: 1px solid var(--border); border-radius: 8px;
  padding: 8px 10px; cursor: pointer; background: rgba(29,34,57,.5); transition: .15s;
  user-select: none;
}
.equip-card:hover { border-color: var(--gold); }
.equip-card.selected { border-color: var(--gold); box-shadow: 0 0 0 1px var(--gold) inset; background: rgba(216,180,90,.08); }
.equip-card.invalid { border-color: rgba(229,72,77,.55); }
.equip-card.invalid:hover { border-color: #e5484d; }
.equip-card-head { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.equip-name { font-weight: 600; font-size: 13px; }
/* 装备卡片标签与单位列表的类型 / 位阶标签统一：小号描边胶囊 + 淡色底 */
.source-tag, .selected-tag, .invalid-tag, .equip-card-meta span {
  font-size: 10px; line-height: 1.3; white-space: nowrap;
  padding: 1px 6px; border-radius: 8px; border: 1px solid var(--border);
}
.source-tag { color: #3b82f6; border-color: rgba(59,130,246,.5); background: rgba(59,130,246,.08); }
.selected-tag { color: #d8b45a; border-color: rgba(216,180,90,.5); background: rgba(216,180,90,.08); }
.invalid-tag { color: #e5484d; border-color: rgba(229,72,77,.5); background: rgba(229,72,77,.08); }
.equip-card-meta { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 4px; }
.equip-card-meta span { color: var(--muted); background: rgba(255,255,255,.04); }
.equip-card-desc { font-size: 11px; color: var(--muted); margin-top: 4px; line-height: 1.4; }
.unit-card-meta .source-drill { color: #d8b45a; background: rgba(216,180,90,.12); }
.derive-preview { padding: 10px; border: 1px solid var(--border); border-radius: 8px; font-size: 12px; line-height: 1.8; margin-bottom: 12px; }
.craft-desc { color: var(--muted); }
.unit-card-meta .source-chip { color: #22c55e; background: rgba(34,197,94,.12); }
.import-tip { font-size: 12px; color: var(--muted); margin-bottom: 10px; }
.import-list { display: flex; flex-direction: column; gap: 8px; max-height: 52vh; overflow-y: auto; }
.import-row {
  display: flex; align-items: center; gap: 12px;
  border: 1px solid var(--border); border-radius: 8px; padding: 10px 12px;
  background: rgba(29,34,57,.5);
}
.import-row.unavailable { opacity: .65; }
.import-row.imported { border-color: rgba(34,197,94,.4); }
.import-row-main { flex: 1; min-width: 0; }
.import-row-title { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.import-row-title strong { font-size: 13px; }
.import-era { font-size: 10px; color: var(--gold); }
.import-state { font-size: 10px; padding: 1px 6px; border-radius: 8px; }
.import-state.imported { color: #22c55e; background: rgba(34,197,94,.12); }
.import-state.locked { color: #e5484d; background: rgba(229,72,77,.12); }
.import-row-desc { font-size: 11px; color: var(--muted); margin-top: 5px; line-height: 1.4; }
.import-row-req { font-size: 10px; color: #8fa8d8; margin-top: 4px; }
.import-row-reasons { font-size: 10px; color: #e5484d; margin-top: 3px; }
</style>
