<template>
  <div :class="embedded ? 'culture-page culture-embedded' : 'culture-page'">
    <div class="culture-layout">
      <aside class="culture-sidebar">
        <div class="side-head">
          <h2>文化列表</h2>
          <div class="head-tools">
            <el-button link size="small" @click="toggleExpandAll(false)">收起</el-button>
            <el-button link size="small" @click="toggleExpandAll(true)">展开</el-button>
            <el-button type="primary" size="small" @click="create()">新建</el-button>
          </div>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索文化名称或核心信条" clearable size="small" />
        </div>
        <div class="culture-list">
          <div
            v-for="row in cultureTreeRows"
            :key="row.culture.id"
            class="culture-item"
            :class="{ active: Number(selectedId) === Number(row.culture.id) }"
            :style="{ marginLeft: row.depth * 12 + 'px' }"
            @click="select(row.culture.id)"
          >
            <button
              v-if="row.hasChildren"
              type="button"
              class="tree-toggle"
              :aria-label="collapsedCultureIds.has(Number(row.culture.id)) ? '展开亚文化' : '折叠亚文化'"
              @click.stop="toggleExpand(row.culture.id)"
            >{{ collapsedCultureIds.has(Number(row.culture.id)) ? '▸' : '▾' }}</button>
            <span v-else class="tree-toggle tree-toggle-empty"></span>
            <div class="ci-body">
              <div class="ci-name">
                {{ row.culture.name }}
                <span v-if="row.depth > 0" class="ci-tag sub">亚文化</span>
                <span v-else class="ci-tag main">主文化</span>
              </div>
              <div class="ci-desc">{{ row.culture.description || '暂无简介' }}</div>
              <div class="ci-meta">
                <span class="ci-badge">{{ row.culture.referenceCount || 0 }} 个阵营引用</span>
                <span v-if="row.childCount" class="ci-child">{{ row.childCount }} 个亚文化</span>
                <span v-if="row.depth > 0" class="ci-parent">↳ {{ row.culture.parentName || '未知主文化' }}</span>
                <el-button link class="ci-add" type="primary" @click.stop="createSub(row.culture.id)">+ 亚文化</el-button>
              </div>
            </div>
          </div>
          <el-empty v-if="!cultureTreeRows.length" :description="search ? '没有匹配的文化' : '暂无文化'" :image-size="50" />
        </div>
      </aside>

      <section class="culture-editor" v-loading="loading">
        <template v-if="detail && basicDraft">
          <div class="editor-head">
            <div>
              <h2>
                编辑文化
                <span v-if="detail.parentId" class="editor-badge">亚文化 · 隶属 {{ detail.parentName || '未知主文化' }}</span>
                <span v-else class="editor-badge main">主文化</span>
              </h2>
              <p>ID #{{ detail.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button size="small" @click="remove">删除</el-button>
              <span class="save-state" :class="saveStatus"><i></i>{{ saveText }}</span>
            </div>
          </div>

          <el-tabs v-model="activeTab" class="culture-tabs">
            <el-tab-pane name="base">
              <template #label>基础设定</template>
            </el-tab-pane>
            <el-tab-pane name="value">
              <template #label>意识形态 <span class="tab-num">{{ Object.keys(valueChoices).length }}/{{ axes.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane name="custom">
              <template #label>习俗 <span class="tab-num">{{ customDraft.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane name="ref">
              <template #label>引用关系 <span class="tab-num">{{ refDraft.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane name="unlock">
              <template #label>操典、图纸与强化 <span class="tab-num">{{ unlockDrills.length + unlockBlueprints.length + unlockEnhancements.length }}</span></template>
            </el-tab-pane>
          </el-tabs>

          <!-- 基础设定 -->
          <div v-if="activeTab === 'base'" class="tab-panel">
            <div class="card">
              <div class="card-title"><span class="icon">◈</span> 基本信息</div>
              <el-form label-position="top" @submit.prevent>
                <div class="form-grid">
                  <el-form-item label="文化名称">
                    <el-input v-model="basicDraft.name" maxlength="50" @blur="basicAuto.commit()" />
                  </el-form-item>
                  <el-form-item label="载体规模">
                    <el-select v-model="basicDraft.communityScale" style="width:100%" @change="basicAuto.commit()">
                      <el-option v-for="s in SCALES" :key="s" :label="s" :value="s" />
                    </el-select>
                  </el-form-item>
                </div>
                <el-form-item label="所属主文化（亚文化归属）">
                  <el-select v-model="basicDraft.parentId" clearable filterable placeholder="留空则为主文化" style="width:100%" @change="basicAuto.commit()">
                    <el-option v-for="c in parentOptions" :key="c.id" :label="c.name" :value="c.id" />
                  </el-select>
                  <div v-if="basicDraft.parentId" class="form-hint">创建亚文化时会继承主文化的价值尺度与习俗作为起点，之后可独立修改。</div>
                </el-form-item>
                <el-form-item label="简介">
                  <el-input v-model="basicDraft.description" type="textarea" :rows="2" resize="none" @blur="basicAuto.commit()" />
                </el-form-item>
                <el-form-item label="核心信条">
                  <el-input v-model="basicDraft.creed" type="textarea" :rows="2" resize="none" @blur="basicAuto.commit()" />
                </el-form-item>
                <div class="form-grid">
                  <el-form-item label="发源地">
                    <el-input v-model="basicDraft.origin" @blur="basicAuto.commit()" />
                  </el-form-item>
                  <el-form-item label="流传地域">
                    <el-input v-model="basicDraft.region" @blur="basicAuto.commit()" />
                  </el-form-item>
                </div>
                <el-form-item label="主要载体">
                  <el-input v-model="basicDraft.carrier" @blur="basicAuto.commit()" />
                </el-form-item>
              </el-form>
            </div>
          </div>

          <!-- 意识形态 -->
          <div v-if="activeTab === 'value'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">⚖</span> 价值尺度
                <small>每条轴选一档，五档增减合计为 0</small>
              </div>
              <div class="axis-grid">
                <div v-for="axis in axes" :key="axis.id" class="axis-card">
                  <div class="axis-head">
                    <strong>{{ axis.name }}</strong>
                    <span class="axis-dir">{{ axis.leftName }} ↔ {{ axis.rightName }}</span>
                  </div>
                  <div class="axis-desc">{{ axis.description || '暂无说明' }}</div>
                  <div class="scale-row">
                    <button
                      v-for="opt in axis.options || []"
                      :key="opt.id"
                      type="button"
                      class="scale-btn"
                      :class="{ active: isChosen(axis, opt) }"
                      :title="opt.description"
                      @click="chooseOption(axis.id, opt.id)"
                    >{{ opt.name }}</button>
                  </div>
                  <div class="axis-effect">
                    <template v-if="chosenEffect(axis)">{{ chosenEffect(axis) }}</template>
                    <span v-else class="muted">未选择尺度</span>
                  </div>
                  <button v-if="valueChoices[axis.id]" type="button" class="clear-btn" @click="chooseOption(axis.id, null)">清除选择</button>
                </div>
              </div>
            </div>

            <div v-if="ideologyEnabled" class="card">
              <div class="card-title">
                <span class="icon">✧</span> 意识形态汇总
                <small>五项理念分布 · 只读</small>
                <span class="total">文化倾向强度 <b>{{ cultureStrength }}</b></span>
              </div>
              <div class="summary-wrap">
                <div class="radar">
                  <svg viewBox="0 0 240 240" role="img" aria-label="文化五维理念雷达图">
                    <g class="radar-grid">
                      <polygon points="120,30 206,86 174,190 66,190 34,86" />
                      <polygon points="120,60 182,101 158,166 82,166 58,101" />
                      <polygon points="120,90 158,116 142,142 98,142 82,116" />
                      <line x1="120" y1="120" x2="120" y2="30" />
                      <line x1="120" y1="120" x2="206" y2="86" />
                      <line x1="120" y1="120" x2="174" y2="190" />
                      <line x1="120" y1="120" x2="66" y2="190" />
                      <line x1="120" y1="120" x2="34" y2="86" />
                    </g>
                    <polygon class="radar-area" :points="radarPoints" />
                  </svg>
                  <div class="radar-cap">虚线为零值基准，越向外表示该理念越强</div>
                </div>
                <div class="ideology-bars">
                  <div v-for="item in IDEOLOGIES" :key="item.key" class="ideo-row">
                    <span class="ideo-name" :style="ideoNameStyle(item)">{{ item.label }}</span>
                    <span class="ideo-value">{{ ideologyTotals[item.key] > 0 ? '+' : '' }}{{ ideologyTotals[item.key] }}</span>
                    <div class="ideo-bar"><i :style="{ width: barWidth(ideologyTotals[item.key]), background: item.color, opacity: ideologyTotals[item.key] < 0 ? 0.6 : 1 }"></i></div>
                  </div>
                  <div class="note">每档五项增减合计为 0，文化只重新分配倾向，不凭空改变社会发展度。</div>
                </div>
              </div>
            </div>
          </div>

          <!-- 习俗：左侧本文化引用，右侧全局习俗库 -->
          <div v-if="activeTab === 'custom'" class="tab-panel">
            <div class="custom-columns">
              <div class="card custom-culture-card">
                <div class="card-title">
                  <span class="icon">❖</span> 文化习俗
                  <small>本文化从全局库中引用的条目</small>
                </div>
                <div v-if="ideologyEnabled" class="ethos-section">
                  <div class="ethos-head">
                    <span>精神特质</span>
                    <el-button v-if="ethosDraft" link type="primary" size="small" @click="chooseEthos(null)">清除</el-button>
                  </div>
                  <div class="ethos-grid">
                    <button
                      v-for="option in ethoses"
                      :key="option.code"
                      type="button"
                      class="ethos-chip"
                      :class="{ active: ethosDraft === option.code }"
                      @click="chooseEthos(option.code)"
                    >
                      <span class="ethos-name">{{ option.label }}</span>
                      <span class="ethos-ideo">
                        <i v-for="key in option.ideologies" :key="key" :style="ideoNameStyle(ideologyOf(key))">{{ ideologyOf(key).label }}</i>
                      </span>
                      <span class="ethos-desc">{{ option.description }}</span>
                    </button>
                  </div>
                </div>
                <div v-for="(item, index) in customDraft" :key="item.customId || item.id" class="custom-row">
                  <div class="row-index">{{ index + 1 }}</div>
                  <div class="row-body">
                    <div class="row-line">
                      <el-tag size="small" type="info" effect="plain">{{ item.category || '习俗' }}</el-tag>
                      <span class="custom-title">{{ item.title }}</span>
                      <span class="row-spacer"></span>
                      <el-button link size="small" :disabled="index === 0" title="上移" @click="moveCustom(index, -1)">↑</el-button>
                      <el-button link size="small" :disabled="index === customDraft.length - 1" title="下移" @click="moveCustom(index, 1)">↓</el-button>
                      <el-button type="danger" plain size="small" @click="removeCustom(index)">移除</el-button>
                    </div>
                    <div class="custom-content">{{ item.content || '（暂无说明）' }}</div>
                  </div>
                </div>
                <el-empty v-if="!customDraft.length" description="本文化尚未添加习俗，可从右侧习俗库加入" :image-size="50" />
                <div class="note">移除仅取消本文化的引用，不会删除习俗库中的条目；顺序调整与移除即时保存。</div>
              </div>

              <div class="card custom-library-card">
                <div class="card-title">
                  <span class="icon">▤</span> 习俗库
                  <small>全局共享；各文化按需引用</small>
                  <el-button plain size="small" class="title-action" :icon="Plus" @click="openCustomEditor()">新增库条目</el-button>
                </div>
                <el-input v-model="librarySearch" placeholder="搜索习俗名称或类别" clearable size="small" class="library-search" />
                <div class="library-grid">
                  <div v-for="item in filteredLibrary" :key="item.id" class="library-item" :class="{ added: isInCulture(item.id) }">
                    <div class="li-head">
                      <el-tag size="small" type="info" effect="plain">{{ item.category }}</el-tag>
                      <span class="li-title">{{ item.title }}</span>
                      <span v-if="isInCulture(item.id)" class="li-added">已加入</span>
                    </div>
                    <div class="li-content">{{ item.content || '（暂无说明）' }}</div>
                    <div class="li-actions">
                      <el-button link type="primary" size="small" :disabled="isInCulture(item.id)" @click="addFromLibrary(item)">加入本文化</el-button>
                      <el-button link size="small" @click="openCustomEditor(item)">编辑</el-button>
                      <el-button link type="danger" size="small" @click="deleteFromLibrary(item)">删除</el-button>
                    </div>
                  </div>
                </div>
                <el-empty v-if="!filteredLibrary.length" :description="librarySearch ? '没有匹配的库条目' : '习俗库为空，点击右上角新增库条目'" :image-size="50" />
              </div>
            </div>
          </div>

          <!-- 引用关系 -->
          <div v-if="activeTab === 'ref'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">⚜</span> 引用的阵营
                <small>同一文化可服务多个阵营，不绑定种族</small>
                <el-button type="primary" plain size="small" class="title-action" @click="addReference">新增引用</el-button>
              </div>
              <div v-for="(item, index) in refDraft" :key="index" class="edit-row">
                <div class="row-index">{{ index + 1 }}</div>
                <div class="row-body">
                  <div class="row-line">
                    <el-select v-model="item.factionId" filterable placeholder="选择阵营" style="width:220px" @change="refAuto.commit()">
                      <el-option v-for="f in factions" :key="f.id" :label="f.name" :value="f.id" />
                    </el-select>
                    <el-input-number
                      v-model="item.ratio"
                      :min="0"
                      :max="100"
                      :step="1"
                      controls-position="right"
                      size="small"
                      style="width:120px"
                      @change="refAuto.commit()"
                    />
                    <span class="ref-ratio-label">% 占比</span>
                    <el-tag v-if="item.referenceLevel === 'MAIN'" size="small" type="warning" effect="dark">主流</el-tag>
                    <el-input v-model="item.note" size="small" placeholder="说明" @blur="refAuto.commit()" />
                    <el-button type="danger" plain size="small" @click="removeReference(index)">删除</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-if="!refDraft.length" description="暂无引用阵营" :image-size="50" />
              <div class="note">占比由阵营编辑页统一管理（同一阵营合计必须为 100%），此处修改后若合计不为 100% 将被拒绝；「主流」标识由占比与亚文化层级自动派生。删除阵营时，其对该文化的引用会自动清理。</div>
            </div>
          </div>

          <!-- 文化解锁内容：训练操典与制造图纸 -->
          <div v-if="activeTab === 'unlock'" class="tab-panel">
            <div class="card" v-loading="unlockLoading">
              <div class="card-title">
                <span class="icon">⚔</span> 文化解锁内容
                <small>阵营将该文化设为官方文化或认可后，即可使用下列操典、图纸与装备强化</small>
                <el-button v-if="detail.parentId" size="small" class="title-action" :loading="copying" @click="copyFromParent">
                  从主文化复制
                </el-button>
              </div>
              <div class="form-hint">
                <template v-if="detail.parentId">主文化：{{ detail.parentName || '未知主文化' }}。复制会创建独立条目，解锁需求改为本亚文化。</template>
                <template v-else>主文化可直接新建操典、图纸与装备强化；下级亚文化可从这里复制一份再独立修改。</template>
              </div>
              <div class="unlock-columns">
                <div class="unlock-column">
                  <div class="unlock-column-head">
                    <strong>训练操典</strong>
                    <el-button type="primary" plain size="small" @click="createUnlockDrill">新建操典</el-button>
                  </div>
                  <div v-for="row in unlockDrills" :key="row.id" class="unlock-row">
                    <div class="ur-main">
                      <div class="ur-name">{{ row.name }}</div>
                      <div class="ur-meta">{{ eraName(row.era) }} · 固有技能 {{ arrayCount(row.skillIds) }} · 装备类型 {{ arrayCount(row.equipSlots) }}</div>
                    </div>
                    <div class="ur-actions">
                      <el-button link type="primary" size="small" @click="editDrill(row)">编辑</el-button>
                      <el-button link type="danger" size="small" @click="removeUnlockItem('drill', row)">删除</el-button>
                    </div>
                  </div>
                  <el-empty v-if="!unlockDrills.length" description="暂无文化操典" :image-size="40" />
                </div>
                <div class="unlock-column">
                  <div class="unlock-column-head">
                    <strong>制造图纸</strong>
                    <span class="unlock-head-buttons">
                      <el-button type="primary" plain size="small" @click="createUnlockBlueprint('UNIT')">单位图纸</el-button>
                      <el-button type="primary" plain size="small" @click="createUnlockBlueprint('EQUIPMENT')">装备图纸</el-button>
                    </span>
                  </div>
                  <div v-for="row in unlockBlueprints" :key="row.id" class="unlock-row">
                    <div class="ur-main">
                      <div class="ur-name">{{ row.name }}</div>
                      <div class="ur-meta">{{ row.type === 'UNIT' ? '单位图纸' : '装备图纸' }} · {{ eraName(row.era) }} · 产出 {{ row.outputName || '未命名' }}</div>
                    </div>
                    <div class="ur-actions">
                      <el-button link type="primary" size="small" @click="editBlueprint(row)">编辑</el-button>
                      <el-button link type="danger" size="small" @click="removeUnlockItem('blueprint', row)">删除</el-button>
                    </div>
                  </div>
                  <el-empty v-if="!unlockBlueprints.length" description="暂无文化图纸" :image-size="40" />
                </div>
                <div class="unlock-column">
                  <div class="unlock-column-head">
                    <strong>装备强化</strong>
                    <span class="unlock-head-buttons">
                      <el-button type="primary" plain size="small" @click="createUnlockEnhancement('PRIMARY')">主要强化</el-button>
                      <el-button type="primary" plain size="small" @click="createUnlockEnhancement('SECONDARY')">次要强化</el-button>
                    </span>
                  </div>
                  <div v-for="row in unlockEnhancements" :key="row.id" class="unlock-row">
                    <div class="ur-main">
                      <div class="ur-name">{{ row.name }}</div>
                      <div class="ur-meta">{{ enhancementTypeName(row.enhancementType) }} · 适用 {{ arrayCount(row.allowedCategories) }} 类装备</div>
                    </div>
                    <div class="ur-actions">
                      <el-button link type="primary" size="small" @click="editEnhancement(row)">编辑</el-button>
                      <el-button link type="danger" size="small" @click="removeUnlockItem('enhancement', row)">删除</el-button>
                    </div>
                  </div>
                  <el-empty v-if="!unlockEnhancements.length" description="暂无文化强化" :image-size="40" />
                </div>
              </div>
              <div class="note">此处维护的是「解锁需求 = 本文化」的操典、图纸与装备强化；在「单位与装备」标签页中也可编辑它们。删除文化前需先移除或改绑这些内容。</div>
            </div>
          </div>
        </template>
        <el-empty v-else description="请选择或新建文化" :image-size="80" />
      </section>
    </div>

    <!-- 习俗库条目编辑 -->
    <el-dialog v-model="customEditorOpen" :title="editingCustom?.id ? '编辑习俗库条目' : '新增习俗库条目'" width="520px">
      <el-form :model="customEditorDraft" label-position="top" v-if="customEditorDraft">
        <el-form-item label="类别">
          <el-select v-model="customEditorDraft.category" placeholder="选择类别" style="width:100%">
            <el-option v-for="c in CUSTOM_CATEGORIES" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="customEditorDraft.title" placeholder="例如：举手为誓" maxlength="100" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="customEditorDraft.content" type="textarea" :rows="3" placeholder="描述这条习俗的具体内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="customEditorOpen = false">取消</el-button>
        <el-button type="primary" @click="saveCustomLibrary">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listCultures, getCulture, createCulture, updateCulture, deleteCulture,
  listCultureAxes, setCultureValue, saveCultureCustoms, saveCultureReferences,
  listCustoms, createCustom, updateCustom, deleteCustom, listEthoses, saveCultureEthos,
  getCultureUnlockContent, copyCultureUnlockContent
} from '../api/culture'
import {
  createDrill, deleteDrill, createBlueprint, deleteBlueprint
} from '../api/unit'
import {
  createEquipmentEnhancement, deleteEquipmentEnhancement
} from '../api/equipmentEnhancement'
import { Plus } from '@element-plus/icons-vue'
import { listFactions } from '../api/faction'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { IDEOLOGIES } from '../utils/ideologies'
import { ideologyEnabled } from '../utils/globalConfig'
import { eraName, parseStringArray, enhancementTypeName } from '../utils/units'
import { navigate } from '../utils/moduleNav'

defineProps({
  embedded: { type: Boolean, default: false }
})

const SCALES = ['村落', '城邦 / 城市群', '帝国', '教团', '游牧部族', '地下聚居地', '隐修结社']
const CUSTOM_CATEGORIES = ['礼仪', '婚俗', '丧葬', '节庆', '膳食', '服饰', '言语', '禁忌', '习俗']
const IDEOLOGY_KEYS = IDEOLOGIES.map((item) => item.key)

const cultures = ref([])
const factions = ref([])
const axes = ref([])
const detail = ref(null)
const basicDraft = ref(null)
const customDraft = ref([])
const customLibrary = ref([])
const ethoses = ref([])
const ethosDraft = ref(null)
const librarySearch = ref('')
const customEditorOpen = ref(false)
const editingCustom = ref(null)
const customEditorDraft = ref(null)
const refDraft = ref([])
const selectedId = ref(null)
const search = ref('')
const activeTab = ref('base')
const loading = ref(false)
const unlockContent = ref({ drills: [], blueprints: [], enhancements: [] })
const unlockLoading = ref(false)
const copying = ref(false)
const unlockDrills = computed(() => unlockContent.value.drills || [])
const unlockBlueprints = computed(() => unlockContent.value.blueprints || [])
const unlockEnhancements = computed(() => unlockContent.value.enhancements || [])

function clone(value) { return JSON.parse(JSON.stringify(value ?? null)) }

function arrayCount(json) { return parseStringArray(json).length }

// 文化树：默认全部展开；搜索时保留命中项及其祖先链，保证层级路径完整
const collapsedCultureIds = ref(new Set())

const cultureTreeRows = computed(() => {
  const all = cultures.value
  const knownIds = new Set(all.map((c) => Number(c.id)))
  const byId = new Map(all.map((c) => [Number(c.id), c]))
  const q = search.value.trim().toLowerCase()
  let source = all
  if (q) {
    const visible = new Set()
    for (const culture of all) {
      const hit = (culture.name || '').toLowerCase().includes(q)
        || (culture.description || '').toLowerCase().includes(q)
        || (culture.creed || '').toLowerCase().includes(q)
      if (!hit) continue
      let cur = culture
      const guard = new Set()
      while (cur && !guard.has(Number(cur.id))) {
        guard.add(Number(cur.id))
        visible.add(Number(cur.id))
        const pid = cur.parentId != null ? Number(cur.parentId) : null
        cur = pid != null && knownIds.has(pid) ? byId.get(pid) : null
      }
    }
    source = all.filter((c) => visible.has(Number(c.id)))
  }
  const childrenMap = new Map()
  for (const culture of source) {
    const pid = culture.parentId != null ? Number(culture.parentId) : null
    const parentKey = pid != null && knownIds.has(pid) ? pid : 'ROOT'
    if (!childrenMap.has(parentKey)) childrenMap.set(parentKey, [])
    childrenMap.get(parentKey).push(culture)
  }
  childrenMap.forEach((list) => list.sort((a, b) => Number(a.id) - Number(b.id)))

  const rows = []
  const visited = new Set()
  function walk(parentKey, depth) {
    for (const culture of childrenMap.get(parentKey) || []) {
      const id = Number(culture.id)
      if (visited.has(id)) continue
      visited.add(id)
      const children = childrenMap.get(id) || []
      rows.push({ culture, depth, hasChildren: children.length > 0, childCount: children.length })
      if (children.length && (q || !collapsedCultureIds.value.has(id))) walk(id, depth + 1)
    }
  }
  walk('ROOT', 0)
  return rows
})

function toggleExpand(id) {
  const next = new Set(collapsedCultureIds.value)
  const key = Number(id)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsedCultureIds.value = next
}
function toggleExpandAll(expand) {
  collapsedCultureIds.value = expand
    ? new Set()
    : new Set(cultures.value.map((c) => Number(c.id)))
}

// 可改挂的主文化：排除自身及所有后代，避免形成循环层级
const parentOptions = computed(() => {
  const self = Number(selectedId.value)
  if (!self) return cultures.value
  const childrenMap = new Map()
  for (const c of cultures.value) {
    if (c.parentId == null) continue
    const pid = Number(c.parentId)
    if (!childrenMap.has(pid)) childrenMap.set(pid, [])
    childrenMap.get(pid).push(Number(c.id))
  }
  const excluded = new Set([self])
  const queue = [self]
  while (queue.length) {
    const current = queue.shift()
    for (const child of childrenMap.get(current) || []) {
      if (!excluded.has(child)) {
        excluded.add(child)
        queue.push(child)
      }
    }
  }
  return cultures.value.filter((c) => !excluded.has(Number(c.id)))
})

const valueChoices = computed(() => detail.value?.valueChoices || {})
const saveStatus = computed(() => {
  const s = [basicAuto.status.value, customAuto.status.value, refAuto.status.value]
  if (s.includes('error')) return 'error'
  if (s.includes('saving')) return 'saving'
  if (s.includes('saved')) return 'saved'
  if (s.includes('invalid')) return 'invalid'
  return 'idle'
})
const saveText = computed(() => {
  if (saveStatus.value === 'saving') return '正在自动保存…'
  if (saveStatus.value === 'saved') return '已自动保存'
  if (saveStatus.value === 'invalid') return '尚未满足保存条件'
  if (saveStatus.value === 'error') return '上次保存失败'
  return ''
})

const chosenOption = (axis) => {
  const id = valueChoices.value[axis.id]
  return (axis.options || []).find((opt) => Number(opt.id) === Number(id)) || null
}
const isChosen = (axis, opt) => Number(valueChoices.value[axis.id]) === Number(opt.id)
const chosenEffect = (axis) => {
  const opt = chosenOption(axis)
  if (!opt) return ''
  return IDEOLOGIES.filter((item) => opt[item.key]).map((item) =>
    `${item.label} ${opt[item.key] > 0 ? '+' : ''}${opt[item.key]}`).join(' · ') || '中立尺度，不产生理念增减'
}
async function chooseOption(axisId, optionId) {
  if (!selectedId.value) return
  try {
    const saved = await setCultureValue(selectedId.value, axisId, optionId)
    applyDetail(saved)
  } catch (e) {
    ElMessage.error('保存价值尺度失败：' + e.message)
  }
}

const ideologyTotals = computed(() => {
  const totals = { destruction: 0, fusion: 0, order: 0, reason: 0, nature: 0 }
  const axisMap = new Map(axes.value.map((a) => [Number(a.id), a]))
  for (const [axisId, optionId] of Object.entries(valueChoices.value)) {
    const axis = axisMap.get(Number(axisId))
    const opt = axis?.options?.find((o) => Number(o.id) === Number(optionId))
    if (!opt) continue
    for (const key of IDEOLOGY_KEYS) totals[key] += Number(opt[key]) || 0
  }
  return totals
})
const cultureStrength = computed(() =>
  IDEOLOGY_KEYS.reduce((sum, key) => sum + Math.abs(ideologyTotals.value[key] || 0), 0))

const radarPoints = computed(() => IDEOLOGY_KEYS.map((key, index) => {
  const angle = (-90 + index * 72) * Math.PI / 180
  const value = Math.max(0, Math.min(10, ideologyTotals.value[key] || 0))
  const radius = value / 10 * 90
  return `${(120 + radius * Math.cos(angle)).toFixed(1)},${(120 + radius * Math.sin(angle)).toFixed(1)}`
}).join(' '))
const barWidth = (value) => `${Math.min(100, Math.abs(value || 0) * 10)}%`
const ideoNameStyle = (item) => ({ color: item.color, textShadow: item.glow })
const ideologyOf = (key) => IDEOLOGIES.find((item) => item.key === key) || { label: key, color: '#8b93b5', glow: 'none' }

function applyDetail(saved) {
  if (!saved) return
  detail.value = saved
  basicDraft.value = clone({
    name: saved.name, description: saved.description, communityScale: saved.communityScale,
    creed: saved.creed, origin: saved.origin, region: saved.region, carrier: saved.carrier,
    parentId: saved.parentId != null ? Number(saved.parentId) : null
  })
  customDraft.value = clone(saved.customs || [])
  ethosDraft.value = saved.ethos || null
  refDraft.value = clone(saved.references || [])
  basicAuto.reset()
  customAuto.reset()
  ethosAuto.reset()
  refAuto.reset()
}

const basicAuto = createAutoSaver({
  label: '文化基本信息',
  read: () => (selectedId.value && basicDraft.value ? basicDraft.value : null),
  validate: (value) => value.name ? true : '文化名称不能为空',
  build: (value) => clone({
    name: value.name, description: value.description, communityScale: value.communityScale,
    creed: value.creed, origin: value.origin, region: value.region, carrier: value.carrier,
    parentId: value.parentId != null ? Number(value.parentId) : null
  }),
  save: (payload) => updateCulture(selectedId.value, payload),
  onSaved: applyDetail,
  restore: (snapshot) => { basicDraft.value = clone(snapshot) }
})

const customAuto = createAutoSaver({
  label: '文化习俗',
  read: () => (selectedId.value ? customDraft.value : null),
  build: (value) => (value || []).map((item) => item.customId ?? item.id).filter((id) => id != null),
  save: (payload) => saveCultureCustoms(selectedId.value, payload),
  onSaved: applyDetail,
  restore: (snapshot) => { customDraft.value = clone(snapshot) }
})

const ethosAuto = createAutoSaver({
  label: '精神特质',
  read: () => (selectedId.value ? { code: ethosDraft.value } : null),
  build: (value) => value.code,
  save: (payload) => saveCultureEthos(selectedId.value, payload),
  onSaved: applyDetail,
  restore: (snapshot) => { ethosDraft.value = snapshot.code }
})

const refAuto = createAutoSaver({
  label: '文化引用',
  read: () => (selectedId.value ? refDraft.value : null),
  validate: (value) => (value || []).every((item) => item.factionId) ? true : '请选择引用阵营',
  build: (value) => (value || []).map((item) => clone({
    factionId: item.factionId, ratio: item.ratio ?? 0, note: item.note
  })),
  save: (payload) => saveCultureReferences(selectedId.value, payload),
  onSaved: applyDetail,
  restore: (snapshot) => { refDraft.value = clone(snapshot) }
})

function chooseEthos(code) {
  if (!selectedId.value || ethosDraft.value === code) return
  ethosDraft.value = code
  ethosAuto.commit()
}

function removeCustom(index) {
  customDraft.value.splice(index, 1)
  customAuto.commit()
}

function moveCustom(index, delta) {
  const target = index + delta
  if (target < 0 || target >= customDraft.value.length) return
  const list = customDraft.value.slice()
  const [item] = list.splice(index, 1)
  list.splice(target, 0, item)
  customDraft.value = list
  customAuto.commit()
}

// ---- 习俗库 ----
async function loadCustomLibrary() {
  try {
    customLibrary.value = await listCustoms()
  } catch (e) {
    ElMessage.error('加载习俗库失败：' + e.message)
  }
}

const filteredLibrary = computed(() => {
  const q = librarySearch.value.trim().toLowerCase()
  if (!q) return customLibrary.value
  return customLibrary.value.filter((item) =>
    (item.title || '').toLowerCase().includes(q) || (item.category || '').toLowerCase().includes(q))
})

function isInCulture(customId) {
  return customDraft.value.some((item) => Number(item.customId ?? item.id) === Number(customId))
}

function addFromLibrary(item) {
  if (isInCulture(item.id)) {
    ElMessage.warning('该习俗已加入本文化')
    return
  }
  customDraft.value.push({
    id: item.id, customId: item.id, category: item.category,
    title: item.title, content: item.content, sortOrder: customDraft.value.length + 1
  })
  customAuto.commit()
  ElMessage.success('已加入本文化')
}

function openCustomEditor(item) {
  editingCustom.value = item || null
  customEditorDraft.value = item
    ? clone({ category: item.category, title: item.title, content: item.content })
    : { category: '礼仪', title: '', content: '' }
  customEditorOpen.value = true
}

async function saveCustomLibrary() {
  const draft = customEditorDraft.value
  if (!draft?.title?.trim()) {
    ElMessage.warning('请输入习俗名称')
    return
  }
  try {
    const saved = editingCustom.value?.id
      ? await updateCustom(editingCustom.value.id, draft)
      : await createCustom(draft)
    const idx = customLibrary.value.findIndex((item) => Number(item.id) === Number(saved.id))
    if (idx >= 0) customLibrary.value[idx] = saved
    else customLibrary.value.push(saved)
    // 库条目改名/改说明后，已引用它的文化视图需刷新
    if (editingCustom.value?.id && Number(selectedId.value)) {
      await loadCultureDetail(selectedId.value)
    }
    customEditorOpen.value = false
    ElMessage.success('习俗库条目已保存')
  } catch (e) {
    ElMessage.error('保存失败：' + e.message)
  }
}

async function deleteFromLibrary(item) {
  try {
    await ElMessageBox.confirm(
      `确定从习俗库删除「${item.title}」吗？所有文化对该习俗的引用都会被移除。`,
      '删除习俗库条目',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await deleteCustom(item.id)
    customLibrary.value = customLibrary.value.filter((x) => Number(x.id) !== Number(item.id))
    if (isInCulture(item.id)) customDraft.value = customDraft.value.filter((x) => Number(x.customId ?? x.id) !== Number(item.id))
    if (Number(selectedId.value)) await loadCultureDetail(selectedId.value)
    ElMessage.success('习俗库条目已删除')
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}
function addReference() {
  const used = new Set(refDraft.value.map((item) => Number(item.factionId)))
  const next = factions.value.find((f) => !used.has(Number(f.id)))
  if (!next) {
    ElMessage.warning('所有阵营都已添加引用')
    return
  }
  refDraft.value.push({ factionId: next.id, ratio: 0, referenceLevel: 'PARTIAL', note: '' })
  refAuto.commit()
}
function removeReference(index) {
  refDraft.value.splice(index, 1)
  refAuto.commit()
}

async function loadUnlockContent(id) {
  if (!id) {
    unlockContent.value = { drills: [], blueprints: [], enhancements: [] }
    return
  }
  unlockLoading.value = true
  try {
    unlockContent.value = await getCultureUnlockContent(id)
  } catch (e) {
    ElMessage.error('加载文化操典、图纸与强化失败：' + e.message)
    unlockContent.value = { drills: [], blueprints: [], enhancements: [] }
  } finally {
    unlockLoading.value = false
  }
}

function cultureUnlockPayload(type) {
  const stamp = Date.now()
  const base = { code: `CULTURE_${detail.value.id}_${type}_${stamp}`, name: `${detail.value.name}·${type === 'DRILL' ? '操典' : type === 'UNIT' ? '单位图纸' : '装备图纸'}`, description: '', era: 'TRIBE', unlockType: 'CULTURE', unlockNodeId: detail.value.id }
  if (type === 'DRILL') {
    return { ...base, weaponType: '[]', armorType: '[]', equipCategoryMap: '{}', skills: '[]', skillIds: '[]', equipSlots: '[]', tagIds: '[]' }
  }
  return { ...base, type: type === 'UNIT' ? 'UNIT' : 'EQUIPMENT', outputName: '', outputCategory: '', energy: '', material: '', equipSlots: '[]', equipCategoryMap: '{}', skills: '[]', skillIds: '[]', resources: '[]', tagIds: '[]' }
}

async function createUnlockDrill() {
  try {
    const created = await createDrill(cultureUnlockPayload('DRILL'))
    await loadUnlockContent(detail.value.id)
    ElMessage.success('操典已创建，解锁需求已设为本文化')
    navigate('development', { tab: 'unit', unitTab: 'drill', drillId: created.id })
  } catch (e) {
    ElMessage.error('新建操典失败：' + e.message)
  }
}

async function createUnlockBlueprint(type) {
  try {
    const created = await createBlueprint(cultureUnlockPayload(type))
    await loadUnlockContent(detail.value.id)
    ElMessage.success('图纸已创建，解锁需求已设为本文化')
    navigate('development', { tab: 'unit', unitTab: 'blueprint', blueprintId: created.id })
  } catch (e) {
    ElMessage.error('新建图纸失败：' + e.message)
  }
}

async function createUnlockEnhancement(type) {
  try {
    const created = await createEquipmentEnhancement({
      code: `CULTURE_${detail.value.id}_ENHANCEMENT_${Date.now()}`,
      name: `${detail.value.name}·${type === 'PRIMARY' ? '主要强化' : '次要强化'}`,
      description: '',
      enhancementType: type,
      color: type === 'PRIMARY' ? '#d8b45a' : '#38bdf8',
      allowedCategories: '[]',
      unlockType: 'CULTURE',
      unlockNodeId: detail.value.id
    })
    await loadUnlockContent(detail.value.id)
    ElMessage.success('装备强化已创建，解锁需求已设为本文化')
    navigate('development', { tab: 'unit', unitTab: 'equipmentEnhancement', enhancementId: created.id })
  } catch (e) {
    ElMessage.error('新建装备强化失败：' + e.message)
  }
}

function editDrill(row) { navigate('development', { tab: 'unit', unitTab: 'drill', drillId: row.id }) }
function editBlueprint(row) { navigate('development', { tab: 'unit', unitTab: 'blueprint', blueprintId: row.id }) }
function editEnhancement(row) { navigate('development', { tab: 'unit', unitTab: 'equipmentEnhancement', enhancementId: row.id }) }

async function removeUnlockItem(kind, row) {
  const label = kind === 'drill' ? '训练操典' : kind === 'enhancement' ? '装备强化' : '制造图纸'
  try {
    await ElMessageBox.confirm(`确定删除${label}「${row.name}」吗？`, '删除文化解锁内容', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    if (kind === 'drill') await deleteDrill(row.id)
    else if (kind === 'enhancement') await deleteEquipmentEnhancement(row.id)
    else await deleteBlueprint(row.id)
    await loadUnlockContent(detail.value.id)
    ElMessage.success(`${label}已删除`)
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

async function copyFromParent() {
  if (!detail.value?.parentId) return
  try {
    await ElMessageBox.confirm(`从主文化「${detail.value.parentName || ''}」复制训练操典、制造图纸与装备强化？复制件将改为由本文化解锁。`, '从主文化复制', {
      confirmButtonText: '复制', cancelButtonText: '取消', type: 'info'
    })
  } catch { return }
  copying.value = true
  try {
    const result = await copyCultureUnlockContent(detail.value.id)
    await loadUnlockContent(detail.value.id)
    ElMessage.success(`已复制 ${result.copiedDrills || 0} 个操典、${result.copiedBlueprints || 0} 个图纸、${result.copiedEnhancements || 0} 项强化`)
  } catch (e) {
    ElMessage.error('复制失败：' + e.message)
  } finally {
    copying.value = false
  }
}

async function loadList() {
  cultures.value = await listCultures()
}
async function loadShared() {
  if (!axes.value.length) axes.value = await listCultureAxes()
  if (!factions.value.length) factions.value = await listFactions()
  if (!ethoses.value.length) ethoses.value = await listEthoses()
  await loadCustomLibrary()
}
async function loadCultureDetail(id) {
  applyDetail(await getCulture(id))
}
async function select(id) {
  if (!id || id === selectedId.value) return
  selectedId.value = id
  loading.value = true
  try {
    await loadShared()
    await loadCultureDetail(id)
    await loadUnlockContent(id)
  } catch (e) {
    ElMessage.error('加载文化失败：' + e.message)
  } finally {
    loading.value = false
  }
}
async function create(parentId) {
  try {
    const created = await createCulture(parentId)
    await loadList()
    selectedId.value = null
    await select(created.id)
    ElMessage.success(`${parentId != null ? '亚文化' : '文化'} #${created.id} 已创建`)
  } catch (e) {
    ElMessage.error('新建失败：' + e.message)
  }
}
function createSub(parentId) { create(parentId) }

async function remove() {
  if (!detail.value) return
  if (detail.value.subCultureCount > 0) {
    ElMessage.warning(`该文化下有 ${detail.value.subCultureCount} 个亚文化，请先调整亚文化归属或删除亚文化`)
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除文化「${detail.value.name}」？相关价值选择、习俗与引用关系会一并删除。`, '删除文化', {
      confirmButtonText: '删 除', cancelButtonText: '取 消', type: 'warning'
    })
    await deleteCulture(detail.value.id)
    ElMessage.success('文化已删除')
    detail.value = null
    selectedId.value = null
    await loadList()
    if (cultures.value.length) await select(cultures.value[0].id)
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error('删除失败：' + e.message)
  }
}

onMounted(async () => {
  try {
    await loadList()
    if (cultures.value.length) await select(cultures.value[0].id)
    else await loadShared()
  } catch (e) {
    ElMessage.error('加载文化列表失败：' + e.message)
  }
})
</script>

<style scoped>
.culture-page { height: 100%; display: flex; flex-direction: column; background: var(--bg); color: var(--text); }
.culture-layout { flex: 1; min-height: 0; display: flex; }
.culture-sidebar { width: 280px; flex: none; border-right: 1px solid var(--border); background: rgba(22,26,46,.85); display: flex; flex-direction: column; }
.side-head { display: flex; align-items: center; justify-content: space-between; padding: 14px; border-bottom: 1px solid var(--border); }
.side-head h2 { margin: 0; font-size: 14px; }
.head-tools { display: flex; align-items: center; gap: 4px; }
.head-tools .el-button { padding: 4px 5px; font-size: 11px; }
.list-search { padding: 10px 12px 4px; }
.culture-list { flex: 1; min-height: 0; overflow: auto; padding: 8px 10px; }
.culture-item { display: flex; align-items: flex-start; gap: 6px; padding: 10px 12px; margin-bottom: 6px; border: 1px solid transparent; border-radius: 9px; background: var(--panel2); cursor: pointer; }
.tree-toggle { flex: 0 0 14px; width: 14px; height: 18px; padding: 0; border: 0; background: transparent; color: var(--muted); font-size: 12px; line-height: 18px; cursor: pointer; }
.tree-toggle:hover { color: var(--gold); }
.tree-toggle-empty { display: inline-block; cursor: default; }
.ci-body { flex: 1; min-width: 0; }
.culture-item:hover { border-color: var(--border); }
.culture-item.active { border-color: var(--gold); background: linear-gradient(135deg,rgba(216,180,90,.12),rgba(124,140,255,.08)); box-shadow: inset 3px 0 0 var(--gold); }
.ci-name { font-weight: 600; font-size: 13px; }
.ci-tag { margin-left: 5px; font-size: 9px; font-weight: 400; border-radius: 8px; padding: 1px 6px; }
.ci-tag.main { color: #9aa4d6; border: 1px solid rgba(154,164,214,.35); }
.ci-tag.sub { color: #7cc9b0; border: 1px solid rgba(124,201,176,.35); }
.ci-desc { margin-top: 4px; font-size: 11px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ci-meta { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin-top: 7px; }
.ci-badge { font-size: 10px; color: var(--gold); border: 1px solid rgba(216,180,90,.3); border-radius: 10px; padding: 1px 7px; }
.ci-child { font-size: 10px; color: #7cc9b0; }
.ci-parent { font-size: 10px; color: var(--muted); }
.ci-add { margin-left: auto; padding: 0; height: auto; font-size: 10px; }
.editor-badge { margin-left: 8px; font-size: 10px; font-weight: 400; color: #7cc9b0; border: 1px solid rgba(124,201,176,.35); border-radius: 10px; padding: 2px 8px; vertical-align: middle; }
.editor-badge.main { color: #9aa4d6; border-color: rgba(154,164,214,.35); }
.form-hint { margin-top: 6px; font-size: 10px; color: var(--muted); line-height: 1.5; }
.culture-editor { flex: 1; min-width: 0; overflow: auto; padding: 20px 26px 40px; }
.editor-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 12px; }
.editor-head h2 { margin: 0; font-size: 19px; }
.editor-head p { margin: 4px 0 0; font-size: 11px; color: var(--muted); }
.head-actions { display: flex; align-items: center; gap: 12px; }
.save-state { font-size: 11px; color: var(--muted); }
.save-state i { display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: var(--muted); margin-right: 6px; }
.save-state.saved { color: var(--green); }
.save-state.saved i { background: var(--green); }
.save-state.saving { color: var(--blue); }
.save-state.saving i { background: var(--blue); }
.save-state.error { color: var(--red); }
.save-state.error i { background: var(--red); }
.culture-tabs :deep(.el-tabs__item) { color: var(--muted); }
.culture-tabs :deep(.el-tabs__item.is-active) { color: var(--gold); }
.culture-tabs :deep(.el-tabs__active-bar) { background-color: var(--gold); }
.tab-num { margin-left: 5px; font-size: 10px; color: var(--muted); }
.tab-panel { margin-top: 14px; }
.card { border: 1px solid var(--border); border-radius: 12px; background: rgba(29,34,57,.55); padding: 16px 18px; margin-bottom: 16px; }
.card-title { display: flex; align-items: center; gap: 8px; font-weight: 600; font-size: 14px; margin-bottom: 14px; }
.card-title .icon { color: var(--gold); }
.card-title small { font-size: 11px; font-weight: 400; color: var(--muted); }
.card-title .title-action { margin-left: auto; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.note { margin-top: 12px; padding: 8px 10px; border-radius: 7px; background: rgba(13,15,28,.5); font-size: 11px; color: var(--muted); line-height: 1.6; }

/* 文化解锁内容：操典 / 图纸并列维护 */
.unlock-columns { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; margin-top: 12px; }
.unlock-column { min-width: 0; border: 1px solid var(--border); border-radius: 10px; background: rgba(13,15,28,.4); padding: 12px; }
.unlock-column-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.unlock-column-head strong { font-size: 13px; }
.unlock-column-head > .el-button, .unlock-head-buttons { margin-left: auto; }
.unlock-head-buttons { display: flex; gap: 6px; }
.unlock-row { display: flex; align-items: center; gap: 8px; padding: 8px 10px; margin-bottom: 6px; border: 1px solid var(--border); border-radius: 8px; background: var(--panel2); }
.unlock-row:hover { border-color: rgba(216, 180, 90, 0.4); }
.ur-main { flex: 1; min-width: 0; }
.ur-name { font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ur-meta { margin-top: 2px; font-size: 10px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ur-actions { flex-shrink: 0; display: flex; gap: 2px; }
.axis-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.axis-card { border: 1px solid var(--border); border-radius: 10px; padding: 12px; background: rgba(13,15,28,.4); }
.axis-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.axis-head strong { font-size: 13px; }
.axis-dir { font-size: 10px; color: var(--muted); }
.axis-desc { margin: 6px 0 10px; font-size: 10px; color: var(--muted); line-height: 1.5; min-height: 30px; }
.scale-row { display: flex; gap: 4px; }
.scale-btn { flex: 1; padding: 6px 2px; border: 1px solid var(--border); border-radius: 6px; background: var(--panel2); color: var(--muted); font-size: 10px; cursor: pointer; }
.scale-btn:hover { color: var(--text); }
.scale-btn.active { border-color: var(--gold); color: var(--gold); background: rgba(216,180,90,.12); }
.axis-effect { margin-top: 8px; font-size: 11px; color: var(--green); min-height: 16px; }
.axis-effect .muted { color: var(--muted); }
.clear-btn { margin-top: 6px; border: 0; background: transparent; color: var(--muted); font-size: 10px; cursor: pointer; padding: 0; }
.clear-btn:hover { color: var(--gold); }
.total { margin-left: auto; font-size: 11px; color: var(--gold); border: 1px solid rgba(216,180,90,.3); border-radius: 12px; padding: 3px 10px; }
.total b { margin-left: 5px; }
.summary-wrap { display: grid; grid-template-columns: 250px 1fr; gap: 18px; align-items: center; }
.radar { text-align: center; }
.radar svg { width: 220px; height: 220px; }
.radar-grid polygon { fill: none; stroke: var(--border); }
.radar-grid line { stroke: var(--border); }
.radar-area { fill: rgba(216,180,90,.22); stroke: var(--gold); stroke-width: 2; }
.radar-cap { font-size: 10px; color: var(--muted); }
.ideo-row { display: flex; align-items: center; gap: 10px; padding: 7px 0; border-bottom: 1px solid var(--border); font-size: 12px; }
.ideo-name { width: 44px; }
.ideo-value { width: 40px; text-align: right; font-weight: 600; }
.ideo-bar { flex: 1; height: 6px; border-radius: 4px; background: var(--panel2); overflow: hidden; }
.ideo-bar i { display: block; height: 100%; }
.edit-row { display: flex; gap: 10px; padding: 10px; margin-bottom: 8px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); }
.row-index { flex: 0 0 22px; height: 22px; line-height: 22px; text-align: center; border-radius: 50%; background: rgba(216,180,90,.12); color: var(--gold); font-size: 11px; }
.row-body { flex: 1; min-width: 0; }
.row-line { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.row-line .el-input { flex: 1; }
.ref-ratio-label { font-size: 11px; color: var(--muted); white-space: nowrap; }

/* 习俗：文化引用行 */
.custom-row { display: flex; gap: 10px; padding: 10px; margin-bottom: 8px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); }
.custom-title { font-size: 13px; font-weight: 600; color: var(--text); }
.row-spacer { flex: 1; }
.custom-content { font-size: 11px; color: var(--muted); line-height: 1.6; white-space: pre-wrap; }

/* 习俗：左右双栏（左：本文化引用，右：全局习俗库） */
.custom-columns { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 14px; align-items: start; }
.custom-columns .card { margin-bottom: 0; min-width: 0; }
/* 精神特质：单项与两两组合各一组，每种文化至多选一 */
.ethos-section { margin-bottom: 14px; padding-bottom: 12px; border-bottom: 1px dashed var(--border); }
.ethos-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; font-size: 12px; font-weight: 600; }
.ethos-head small { font-size: 10px; font-weight: 400; color: var(--muted); }
.ethos-head .el-button { margin-left: auto; font-size: 10px; }
.ethos-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 6px; }
.ethos-chip { display: flex; flex-direction: column; gap: 2px; padding: 6px 7px; text-align: left; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); color: var(--text); cursor: pointer; min-width: 0; }
.ethos-chip:hover { border-color: rgba(216,180,90,.5); }
.ethos-chip.active { border-color: var(--gold); background: rgba(216,180,90,.1); }
.ethos-name { font-size: 12px; font-weight: 600; }
.ethos-ideo { display: flex; gap: 5px; font-size: 9px; }
.ethos-ideo i { font-style: normal; font-weight: 600; }
.ethos-desc { font-size: 9px; color: var(--muted); line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.library-search { margin-bottom: 10px; }
.library-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 10px; }
.library-item { padding: 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); }
.library-item.added { border-color: rgba(216,180,90,.35); }
.li-head { display: flex; align-items: center; gap: 6px; margin-bottom: 6px; }
.li-title { font-size: 13px; font-weight: 600; color: var(--text); }
.li-added { margin-left: auto; font-size: 10px; color: var(--gold); white-space: nowrap; }
.li-content { font-size: 11px; color: var(--muted); line-height: 1.6; min-height: 32px; }
.li-actions { display: flex; align-items: center; gap: 4px; margin-top: 8px; }

@media (max-width: 1180px) {
  .custom-columns { grid-template-columns: 1fr; }
}
@media (max-width: 960px) {
  .culture-sidebar { width: 220px; }
  .form-grid, .axis-grid, .summary-wrap, .unlock-columns { grid-template-columns: 1fr; }
}
@media (max-width: 720px) {
  .ethos-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
