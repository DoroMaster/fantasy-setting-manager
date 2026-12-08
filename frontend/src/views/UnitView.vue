<template>
  <div :class="embedded ? 'app-shell unit-shell unit-embedded' : 'app-shell unit-shell'">
    <div class="unit-tabs">
      <button :class="['unit-tab-btn', { active: activeTab === 'unit' }]" @click="activeTab = 'unit'">
        单位列表 <span class="tab-num">{{ units.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'drill' }]" @click="activeTab = 'drill'">
        训练操典 <span class="tab-num">{{ drills.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'blueprint' }]" @click="activeTab = 'blueprint'">
        制造图纸 <span class="tab-num">{{ blueprints.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'equipmentType' }]" @click="activeTab = 'equipmentType'">
        装备类型 <span class="tab-num">{{ equipmentTypeCount }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'unitTag' }]" @click="activeTab = 'unitTag'">
        单位标签 <span class="tab-num">{{ unitTagCount }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'unitSkill' }]" @click="activeTab = 'unitSkill'">
        技能 <span class="tab-num">{{ unitSkillCount }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'equipmentEnhancement' }]" @click="activeTab = 'equipmentEnhancement'">
        装备强化 <span class="tab-num">{{ enhancementCount }}</span>
      </button>
      <span class="unit-tabs-meta">{{ drills.length }} 项操典 · {{ blueprints.length }} 张图纸 · {{ units.length }} 个单位 · {{ unitTagCount }} 个标签 · {{ unitSkillCount }} 个技能 · {{ enhancementCount }} 项强化</span>
    </div>

    <main class="unit-body" v-if="!['equipmentType', 'unitTag', 'unitSkill', 'equipmentEnhancement'].includes(activeTab)">
      <!-- ==================== 训练操典 ==================== -->
      <template v-if="activeTab === 'drill'">
        <aside class="sidebar unit-sidebar">
          <div class="panel-head">
            <h2>训练操典</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="drillCreator.creating.value" @click="drillCreator.create()">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="drillSearch" placeholder="搜索操典名称或说明" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list">
            <div v-for="drill in filteredDrills" :key="drill.id"
                 class="faction-item" :class="{ active: drillForm && drillForm.id === drill.id }"
                 @click="selectDrill(drill)">
              <div class="item-title">
                {{ drill.name }}
                <span class="era-tag" :style="{ color: eraColor(drill.era), borderColor: eraColor(drill.era) }">{{ eraName(drill.era) }}</span>
              </div>
              <div class="item-desc">{{ drill.description || '暂无说明' }}</div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteDrill(drill)" />
            </div>
            <el-empty v-if="!filteredDrills.length && !loading" :description="drillSearch ? '没有匹配的操典' : '尚无训练操典'" />
          </div>
        </aside>

        <section class="editor">
          <template v-if="drillForm">
            <div class="editor-head">
              <div>
                <h2>编辑训练操典</h2>
                <p>ID #{{ drillForm.id }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetDrill">还原</el-button>
                <span class="autosave-state" :class="drillAuto.status.value"><i></i>{{ autosaveText(drillAuto.status.value) }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⚔</span> 基础框架</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="操典名称">
                    <el-input v-model="drillForm.name" maxlength="50" @blur="drillAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="所属时代">
                    <el-select v-model="drillForm.era" style="width:100%" @change="drillAuto.commit()">
                      <el-option v-for="e in ERA_OPTIONS" :key="e.value" :label="`${e.label}（${e.range}）`" :value="e.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="单位标签（可多选）">
                    <UnitTagField
                      v-model="drillForm.tagList"
                      :tags="unitTags"
                      placeholder="点击选择标签，派生的操典单位将固定继承"
                      hint="所选标签会固定继承到由本操典派生的阵营单位，继承项在阵营单位中不可移除。"
                      @change="syncDrillArrays('tagList', 'tagIds')"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明（解释这项操典的名称与内容）">
                    <el-input v-model="drillForm.description" type="textarea" :rows="2" resize="none" placeholder="解释这项操典的名称与内容……" @blur="drillAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 固有技能</div>
              <UnitSkillField
                v-model="drillForm.skillList"
                :skills="unitSkills"
                variant="card"
                placeholder="点击添加技能"
                hint="派生于该操典的单位将固定拥有这些技能。"
                @change="drillAuto.commit()"
              />
              <p class="hint-text">派生于该操典的单位都固定拥有这些技能；修改后会同步到已有的派生单位。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⚙</span> 可用装备</div>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="可配置装备类型">
                    <el-select v-model="drillForm.slotList" multiple filterable clearable style="width:100%"
                               placeholder="从装备类型树中选择（武器 / 护甲 / 道具……）"
                               @change="syncEquipTypes(drillForm, drillAuto.commit)">
                      <el-option v-for="t in equipTypeOptions" :key="t.id" :label="t.name" :value="t.name">
                        <span>{{ t.name }}</span>
                        <span v-if="t.description" class="equip-category-desc"> · {{ t.description }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col v-for="type in drillForm.slotList" :key="type" :span="12">
                  <el-form-item :label="`使用${type}类别`">
                    <el-select :model-value="drillForm.categoryMap?.[type] || []" multiple filterable clearable style="width:100%"
                               :placeholder="`从「${type}」下的装备类别中多选`"
                               @update:model-value="(val) => setDrillCategory(type, val)">
                      <el-option v-for="c in categoryOptions(type, drillForm.categoryMap?.[type])" :key="c.id" :label="c.name" :value="c.name">
                        <span>{{ c.name }}</span>
                        <span v-if="c.description" class="equip-category-desc"> · {{ c.description }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col v-if="!drillForm.slotList?.length" :span="24">
                  <p class="hint-text">请先选择「可配置装备类型」，再选择对应的使用类别。</p>
                </el-col>
              </el-row>
              <p class="hint-text">选择装备类型后，下方会显示对应的「使用X类别」多选；类别保存为 JSON，派生的操典单位会继承可用装备限制。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⌬</span> 解锁需求</div>
              <el-form-item label="解锁节点（单选）">
                <div class="unlock-field" @click="openUnlockPicker('drill')">
                  <template v-if="drillForm.unlockKey">
                    <span class="unlock-field-type">{{ unlockTypeName(parseUnlockKey(drillForm.unlockKey).unlockType) }}</span>
                    <span class="polity-field-name">{{ unlockNodeName(drillForm.unlockKey) }}</span>
                    <el-button link type="danger" size="small" @click.stop="clearUnlock('drill')">清空</el-button>
                  </template>
                  <span v-else class="polity-field-placeholder">点击从科技 / 政体图谱中选择解锁节点</span>
                  <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                </div>
              </el-form-item>
              <p class="hint-text">点击打开节点图谱：选择科技时须研发该科技；选择组织形态 / 权力制度 / 议政制度时，阵营采用后即可派生。</p>
            </div>
          </template>
          <el-empty v-else description="从左侧选择操典，或点击「新建」" />
        </section>
      </template>

      <!-- ==================== 单位列表 ==================== -->
      <template v-else-if="activeTab === 'unit'">
        <aside class="sidebar unit-sidebar">
          <div class="panel-head">
            <h2>单位列表</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="unitCreator.creating.value" @click="unitCreator.create()">新建独立单位</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="unitSearch" placeholder="搜索单位名称、阵营或说明" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="bp-type-filter unit-list-filter">
            <el-radio-group v-model="unitScopeFilter" size="small">
              <el-radio-button label="">全部归属</el-radio-button>
              <el-radio-button label="FACTION">阵营单位</el-radio-button>
              <el-radio-button label="GLOBAL">独立单位</el-radio-button>
            </el-radio-group>
          </div>
          <div class="bp-type-filter unit-list-filter">
            <el-radio-group v-model="unitTypeFilter" size="small">
              <el-radio-button label="">全部类型</el-radio-button>
              <el-radio-button v-for="t in UNIT_TYPES" :key="t.value" :label="t.value">{{ t.label }}</el-radio-button>
            </el-radio-group>
          </div>
          <div class="faction-list">
            <div v-for="unit in filteredUnits" :key="unit.rowKey"
                 class="faction-item" :class="{ active: selectedUnitKey === unit.rowKey }"
                 @click="selectUnifiedUnit(unit)">
              <div class="item-title">
                {{ unit.name }}
                <span class="unit-kind-tag" :class="unit.type?.toLowerCase()">{{ unitTypeName(unit.type) }}</span>
                <span class="unit-rank-tag" :style="unitRankStyle(unit.rank)">{{ unitRankName(unit.rank) }}</span>
                <span class="unit-scope-tag" :class="unit.origin.toLowerCase()">{{ unit.origin === 'FACTION' ? '阵营' : '独立' }}</span>
              </div>
              <div class="item-desc">
                <span v-if="unit.factionName" class="unit-scope-mini">阵营：{{ unit.factionName }}</span>
                <span v-if="unitSourceName(unit)" class="unit-source-mini">来源：{{ unitSourceName(unit) }}</span>
                <span v-if="inheritedTagNames(unit).length" class="unit-inherited-mini" :title="'继承标签：' + inheritedTagNames(unit).join('、')">继承：{{ inheritedTagNames(unit).join('、') }}</span>
                {{ unit.description || (unit.origin === 'GLOBAL' ? unitRequirement(unit, techNameMap, raceNameMap) : '暂无说明') }}
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleUnifiedDelete(unit)" />
            </div>
            <el-empty v-if="!filteredUnits.length && !loading" :description="unitSearch ? '没有匹配的单位' : '尚无单位'" />
          </div>
        </aside>

        <section class="editor" :class="{ 'faction-editor': !!selectedFactionUnit }">
          <template v-if="selectedFactionUnit">
            <div class="editor-head">
              <div>
                <h2>编辑阵营单位</h2>
                <p>{{ selectedFactionUnit.factionName }} · 阵营单位 #{{ selectedFactionUnit.id }} · 内容以阵营单位库为准</p>
              </div>
            </div>
            <div class="focused-faction-unit">
              <FactionUnitSection
                :key="selectedFactionUnit.rowKey"
                :faction-id="selectedFactionUnit.factionId"
                :focus-unit-id="selectedFactionUnit.id"
              />
            </div>
          </template>
          <template v-else-if="unitForm">
            <div class="editor-head">
              <div>
                <h2>编辑单位</h2>
                <p>ID #{{ unitForm.id }} · 修改后自动保存 · 阵营单位库按需求导入</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetUnit">还原</el-button>
                <span class="autosave-state" :class="unitAuto.status.value"><i></i>{{ autosaveText(unitAuto.status.value) }}</span>
              </div>
            </div>

            <el-form class="unit-editor-form" label-width="96px" @submit.prevent>
            <div class="section-card">
              <div class="section-title"><span class="section-icon">⚔</span> 基础信息</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="单位名称">
                    <el-input v-model="unitForm.name" maxlength="50" @blur="unitAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="单位类型">
                    <el-select v-model="unitForm.type" style="width:100%" @change="onUnitTypeChange">
                      <el-option v-for="t in UNIT_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item>
                    <template #label>单位位阶<small class="field-label-hint">展示定位</small></template>
                    <el-select v-model="unitForm.rank" style="width:100%" @change="unitAuto.commit()">
                      <el-option v-for="r in UNIT_RANKS" :key="r.value" :label="r.label" :value="r.value">
                        <span :style="{ color: r.color }">{{ r.label }}</span>
                        <span class="equip-category-desc"> · {{ r.desc }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col v-if="unitForm.type === 'DRILL'" :span="12">
                  <el-form-item label="来源操典">
                    <el-select v-model="unitForm.drillId" filterable clearable style="width:100%"
                               placeholder="选择训练操典" @change="unitAuto.commit()">
                      <el-option v-for="d in drills" :key="d.id" :label="d.name" :value="d.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col v-if="unitForm.type === 'CRAFTED'" :span="12">
                  <el-form-item label="来源图纸">
                    <el-select v-model="unitForm.blueprintId" filterable clearable style="width:100%"
                               placeholder="选择单位制造图纸" @change="unitAuto.commit()">
                      <el-option v-for="b in unitBlueprints" :key="b.id" :label="b.name" :value="b.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item>
                    <template #label>单位标签<small class="field-label-hint">可多选</small></template>
                    <UnitTagField
                      v-model="unitForm.tagList"
                      :tags="unitTags"
                      :inherited-ids="unitForm.inheritedTagIds || []"
                      placeholder="点击选择标签，导入阵营单位库时一并带入"
                      hint="自有标签会随单位导入阵营单位库；操典/制造单位的来源标签由操典/图纸自动继承，修改来源标签会同步更新。"
                      @change="syncUnitArrays('tagList', 'tagIds')"
                    />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item>
                    <template #label>说明<small class="field-label-hint">解释名称与内容</small></template>
                    <el-input v-model="unitForm.description" type="textarea" :rows="2" resize="none" placeholder="解释这项单位的名称与内容……" @blur="unitAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
              <p class="hint-text">操典单位须关联训练操典，制造单位须关联单位图纸；导入阵营单位库时来源会一并带入，并自动继承来源标签。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⌬</span> 加入需求</div>
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="所属时代">
                    <el-select v-model="unitForm.era" style="width:100%" @change="unitAuto.commit()">
                      <el-option v-for="e in ERA_OPTIONS" :key="e.value" :label="`${e.label}（${e.range}）`" :value="e.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item>
                    <template #label>所需科技<small class="field-label-hint">须全部研发</small></template>
                    <el-select v-model="unitForm.techList" multiple filterable clearable
                               placeholder="留空表示无科技需求" style="width:100%" @change="syncUnitArrays('techList', 'reqTechIds')">
                      <el-option v-for="node in techNodes" :key="node.id" :label="node.name" :value="node.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item>
                    <template #label>所需种族<small class="field-label-hint">满足其一即可</small></template>
                    <el-select v-model="unitForm.raceList" multiple filterable clearable
                               placeholder="留空表示无种族需求" style="width:100%" @change="syncUnitArrays('raceList', 'reqRaceIds')">
                      <el-option v-for="r in raceOptions" :key="r.id" :label="r.name" :value="r.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <p class="hint-text">阵营单位库仅能导入满足全部需求的单位；科技须全部研发，种族满足其一即可。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 固有技能</div>
              <UnitSkillField
                v-model="unitForm.skillList"
                :skills="unitSkills"
                variant="card"
                placeholder="点击添加技能"
                hint="该单位固定拥有的技能。"
                @change="unitAuto.commit()"
              />
              <p class="hint-text">从单位技能库选择该单位固定拥有的技能。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 特有能力</div>
              <UnitSkillField
                v-model="unitForm.abilityList"
                :skills="unitSkills"
                variant="card"
                dialog-title="选择特有能力"
                badge="特有"
                placeholder="点击添加特有能力"
                hint="该单位独有的特有能力。"
                @change="unitAuto.commit()"
              />
              <p class="hint-text">特有能力同样来自单位技能库，可与固有技能重复选择。</p>
            </div>

            <div v-if="unitForm.type === 'CRAFTED'" class="section-card">
              <div class="section-title"><span class="section-icon">⌬</span> 单位框架</div>
              <el-row :gutter="20">
                <el-col v-for="field in [{ k: 'model', l: '型号' }, { k: 'energy', l: '能源' }, { k: 'material', l: '主要材料' }]" :key="field.k" :span="8">
                  <el-form-item :label="field.l">
                    <el-input v-model="unitForm[field.k]" @blur="unitAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
            </el-form>
          </template>
          <el-empty v-else description="从左侧选择单位，或点击「新建独立单位」" />
        </section>
      </template>

      <!-- ==================== 制造图纸 ==================== -->
      <template v-else>
        <aside class="sidebar unit-sidebar">
          <div class="panel-head">
            <h2>制造图纸</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="blueprintCreator.creating.value" @click="blueprintCreator.create()">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="blueprintSearch" placeholder="搜索图纸名称或说明" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="bp-type-filter">
            <el-radio-group v-model="blueprintTypeFilter" size="small">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="EQUIPMENT">装备图纸</el-radio-button>
              <el-radio-button label="UNIT">单位图纸</el-radio-button>
            </el-radio-group>
          </div>
          <div class="faction-list">
            <div v-for="bp in filteredBlueprints" :key="bp.id"
                 class="faction-item" :class="{ active: blueprintForm && blueprintForm.id === bp.id }"
                 @click="selectBlueprint(bp)">
              <div class="item-title">
                {{ bp.name }}
                <span class="bp-type-tag" :class="bp.type.toLowerCase()">{{ blueprintTypeName(bp.type) }}</span>
              </div>
              <div class="item-desc">{{ bp.description || resourceSummary(bp.resources) }}</div>
              <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDeleteBlueprint(bp)" />
            </div>
            <el-empty v-if="!filteredBlueprints.length && !loading" :description="blueprintSearch ? '没有匹配的图纸' : '尚无制造图纸'" />
          </div>
        </aside>

        <section class="editor">
          <template v-if="blueprintForm">
            <div class="editor-head">
              <div>
                <h2>编辑制造图纸</h2>
                <p>ID #{{ blueprintForm.id }} · 修改后自动保存</p>
              </div>
              <div class="head-actions">
                <el-button @click="resetBlueprint">还原</el-button>
                <span class="autosave-state" :class="blueprintAuto.status.value"><i></i>{{ autosaveText(blueprintAuto.status.value) }}</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基础信息</div>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="图纸名称">
                    <el-input v-model="blueprintForm.name" maxlength="50" @blur="blueprintAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="图纸类型">
                    <el-select v-model="blueprintForm.type" style="width:100%" @change="blueprintAuto.commit()">
                      <el-option v-for="t in BLUEPRINT_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="所属时代">
                    <el-select v-model="blueprintForm.era" style="width:100%" @change="blueprintAuto.commit()">
                      <el-option v-for="e in ERA_OPTIONS" :key="e.value" :label="`${e.label}（${e.range}）`" :value="e.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item :label="blueprintForm.type === 'EQUIPMENT' ? '产出装备名称' : '产出单位类型名'">
                    <el-input v-model="blueprintForm.outputName" placeholder="如 单手剑 / 魔偶" @blur="blueprintAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col v-if="blueprintForm.type === 'EQUIPMENT'" :span="12">
                  <el-form-item label="产出装备类别">
                    <el-select v-model="blueprintForm.outputCategory"
                               filterable clearable style="width:100%" placeholder="从装备类型树下的装备类别中选择"
                               @change="blueprintAuto.commit()">
                      <el-option-group v-for="group in blueprintOutputCategoryOptions" :key="group.label" :label="group.label">
                        <el-option v-for="c in group.options" :key="c.value" :label="c.label" :value="c.value">
                          <span>{{ c.label }}</span>
                          <span v-if="c.description" class="equip-category-desc"> · {{ c.description }}</span>
                        </el-option>
                      </el-option-group>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明（解释这项图纸的名称与内容）">
                    <el-input v-model="blueprintForm.description" type="textarea" :rows="2" resize="none" placeholder="解释这项图纸的名称与内容……" @blur="blueprintAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div v-if="blueprintForm.type === 'UNIT'" class="section-card">
              <div class="section-title"><span class="section-icon">⚙</span> 单位框架</div>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="单位标签（可多选）">
                    <UnitTagField
                      v-model="blueprintForm.tagList"
                      :tags="unitTags"
                      placeholder="点击选择标签，制造的该类单位将固定继承"
                      hint="所选标签会固定继承到由本图纸制造的阵营单位，继承项在阵营单位中不可移除。"
                      @change="syncBlueprintArrays('tagList', 'tagIds')"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div v-if="blueprintForm.type === 'UNIT'" class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 固有技能</div>
              <UnitSkillField
                v-model="blueprintForm.skillList"
                :skills="unitSkills"
                variant="card"
                placeholder="点击添加技能"
                hint="由本图纸制造的该类单位将固定拥有这些技能。"
                @change="blueprintAuto.commit()"
              />
              <p class="hint-text">由本图纸制造的该类单位都固定拥有这些技能；修改后会同步到已有的制造单位。</p>
            </div>

            <div v-if="blueprintForm.type === 'UNIT'" class="section-card">
              <div class="section-title"><span class="section-icon">⚙</span> 可用装备</div>
              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="可配置装备类型">
                    <el-select v-model="blueprintForm.slotList" multiple filterable clearable style="width:100%"
                               placeholder="从装备类型树中选择（武器 / 护甲 / 道具……）"
                               @change="syncEquipTypes(blueprintForm, blueprintAuto.commit)">
                      <el-option v-for="t in equipTypeOptions" :key="t.id" :label="t.name" :value="t.name">
                        <span>{{ t.name }}</span>
                        <span v-if="t.description" class="equip-category-desc"> · {{ t.description }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row v-if="blueprintForm.slotList?.length" :gutter="20">
                <el-col v-for="type in blueprintForm.slotList" :key="type" :span="12">
                  <el-form-item :label="`使用${type}类别`">
                    <el-select :model-value="blueprintForm.categoryMap?.[type] || []" multiple filterable clearable style="width:100%"
                               :placeholder="`从「${type}」下的装备类别中多选`"
                               @update:model-value="(val) => setBlueprintCategory(type, val)">
                      <el-option v-for="c in categoryOptions(type, blueprintForm.categoryMap?.[type])" :key="c.id" :label="c.name" :value="c.name">
                        <span>{{ c.name }}</span>
                        <span v-if="c.description" class="equip-category-desc"> · {{ c.description }}</span>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row v-if="!blueprintForm.slotList?.length" :gutter="20">
                <el-col :span="24">
                  <p class="hint-text">请先选择「可配置装备类型」，再选择对应的使用类别。</p>
                </el-col>
              </el-row>
              <p class="hint-text">选择装备类型后，下方会显示对应的「使用X类别」多选；制造的该类单位会继承这些类别。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">▣</span> 消耗资源</div>
              <div class="resource-rows">
                <div v-for="(row, idx) in blueprintForm.resourceRows" :key="idx" class="resource-row">
                  <el-select v-model="row.code" filterable allow-create placeholder="资源" style="width:180px"
                             @change="onResourceCodeChange(row)">
                    <el-option v-for="r in resourceOptions" :key="r.code" :label="r.label" :value="r.code" />
                  </el-select>
                  <el-input v-model="row.name" placeholder="显示名" style="width:140px" @blur="blueprintAuto.commit()" />
                  <el-input-number v-model="row.amount" :min="0" :max="99999" size="small" @change="syncBlueprintResources" />
                  <el-button link type="danger" :icon="Delete" @click="removeResourceRow(idx)" />
                </div>
                <el-button size="small" :icon="Plus" @click="addResourceRow">添加资源</el-button>
              </div>
              <p class="hint-text">阵营制造时按此处清单扣除资源库存，库存不足则无法制造。</p>
            </div>

            <div class="section-card">
              <div class="section-title"><span class="section-icon">⌬</span> 解锁需求</div>
              <el-form-item label="解锁节点（单选）">
                <div class="unlock-field" @click="openUnlockPicker('blueprint')">
                  <template v-if="blueprintForm.unlockKey">
                    <span class="unlock-field-type">{{ unlockTypeName(parseUnlockKey(blueprintForm.unlockKey).unlockType) }}</span>
                    <span class="polity-field-name">{{ unlockNodeName(blueprintForm.unlockKey) }}</span>
                    <el-button link type="danger" size="small" @click.stop="clearUnlock('blueprint')">清空</el-button>
                  </template>
                  <span v-else class="polity-field-placeholder">点击从科技 / 政体图谱中选择解锁节点</span>
                  <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                </div>
              </el-form-item>
              <p class="hint-text">点击打开节点图谱：选择科技时须研发该科技；选择组织形态 / 权力制度 / 议政制度时，阵营采用后即可使用图纸。</p>
            </div>
          </template>
          <el-empty v-else description="从左侧选择图纸，或点击「新建」" />
        </section>
      </template>
    </main>

    <!-- 装备类型树：作为单位与装备的子模块 -->
    <EquipmentTypeView v-if="activeTab === 'equipmentType'" embedded />

    <!-- 单位标签全局库：作为单位与装备的子模块 -->
    <UnitTagView v-if="activeTab === 'unitTag'" embedded />

    <!-- 单位技能全局库：作为单位与装备的子模块 -->
    <UnitSkillView v-if="activeTab === 'unitSkill'" embedded />

    <!-- 装备强化全局库：作为单位与装备的子模块 -->
    <EquipmentEnhancementView v-if="activeTab === 'equipmentEnhancement'" embedded :focus-id="enhancementFocusId" />

    <!-- 解锁节点图谱选择弹窗（科技 / 组织形态 / 权力制度 / 议政制度） -->
    <UnlockNodePickerDialog
      v-model:open="unlockPickerOpen"
      :current-key="unlockPickerKey"
      :tech-nodes="techNodes"
      :polity-nodes="polityNodesByType"
      :cultures="cultures"
      @selected="onUnlockPicked"
      @clear="clearUnlock(unlockPickerTarget)"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, Search, ArrowRight } from '@element-plus/icons-vue'
import { getWorldCatalog } from '../api/worldMap'
import { listTechNodes } from '../api/tech'
import { listPolityNodes, POLITY_TYPES } from '../api/polity'
import { listRaces } from '../api/race'
import { listCultures } from '../api/culture'
import UnlockNodePickerDialog from '../components/UnlockNodePickerDialog.vue'
import UnitTagField from '../components/UnitTagField.vue'
import UnitSkillField from '../components/UnitSkillField.vue'
import EquipmentTypeView from './EquipmentTypeView.vue'
import UnitTagView from './UnitTagView.vue'
import UnitSkillView from './UnitSkillView.vue'
import EquipmentEnhancementView from './EquipmentEnhancementView.vue'
import FactionUnitSection from '../components/FactionUnitSection.vue'
import { listFactions } from '../api/faction'
import { listEquipmentTypes, listEquipmentTypeTree } from '../api/equipmentType'
import { listUnitTags } from '../api/unitTag'
import { listUnitSkills } from '../api/unitSkill'
import { listEquipmentEnhancements } from '../api/equipmentEnhancement'
import {
  listDrills, createDrill, updateDrill, deleteDrill,
  listBlueprints, createBlueprint, updateBlueprint, deleteBlueprint,
  listUnits, createUnit, updateUnit, deleteUnit,
  getFactionUnits, deleteFactionUnit
} from '../api/unit'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { consumeNavigationPayload } from '../utils/moduleNav'
import {
  UNIT_TYPES, unitTypeName, UNIT_RANKS, unitRankName, unitRankStyle,
  ERA_OPTIONS, BLUEPRINT_TYPES, blueprintTypeName,
  unlockKey, parseUnlockKey, unlockTypeName,
  eraName, eraColor, unitRequirement,
  parseStringArray, parseIdArray, parseResources, resourceSummary, parseCategoryArray, parseCategoryMap,
  equipmentCategoryGroups
} from '../utils/units'

defineProps({
  embedded: { type: Boolean, default: false }
})

const activeTab = ref('unit')
const equipmentTypeCount = ref(0)
const unitTagCount = ref(0)
const unitSkillCount = ref(0)
const enhancementCount = ref(0)
const enhancementFocusId = ref(null)
const unitTags = ref([])
const unitSkills = ref([])
const loading = ref(false)
const drillSearch = ref('')
const blueprintSearch = ref('')
const blueprintTypeFilter = ref('')
const unitSearch = ref('')
const unitTypeFilter = ref('')
const unitScopeFilter = ref('')

const drills = ref([])
const blueprints = ref([])
const units = ref([])
const factions = ref([])
const factionUnits = ref([])
const selectedUnitKey = ref('')
const techNodes = ref([])
const polityNodesByType = ref({ ORGANIZATION_FORM: [], POWER_SYSTEM: [], COUNCIL_SYSTEM: [] })
const cultures = ref([])
const raceOptions = ref([])
const drillForm = ref(null)
const blueprintForm = ref(null)
const unitForm = ref(null)
const resourceOptions = ref([])
const equipmentTypeTree = ref([])

const techNameMap = computed(() => Object.fromEntries(techNodes.value.map((n) => [n.id, n.name])))
const raceNameMap = computed(() => Object.fromEntries(raceOptions.value.map((r) => [r.id, r.name])))
const unitTagMap = computed(() => Object.fromEntries(unitTags.value.map((t) => [t.id, t.name])))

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

// 可配置装备类型取自装备类型树的 TYPE 节点；历史自由文本保留为旧值选项
const equipTypeOptions = computed(() => {
  const list = (equipmentTypeTree.value || [])
    .filter((n) => n.nodeType === 'TYPE')
    .map((n) => ({ id: n.id, name: n.name, description: n.description }))
  const current = new Set([
    ...(drillForm.value?.slotList || []),
    ...(blueprintForm.value?.slotList || [])
  ])
  current.forEach((name) => {
    if (name && !list.some((t) => t.name === name)) {
      list.unshift({ id: `legacy-type-${name}`, name, description: '历史值，不在装备类型库中', legacy: true })
    }
  })
  return list
})

// 按所选装备类型取该类型下的类别节点；历史类别值保留为置顶旧值选项
function categoryOptions(typeName, currentList) {
  const type = (equipmentTypeTree.value || []).find((n) => n.nodeType === 'TYPE' && n.name === typeName)
  const list = (type?.children || []).filter((c) => c.nodeType === 'CATEGORY').map((c) => ({ ...c }))
  const extras = (currentList || []).filter((name) => name && !list.some((c) => c.name === name))
  extras.forEach((name, index) => {
    list.unshift({ id: `legacy-${typeName}-${index}`, name, description: '历史值，不在装备类别库中', legacy: true })
  })
  return list
}

// 加载时按所选装备类型裁剪映射，未配置类型不留类别项
function buildCategoryMap(raw, slots, fallback = {}) {
  const map = parseCategoryMap(raw, fallback)
  Object.keys(map).forEach((name) => { if (!slots.includes(name)) delete map[name] })
  slots.forEach((name) => { if (!Array.isArray(map[name])) map[name] = [] })
  return map
}

// 所选装备类型变化时：移除不再配置的类别项，为新类型初始化空数组
function syncEquipTypes(form, commit) {
  const types = form?.slotList || []
  const map = { ...(form?.categoryMap || {}) }
  Object.keys(map).forEach((name) => { if (!types.includes(name)) delete map[name] })
  types.forEach((name) => { if (!Array.isArray(map[name])) map[name] = [] })
  form.categoryMap = map
  commit()
}

// 装备图纸的产出类别取装备类型树的第二级类别；单位图纸仍可自由填写单位类别
const blueprintOutputCategoryOptions = computed(() => equipmentCategoryGroups(
  equipmentTypeTree.value,
  [...blueprints.value.filter((b) => b.type === 'EQUIPMENT').map((b) => b.outputCategory),
    blueprintForm.value?.type === 'EQUIPMENT' ? blueprintForm.value?.outputCategory : null]
))

// 在装备类型子标签里增删类型/类别后，切回操典或图纸即可拿到最新选项
watch(activeTab, async (tab) => {
  if (tab === 'drill' || tab === 'blueprint' || tab === 'unit') {
    equipmentTypeTree.value = await listEquipmentTypeTree().catch(() => equipmentTypeTree.value)
    // 技能库可能在「技能」标签里被增删改，切回编辑页时刷新选项
    const rows = await listUnitSkills().catch(() => unitSkills.value)
    unitSkills.value = rows
    unitSkillCount.value = rows.length
  }
  if (tab !== 'equipmentEnhancement') {
    const rows = await listEquipmentEnhancements().catch(() => [])
    enhancementCount.value = rows.length
  }
})

function inheritedTagNames(unit) {
  return (unit?.inheritedTagIds || []).map((id) => unitTagMap.value[id] || `标签 #${id}`)
}
const drillNameMap = computed(() => Object.fromEntries(drills.value.map((d) => [d.id, d.name])))
const unitBlueprints = computed(() => blueprints.value.filter((b) => b.type === 'UNIT'))
const unitBlueprintNameMap = computed(() => Object.fromEntries(unitBlueprints.value.map((b) => [b.id, b.name])))

function unitSourceName(unit) {
  if (!unit) return ''
  if (unit.type === 'DRILL' && unit.drillId != null) return drillNameMap.value[unit.drillId] || `操典 #${unit.drillId}`
  if (unit.type === 'CRAFTED' && unit.blueprintId != null) return unitBlueprintNameMap.value[unit.blueprintId] || `图纸 #${unit.blueprintId}`
  return ''
}

// 解锁需求：点击字段打开节点图谱弹窗，选中后写回组合键并自动保存
const unlockPickerOpen = ref(false)
const unlockPickerTarget = ref('drill')
const unlockPickerKey = computed(() => {
  const form = unlockPickerTarget.value === 'drill' ? drillForm.value : blueprintForm.value
  return form?.unlockKey || ''
})

function unlockNodeName(key) {
  const { unlockType, unlockNodeId } = parseUnlockKey(key)
  if (!unlockType) return ''
  const nodes = unlockType === 'TECH' ? techNodes.value
    : unlockType === 'CULTURE' ? cultures.value
      : (polityNodesByType.value[unlockType] || [])
  return nodes.find((n) => Number(n.id) === Number(unlockNodeId))?.name || `节点 #${unlockNodeId}`
}

function openUnlockPicker(target) {
  unlockPickerTarget.value = target
  unlockPickerOpen.value = true
}

function onUnlockPicked({ type, node, label }) {
  const form = unlockPickerTarget.value === 'drill' ? drillForm.value : blueprintForm.value
  if (!form) return
  form.unlockKey = unlockKey(type, node.id)
  if (unlockPickerTarget.value === 'drill') drillAuto.commit()
  else blueprintAuto.commit()
  ElMessage.success(`解锁需求已设为「${label}」`)
}

function clearUnlock(target) {
  const form = target === 'drill' ? drillForm.value : blueprintForm.value
  if (!form || !form.unlockKey) return
  form.unlockKey = ''
  if (target === 'drill') drillAuto.commit()
  else blueprintAuto.commit()
}
// 单位列表 = 全部阵营单位 + 未被任何阵营导入的独立单位
const importedTemplateIds = computed(() => new Set(
  factionUnits.value.map((u) => Number(u.sourceUnitId)).filter((id) => Number.isFinite(id) && id > 0)
))
const factionUnitRows = computed(() => factionUnits.value.map((u) => ({
  ...u,
  rowKey: `F-${u.factionId}-${u.id}`,
  origin: 'FACTION'
})))
const standaloneUnitRows = computed(() => units.value
  .filter((u) => !importedTemplateIds.value.has(Number(u.id)))
  .map((u) => ({ ...u, rowKey: `T-${u.id}`, origin: 'GLOBAL', factionId: null, factionName: '' })))
const unifiedUnits = computed(() => [...factionUnitRows.value, ...standaloneUnitRows.value].sort((a, b) => {
  if (a.origin !== b.origin) return a.origin === 'FACTION' ? -1 : 1
  return String(a.name || '').localeCompare(String(b.name || ''), 'zh-CN')
}))
const selectedFactionUnit = computed(() => factionUnitRows.value.find((u) => u.rowKey === selectedUnitKey.value) || null)

const filteredUnits = computed(() => {
  let rows = unifiedUnits.value
  if (unitScopeFilter.value) rows = rows.filter((u) => u.origin === unitScopeFilter.value)
  if (unitTypeFilter.value) rows = rows.filter((u) => u.type === unitTypeFilter.value)
  const q = unitSearch.value.trim().toLowerCase()
  if (q) rows = rows.filter((u) =>
    (u.name || '').toLowerCase().includes(q)
    ||     (u.description || '').toLowerCase().includes(q)
    || (u.factionName || '').toLowerCase().includes(q)
    || unitRankName(u.rank).includes(q))
  return rows
})

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''

// ==================== 训练操典 ====================
const filteredDrills = computed(() => {
  const q = drillSearch.value.trim().toLowerCase()
  if (!q) return drills.value
  return drills.value.filter((d) =>
    (d.name || '').toLowerCase().includes(q) || (d.description || '').toLowerCase().includes(q))
})

function toDrillForm(drill) {
  const slotList = parseStringArray(drill.equipSlots)
  return {
    ...drill,
    skillList: skillIdsOf(drill),
    slotList,
    tagList: parseIdArray(drill.tagIds),
    categoryMap: buildCategoryMap(drill.equipCategoryMap, slotList, {
      '武器': parseCategoryArray(drill.weaponType),
      '护甲': parseCategoryArray(drill.armorType)
    }),
    unlockKey: unlockKey(drill.unlockType, drill.unlockNodeId)
  }
}

function setDrillCategory(type, values) {
  drillForm.value.categoryMap = {
    ...(drillForm.value.categoryMap || {}),
    [type]: values || []
  }
  drillAuto.commit()
}

const drillAuto = createAutoSaver({
  label: '训练操典',
  read: () => drillForm.value,
  validate: (v) => {
    if (!v?.id) return '请先创建操典'
    if (!v.name || !v.name.trim()) return '操典名称不能为空'
    return true
  },
  build: (v) => {
    const payload = { ...v }
    payload.tagIds = JSON.stringify(v.tagList)
    const categoryMap = v.categoryMap || {}
    payload.equipCategoryMap = JSON.stringify(categoryMap)
    // 同步历史列，兼容仅读取 weaponType / armorType 的旧调用方
    payload.weaponType = JSON.stringify(categoryMap['武器'] || [])
    payload.armorType = JSON.stringify(categoryMap['护甲'] || [])
    payload.skillIds = JSON.stringify(v.skillList)
    payload.skills = JSON.stringify(skillNamesOf(v.skillList))
    delete payload.skillList
    delete payload.slotList
    delete payload.tagList
    delete payload.categoryMap
    delete payload.unlockKey
    delete payload.reqTechIds
    Object.assign(payload, parseUnlockKey(v.unlockKey))
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateDrill(payload.id, payload),
  onSaved: async (saved) => {
    drillForm.value = toDrillForm(saved)
    await refreshDrills(saved.id)
    await refreshUnits()
  },
  restore: (snapshot) => { if (drillForm.value?.id) drillForm.value = { ...snapshot } }
})

const drillCreator = createAutoCreator({
  label: '训练操典',
  create: () => createDrill({
    name: '未命名操典', description: '', era: 'TRIBE', weaponType: '[]', armorType: '[]',
    equipCategoryMap: '{}', skills: '[]', skillIds: '[]', equipSlots: '[]', tagIds: '[]', unlockType: null, unlockNodeId: null
  }),
  onCreated: async (created) => { await refreshDrills(created.id); drillAuto.reset() }
})

function selectDrill(drill) {
  drillForm.value = toDrillForm(drill)
  drillAuto.reset()
}

function resetDrill() {
  const origin = drills.value.find((d) => d.id === drillForm.value?.id)
  if (origin) selectDrill(origin)
}

function syncDrillArrays(listKey, field) {
  drillForm.value[field] = JSON.stringify(drillForm.value[listKey])
  drillAuto.commit()
}

async function refreshDrills(keepId) {
  drills.value = await listDrills()
  if (keepId != null) {
    const found = drills.value.find((d) => d.id === keepId)
    if (found && drillForm.value?.id === keepId) drillForm.value = toDrillForm(found)
  }
}

async function handleDeleteDrill(drill) {
  try {
    await ElMessageBox.confirm(`确定删除训练操典「${drill.name}」吗？阵营中由它派生的单位会保留，但不再关联该操典。`, '删除训练操典', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteDrill(drill.id)
  ElMessage.success('训练操典已删除')
  if (drillForm.value?.id === drill.id) drillForm.value = null
  await refreshDrills()
}

// ==================== 制造图纸 ====================
const filteredBlueprints = computed(() => {
  let rows = blueprints.value
  if (blueprintTypeFilter.value) rows = rows.filter((b) => b.type === blueprintTypeFilter.value)
  const q = blueprintSearch.value.trim().toLowerCase()
  if (q) rows = rows.filter((b) =>
    (b.name || '').toLowerCase().includes(q) || (b.description || '').toLowerCase().includes(q))
  return rows
})

function toBlueprintForm(bp) {
  const slotList = parseStringArray(bp.equipSlots)
  return {
    ...bp,
    skillList: skillIdsOf(bp),
    slotList,
    tagList: parseIdArray(bp.tagIds),
    categoryMap: buildCategoryMap(bp.equipCategoryMap, slotList),
    unlockKey: unlockKey(bp.unlockType, bp.unlockNodeId),
    resourceRows: parseResources(bp.resources).map((r) => ({ ...r }))
  }
}

function setBlueprintCategory(type, values) {
  blueprintForm.value.categoryMap = {
    ...(blueprintForm.value.categoryMap || {}),
    [type]: values || []
  }
  blueprintAuto.commit()
}

const blueprintAuto = createAutoSaver({
  label: '制造图纸',
  read: () => blueprintForm.value,
  validate: (v) => {
    if (!v?.id) return '请先创建图纸'
    if (!v.name || !v.name.trim()) return '图纸名称不能为空'
    return true
  },
  build: (v) => {
    const payload = { ...v }
    payload.skillIds = JSON.stringify(v.skillList)
    payload.skills = JSON.stringify(skillNamesOf(v.skillList))
    payload.equipSlots = JSON.stringify(v.slotList)
    payload.tagIds = JSON.stringify(v.tagList)
    payload.resources = JSON.stringify(v.resourceRows.map((r) => ({
      code: r.code, name: r.name, amount: Number(r.amount) || 0
    })))
    payload.equipCategoryMap = JSON.stringify(v.categoryMap || {})
    delete payload.skillList
    delete payload.slotList
    delete payload.tagList
    delete payload.categoryMap
    delete payload.unlockKey
    delete payload.reqTechIds
    Object.assign(payload, parseUnlockKey(v.unlockKey))
    delete payload.resourceRows
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateBlueprint(payload.id, payload),
  onSaved: async (saved) => {
    blueprintForm.value = toBlueprintForm(saved)
    await refreshBlueprints(saved.id)
    await refreshUnits()
  },
  restore: (snapshot) => { if (blueprintForm.value?.id) blueprintForm.value = { ...snapshot } }
})

const blueprintCreator = createAutoCreator({
  label: '制造图纸',
  create: () => createBlueprint({
    name: '未命名图纸', type: 'EQUIPMENT', description: '', era: 'TRIBE',
    outputName: '', outputCategory: '',
    skills: '[]', skillIds: '[]', equipSlots: '[]', equipCategoryMap: '{}', tagIds: '[]', unlockType: null, unlockNodeId: null, resources: '[]'
  }),
  onCreated: async (created) => { await refreshBlueprints(created.id); blueprintAuto.reset() }
})

function selectBlueprint(bp) {
  blueprintForm.value = toBlueprintForm(bp)
  blueprintAuto.reset()
}

function resetBlueprint() {
  const origin = blueprints.value.find((b) => b.id === blueprintForm.value?.id)
  if (origin) selectBlueprint(origin)
}

function syncBlueprintArrays(listKey, field) {
  blueprintForm.value[field] = JSON.stringify(blueprintForm.value[listKey])
  blueprintAuto.commit()
}

function syncBlueprintResources() { blueprintAuto.commit() }

function onResourceCodeChange(row) {
  const found = resourceOptions.value.find((r) => r.code === row.code)
  if (found && !row.name) row.name = found.label
  syncBlueprintResources()
}

function addResourceRow() {
  blueprintForm.value.resourceRows.push({ code: '', name: '', amount: 1 })
}

function removeResourceRow(idx) {
  blueprintForm.value.resourceRows.splice(idx, 1)
  syncBlueprintResources()
}

async function refreshBlueprints(keepId) {
  blueprints.value = await listBlueprints()
  if (keepId != null) {
    const found = blueprints.value.find((b) => b.id === keepId)
    if (found && blueprintForm.value?.id === keepId) blueprintForm.value = toBlueprintForm(found)
  }
}

async function handleDeleteBlueprint(bp) {
  try {
    await ElMessageBox.confirm(`确定删除制造图纸「${bp.name}」吗？已制造的单位会保留。`, '删除制造图纸', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteBlueprint(bp.id)
  ElMessage.success('制造图纸已删除')
  if (blueprintForm.value?.id === bp.id) blueprintForm.value = null
  await refreshBlueprints()
}

// ==================== 单位列表 ====================
function toUnitForm(unit) {
  return {
    ...unit,
    rank: unit.rank || 'CORE',
    skillList: skillIdsOf(unit),
    abilityList: abilityIdsOf(unit),
    tagList: parseIdArray(unit.tagIds),
    techList: parseIdArray(unit.reqTechIds),
    raceList: parseIdArray(unit.reqRaceIds)
  }
}

const unitAuto = createAutoSaver({
  label: '单位',
  read: () => unitForm.value,
  validate: (v) => {
    if (!v?.id) return '请先创建单位'
    if (!v.name || !v.name.trim()) return '单位名称不能为空'
    if (v.type === 'DRILL' && v.drillId == null) return '操典单位须选择来源操典'
    if (v.type === 'CRAFTED' && v.blueprintId == null) return '制造单位须选择来源图纸'
    return true
  },
  build: (v) => {
    const payload = { ...v }
    payload.skillIds = JSON.stringify(v.skillList)
    payload.skills = JSON.stringify(skillNamesOf(v.skillList))
    payload.abilitySkillIds = JSON.stringify(v.abilityList)
    payload.abilities = JSON.stringify(skillNamesOf(v.abilityList))
    payload.tagIds = JSON.stringify(v.tagList)
    payload.reqTechIds = JSON.stringify(v.techList)
    payload.reqRaceIds = JSON.stringify(v.raceList)
    if (v.type !== 'CRAFTED') {
      payload.model = ''
      payload.energy = ''
      payload.material = ''
    }
    delete payload.skillList
    delete payload.abilityList
    delete payload.tagList
    delete payload.techList
    delete payload.raceList
    delete payload.createdAt
    delete payload.updatedAt
    return payload
  },
  save: (payload) => updateUnit(payload.id, payload),
  onSaved: (saved) => { unitForm.value = toUnitForm(saved); refreshUnits(saved.id) },
  restore: (snapshot) => { if (unitForm.value?.id) unitForm.value = { ...snapshot } }
})

const unitCreator = createAutoCreator({
  label: '单位',
  create: () => createUnit({
    name: '未命名单位', type: 'NATIVE', rank: 'CORE', description: '', era: 'TRIBE',
    skills: '[]', skillIds: '[]', abilities: '[]', abilitySkillIds: '[]', tagIds: '[]',
    reqTechIds: '[]', reqRaceIds: '[]'
  }),
  onCreated: async (created) => { await refreshUnits(created.id); unitAuto.reset() }
})

function onUnitTypeChange() {
  const form = unitForm.value
  if (!form) return
  if (form.type === 'DRILL') form.blueprintId = null
  else if (form.type === 'CRAFTED') form.drillId = null
  else { form.drillId = null; form.blueprintId = null }
  if (form.type !== 'CRAFTED') {
    form.model = ''
    form.energy = ''
    form.material = ''
  }
  unitAuto.commit()
}

function selectUnit(unit) {
  unitForm.value = toUnitForm(unit)
  unitAuto.reset()
}

function selectUnifiedUnit(unit) {
  selectedUnitKey.value = unit.rowKey
  if (unit.origin === 'FACTION') {
    unitForm.value = null
  } else {
    selectUnit(unit)
  }
}

function resetUnit() {
  const origin = standaloneUnitRows.value.find((u) => Number(u.id) === Number(unitForm.value?.id))
  if (origin) selectUnifiedUnit(origin)
}

function syncUnitArrays(listKey, field) {
  unitForm.value[field] = JSON.stringify(unitForm.value[listKey])
  unitAuto.commit()
}

async function refreshFactionUnits() {
  const lists = await Promise.all(factions.value.map(async (f) => {
    const rows = await getFactionUnits(f.id).catch(() => [])
    return rows.map((u) => ({ ...u, factionId: f.id, factionName: f.name || `阵营 #${f.id}` }))
  }))
  factionUnits.value = lists.flat()
}

async function refreshUnits(keepKey) {
  const [templateRows, factionRows] = await Promise.all([listUnits(), listFactions()])
  units.value = templateRows
  factions.value = factionRows
  await refreshFactionUnits()
  if (keepKey != null) {
    const key = typeof keepKey === 'string'
      ? keepKey
      : unifiedUnits.value.find((u) => u.origin === 'GLOBAL' && Number(u.id) === Number(keepKey))?.rowKey
    const row = key ? unifiedUnits.value.find((u) => u.rowKey === key) : null
    if (row) selectUnifiedUnit(row)
  }
}

async function handleUnifiedDelete(unit) {
  if (unit.origin === 'FACTION') {
    try {
      await ElMessageBox.confirm(`确定从阵营「${unit.factionName || '—'}」删除单位「${unit.name}」吗？此操作不可撤销。`, '删除阵营单位', {
        type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
      })
    } catch { return }
    await deleteFactionUnit(unit.factionId, unit.id)
    ElMessage.success('阵营单位已删除')
    if (selectedUnitKey.value === unit.rowKey) selectedUnitKey.value = ''
    await refreshUnits()
    return
  }
  await handleDeleteUnit(unit)
}

async function handleDeleteUnit(unit) {
  try {
    await ElMessageBox.confirm(`确定删除独立单位「${unit.name}」吗？已导入该单位的阵营单位会保留，但不再关联来源。`, '删除单位', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteUnit(unit.id)
  ElMessage.success('单位已删除')
  if (selectedUnitKey.value === unit.rowKey) {
    selectedUnitKey.value = ''
    unitForm.value = null
  }
  await refreshUnits()
}

function applyNavigationPayload() {
  const payload = consumeNavigationPayload()
  if (!payload) return
  // 聚合页跳转用 tab='unit' 表示目标模块，子标签放在 unitTab 中
  if (payload.unitTab || (payload.tab && payload.tab !== 'unit')) {
    activeTab.value = payload.unitTab || payload.tab
  }
  if (payload.drillId != null) {
    const found = drills.value.find((d) => Number(d.id) === Number(payload.drillId))
    if (found) selectDrill(found)
  }
  if (payload.blueprintId != null) {
    const found = blueprints.value.find((b) => Number(b.id) === Number(payload.blueprintId))
    if (found) selectBlueprint(found)
  }
  if (payload.enhancementId != null) enhancementFocusId.value = payload.enhancementId
}

onMounted(async () => {
  loading.value = true
  try {
    const [drillRows, bpRows, unitRows, factionRows, nodes, orgNodes, powerNodes, councilNodes, cultureRows, raceRows, catalog, equipmentTypes, unitTagRows, unitSkillRows, equipmentTypeTreeRows, enhancementRows] = await Promise.all([
      listDrills(), listBlueprints(), listUnits(), listFactions(), listTechNodes(),
      listPolityNodes(POLITY_TYPES.ORGANIZATION_FORM.type).catch(() => []),
      listPolityNodes(POLITY_TYPES.POWER_SYSTEM.type).catch(() => []),
      listPolityNodes(POLITY_TYPES.COUNCIL_SYSTEM.type).catch(() => []),
      listCultures().catch(() => []),
      listRaces().catch(() => []),
      getWorldCatalog().catch(() => ({ resources: [] })),
      listEquipmentTypes().catch(() => []),
      listUnitTags().catch(() => []),
      listUnitSkills().catch(() => []),
      listEquipmentTypeTree().catch(() => []),
      listEquipmentEnhancements().catch(() => [])
    ])
    drills.value = drillRows
    blueprints.value = bpRows
    units.value = unitRows
    factions.value = factionRows
    techNodes.value = nodes
    polityNodesByType.value = {
      ORGANIZATION_FORM: orgNodes,
      POWER_SYSTEM: powerNodes,
      COUNCIL_SYSTEM: councilNodes
    }
    cultures.value = cultureRows
    raceOptions.value = raceRows
    equipmentTypeCount.value = equipmentTypes.length
    unitTags.value = unitTagRows
    unitTagCount.value = unitTagRows.length
    unitSkills.value = unitSkillRows
    unitSkillCount.value = unitSkillRows.length
    enhancementCount.value = enhancementRows.length
    equipmentTypeTree.value = equipmentTypeTreeRows
    resourceOptions.value = (catalog.resources || []).map((r) => ({ code: r.code, label: r.label || r.name }))
    await refreshFactionUnits()
    applyNavigationPayload()
  } catch (e) {
    ElMessage.error('加载单位列表失败：' + e.message)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
/* 社会发展内嵌布局：标签栏 + 留白工作区（侧栏卡片 + 编辑台） */
.unit-shell { min-height: 0; }

.unit-tabs {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 28px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.unit-tab-btn {
  background: transparent;
  border: 1px solid transparent;
  color: var(--muted);
  padding: 6px 18px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: 0.15s;
}

.unit-tab-btn:hover { color: var(--text); }

.unit-tab-btn.active {
  color: var(--gold);
  border-color: rgba(216, 180, 90, 0.4);
  background: rgba(216, 180, 90, 0.08);
}

.unit-tabs-meta {
  margin-left: auto;
  font-size: 12px;
  color: var(--muted);
}

.tab-num {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  color: var(--muted);
  background: rgba(255, 255, 255, 0.08);
}

.unit-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 20px;
  padding: 20px 28px 26px;
}

.unit-sidebar {
  width: 280px;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  background: rgba(22, 26, 46, 0.7);
}

/* 大量条目时列表紧凑化，编辑台获得更多空间（同种族页） */
.unit-body .faction-list { padding: 8px 10px; }
.unit-body .faction-item { padding: 10px 14px; margin-bottom: 6px; }
.unit-body .item-title { font-size: 14px; margin-bottom: 3px; }
.unit-body .editor { padding: 0 4px; }
.unit-body .editor.faction-editor { display: flex; flex-direction: column; overflow: hidden; }
.unit-body .editor.faction-editor .editor-head { flex-shrink: 0; }
.focused-faction-unit { flex: 1; min-height: 0; }

.unit-scope-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
  border: 1px solid var(--border);
  color: var(--muted);
}
.unit-scope-tag.faction { color: #3b82f6; border-color: rgba(59, 130, 246, 0.5); }
.unit-scope-tag.global { color: #22c55e; border-color: rgba(34, 197, 94, 0.5); }
.unit-scope-mini {
  display: inline-block;
  margin-right: 6px;
  padding: 0 5px;
  border-radius: 4px;
  background: rgba(59, 130, 246, 0.12);
  color: #3b82f6;
  font-size: 10px;
  line-height: 16px;
}

.unit-body .panel-head { padding: 14px 14px 10px; }
.unit-body .list-search { padding: 10px 10px 6px; }

.era-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
}

.bp-type-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
}
.bp-type-tag.equipment { color: #d8b45a; background: rgba(216, 180, 90, 0.12); }
.bp-type-tag.unit { color: #3b82f6; background: rgba(59, 130, 246, 0.12); }

.unit-kind-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 400;
  vertical-align: middle;
  border: 1px solid var(--border);
  color: var(--muted);
}
.unit-kind-tag.dril { color: #d8b45a; border-color: rgba(216, 180, 90, 0.5); }
.unit-kind-tag.crafted { color: #3b82f6; border-color: rgba(59, 130, 246, 0.5); }
.unit-kind-tag.native { color: #22c55e; border-color: rgba(34, 197, 94, 0.5); }

.unit-rank-tag {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 600;
  vertical-align: middle;
  border: 1px solid var(--border);
}

.unit-source-mini {
  display: inline-block;
  margin-right: 6px;
  padding: 0 5px;
  border-radius: 4px;
  background: rgba(216, 180, 90, 0.12);
  color: var(--gold);
  font-size: 10px;
  line-height: 16px;
}

.equip-category-desc {
  font-size: 11px;
  color: var(--muted);
}

.unit-inherited-mini {
  display: inline-block;
  max-width: 130px;
  margin-right: 6px;
  padding: 0 5px;
  border-radius: 4px;
  background: rgba(59, 130, 246, 0.14);
  color: #7fb0ff;
  font-size: 10px;
  line-height: 16px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}

.bp-type-filter {
  padding: 0 10px 10px;
  border-bottom: 1px solid var(--border);
}
.bp-type-filter :deep(.el-radio-button__inner) { padding: 6px 10px; }

/* 单位列表的两组筛选项固定单行等宽显示，避免「原生单位」被挤到下一行 */
.unit-list-filter :deep(.el-radio-group) {
  display: flex;
  flex-wrap: nowrap;
  width: 100%;
}
.unit-list-filter :deep(.el-radio-button) {
  flex: 1 1 0;
  min-width: 0;
}
.unit-list-filter :deep(.el-radio-button__inner) {
  display: block;
  width: 100%;
  padding: 6px 4px;
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hint-text {
  font-size: 11px;
  line-height: 1.5;
  color: var(--muted);
  margin: 8px 0 0;
}

.resource-rows { display: flex; flex-direction: column; gap: 8px; align-items: flex-start; }
.resource-row { display: flex; gap: 8px; align-items: center; }

.unlock-field {
  width: 100%;
  min-height: 40px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: rgba(13, 15, 28, 0.6);
  cursor: pointer;
  transition: 0.15s;
}

.unlock-field:hover {
  border-color: var(--gold);
  background: rgba(216, 180, 90, 0.06);
}

.unlock-field .polity-field-name { flex: 1; }

.unlock-field-type {
  flex-shrink: 0;
  padding: 1px 6px;
  border: 1px solid rgba(216, 180, 90, 0.5);
  border-radius: 10px;
  font-size: 10px;
  color: var(--gold);
}

@media (max-width: 1100px) {
  .unit-body { padding: 14px 16px 20px; gap: 12px; }
  .unit-sidebar { width: 240px; }
  .unit-tabs { padding: 10px 16px; }
}
</style>
