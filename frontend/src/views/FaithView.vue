<template>
  <div :class="embedded ? 'faith-page faith-embedded' : 'faith-page'">
    <div class="faith-layout">
      <aside class="faith-sidebar">
        <div class="side-head">
          <h2>信仰列表</h2>
          <el-button type="primary" size="small" @click="create()">新建</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索信仰名称或简介" clearable size="small" />
        </div>
        <div class="faith-list">
          <div v-for="faith in filteredFaiths" :key="faith.id" class="faith-tree-root">
            <div
              class="faith-item"
              :class="{ active: selectedKind === 'faith' && Number(selectedId) === Number(faith.id) }"
              @click="selectFaith(faith.id)"
            >
              <div class="fi-head">
                <button type="button" class="tree-toggle" :aria-label="expandedFaithIds.has(Number(faith.id)) ? '折叠派系' : '展开派系'"
                  @click.stop="toggleExpand(faith.id)">{{ expandedFaithIds.has(Number(faith.id)) ? '▾' : '▸' }}</button>
                <span class="fi-name">{{ faith.name }}</span>
                <span class="fi-type" :class="'type-' + faith.faithType">{{ typeLabel(faith.faithType) }}</span>
              </div>
              <div class="fi-desc">{{ faith.description || '暂无简介' }}</div>
              <div class="fi-meta">
                <span class="fi-badge">派系 {{ (faith.sects || []).length }}</span>
                <span class="fi-badge">经典 {{ faith.classicCount || 0 }}</span>
                <el-button link type="primary" class="node-add" @click.stop="createSect(faith.id)">＋ 派系</el-button>
              </div>
            </div>
            <div v-if="expandedFaithIds.has(Number(faith.id))" class="sect-list">
              <div
                v-for="sect in faith.sects || []"
                :key="sect.id"
                class="sect-item"
                :class="{ active: selectedKind === 'sect' && Number(selectedId) === Number(sect.id) }"
                @click="selectSect(sect.id)"
              >
                <span class="sect-dot">◆</span>
                <span class="sect-name">{{ sect.name }}</span>
                <span v-if="sect.isOrthodox" class="sect-orthodox" title="该信仰的正统派系">正统</span>
                <span class="sect-badge">经典 {{ sect.classicCount || 0 }}</span>
                <span class="sect-badge">派系组织 {{ sect.doctrineCount || 0 }}</span>
                <el-button link type="primary" class="node-add" @click.stop="createSect(faith.id, sect.id)">＋</el-button>
              </div>
              <span v-if="!(faith.sects || []).length" class="muted sect-empty">暂无派系</span>
            </div>
          </div>
          <el-empty v-if="!filteredFaiths.length" :description="search ? '没有匹配的信仰或派系' : '暂无信仰'" :image-size="50" />
        </div>
      </aside>

      <section class="faith-editor" v-loading="loading">
        <template v-if="detail && basicDraft">
          <div class="editor-head">
            <div>
              <h2>{{ selectedKind === 'faith' ? '编辑信仰' : '编辑派系' }} <span class="editor-code">{{ detail.code }}</span></h2>
              <p>
                ID #{{ detail.id }} · 修改后自动保存
                <span v-if="selectedKind === 'sect'">· 隶属信仰「{{ parentFaithName }}」</span>
              </p>
            </div>
            <div class="head-actions">
              <el-button v-if="selectedKind === 'sect'" size="small" :type="detail.isOrthodox ? 'warning' : 'info'" plain
                @click="toggleOrthodox">{{ detail.isOrthodox ? '取消正统' : '设为正统' }}</el-button>
              <el-button size="small" type="primary" plain @click="createSectForCurrent">创建派系</el-button>
              <el-button size="small" @click="remove">{{ selectedKind === 'faith' ? '删除信仰' : '删除派系' }}</el-button>
              <span class="save-state" :class="saveStatus"><i></i>{{ saveText }}</span>
            </div>
          </div>

          <el-tabs v-model="activeTab" class="faith-tabs">
            <el-tab-pane name="base"><template #label>基础设定</template></el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'faith'" name="classic">
              <template #label>信仰经典 <span class="tab-num">{{ selectedClassicIds.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'sect'" name="sect-classic">
              <template #label>认可经典 <span class="tab-num">{{ selectedSectClassicIds.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'sect'" name="doctrine">
              <template #label>派系组织 <span class="tab-num">{{ (detail.doctrineIds || []).length }}</span></template>
            </el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'sect'" name="trait">
              <template #label>美德与罪恶 <span class="tab-num">{{ virtueTraitIds.length }}/{{ viceTraitIds.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'sect'" name="value">
              <template #label>价值观 <span class="tab-num">{{ Object.keys(valueChoices).length }}/{{ axes.length }}</span></template>
            </el-tab-pane>
            <el-tab-pane v-if="selectedKind === 'sect'" name="relation">
              <template #label>派系关系 <span class="tab-num">{{ sectRelations.length }}</span></template>
            </el-tab-pane>
          </el-tabs>

          <!-- 基础设定 -->
          <div v-if="activeTab === 'base'" class="tab-panel">
            <div class="card">
              <div class="card-title"><span class="icon">◈</span> 基本信息</div>
              <el-form label-position="top" @submit.prevent>
                <div class="form-grid">
                  <el-form-item :label="selectedKind === 'faith' ? '信仰名称' : '派系名称'">
                    <el-input v-model="basicDraft.name" maxlength="50" @blur="basicAuto.commit()" />
                  </el-form-item>
                  <el-form-item v-if="selectedKind === 'faith'" label="信仰类型">
                    <el-select v-model="basicDraft.faithType" style="width:100%" @change="basicAuto.commit()">
                      <el-option v-for="t in FAITH_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                    </el-select>
                  </el-form-item>
                  <el-form-item v-else label="派系排序">
                    <el-input-number v-model="basicDraft.sortOrder" :min="0" :max="999" size="small"
                      style="width:100%" @change="basicAuto.commit()" />
                  </el-form-item>
                </div>
                <el-form-item label="简介">
                  <el-input v-model="basicDraft.description" type="textarea" :rows="2" resize="none" @blur="basicAuto.commit()" />
                </el-form-item>
                <div class="form-grid">
                  <el-form-item :label="selectedKind === 'faith' ? '起源传说' : '形成缘由'">
                    <el-input v-model="basicDraft.origin" @blur="basicAuto.commit()" />
                  </el-form-item>
                  <el-form-item label="主要流行地区">
                    <el-input v-model="basicDraft.region" @blur="basicAuto.commit()" />
                  </el-form-item>
                </div>
                <el-form-item label="圣徽与象征">
                  <el-input v-model="basicDraft.symbol" @blur="basicAuto.commit()" />
                </el-form-item>
                <div v-if="selectedKind === 'sect'" class="orthodox-hint">
                  正统地位：{{ detail.isOrthodox ? '本信仰的正统派系' : '普通派系' }} · 每个信仰至多一个正统派系；
                  正统派系对同信仰派系的外交态度会全局修正分歧度：结盟 -40% / 友好 -30% / 容忍 -25% / 冷漠 0% / 敌对 +15% / 异端 +25%（双方叠加，上限 ±50%）
                </div>
              </el-form>
            </div>
          </div>

          <!-- 信仰经典 -->
          <div v-if="activeTab === 'classic' && selectedKind === 'faith'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">▤</span> 信仰经典
                <small>从全局经典库选择，多个信仰可引用同一部经典；经典可包含多个理念，勾选后自动保存</small>
                <el-button size="small" class="title-action" @click="openLibraryHub('classic')">管理经典 / 理念库</el-button>
              </div>
              <div class="classic-filter">
                <el-input v-model="classicFilterSearch" placeholder="搜索经典名称 / 作者 / 概要" clearable size="small" />
                <el-checkbox v-model="onlySelectedClassics" size="small">只看已选</el-checkbox>
              </div>
              <div v-for="cat in CLASSIC_CATEGORIES" :key="cat.value" class="doctrine-group">
                <div class="dg-head">{{ cat.label }}</div>
                <div class="classic-grid">
                  <label
                    v-for="c in visibleClassicsByCategory(cat.value)"
                    :key="c.id"
                    class="classic-chip"
                    :class="{ active: selectedClassicIds.includes(c.id) }"
                  >
                    <input type="checkbox" :checked="selectedClassicIds.includes(c.id)" @change="toggleClassic(c.id)" />
                    <span class="cc-title">{{ c.title }}</span>
                    <span v-if="c.author || c.era" class="cc-meta">{{ [c.author, c.era].filter(Boolean).join(' · ') }}</span>
                    <span v-if="c.summary" class="cc-summary">{{ c.summary }}</span>
                    <span v-if="(c.ideals || []).length" class="cc-ideals">
                      <i v-for="ideal in c.ideals" :key="ideal.id" class="cc-ideal" :title="idealTitle(ideal)">{{ ideal.name }}</i>
                    </span>
                    <span v-if="classicIdeologyValues(c).some((v) => v.value !== 0)" class="cc-effects">
                      <em>理念影响</em>
                      <b
                        v-for="v in classicIdeologyValues(c)"
                        :key="v.key"
                        :style="ideologyValueStyle(v, v.value)"
                        :title="v.label + ' ' + signed(v.value)"
                      >{{ v.label }}{{ signed(v.value) }}</b>
                    </span>
                  </label>
                  <span v-if="!visibleClassicsByCategory(cat.value).length" class="muted">该分类没有匹配的经典</span>
                </div>
              </div>
              <el-empty v-if="!classicLibrary.length" description="经典库暂无著作，点击「管理经典 / 理念库」新建" :image-size="50" />
            </div>
          </div>

          <!-- 派系认可经典 -->
          <div v-if="activeTab === 'sect-classic' && selectedKind === 'sect'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">✦</span> 派系认可经典
                <small>创建时默认与信仰经典一致，可独立增删；也支持信仰未收录的经典，勾选后自动保存</small>
                <el-button size="small" @click="resetSectClassics">重置为信仰经典</el-button>
                <el-button size="small" class="title-action" @click="openLibraryHub('classic')">管理经典 / 理念库</el-button>
              </div>
              <div class="sect-classic-hint">所属信仰收录 {{ parentClassicIds.length }} 部 · 本派系认可 {{ selectedSectClassicIds.length }} 部</div>
              <div class="classic-filter">
                <el-input v-model="classicFilterSearch" placeholder="搜索经典名称 / 作者 / 概要" clearable size="small" />
                <el-checkbox v-model="onlySelectedClassics" size="small">只看已选</el-checkbox>
              </div>
              <div v-for="cat in CLASSIC_CATEGORIES" :key="cat.value" class="doctrine-group">
                <div class="dg-head">{{ cat.label }}</div>
                <div class="classic-grid">
                  <label
                    v-for="c in visibleClassicsByCategory(cat.value)"
                    :key="c.id"
                    class="classic-chip"
                    :class="{ active: selectedSectClassicIds.includes(c.id) }"
                  >
                    <input type="checkbox" :checked="selectedSectClassicIds.includes(c.id)" @change="toggleSectClassic(c.id)" />
                    <span class="cc-title">{{ c.title }}</span>
                    <span class="cc-scope" :class="{ inherited: inParentFaith(c.id) }">{{ inParentFaith(c.id) ? '信仰经典' : '派系特有' }}</span>
                    <span v-if="c.author || c.era" class="cc-meta">{{ [c.author, c.era].filter(Boolean).join(' · ') }}</span>
                    <span v-if="c.summary" class="cc-summary">{{ c.summary }}</span>
                    <span v-if="(c.ideals || []).length" class="cc-ideals">
                      <i v-for="ideal in c.ideals" :key="ideal.id" class="cc-ideal" :title="idealTitle(ideal)">{{ ideal.name }}</i>
                    </span>
                    <span v-if="classicIdeologyValues(c).some((v) => v.value !== 0)" class="cc-effects">
                      <em>理念影响</em>
                      <b
                        v-for="v in classicIdeologyValues(c)"
                        :key="v.key"
                        :style="ideologyValueStyle(v, v.value)"
                        :title="v.label + ' ' + signed(v.value)"
                      >{{ v.label }}{{ signed(v.value) }}</b>
                    </span>
                  </label>
                  <span v-if="!visibleClassicsByCategory(cat.value).length" class="muted">该分类没有匹配的经典</span>
                </div>
              </div>
              <el-empty v-if="!classicLibrary.length" description="经典库暂无著作，点击「管理经典 / 理念库」新建" :image-size="50" />
            </div>
          </div>

          <!-- 派系组织 -->
          <div v-if="activeTab === 'doctrine' && selectedKind === 'sect'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">✧</span> 派系组织
                <small>按大类 → 分组 → 选项选择，例如「生活方式 → 婚姻制度 → 一夫一妻」</small>
                <el-button size="small" class="title-action" @click="openOrganizationLibrary">管理派系组织库</el-button>
              </div>
              <div v-for="type in ORGANIZATION_TYPES" :key="type.value" class="doctrine-kind">
                <div class="dk-head">{{ type.label }}</div>
                <div v-for="grp in doctrineGroupsByCategory(type.value)" :key="grp.id" class="doctrine-group">
                  <div class="dg-head">{{ grp.name }}</div>
                  <div class="dg-list">
                    <label
                      v-for="d in organizationsByGroup(grp.id)"
                      :key="d.id"
                      class="doctrine-chip"
                      :class="{ active: selectedOrganizationIds.includes(d.id) }"
                    >
                      <input type="checkbox" :checked="selectedOrganizationIds.includes(d.id)" @change="toggleOrganization(d.id)" />
                      <span class="dc-name">{{ d.name }}</span>
                      <span v-if="d.effects" class="dc-effect">{{ d.effects }}</span>
                    </label>
                    <span v-if="!organizationsByGroup(grp.id).length" class="muted">该分组暂无选项</span>
                  </div>
                </div>
                <span v-if="!doctrineGroupsByCategory(type.value).length" class="muted">该分类暂无分组</span>
              </div>
            </div>
          </div>

          <!-- 美德与罪恶 -->
          <div v-if="activeTab === 'trait' && selectedKind === 'sect'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">✦</span> 美德与罪恶
                <small>引用角色特质库；美德与罪恶各最多 7 项，同一特质不能同时归入两类</small>
              </div>
              <div class="trait-columns">
                <div v-for="group in traitGroups" :key="group.kind" class="trait-column">
                  <div class="trait-column-head">
                    <strong :style="{ color: group.color }">{{ group.icon }} {{ group.label }}</strong>
                    <span>{{ group.ids.length }} / 7</span>
                    <el-button size="small" plain @click="openTraitDialog(group.kind)">选择{{ group.label }}</el-button>
                  </div>
                  <div v-if="group.ids.length" class="trait-card-list">
                    <div v-for="id in group.ids" :key="id" class="trait-card" :style="{ '--trait-color': traitColor(id) }">
                      <i class="trait-card-dot"></i>
                      <div class="trait-card-body">
                        <div class="trait-card-name">{{ traitName(id) }}</div>
                        <div class="trait-card-desc">{{ traitDescription(id) || '暂无说明' }}</div>
                      </div>
                      <el-button link class="trait-remove" title="移除" @click="removeTrait(group.kind, id)">×</el-button>
                    </div>
                  </div>
                  <el-empty v-else :description="`尚未选择${group.label}`" :image-size="40" />
                </div>
              </div>
              <div class="form-hint">选择窗口会自动禁用另一侧已选特质与互斥特质；修改后立即保存。</div>
            </div>
          </div>

          <!-- 价值观 -->
          <div v-if="activeTab === 'value' && selectedKind === 'sect'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">⚖</span> 派系价值观倾向
                <small>通用轴 + 所属信仰特有轴；设为主流派系或国教派系后影响阵营可选档位</small>
              </div>
              <div class="axis-grid">
                <div v-for="axis in axes" :key="axis.id" class="axis-card">
                  <div class="axis-head">
                    <strong>{{ axis.name }}</strong>
                    <span class="axis-cat" :class="'cat-' + axis.category">{{ axis.category === 'FAITH' ? '信仰特有' : '通用' }}</span>
                  </div>
                  <div class="axis-dir"><span>{{ axis.leftName }}</span> ↔ <span>{{ axis.rightName }}</span></div>
                  <div class="axis-desc">{{ axis.description || '暂无说明' }}</div>
                  <div class="scale-row">
                    <button
                      v-for="option in axis.options || []"
                      :key="option.id"
                      type="button"
                      class="scale-btn"
                      :class="{ active: valueChoices[axis.id] === option.id }"
                      :title="option.description || '暂无说明'"
                      @click="chooseValue(axis, option)"
                    >{{ option.name }}</button>
                  </div>
                  <div class="axis-effect">{{ chosenEffect(axis) || '尚未选择' }}</div>
                </div>
              </div>
              <el-empty v-if="!axes.length" description="暂无可用价值观轴" :image-size="50" />
            </div>
          </div>

          <!-- 派系关系：分歧度 + 外交 -->
          <div v-if="activeTab === 'relation' && selectedKind === 'sect'" class="tab-panel">
            <div class="card">
              <div class="card-title">
                <span class="icon">⚔</span> 派系关系
                <small>基础分歧 = 从属信仰(40) + 认可经典(30) + 异典(最高70) + 派系组织(最高10) + 价值观(最高30，档位距离平方)；正统派系外交态度全局修正：结盟 -40% / 友好 -30% / 容忍 -25% / 冷漠 0% / 敌对 +15% / 异端 +25%（双方叠加至 ±50%）；同信仰且≥50 才可视为异端（正统派系可直接认定）</small>
                <el-button size="small" class="title-action" @click="recalculateRelations">重算分歧度</el-button>
              </div>
              <div class="relation-add">
                <el-select v-model="newRelationSectId" filterable clearable size="small" placeholder="选择目标派系" style="width: 220px">
                  <el-option v-for="s in availableRelationSects" :key="s.id" :label="relationSectLabel(s)" :value="s.id" />
                </el-select>
                <el-select v-model="newRelationAttitude" size="small" style="width: 110px" aria-label="外交关系">
                  <el-option v-for="a in DIPLOMACY_TYPES" :key="a.value" :label="a.label" :value="a.value" />
                </el-select>
                <el-input v-model="newRelationNote" size="small" placeholder="备注（可选）" style="width: 200px" />
                <el-button type="primary" size="small" :disabled="!newRelationSectId" @click="addRelation">建立关系</el-button>
                <span class="muted">关系无方向，双方共用同一条记录</span>
              </div>
              <el-table :data="sectRelations" size="small" border class="relation-table" v-loading="relationLoading">
                <el-table-column label="对方派系" min-width="150">
                  <template #default="{ row }">
                    <div class="rel-sect">{{ row.otherSectName }}</div>
                    <div class="rel-meta">{{ row.otherFaithName || '未知信仰' }}<span v-if="row.sameFaith" class="rel-same"> · 同信仰</span></div>
                  </template>
                </el-table-column>
                <el-table-column label="分歧度" min-width="210">
                  <template #default="{ row }">
                    <div class="rel-divergence">
                      <el-progress :percentage="Number(row.divergence) || 0" :stroke-width="9" :color="divergenceColor(row.divergence)" />
                      <span class="rel-num">{{ row.divergence ?? 0 }}</span>
                    </div>
                    <div class="rel-breakdown" :title="`信仰 ${row.divergenceFaith || 0} / 经典 ${row.divergenceClassic || 0} / 异典 ${row.divergenceExternal || 0} / 组织 ${row.divergenceDoctrine || 0} / 价值观 ${row.divergenceValue || 0} / 基础 ${row.divergenceBase ?? row.divergence}`">
                      信仰 {{ row.divergenceFaith || 0 }} · 经典 {{ row.divergenceClassic || 0 }} · <span :class="{ 'rel-external': row.divergenceExternal > 0 }">异典 {{ row.divergenceExternal || 0 }}</span> · 组织 {{ row.divergenceDoctrine || 0 }} · 价值观 {{ row.divergenceValue || 0 }}
                    </div>
                    <div v-if="row.orthodoxModifier" class="rel-orthodox" :class="row.orthodoxModifier > 0 ? 'up' : 'down'">
                      正统修正 {{ signed(row.orthodoxModifier) }}%（基础 {{ row.divergenceBase }}）
                    </div>
                    <span v-if="row.canBeHeretic" class="rel-heresy-hint">可视为异端</span>
                    <span v-if="row.heretic" class="rel-heretic">异端</span>
                  </template>
                </el-table-column>
                <el-table-column label="外交关系" width="130">
                  <template #default="{ row }">
                    <el-select :model-value="row.attitude" size="small" @change="(value) => updateRelationAttitude(row, value)">
                      <el-option
                        v-for="a in DIPLOMACY_TYPES"
                        :key="a.value"
                        :label="a.label"
                        :value="a.value"
                        :disabled="a.value === 'HERETICAL' && !row.canBeHeretic"
                      />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="备注" min-width="180">
                  <template #default="{ row }">
                    <el-input :model-value="row.note || ''" size="small" placeholder="填写备注"
                      @blur="(event) => updateRelationNote(row, event.target.value)" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="70" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="danger" size="small" @click="removeRelation(row)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <el-empty v-if="!sectRelations.length && !relationLoading" description="暂无派系关系，选择上方派系建立" :image-size="50" />
            </div>
          </div>
        </template>
        <el-empty v-else description="请选择或新建一个信仰" :image-size="80" />
      </section>
    </div>

    <!-- 派系组织库管理弹窗：大类 → 分组 → 选项 -->
    <el-dialog v-model="libraryOpen" width="1080px" align-center class="library-org-dialog" modal-class="library-hub-overlay" :show-close="false">
      <template #header>
        <div class="org-dialog-header">
          <div class="hub-dialog-header">
            <div class="hub-dialog-title">
              <span class="hub-title-mark">✦</span>
              <span>派系组织库管理</span>
            </div>
            <el-button class="hub-header-close" @click="libraryOpen = false">
              <span class="hub-close-x">✕</span> 关闭
            </el-button>
          </div>
          <div class="library-toolbar">
            <el-button type="primary" class="hub-new-btn" @click="newOrganizationGroup(newOrganizationCategory)">＋ 新建分组</el-button>
            <el-select v-model="newOrganizationCategory" class="org-new-select" aria-label="新建分组所属大类">
              <el-option v-for="cat in ORGANIZATION_CATEGORIES" :key="cat.value" :label="cat.label" :value="cat.value" />
            </el-select>
            <span class="muted">三级结构：大类 → 分组（如婚姻制度）→ 选项（如一夫一妻）；分组与选项均可新增、编辑、删除</span>
          </div>
        </div>
      </template>
      <div v-for="type in ORGANIZATION_TYPES" :key="type.value" class="doctrine-kind">
        <div class="dk-head">{{ type.label }}</div>
        <div v-for="grp in doctrineGroupsByCategory(type.value)" :key="grp.id" class="library-group">
          <div class="library-group-head">
            <el-input v-model="groupDraftMap[grp.id].name" size="small" class="group-name-input" placeholder="分组名称" @blur="updateGroupSave(grp)" />
            <el-select v-model="groupDraftMap[grp.id].category" size="small" class="group-category-select" aria-label="分组所属大类" @change="updateGroupSave(grp)">
              <el-option v-for="c in ORGANIZATION_CATEGORIES" :key="c.value" :label="c.label" :value="c.value" />
            </el-select>
            <el-input v-model="groupDraftMap[grp.id].description" size="small" placeholder="分组说明" @blur="updateGroupSave(grp)" />
            <el-button link type="primary" size="small" @click="newOrganization(grp.id)">＋ 新建选项</el-button>
            <el-button link :disabled="isFirstGroup(grp)" title="上移" @click="reorderGroup(grp, 'up')">↑</el-button>
            <el-button link :disabled="isLastGroup(grp)" title="下移" @click="reorderGroup(grp, 'down')">↓</el-button>
            <el-button link type="danger" @click="removeGroup(grp)">删除分组</el-button>
          </div>
          <div v-for="d in organizationsByGroup(grp.id)" :key="d.id" class="library-row option-row">
            <el-input v-model="draftMap[d.id].name" size="small" class="option-name-input" @blur="updateOrganizationSave(d)" />
            <el-select v-model="draftMap[d.id].groupId" size="small" class="option-group-select" aria-label="选项所属分组" @change="updateOrganizationSave(d)">
              <el-option v-for="g in organizationGroupOptions" :key="g.id" :label="g.fullLabel" :value="g.id" />
            </el-select>
            <el-input v-model="draftMap[d.id].description" size="small" placeholder="说明" @blur="updateOrganizationSave(d)" />
            <el-input v-model="draftMap[d.id].effects" size="small" placeholder="效果" @blur="updateOrganizationSave(d)" />
            <el-button link :disabled="isFirstOption(d)" title="上移" @click="reorderOrganization(d, 'up')">↑</el-button>
            <el-button link :disabled="isLastOption(d)" title="下移" @click="reorderOrganization(d, 'down')">↓</el-button>
            <el-button link type="danger" @click="removeOrganization(d)">删除</el-button>
          </div>
          <div v-if="!organizationsByGroup(grp.id).length" class="muted option-empty">该分组暂无选项，点「＋ 新建选项」添加</div>
        </div>
        <span v-if="!doctrineGroupsByCategory(type.value).length" class="muted">该分类暂无分组，点上方「＋ 新建分组」添加</span>
      </div>
    </el-dialog>

    <!-- 经典 / 理念统一库管理：左侧检索列表 + 右侧编辑，取消多层弹窗 -->
    <el-dialog v-model="libraryHubOpen" width="1180px" align-center class="library-hub-dialog" modal-class="library-hub-overlay" :show-close="false">
      <template #header>
        <div class="hub-dialog-header">
          <div class="hub-dialog-title">
            <span class="hub-title-mark">✦</span>
            <span>设定库管理 · 经典 / 理念</span>
          </div>
          <el-button class="hub-header-close" @click="libraryHubOpen = false">
            <span class="hub-close-x">✕</span> 关闭
          </el-button>
        </div>
      </template>
      <div class="hub-layout">
        <aside class="hub-side">
          <el-tabs v-model="libraryHubTab" class="hub-tabs">
            <el-tab-pane label="经典库" name="classic" />
            <el-tab-pane label="理念库" name="ideal" />
          </el-tabs>
          <el-input v-model="librarySearch" placeholder="搜索名称 / 作者 / 类别" clearable size="small" class="hub-search" />
          <div class="hub-list">
            <template v-if="libraryHubTab === 'classic'">
              <div v-for="cat in CLASSIC_CATEGORIES" :key="cat.value" class="hub-tree-group">
                <button type="button" class="htg-head" @click="toggleHubGroup('classic:' + cat.value)">
                  <span class="htg-arrow">{{ collapsedHubGroups.has('classic:' + cat.value) ? '▸' : '▾' }}</span>
                  <span>{{ cat.label }}</span>
                  <span class="htg-count">{{ filteredClassicsByCategory(cat.value).length }}</span>
                </button>
                <div v-show="!collapsedHubGroups.has('classic:' + cat.value)" class="htg-items">
                  <div
                    v-for="c in filteredClassicsByCategory(cat.value)"
                    :key="c.id"
                    class="hub-list-item"
                    :class="{ active: editingClassicId === c.id }"
                    @click="selectClassic(c)"
                  >
                    <div class="hli-title">{{ c.title || '未命名经典' }}</div>
                    <div class="hli-sub">{{ [c.author, c.era].filter(Boolean).join(' · ') || '未填写作者 / 年代' }}</div>
                    <div class="hli-foot">理念 {{ (c.ideals || []).length }} · {{ isClassicSelected(c.id) ? '当前已引用' : '当前未引用' }}</div>
                  </div>
                  <div v-if="!filteredClassicsByCategory(cat.value).length" class="htg-empty">该分类无匹配经典</div>
                </div>
              </div>
              <el-empty v-if="!filteredClassics.length" description="没有匹配的经典" :image-size="40" />
            </template>
            <template v-else>
              <div v-for="cat in IDEAL_TYPES" :key="cat.value" class="hub-tree-group">
                <button type="button" class="htg-head" @click="toggleHubGroup('ideal:' + cat.value)">
                  <span class="htg-arrow">{{ collapsedHubGroups.has('ideal:' + cat.value) ? '▸' : '▾' }}</span>
                  <span>{{ cat.label }}</span>
                  <span class="htg-count">{{ filteredIdealsByCategory(cat.value).length }}</span>
                </button>
                <div v-show="!collapsedHubGroups.has('ideal:' + cat.value)" class="htg-items">
                  <div
                    v-for="ideal in filteredIdealsByCategory(cat.value)"
                    :key="ideal.id"
                    class="hub-list-item"
                    :class="{ active: editingIdealId === ideal.id }"
                    @click="selectIdeal(ideal)"
                  >
                    <div class="hli-title">{{ ideal.name || '未命名理念' }}</div>
                    <div class="hli-sub">{{ ideal.description || ideal.effects || '暂无说明' }}</div>
                    <div class="hli-foot">被 {{ idealUsageCount(ideal.id) }} 部经典引用</div>
                  </div>
                  <div v-if="!filteredIdealsByCategory(cat.value).length" class="htg-empty">该类型无匹配理念</div>
                </div>
              </div>
              <el-empty v-if="!filteredIdeals.length" description="没有匹配的理念" :image-size="40" />
            </template>
          </div>
          <div class="hub-side-footer">
            <template v-if="libraryHubTab === 'classic'">
              <el-select v-model="newClassicCategory" class="hub-new-select" aria-label="新建经典的类别">
                <el-option v-for="c in CLASSIC_CATEGORIES" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
              <el-button type="primary" class="hub-new-btn" @click="newClassic(newClassicCategory)">＋ 新建经典</el-button>
            </template>
            <template v-else>
              <el-select v-model="newIdealCategory" class="hub-new-select" aria-label="新建理念的类型">
                <el-option v-for="t in IDEAL_TYPES" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <el-button type="primary" class="hub-new-btn" @click="newIdeal(newIdealCategory)">＋ 新建理念</el-button>
            </template>
          </div>
        </aside>

        <section class="hub-editor">
          <template v-if="libraryHubTab === 'classic' && editingClassic">
            <div class="he-head">
              <div>
                <h3>{{ editingClassic.title || '未命名经典' }}</h3>
                <p>字段失焦或切换即保存；勾选理念后自动保存</p>
              </div>
              <el-button
                v-if="selectedId"
                class="hub-action-btn"
                :type="isClassicSelected(editingClassic.id) ? 'default' : 'primary'"
                @click="toggleClassicInCurrent(editingClassic.id)"
              >{{ isClassicSelected(editingClassic.id) ? '从当前移出' : '加入当前' }}</el-button>
              <el-button type="danger" plain class="hub-action-btn" @click="removeClassicFromLibrary(editingClassic)">删除经典</el-button>
            </div>
            <div v-if="classicDraftMap[editingClassic.id]" class="hub-fields">
              <div class="hub-field">
                <label>著作名称</label>
                <el-input v-model="classicDraftMap[editingClassic.id].title" size="small" placeholder="著作名称" @blur="updateClassicSave(editingClassic)" />
              </div>
              <div class="hub-field">
                <label>类别</label>
                <el-select v-model="classicDraftMap[editingClassic.id].category" size="small" @change="updateClassicSave(editingClassic)">
                  <el-option v-for="opt in CLASSIC_CATEGORIES" :key="opt.value" :label="opt.label" :value="opt.value" />
                </el-select>
              </div>
              <div class="hub-field">
                <label>作者</label>
                <el-input v-model="classicDraftMap[editingClassic.id].author" size="small" placeholder="作者" @blur="updateClassicSave(editingClassic)" />
              </div>
              <div class="hub-field">
                <label>年代</label>
                <el-input v-model="classicDraftMap[editingClassic.id].era" size="small" placeholder="年代" @blur="updateClassicSave(editingClassic)" />
              </div>
              <div class="hub-field">
                <label>语言</label>
                <el-input v-model="classicDraftMap[editingClassic.id].language" size="small" placeholder="语言" @blur="updateClassicSave(editingClassic)" />
              </div>
              <div class="hub-field wide">
                <label>内容概要</label>
                <el-input v-model="classicDraftMap[editingClassic.id].summary" size="small" placeholder="内容概要" @blur="updateClassicSave(editingClassic)" />
              </div>
              <div class="hub-field wide">
                <label>摘录 / 核心段落</label>
                <el-input v-model="classicDraftMap[editingClassic.id].excerpt" type="textarea" :rows="2" placeholder="摘录或核心段落" @blur="updateClassicSave(editingClassic)" />
              </div>
            </div>
            <div class="he-subhead">
              <span>所含理念 <small>勾选后即时保存，同一理念可被多部经典共享</small></span>
              <el-input v-model="classicIdealSearch" placeholder="搜索理念" clearable size="small" class="hub-ideal-search" />
            </div>
            <div class="hub-ideal-list">
              <div v-for="cat in IDEAL_TYPES" :key="cat.value" v-show="filteredIdealsForClassic(cat.value).length" class="library-group">
                <div class="dg-head">{{ cat.label }}</div>
                <div class="dg-list">
                  <label
                    v-for="ideal in filteredIdealsForClassic(cat.value)"
                    :key="ideal.id"
                    class="ideal-chip"
                    :class="{ active: selectedIdealIds.includes(ideal.id) }"
                  >
                    <input type="checkbox" :checked="selectedIdealIds.includes(ideal.id)" @change="toggleIdeal(ideal.id)" />
                    <span class="ic-name">{{ ideal.name }}</span>
                    <span v-if="ideal.effects" class="ic-effect">{{ ideal.effects }}</span>
                  </label>
                </div>
              </div>
              <el-empty v-if="!idealLibrary.length" description="理念库为空，切到「理念库」新建" :image-size="40" />
            </div>
          </template>

          <template v-else-if="libraryHubTab === 'ideal' && editingIdeal && idealDraftMap[editingIdeal.id]">
            <div class="he-head">
              <div>
                <h3>{{ editingIdeal.name || '未命名理念' }}</h3>
                <p>{{ ideologyEnabled ? '理念为全局设定；五项社会理念合计必须为 0 才会保存' : '当前已关闭社会理念，五项影响数据保留但不再生效' }}</p>
              </div>
              <el-button type="danger" plain class="hub-action-btn" @click="removeIdeal(editingIdeal)">删除理念</el-button>
            </div>
            <div class="hub-fields">
              <div class="hub-field">
                <label>理念名称</label>
                <el-input v-model="idealDraftMap[editingIdeal.id].name" size="small" placeholder="理念名称" @blur="updateIdealSave(editingIdeal)" />
              </div>
              <div class="hub-field">
                <label>类型</label>
                <el-select v-model="idealDraftMap[editingIdeal.id].category" size="small" @change="updateIdealSave(editingIdeal)">
                  <el-option v-for="t in IDEAL_TYPES" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
              </div>
              <div class="hub-field wide">
                <label>理念说明</label>
                <el-input v-model="idealDraftMap[editingIdeal.id].description" size="small" placeholder="理念说明" @blur="updateIdealSave(editingIdeal)" />
              </div>
              <div class="hub-field wide">
                <label>影响与表现</label>
                <el-input v-model="idealDraftMap[editingIdeal.id].effects" size="small" placeholder="影响与表现" @blur="updateIdealSave(editingIdeal)" />
              </div>
            </div>
            <div v-if="ideologyEnabled" class="he-subhead"><span>社会理念影响 <small>悬停彩色名称查看含义</small></span></div>
            <div v-if="ideologyEnabled" class="library-row ideal-effect-row">
              <span class="effect-label">五项合计</span>
              <div v-for="item in IDEOLOGIES" :key="item.key" class="effect-field">
                <el-tooltip :content="item.hint" placement="top">
                  <span class="effect-name" :style="ideologyValueStyle(item, 1)">{{ item.label }}</span>
                </el-tooltip>
                <el-input-number
                  v-model="idealDraftMap[editingIdeal.id][item.key]"
                  :min="-5" :max="5" :step="1"
                  size="small" controls-position="right"
                  :aria-label="item.label + '增减'"
                  @change="updateIdealSave(editingIdeal)"
                />
              </div>
              <span class="effect-sum" :class="{ invalid: idealEffectSum(editingIdeal) !== 0 }">合计 {{ idealEffectSum(editingIdeal) }}</span>
            </div>
          </template>
          <el-empty v-else description="从左侧选择条目，或新建一条" :image-size="60" />
        </section>
      </div>
    </el-dialog>

    <CharacterReferencePickerDialog
      v-if="traitDialogKind"
      :open="!!traitDialogKind"
      :title="traitDialogKind === 'virtue' ? '选择美德' : '选择罪恶'"
      :items="traitDialogItems"
      :multiple="true"
      :clearable="true"
      :max="7"
      :selected="traitDialogKind === 'virtue' ? virtueTraitIds : viceTraitIds"
      :disabled-ids="traitDialogKind === 'virtue' ? viceTraitIds : virtueTraitIds"
      :hint="traitDialogKind === 'virtue' ? '从角色特质库中选择最多 7 项作为该派系的美德。' : '从角色特质库中选择最多 7 项作为该派系的罪恶。'"
      @update:open="traitDialogKind = ''"
      @save="onTraitPicked"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listFaiths, getFaith, createFaith, updateFaith, deleteFaith,
  listFaithSects, getFaithSect, createFaithSect, updateFaithSect, deleteFaithSect, setFaithSectOrthodox,
  saveFaithSectOrganizations, saveFaithSectTraits, saveFaithSectClassics, resetFaithSectClassics,
  listFaithSectAxes, setFaithSectValue,
  listSectRelations, saveSectRelation, deleteSectRelation, recalculateSectRelations,
  listOrganizationGroups, createOrganizationGroup, updateOrganizationGroup, deleteOrganizationGroup, moveOrganizationGroup,
  listOrganizations, createOrganization, updateOrganization, deleteOrganization, moveOrganization,
  listClassics, createClassic, updateClassic,
  deleteClassic, saveFaithClassics, listIdeals, createIdeal, updateIdeal,
  deleteIdeal, saveClassicIdeals as saveClassicIdealsApi
} from '../api/faith'
import { createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { IDEOLOGIES, ideologyValueStyle } from '../utils/ideologies'
import { ideologyEnabled } from '../utils/globalConfig'
import { TRAIT_KINDS, parseIds } from '../utils/characters'
import { traitApi } from '../api/character'
import CharacterReferencePickerDialog from '../components/CharacterReferencePickerDialog.vue'

defineProps({
  embedded: { type: Boolean, default: false }
})

const FAITH_TYPES = [
  { value: 'MONOTHEISM', label: '一神教' },
  { value: 'POLYTHEISM', label: '多神教' },
  { value: 'PANTHEISM', label: '泛神论' },
  { value: 'ATHEISM', label: '无神论' },
  { value: 'AGNOSTICISM', label: '不可知论' },
  { value: 'OTHER', label: '其他' }
]
const ORGANIZATION_TYPES = [
  { value: 'GOAL', label: '派系目标' },
  { value: 'ORGANIZATION', label: '组织方式' },
  { value: 'RITUAL', label: '礼仪戒律' },
  { value: 'LIFESTYLE', label: '生活方式' }
]
const ORGANIZATION_CATEGORIES = ORGANIZATION_TYPES.map((g) => ({ value: g.value, label: g.label }))
const CLASSIC_CATEGORIES = [
  { value: 'SCRIPTURE', label: '经文' },
  { value: 'COMMENTARY', label: '注疏' },
  { value: 'CHRONICLE', label: '史传' },
  { value: 'RITUAL', label: '仪轨' },
  { value: 'CODE', label: '戒律' },
  { value: 'OTHER', label: '其他' }
]
const DIPLOMACY_TYPES = [
  { value: 'ALLIANCE', label: '结盟' },
  { value: 'FRIENDLY', label: '友好' },
  { value: 'TOLERATED', label: '容忍' },
  { value: 'INDIFFERENT', label: '冷漠' },
  { value: 'HOSTILE', label: '敌对' },
  { value: 'HERETICAL', label: '异端' }
]
const TRAIT_GROUPS = [
  { kind: 'virtue', label: '美德', icon: '✦', color: '#5cbf9b' },
  { kind: 'vice', label: '罪恶', icon: '✧', color: '#e5484d' }
]
const IDEAL_TYPES = [
  { value: 'THEOLOGY', label: '神学' },
  { value: 'COSMOLOGY', label: '宇宙' },
  { value: 'ETHICS', label: '伦理' },
  { value: 'SOCIETY', label: '社会' },
  { value: 'LIFE', label: '生死' },
  { value: 'MAGIC', label: '奥秘' },
  { value: 'RITUAL', label: '仪轨' },
  { value: 'WAR', label: '战争' },
  { value: 'KNOWLEDGE', label: '知识' },
  { value: 'NATURE', label: '自然' },
  { value: 'OTHER', label: '其他' }
]
const faiths = ref([])
const sects = ref([])
const organizations = ref([])
const doctrineGroups = ref([])
const axes = ref([])
const detail = ref(null)
const selectedId = ref(null)
const selectedKind = ref('faith')
const expandedFaithIds = ref(new Set())
const search = ref('')
const classicFilterSearch = ref('')
const onlySelectedClassics = ref(false)
const activeTab = ref('base')
const loading = ref(false)
const libraryOpen = ref(false)
const draftMap = ref({})
const groupDraftMap = ref({})
const newOrganizationCategory = ref('GOAL')
const libraryHubOpen = ref(false)
const libraryHubTab = ref('classic')
const librarySearch = ref('')
const collapsedHubGroups = ref(new Set())
const classicIdealSearch = ref('')
const classicLibrary = ref([])
const classicDraftMap = ref({})
const newClassicCategory = ref('SCRIPTURE')
const editingClassicId = ref(null)
const idealLibrary = ref([])
const idealDraftMap = ref({})
const newIdealCategory = ref('THEOLOGY')
const editingIdealId = ref(null)
const selectedIdealIds = ref([])

const basicDraft = ref(null)
const selectedClassicIds = ref([])
const selectedSectClassicIds = ref([])
const parentClassicIds = ref([])
const selectedOrganizationIds = ref([])
const virtueTraitIds = ref([])
const viceTraitIds = ref([])
const traitLibrary = ref([])
const traitDialogKind = ref('')
const valueChoices = ref({})
const sectRelations = ref([])
const relationLoading = ref(false)
const newRelationSectId = ref(null)
const newRelationAttitude = ref('INDIFFERENT')
const newRelationNote = ref('')

function clone(value) { return JSON.parse(JSON.stringify(value ?? null)) }
function typeLabel(type) { return FAITH_TYPES.find((t) => t.value === type)?.label || type || '未知' }

const parentFaithName = computed(() => {
  if (selectedKind.value !== 'sect' || !detail.value) return ''
  const faith = faiths.value.find((f) => Number(f.id) === Number(detail.value.faithId))
  return faith ? faith.name : detail.value.faithName || '#' + detail.value.faithId
})

const filteredFaiths = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return faiths.value
  return faiths.value.filter((f) => {
    if ((f.name || '').toLowerCase().includes(q) || (f.description || '').toLowerCase().includes(q)) return true
    return (f.sects || []).some((s) => (s.name || '').toLowerCase().includes(q))
  })
})

function toggleExpand(id) {
  const key = Number(id)
  const next = new Set(expandedFaithIds.value)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  expandedFaithIds.value = next
}
function doctrineGroupsByCategory(category) {
  return doctrineGroups.value.filter((g) => g.category === category)
}
function organizationsByGroup(groupId) {
  return organizations.value.filter((d) => Number(d.groupId) === Number(groupId))
}

const traitGroups = computed(() => TRAIT_GROUPS.map((group) => ({
  ...group,
  ids: group.kind === 'virtue' ? virtueTraitIds.value : viceTraitIds.value
})))
const traitDialogItems = computed(() => traitLibrary.value.map((item) => ({
  id: item.id,
  name: item.name,
  subtitle: [TRAIT_KINDS.find((kind) => kind.value === item.kind)?.label, item.code]
    .filter(Boolean).join(' · '),
  description: item.description || '',
  color: item.color || TRAIT_KINDS.find((kind) => kind.value === item.kind)?.color || '',
  conflictIds: parseIds(item.conflictIds)
})))
function traitById(id) {
  return traitLibrary.value.find((item) => Number(item.id) === Number(id))
}
function traitName(id) {
  return traitById(id)?.name || `#${id}`
}
function traitDescription(id) {
  return traitById(id)?.description || ''
}
function traitColor(id) {
  const trait = traitById(id)
  return trait?.color || TRAIT_KINDS.find((kind) => kind.value === trait?.kind)?.color || '#d8b45a'
}
const organizationGroupOptions = computed(() => doctrineGroups.value.map((g) => ({
  id: g.id,
  fullLabel: `${ORGANIZATION_TYPES.find((t) => t.value === g.category)?.label || g.category} · ${g.name}`
})))
function classicsByCategory(category) {
  return classicLibrary.value.filter((c) => c.category === category)
}
function visibleClassicsByCategory(category) {
  const q = classicFilterSearch.value.trim().toLowerCase()
  const ids = selectedKind.value === 'faith' ? selectedClassicIds.value : selectedSectClassicIds.value
  return classicsByCategory(category).filter((c) => {
    if (onlySelectedClassics.value && !ids.some((id) => Number(id) === Number(c.id))) return false
    if (!q) return true
    return [c.title, c.author, c.era, c.summary, labelOf(c.category, CLASSIC_CATEGORIES)]
      .some((v) => String(v || '').toLowerCase().includes(q))
  })
}
function idealsByCategory(category) {
  return idealLibrary.value.filter((i) => i.category === category)
}
function labelOf(value, options) {
  return options.find((o) => o.value === value)?.label || value || '未分类'
}
const editingClassic = computed(() => classicLibrary.value.find((c) => Number(c.id) === Number(editingClassicId.value)) || null)
const editingIdeal = computed(() => idealLibrary.value.find((i) => Number(i.id) === Number(editingIdealId.value)) || null)
const filteredClassics = computed(() => {
  const q = librarySearch.value.trim().toLowerCase()
  if (!q) return classicLibrary.value
  return classicLibrary.value.filter((c) => [c.title, c.author, c.era, c.language, c.summary, labelOf(c.category, CLASSIC_CATEGORIES)]
    .some((v) => String(v || '').toLowerCase().includes(q)))
})
const filteredIdeals = computed(() => {
  const q = librarySearch.value.trim().toLowerCase()
  if (!q) return idealLibrary.value
  return idealLibrary.value.filter((i) => [i.name, i.description, i.effects, labelOf(i.category, IDEAL_TYPES)]
    .some((v) => String(v || '').toLowerCase().includes(q)))
})
function filteredClassicsByCategory(category) {
  return filteredClassics.value.filter((c) => c.category === category)
}
function filteredIdealsByCategory(category) {
  return filteredIdeals.value.filter((i) => i.category === category)
}
function toggleHubGroup(key) {
  const next = new Set(collapsedHubGroups.value)
  if (next.has(key)) next.delete(key)
  else next.add(key)
  collapsedHubGroups.value = next
}
function expandHubGroup(key) {
  if (!collapsedHubGroups.value.has(key)) return
  const next = new Set(collapsedHubGroups.value)
  next.delete(key)
  collapsedHubGroups.value = next
}
function filteredIdealsForClassic(category) {
  const q = classicIdealSearch.value.trim().toLowerCase()
  return idealsByCategory(category).filter((i) => !q ||
    [i.name, i.description, i.effects].some((v) => String(v || '').toLowerCase().includes(q)))
}
function idealUsageCount(idealId) {
  return classicLibrary.value.filter((c) => (c.idealIds || []).some((id) => Number(id) === Number(idealId))).length
}
function isClassicSelected(classicId) {
  const ids = selectedKind.value === 'faith' ? selectedClassicIds.value : selectedSectClassicIds.value
  return ids.some((id) => Number(id) === Number(classicId))
}
function toggleClassicInCurrent(classicId) {
  if (selectedKind.value === 'faith') toggleClassic(classicId)
  else toggleSectClassic(classicId)
}
function inParentFaith(classicId) {
  return parentClassicIds.value.some((id) => Number(id) === Number(classicId))
}

const availableRelationSects = computed(() => {
  const linked = new Set(sectRelations.value.map((r) => Number(r.otherSectId)))
  return sects.value.filter((s) =>
    Number(s.id) !== Number(selectedId.value) && !linked.has(Number(s.id)))
})
function relationSectLabel(sect) {
  const faith = faiths.value.find((f) => Number(f.id) === Number(sect.faithId))
  return `${faith?.name || '未知信仰'} · ${sect.name}`
}
function divergenceColor(value) {
  const n = Number(value) || 0
  if (n >= 70) return '#e5484d'
  if (n >= 50) return '#d8b45a'
  if (n >= 25) return '#7c8cff'
  return '#5cbf9b'
}

/** 经典库或理念库变更后，按当前节点类型刷新详情（信仰 / 派系通用） */
async function refreshCurrentDetail() {
  if (!detail.value || !selectedId.value) return
  const saved = selectedKind.value === 'faith'
    ? await getFaith(selectedId.value)
    : await getFaithSect(selectedId.value)
  if (selectedKind.value === 'faith') applyFaithDetail(saved)
  else applySectDetail(saved)
}
function signed(value) {
  const n = Number(value) || 0
  return n > 0 ? `+${n}` : String(n)
}
function classicIdeologyValues(classic) {
  return IDEOLOGIES.map((item) => ({ ...item, value: Number(classic?.idealEffects?.[item.key] || 0) }))
}
function idealEffectSum(ideal) {
  const draft = idealDraftMap.value[ideal.id] || ideal
  return IDEOLOGIES.reduce((sum, item) => sum + (Number(draft[item.key]) || 0), 0)
}
function idealTitle(ideal) {
  const values = IDEOLOGIES.map((item) => `${item.label}${signed(ideal[item.key] ?? 0)}`).join(' ')
  return `${ideal.description || ideal.name} · ${values}`
}

const basicAuto = createAutoSaver({
  label: '基础设定',
  read: () => (selectedId.value ? basicDraft.value : null),
  validate: () => (basicDraft.value?.name?.trim() ? true : `${selectedKind.value === 'faith' ? '信仰' : '派系'}名称不能为空`),
  build: (v) => clone(v),
  save: (payload) => selectedKind.value === 'faith'
    ? updateFaith(selectedId.value, payload)
    : updateFaithSect(selectedId.value, payload),
  onSaved: (saved) => (selectedKind.value === 'faith' ? applyFaithDetail : applySectDetail)(saved),
  restore: (snapshot) => { basicDraft.value = { ...snapshot } }
})

const classicAuto = createAutoSaver({
  label: '信仰经典',
  read: () => (selectedKind.value === 'faith' && selectedId.value && activeTab.value === 'classic' ? selectedClassicIds.value : null),
  validate: () => true,
  build: (v) => v.slice(),
  save: (payload) => saveFaithClassics(selectedId.value, payload),
  onSaved: (saved) => applyFaithDetail(saved),
  restore: () => {}
})

const sectClassicAuto = createAutoSaver({
  label: '派系认可经典',
  read: () => (selectedKind.value === 'sect' && selectedId.value && activeTab.value === 'sect-classic' ? selectedSectClassicIds.value : null),
  validate: () => true,
  build: (v) => v.slice(),
  save: (payload) => saveFaithSectClassics(selectedId.value, payload),
  onSaved: (saved) => applySectDetail(saved),
  restore: () => {}
})

const classicIdealAuto = createAutoSaver({
  label: '经典所含理念',
  read: () => (libraryHubOpen.value && libraryHubTab.value === 'classic' && editingClassicId.value ? selectedIdealIds.value : null),
  validate: () => true,
  build: (v) => ({ classicId: editingClassicId.value, idealIds: v.slice() }),
  save: (payload) => saveClassicIdealsApi(payload.classicId, payload.idealIds),
  onSaved: (saved) => {
    const idx = classicLibrary.value.findIndex((c) => Number(c.id) === Number(saved?.id))
    if (idx >= 0) classicLibrary.value[idx] = saved
    refreshCurrentDetail()
  },
  restore: (snapshot) => { selectedIdealIds.value = snapshot.slice() }
})

const organizationAuto = createAutoSaver({
  label: '派系组织',
  read: () => (selectedKind.value === 'sect' && selectedId.value && activeTab.value === 'doctrine' ? selectedOrganizationIds.value : null),
  validate: () => true,
  build: (v) => v.slice(),
  save: (payload) => saveFaithSectOrganizations(selectedId.value, payload),
  onSaved: (saved) => applySectDetail(saved),
  restore: () => {}
})

const traitAuto = createAutoSaver({
  label: '派系美德与罪恶',
  read: () => (selectedKind.value === 'sect' && selectedId.value && activeTab.value === 'trait'
    ? { virtue: virtueTraitIds.value, vice: viceTraitIds.value }
    : null),
  validate: (value) => {
    if (value.virtue.length > 7) return '美德最多选择 7 项'
    if (value.vice.length > 7) return '罪恶最多选择 7 项'
    if (value.virtue.some((id) => value.vice.includes(id))) return '同一特质不能同时作为美德与罪恶'
    return true
  },
  build: (v) => ({ virtueTraitIds: v.virtue.slice(), viceTraitIds: v.vice.slice() }),
  save: (payload) => saveFaithSectTraits(selectedId.value, payload.virtueTraitIds, payload.viceTraitIds),
  onSaved: (saved) => applySectDetail(saved),
  restore: (snapshot) => {
    virtueTraitIds.value = snapshot.virtue.slice()
    viceTraitIds.value = snapshot.vice.slice()
  }
})

const saveStatus = computed(() => basicAuto.status.value)
const saveText = computed(() => AUTOSAVE_STATUS_TEXT[basicAuto.status.value] || '')

async function loadList() {
  try {
    const [faithList, sectList] = await Promise.all([listFaiths(), listFaithSects()])
    sects.value = sectList || []
    faiths.value = (faithList || []).map((f) => ({
      ...f,
      sects: sects.value.filter((s) => Number(s.faithId) === Number(f.id))
    }))
  } catch (e) {
    ElMessage.error('加载信仰 / 派系列表失败：' + e.message)
  }
}

function setOrganizationList(list) {
  organizations.value = list || []
  const map = {}
  for (const d of organizations.value) map[d.id] = clone(d)
  draftMap.value = map
}

function setDoctrineGroupList(list) {
  doctrineGroups.value = list || []
  const map = {}
  for (const g of doctrineGroups.value) map[g.id] = clone(g)
  groupDraftMap.value = map
}

async function loadOrganizations() {
  try {
    setOrganizationList(await listOrganizations())
  } catch (e) {
    ElMessage.error('加载派系组织选项失败：' + e.message)
  }
}

async function loadDoctrineGroups() {
  try {
    setDoctrineGroupList(await listOrganizationGroups())
  } catch (e) {
    ElMessage.error('加载派系组织分组失败：' + e.message)
  }
}

async function loadOrganizationLibrary() {
  await Promise.all([loadOrganizations(), loadDoctrineGroups()])
}

function isFirstGroup(g) {
  const list = doctrineGroupsByCategory(g.category)
  return !list.length || list[0].id === g.id
}
function isLastGroup(g) {
  const list = doctrineGroupsByCategory(g.category)
  return !list.length || list[list.length - 1].id === g.id
}
function isFirstOption(d) {
  const list = organizationsByGroup(d.groupId)
  return !list.length || list[0].id === d.id
}
function isLastOption(d) {
  const list = organizationsByGroup(d.groupId)
  return !list.length || list[list.length - 1].id === d.id
}
async function reorderGroup(g, direction) {
  try {
    setDoctrineGroupList(await moveOrganizationGroup(g.id, direction))
  } catch (e) {
    ElMessage.error('调整分组顺序失败：' + e.message)
  }
}
async function reorderOrganization(d, direction) {
  try {
    setOrganizationList(await moveOrganization(d.id, direction))
  } catch (e) {
    ElMessage.error('调整派系组织选项顺序失败：' + e.message)
  }
}

function applyFaithDetail(data) {
  detail.value = data
  basicDraft.value = {
    name: data.name, faithType: data.faithType, description: data.description,
    origin: data.origin, region: data.region, symbol: data.symbol
  }
  selectedClassicIds.value = (data.classicIds || []).slice()
  selectedSectClassicIds.value = []
  parentClassicIds.value = []
  selectedOrganizationIds.value = []
  virtueTraitIds.value = []
  viceTraitIds.value = []
  valueChoices.value = {}
  axes.value = []
}

function applySectDetail(data) {
  detail.value = data
  basicDraft.value = {
    name: data.name, sortOrder: data.sortOrder ?? 0, description: data.description,
    origin: data.origin, region: data.region, symbol: data.symbol
  }
  selectedOrganizationIds.value = (data.doctrineIds || []).slice()
  virtueTraitIds.value = (data.virtueTraitIds || []).map(Number)
  viceTraitIds.value = (data.viceTraitIds || []).map(Number)
  selectedClassicIds.value = []
  selectedSectClassicIds.value = (data.classicIds || []).slice()
  valueChoices.value = { ...(data.valueChoices || {}) }
  axes.value = data.availableAxes || []
}

async function selectFaith(id) {
  if (selectedKind.value === 'faith' && Number(selectedId.value) === Number(id)) return
  selectedKind.value = 'faith'
  selectedId.value = id
  activeTab.value = 'base'
  sectRelations.value = []
  loading.value = true
  try {
    applyFaithDetail(await getFaith(id))
    basicAuto.reset()
  } catch (e) {
    ElMessage.error('加载信仰详情失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function selectSect(id) {
  if (selectedKind.value === 'sect' && Number(selectedId.value) === Number(id)) return
  selectedKind.value = 'sect'
  selectedId.value = id
  activeTab.value = 'base'
  loading.value = true
  try {
    const sectData = await getFaithSect(id)
    applySectDetail(sectData)
    const [faithData] = await Promise.all([getFaith(sectData.faithId), loadSectRelations()])
    parentClassicIds.value = (faithData.classicIds || []).slice()
    basicAuto.reset()
  } catch (e) {
    ElMessage.error('加载派系详情失败：' + e.message)
  } finally {
    loading.value = false
  }
}

async function create() {
  try {
    const created = await createFaith()
    await loadList()
    expandedFaithIds.value = new Set([...expandedFaithIds.value, Number(created.id)])
    await selectFaith(created.id)
    ElMessage.success('已新建信仰及默认派系')
  } catch (e) {
    ElMessage.error('新建信仰失败：' + e.message)
  }
}

async function createSect(faithId, sourceSectId) {
  try {
    const created = await createFaithSect(faithId, sourceSectId)
    await loadList()
    expandedFaithIds.value = new Set([...expandedFaithIds.value, Number(faithId)])
    await selectSect(created.id)
    ElMessage.success(sourceSectId ? '已复制派系，可继续编辑' : '已在该信仰下新建派系')
  } catch (e) {
    ElMessage.error('创建派系失败：' + e.message)
  }
}

async function createSectForCurrent() {
  if (!detail.value) return
  const faithId = selectedKind.value === 'faith' ? detail.value.id : detail.value.faithId
  const sourceSectId = selectedKind.value === 'sect' ? detail.value.id : null
  await createSect(faithId, sourceSectId)
}

async function remove() {
  if (!detail.value) return
  const isFaith = selectedKind.value === 'faith'
  const label = isFaith ? '信仰' : '派系'
  try {
    await ElMessageBox.confirm(`确定删除${label}「${detail.value.name}」？相关内容与阵营引用将一并清理。`, `删除${label}`, { type: 'warning' })
    if (isFaith) await deleteFaith(detail.value.id)
    else await deleteFaithSect(detail.value.id)
    selectedId.value = null
    detail.value = null
    basicDraft.value = null
    await loadList()
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败：' + e.message)
  }
}

function toggleOrganization(id) {
  const idx = selectedOrganizationIds.value.indexOf(id)
  if (idx >= 0) selectedOrganizationIds.value.splice(idx, 1)
  else selectedOrganizationIds.value.push(id)
  organizationAuto.commit()
}

function toggleClassic(id) {
  const idx = selectedClassicIds.value.indexOf(id)
  if (idx >= 0) selectedClassicIds.value.splice(idx, 1)
  else selectedClassicIds.value.push(id)
  classicAuto.commit()
}

function toggleSectClassic(id) {
  const idx = selectedSectClassicIds.value.indexOf(id)
  if (idx >= 0) selectedSectClassicIds.value.splice(idx, 1)
  else selectedSectClassicIds.value.push(id)
  sectClassicAuto.commit()
}

async function resetSectClassics() {
  if (!detail.value) return
  try {
    applySectDetail(await resetFaithSectClassics(detail.value.id))
    sectClassicAuto.reset()
    ElMessage.success('已重置为所属信仰的经典清单')
  } catch (e) {
    ElMessage.error('重置认可经典失败：' + e.message)
  }
}

async function toggleOrthodox() {
  if (!detail.value || selectedKind.value !== 'sect') return
  const target = !detail.value.isOrthodox
  try {
    const saved = await setFaithSectOrthodox(detail.value.id, target)
    applySectDetail(saved)
    await loadList()
    await loadSectRelations()
    ElMessage.success(saved.isOrthodox ? '已设为该信仰的正统派系' : '已取消正统派系')
  } catch (e) {
    ElMessage.error('设置正统派系失败：' + e.message)
  }
}

function openTraitDialog(kind) {
  traitDialogKind.value = kind
}

function onTraitPicked(value) {
  if (!traitDialogKind.value) return
  const ids = (value || []).map(Number)
  if (traitDialogKind.value === 'virtue') virtueTraitIds.value = ids
  else viceTraitIds.value = ids
  traitDialogKind.value = ''
  traitAuto.commit()
}

function removeTrait(kind, id) {
  const ids = kind === 'virtue' ? virtueTraitIds : viceTraitIds
  ids.value = ids.value.filter((item) => Number(item) !== Number(id))
  traitAuto.commit()
}

async function loadTraits() {
  try {
    traitLibrary.value = await traitApi.list() || []
  } catch (e) {
    ElMessage.error('加载角色特质库失败：' + e.message)
  }
}

async function loadSectRelations() {
  if (selectedKind.value !== 'sect' || !selectedId.value) return
  relationLoading.value = true
  try {
    sectRelations.value = await listSectRelations(selectedId.value)
  } catch (e) {
    ElMessage.error('加载派系关系失败：' + e.message)
  } finally {
    relationLoading.value = false
  }
}

async function addRelation() {
  if (!detail.value || !newRelationSectId.value) return
  try {
    await saveSectRelation(detail.value.id, {
      targetSectId: newRelationSectId.value,
      attitude: newRelationAttitude.value,
      note: newRelationNote.value
    })
    newRelationSectId.value = null
    newRelationNote.value = ''
    newRelationAttitude.value = 'INDIFFERENT'
    await loadSectRelations()
    ElMessage.success('已建立派系关系')
  } catch (e) {
    ElMessage.error('建立派系关系失败：' + e.message)
  }
}

async function updateRelationAttitude(row, attitude) {
  try {
    const saved = await saveSectRelation(detail.value.id, { targetSectId: row.otherSectId, attitude, note: row.note })
    Object.assign(row, saved)
    ElMessage.success(`外交关系已设为「${row.attitudeLabel}」`)
  } catch (e) {
    ElMessage.error('保存外交关系失败：' + e.message)
    await loadSectRelations()
  }
}

async function updateRelationNote(row, note) {
  const value = (note || '').trim()
  if ((row.note || '') === value) return
  try {
    const saved = await saveSectRelation(detail.value.id, { targetSectId: row.otherSectId, attitude: row.attitude, note: value })
    Object.assign(row, saved)
  } catch (e) {
    ElMessage.error('保存关系备注失败：' + e.message)
  }
}

async function removeRelation(row) {
  try {
    await ElMessageBox.confirm(`删除与派系「${row.otherSectName}」的关系？`, '删除派系关系', { type: 'warning' })
    await deleteSectRelation(detail.value.id, row.otherSectId)
    await loadSectRelations()
    ElMessage.success('已删除派系关系')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除派系关系失败：' + e.message)
  }
}

async function recalculateRelations() {
  try {
    await recalculateSectRelations()
    await loadSectRelations()
    ElMessage.success('已按当前信仰、认可经典与价值观重算分歧度')
  } catch (e) {
    ElMessage.error('重算分歧度失败：' + e.message)
  }
}

function setClassicLibrary(list) {
  classicLibrary.value = list || []
  const map = {}
  for (const c of classicLibrary.value) map[c.id] = clone(c)
  classicDraftMap.value = map
}
async function loadClassics() {
  try {
    setClassicLibrary(await listClassics())
  } catch (e) {
    ElMessage.error('加载经典库失败：' + e.message)
  }
}
async function openLibraryHub(tab = 'classic') {
  libraryHubTab.value = tab
  librarySearch.value = ''
  await Promise.all([loadClassics(), loadIdeals()])
  if (tab === 'classic') selectClassic(classicLibrary.value[0] || null)
  else selectIdeal(idealLibrary.value[0] || null)
  libraryHubOpen.value = true
}
function selectClassic(c) {
  editingClassicId.value = c?.id ?? null
  selectedIdealIds.value = c ? (c.idealIds || []).slice() : []
  classicIdealSearch.value = ''
  classicIdealAuto.reset()
}
function selectIdeal(i) {
  editingIdealId.value = i?.id ?? null
}
async function newClassic(category = 'SCRIPTURE') {
  try {
    const label = labelOf(category, CLASSIC_CATEGORIES)
    const created = await createClassic({ title: `${label}新经典`, category })
    await loadClassics()
    expandHubGroup('classic:' + category)
    selectClassic(classicLibrary.value.find((c) => Number(c.id) === Number(created.id)) || null)
    ElMessage.success(`已在「${label}」分类新建经典，可在右侧勾选理念或点击「加入当前」`)
  } catch (e) {
    ElMessage.error('新建经典失败：' + e.message)
  }
}
async function updateClassicSave(c) {
  const draft = classicDraftMap.value[c.id]
  const previousCategory = c.category
  try {
    const updated = await updateClassic(c.id, draft)
    const idx = classicLibrary.value.findIndex((x) => x.id === c.id)
    if (idx >= 0) classicLibrary.value[idx] = updated
    classicDraftMap.value[c.id] = clone(updated)
  } catch (e) {
    if (draft && draft.category !== previousCategory) draft.category = previousCategory
    ElMessage.error('保存经典失败：' + e.message)
  }
}
async function removeClassicFromLibrary(c) {
  try {
    await ElMessageBox.confirm(`删除经典「${c.title}」？所有信仰对该经典的引用也会被移除。`, '删除经典', { type: 'warning' })
    await deleteClassic(c.id)
    await loadClassics()
    selectClassic(classicLibrary.value[0] || null)
    await refreshCurrentDetail()
    ElMessage.success('已删除经典')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除经典失败：' + e.message)
  }
}

function setIdealLibrary(list) {
  idealLibrary.value = list || []
  const map = {}
  for (const ideal of idealLibrary.value) map[ideal.id] = clone(ideal)
  idealDraftMap.value = map
}
async function loadIdeals() {
  try {
    setIdealLibrary(await listIdeals())
  } catch (e) {
    ElMessage.error('加载理念库失败：' + e.message)
  }
}
async function newIdeal(category = 'THEOLOGY') {
  try {
    const label = labelOf(category, IDEAL_TYPES)
    const created = await createIdeal({ name: `${label}新理念`, category })
    await loadIdeals()
    expandHubGroup('ideal:' + category)
    selectIdeal(idealLibrary.value.find((i) => Number(i.id) === Number(created.id)) || null)
    ElMessage.success(`已在「${label}」类型新建理念，右侧可直接编辑`)
  } catch (e) {
    ElMessage.error('新建理念失败：' + e.message)
  }
}
async function updateIdealSave(ideal) {
  // 五项合计为 0 才提交；草稿保留，红色合计提示引导用户补全调整
  if (idealEffectSum(ideal) !== 0) return
  const draft = idealDraftMap.value[ideal.id]
  const previousCategory = ideal.category
  try {
    const updated = await updateIdeal(ideal.id, draft)
    const idx = idealLibrary.value.findIndex((x) => x.id === ideal.id)
    if (idx >= 0) idealLibrary.value[idx] = updated
    idealDraftMap.value[ideal.id] = clone(updated)
    setClassicLibrary(await listClassics())
    await refreshCurrentDetail()
  } catch (e) {
    if (draft && draft.category !== previousCategory) draft.category = previousCategory
    ElMessage.error('保存理念失败：' + e.message)
  }
}
async function removeIdeal(ideal) {
  try {
    await ElMessageBox.confirm(`删除理念「${ideal.name}」？所有经典对该理念的引用也会被移除。`, '删除理念', { type: 'warning' })
    await deleteIdeal(ideal.id)
    await loadIdeals()
    selectIdeal(idealLibrary.value[0] || null)
    setClassicLibrary(await listClassics())
    await refreshCurrentDetail()
    ElMessage.success('已删除理念')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除理念失败：' + e.message)
  }
}
function toggleIdeal(id) {
  const idx = selectedIdealIds.value.indexOf(id)
  if (idx >= 0) selectedIdealIds.value.splice(idx, 1)
  else selectedIdealIds.value.push(id)
  classicIdealAuto.commit()
}

async function chooseValue(axis, option) {
  if (valueChoices.value[axis.id] === option.id) return
  try {
    applySectDetail(await setFaithSectValue(detail.value.id, axis.id, option.id))
  } catch (e) {
    ElMessage.error('保存价值观选择失败：' + e.message)
  }
}
function chosenEffect(axis) {
  const id = valueChoices.value[axis.id]
  const opt = (axis.options || []).find((o) => o.id === id)
  return opt ? opt.description : ''
}

async function openOrganizationLibrary() {
  await loadOrganizationLibrary()
  libraryOpen.value = true
}
async function newOrganizationGroup(category) {
  try {
    const label = ORGANIZATION_CATEGORIES.find((c) => c.value === category)?.label || category
    const created = await createOrganizationGroup({ name: `${label}新分组`, category })
    await loadOrganizationLibrary()
    ElMessage.success(`已在「${label}」下新建分组「${created.name}」`)
    return created
  } catch (e) {
    ElMessage.error('新建分组失败：' + e.message)
  }
}
async function updateGroupSave(g) {
  const draft = groupDraftMap.value[g.id]
  const previousCategory = g.category
  try {
    const updated = await updateOrganizationGroup(g.id, draft)
    const idx = doctrineGroups.value.findIndex((x) => x.id === g.id)
    if (idx >= 0) doctrineGroups.value[idx] = updated
    groupDraftMap.value[g.id] = clone(updated)
    if (draft.category !== previousCategory) await loadOrganizations()
  } catch (e) {
    if (draft && draft.category !== previousCategory) draft.category = previousCategory
    ElMessage.error('保存分组失败：' + e.message)
  }
}
async function removeGroup(g) {
  try {
    await ElMessageBox.confirm(`删除分组「${g.name}」？该分组下的所有选项及派系引用也会被移除。`, '删除分组', { type: 'warning' })
    await deleteOrganizationGroup(g.id)
    await loadOrganizationLibrary()
    if (selectedKind.value === 'sect' && selectedId.value) applySectDetail(await getFaithSect(selectedId.value))
    ElMessage.success('已删除分组及其选项')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除分组失败：' + e.message)
  }
}
async function newOrganization(groupId) {
  try {
    const group = doctrineGroups.value.find((g) => g.id === groupId)
    if (!group) {
      ElMessage.warning('请先新建分组')
      return
    }
    const created = await createOrganization({ name: `${group.name}新选项`, groupId: group.id })
    await loadOrganizations()
    ElMessage.success(`已在「${group.name}」下新建选项`)
    return created
  } catch (e) {
    ElMessage.error('新建选项失败：' + e.message)
  }
}
async function updateOrganizationSave(d) {
  const draft = draftMap.value[d.id]
  const previousGroupId = d.groupId
  try {
    const updated = await updateOrganization(d.id, draft)
    const idx = organizations.value.findIndex((x) => x.id === d.id)
    if (idx >= 0) organizations.value[idx] = updated
    draftMap.value[d.id] = clone(updated)
  } catch (e) {
    if (draft) draft.groupId = previousGroupId
    ElMessage.error('保存选项失败：' + e.message)
  }
}
async function removeOrganization(d) {
  try {
    await ElMessageBox.confirm(`删除选项「${d.name}」？所有派系对该选项的引用也会被移除。`, '删除选项', { type: 'warning' })
    await deleteOrganization(d.id)
    await loadOrganizations()
    if (selectedKind.value === 'sect' && selectedId.value) applySectDetail(await getFaithSect(selectedId.value))
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除选项失败：' + e.message)
  }
}

onMounted(async () => {
  await Promise.all([loadList(), loadOrganizationLibrary(), loadClassics(), loadIdeals(), loadTraits()])
  if (faiths.value.length) {
    const first = faiths.value[0]
    expandedFaithIds.value = new Set([Number(first.id)])
    await selectFaith(first.id)
  }
})
watch(() => activeTab.value, () => {
  if (activeTab.value === 'classic' && selectedKind.value === 'faith') classicAuto.reset()
  if (activeTab.value === 'sect-classic' && selectedKind.value === 'sect') sectClassicAuto.reset()
  if (activeTab.value === 'doctrine' && selectedKind.value === 'sect') organizationAuto.reset()
  if (activeTab.value === 'trait' && selectedKind.value === 'sect') traitAuto.reset()
  if (activeTab.value === 'relation' && selectedKind.value === 'sect') loadSectRelations()
})
</script>

<style scoped>
.faith-page { height: 100%; display: flex; flex-direction: column; background: var(--bg); color: var(--text); }
.faith-layout { flex: 1; min-height: 0; display: flex; }
.faith-sidebar { width: 280px; flex: none; border-right: 1px solid var(--border); background: rgba(22,26,46,.85); display: flex; flex-direction: column; }
.side-head { display: flex; align-items: center; justify-content: space-between; padding: 14px; border-bottom: 1px solid var(--border); }
.side-head h2 { margin: 0; font-size: 14px; }
.list-search { padding: 10px 12px 4px; }
.faith-list { flex: 1; min-height: 0; overflow: auto; padding: 8px 10px; }
.faith-item { padding: 10px 12px; margin-bottom: 6px; border: 1px solid transparent; border-radius: 9px; background: var(--panel2); cursor: pointer; }
.faith-item:hover { border-color: var(--border); }
.faith-item.active { border-color: var(--gold); background: linear-gradient(135deg,rgba(216,180,90,.12),rgba(124,140,255,.08)); box-shadow: inset 3px 0 0 var(--gold); }
.fi-head { display: flex; align-items: center; justify-content: space-between; }
.fi-name { font-weight: 600; font-size: 13px; }
.fi-type { font-size: 9px; padding: 1px 6px; border-radius: 8px; color: #9aa4d6; border: 1px solid rgba(154,164,214,.35); }
.fi-type.type-MONOTHEISM { color: #e5484d; border-color: rgba(229,72,77,.35); }
.fi-type.type-PANTHEISM { color: #7cc9b0; border-color: rgba(124,201,176,.35); }
.fi-desc { margin-top: 4px; font-size: 11px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.fi-meta { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 7px; }
.fi-badge { font-size: 10px; color: var(--gold); border: 1px solid rgba(216,180,90,.3); border-radius: 10px; padding: 1px 7px; }
.fi-branch { font-size: 10px; color: #b48ce6; border: 1px solid rgba(180,140,230,.35); border-radius: 10px; padding: 1px 7px; }
.faith-tree-root { margin-bottom: 6px; }
.tree-toggle { width: 16px; padding: 0; border: none; background: transparent; color: var(--gold); font-size: 12px; cursor: pointer; flex: 0 0 16px; }
.fi-head .fi-name { flex: 1; }
.node-add { margin-left: auto; font-size: 10px; padding: 0; height: auto; }
.sect-list { margin: 2px 0 6px 14px; padding-left: 10px; border-left: 1px dashed rgba(216,180,90,.35); }
.sect-item { display: flex; align-items: center; gap: 6px; padding: 6px 8px; margin-bottom: 4px; border: 1px solid transparent; border-radius: 7px; background: rgba(13,15,28,.5); font-size: 11px; cursor: pointer; }
.sect-item:hover { border-color: var(--border); }
.sect-item.active { border-color: #b48ce6; background: rgba(180,140,230,.09); box-shadow: inset 3px 0 0 #b48ce6; }
.sect-dot { color: #b48ce6; font-size: 9px; }
.sect-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sect-badge { font-size: 9px; color: var(--muted); }
.sect-orthodox { font-size: 9px; color: #d8a13a; border: 1px solid rgba(216, 161, 58, 0.45); border-radius: 3px; padding: 0 3px; }
.sect-empty { font-size: 10px; }
.doctrine-kind { margin-bottom: 16px; padding: 10px 12px; border: 1px solid var(--border); border-radius: 10px; background: rgba(13,15,28,.25); }
.dk-head { display: flex; align-items: center; gap: 8px; font-size: 12px; font-weight: 600; color: var(--gold); margin-bottom: 10px; padding-bottom: 6px; border-bottom: 1px solid rgba(216,180,90,.25); }
.dk-head .group-add { font-size: 11px; font-weight: 400; }
.faith-editor { flex: 1; min-width: 0; overflow: auto; padding: 20px 26px 40px; }
.editor-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 12px; }
.editor-head h2 { margin: 0; font-size: 19px; }
.editor-code { font-size: 11px; font-weight: 400; color: var(--muted); margin-left: 8px; }
.editor-head p { margin: 4px 0 0; font-size: 11px; color: var(--muted); }
.head-actions { display: flex; align-items: center; gap: 12px; }
.save-state { font-size: 11px; color: var(--muted); }
.save-state i { display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: var(--muted); margin-right: 6px; }
.save-state.saved { color: var(--green); } .save-state.saved i { background: var(--green); }
.save-state.saving { color: var(--blue); } .save-state.saving i { background: var(--blue); }
.save-state.error { color: var(--red); } .save-state.error i { background: var(--red); }
.faith-tabs :deep(.el-tabs__item) { color: var(--muted); }
.faith-tabs :deep(.el-tabs__item.is-active) { color: var(--gold); }
.faith-tabs :deep(.el-tabs__active-bar) { background-color: var(--gold); }
.tab-num { margin-left: 5px; font-size: 10px; color: var(--muted); }
.tab-panel { margin-top: 14px; }
.card { border: 1px solid var(--border); border-radius: 12px; background: rgba(29,34,57,.55); padding: 16px 18px; margin-bottom: 16px; }
.card-title { display: flex; align-items: center; gap: 8px; font-weight: 600; font-size: 14px; margin-bottom: 14px; }
.card-title .icon { color: var(--gold); }
.card-title small { font-size: 11px; font-weight: 400; color: var(--muted); }
.card-title .title-action { margin-left: auto; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.form-hint { margin-top: 6px; font-size: 10px; color: var(--muted); line-height: 1.5; }
.doctrine-group { margin-bottom: 14px; }
.dg-head { font-size: 11px; color: var(--gold); border-bottom: 1px solid var(--border); padding-bottom: 5px; margin-bottom: 8px; }
.dg-list { display: flex; flex-wrap: wrap; gap: 8px; }
.doctrine-chip { display: inline-flex; align-items: center; gap: 6px; padding: 6px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); font-size: 11px; cursor: pointer; }
.doctrine-chip.active { border-color: var(--gold); background: rgba(216,180,90,.1); }
.doctrine-chip input { accent-color: var(--gold); }
.dc-name { color: var(--text); }
.dc-effect { color: var(--muted); font-size: 10px; }
.muted { color: var(--muted); font-size: 11px; }
.trait-columns { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.trait-column { border: 1px solid var(--border); border-radius: 10px; background: rgba(13,15,28,.25); padding: 12px; }
.trait-column-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; padding-bottom: 8px; border-bottom: 1px solid var(--border); }
.trait-column-head strong { font-size: 13px; }
.trait-column-head span { font-size: 11px; color: var(--muted); margin-right: auto; }
.trait-card-list { display: flex; flex-direction: column; gap: 6px; }
.trait-card { display: flex; align-items: flex-start; gap: 8px; padding: 7px 9px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); }
.trait-card-dot { flex: 0 0 8px; width: 8px; height: 8px; margin-top: 5px; border-radius: 50%; background: var(--trait-color); box-shadow: 0 0 6px var(--trait-color); }
.trait-card-body { flex: 1; min-width: 0; }
.trait-card-name { font-size: 12px; color: var(--text); }
.trait-card-desc { font-size: 10px; color: var(--muted); line-height: 15px; margin-top: 2px; }
.trait-remove { flex: 0 0 auto; font-size: 14px; line-height: 14px; padding: 0; height: 18px; color: var(--muted); }
.classic-grid { display: flex; flex-wrap: wrap; gap: 8px; }
.classic-chip { display: flex; flex-direction: column; gap: 3px; min-width: 190px; max-width: 320px; padding: 8px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); font-size: 11px; cursor: pointer; }
.classic-chip.active { border-color: var(--gold); background: rgba(216,180,90,.1); }
.classic-chip input { accent-color: var(--gold); }
.cc-title { color: var(--text); font-weight: 600; }
.cc-scope { align-self: flex-start; font-size: 9px; color: #b48ce6; border: 1px solid rgba(180,140,230,.35); border-radius: 8px; padding: 0 5px; }
.cc-scope.inherited { color: var(--gold); border-color: rgba(216,180,90,.35); }
.sect-classic-hint { font-size: 11px; color: var(--muted); margin-bottom: 10px; }
.classic-filter { display: flex; align-items: center; gap: 14px; margin-bottom: 12px; }
.classic-filter .el-input { width: 260px; flex: 0 0 260px; }
.relation-add { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 12px; }
.relation-table { font-size: 11px; }
.relation-table .el-input__inner { font-size: 11px; }
.rel-sect { font-weight: 600; color: var(--text); }
.rel-meta { font-size: 10px; color: var(--muted); margin-top: 2px; }
.rel-same { color: #b48ce6; }
.rel-divergence { display: flex; align-items: center; gap: 8px; }
.rel-divergence :deep(.el-progress) { flex: 1; }
.rel-num { font-size: 12px; font-weight: 600; font-variant-numeric: tabular-nums; min-width: 22px; text-align: right; }
.rel-breakdown { font-size: 10px; color: var(--muted); margin-top: 3px; }
.rel-external { color: #e5484d; font-weight: 600; }
.rel-orthodox { font-size: 10px; margin-top: 3px; }
.rel-orthodox.up { color: #e5484d; font-weight: 600; }
.rel-orthodox.down { color: #5cbf9b; font-weight: 600; }
.orthodox-hint { font-size: 11px; color: var(--muted); line-height: 1.6; margin-top: -4px; }
.rel-heresy-hint { font-size: 9px; color: var(--gold); border: 1px solid rgba(216,180,90,.35); border-radius: 8px; padding: 0 5px; margin-right: 5px; }
.rel-heretic { font-size: 9px; color: #e5484d; border: 1px solid rgba(229,72,77,.4); border-radius: 8px; padding: 0 5px; }
.cc-meta { color: var(--gold); font-size: 10px; }
.cc-summary { color: var(--muted); font-size: 10px; line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.cc-ideals { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 1px; }
.cc-ideal { font-style: normal; font-size: 9px; color: #9aa4d6; border: 1px solid rgba(154,164,214,.35); border-radius: 8px; padding: 0 5px; }
.cc-effects { display: flex; flex-wrap: wrap; align-items: center; gap: 5px; margin-top: 2px; }
.cc-effects em { font-style: normal; font-size: 9px; color: var(--muted); }
.cc-effects b { font-size: 10px; font-weight: 600; font-variant-numeric: tabular-nums; }
.ideal-chip { display: inline-flex; align-items: center; gap: 6px; padding: 6px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); font-size: 11px; cursor: pointer; }
.ideal-chip.active { border-color: var(--gold); background: rgba(216,180,90,.1); }
.ideal-chip input { accent-color: var(--gold); }
.ic-name { color: var(--text); }
.ic-effect { color: var(--muted); font-size: 10px; }
/* 经典 / 理念统一库：左检索列表 + 右编辑区 */
/* 弹窗根元素的固定高度/圆角/布局在末尾全局 <style> 中定义（scoped 后代选择器无法匹配根元素自身） */
.library-hub-dialog :deep(.el-dialog__header) { flex: 0 0 auto; padding: 0 24px; margin-right: 0; border-bottom: 1px solid var(--border); background: rgba(22,26,46,.96); }
.library-hub-dialog :deep(.el-dialog__body) { flex: 1 1 auto; min-height: 0; overflow: hidden; padding-top: 12px; padding-bottom: 12px; }
.hub-dialog-header { display: flex; align-items: center; justify-content: space-between; min-height: 58px; gap: 16px; }
.hub-dialog-title { display: flex; align-items: center; gap: 10px; font-size: 16px; font-weight: 600; color: var(--text); }
.hub-title-mark { color: var(--gold); font-size: 18px; line-height: 1; }
.hub-header-close { font-size: 13px !important; font-weight: 600; padding: 10px 20px !important; height: auto !important; letter-spacing: 1px; }
.hub-header-close .hub-close-x { margin-right: 4px; font-size: 14px; }
.hub-action-btn { font-size: 12px !important; padding: 9px 16px !important; height: auto !important; }
.hub-new-btn { flex: 1; padding: 9px 12px !important; height: auto !important; font-size: 12px !important; white-space: nowrap; }
.hub-footer-close { font-size: 13px !important; padding: 9px 26px !important; height: auto !important; }
.hub-layout { display: grid; grid-template-columns: 360px minmax(0, 1fr); gap: 14px; height: 100%; min-height: 0; }
.hub-side { display: flex; flex-direction: column; min-width: 0; min-height: 0; height: 100%; border-right: 1px solid var(--border); padding-right: 12px; }
.hub-tabs :deep(.el-tabs__header) { margin-bottom: 8px; }
.hub-search { margin-bottom: 8px; }
.hub-list { flex: 1; min-height: 0; overflow: auto; }
.hub-tree-group { margin-bottom: 6px; }
.htg-head { width: 100%; display: flex; align-items: center; gap: 6px; padding: 5px 8px; border: 1px solid var(--border); border-radius: 6px; background: rgba(216,180,90,.05); color: var(--text); font-size: 11px; cursor: pointer; text-align: left; }
.htg-head:hover { border-color: rgba(216,180,90,.5); }
.htg-arrow { color: var(--gold); font-size: 10px; }
.htg-count { margin-left: auto; font-size: 10px; color: var(--muted); }
.htg-items { padding-left: 10px; margin-top: 5px; border-left: 1px dashed var(--border); }
.htg-empty { padding: 5px; font-size: 10px; color: var(--muted); }
.hub-list-item { padding: 8px 10px; margin-bottom: 5px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); cursor: pointer; }
.hub-list-item:hover { border-color: rgba(216,180,90,.5); }
.hub-list-item.active { border-color: var(--gold); background: rgba(216,180,90,.08); }
.hli-title { font-size: 12px; font-weight: 600; color: var(--text); display: flex; align-items: center; gap: 6px; }
.hli-tag { font-size: 9px; font-weight: 400; color: var(--gold); border: 1px solid rgba(216,180,90,.35); border-radius: 8px; padding: 0 5px; white-space: nowrap; }
.hli-sub { font-size: 10px; color: var(--muted); line-height: 1.5; margin-top: 3px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.hli-foot { font-size: 9px; color: var(--muted); margin-top: 4px; }
.hub-side-footer { display: flex; gap: 8px; margin-top: 12px; padding-top: 12px; border-top: 1px solid var(--border); }
.hub-new-select { width: 120px; flex: 0 0 120px; }
.hub-editor { min-width: 0; min-height: 0; height: 100%; overflow: auto; padding-right: 4px; }
.he-head { display: flex; align-items: flex-start; gap: 8px; margin-bottom: 12px; }
.he-head > div { flex: 1; min-width: 0; }
.he-head h3 { font-size: 15px; margin: 0 0 3px; }
.he-head p { font-size: 10px; color: var(--muted); margin: 0; }
.he-head .el-button { flex: 0 0 auto; }
.hub-fields { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px 10px; padding: 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.3); }
.hub-field { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.hub-field.wide { grid-column: span 3; }
.hub-field label { font-size: 10px; color: var(--muted); }
.he-subhead { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin: 14px 0 8px; font-size: 12px; font-weight: 600; }
.he-subhead small { font-size: 10px; font-weight: 400; color: var(--muted); }
.hub-ideal-search { width: 180px; flex: 0 0 180px; }
.hub-ideal-list { overflow: visible; }
.hub-ideal-list .library-group { margin-bottom: 8px; }
.ideal-effect-row { padding-left: 2px; align-items: flex-end; }
.ideal-effect-row .effect-label { flex: 0 0 48px; font-size: 10px; color: var(--muted); padding-bottom: 6px; }
.ideal-effect-row .effect-field { flex: 0 0 96px; display: flex; flex-direction: column; align-items: center; gap: 3px; }
.ideal-effect-row .effect-name { font-size: 10px; line-height: 1; font-weight: 600; cursor: help; }
.ideal-effect-row .el-input-number { width: 96px; }
.ideal-effect-row .effect-sum { margin-left: 6px; padding-bottom: 6px; font-size: 10px; color: var(--green); }
.ideal-effect-row .effect-sum.invalid { color: var(--red); }
.axis-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.axis-card { border: 1px solid var(--border); border-radius: 10px; padding: 12px; background: rgba(13,15,28,.4); }
.axis-head { display: flex; align-items: center; justify-content: space-between; }
.axis-head strong { font-size: 13px; }
.axis-cat { font-size: 9px; padding: 1px 6px; border-radius: 8px; color: var(--muted); border: 1px solid var(--border); }
.axis-cat.cat-FAITH { color: #b48ce6; border-color: rgba(180,140,230,.4); }
.axis-dir { font-size: 10px; color: var(--muted); margin-top: 4px; }
.axis-desc { margin: 6px 0 10px; font-size: 10px; color: var(--muted); line-height: 1.5; min-height: 30px; }
.scale-row { display: flex; gap: 4px; }
.scale-btn { flex: 1; padding: 6px 2px; border: 1px solid var(--border); border-radius: 6px; background: var(--panel2); color: var(--muted); font-size: 10px; cursor: pointer; }
.scale-btn:hover { color: var(--text); }
.scale-btn.active { border-color: var(--gold); color: var(--gold); background: rgba(216,180,90,.12); }
.axis-effect { margin-top: 8px; font-size: 10px; color: var(--green); min-height: 14px; }
.org-dialog-header { padding: 0 24px; }
.org-dialog-header .hub-dialog-header { min-height: 58px; }
.org-new-select { width: 160px; flex: 0 0 160px; }
.library-toolbar { display: flex; align-items: center; gap: 12px; padding: 8px 0 14px; }
.library-toolbar .muted { flex: 1; line-height: 1.5; }
.library-group { margin-bottom: 14px; }
.library-group .dg-head { display: flex; align-items: center; gap: 8px; }
.library-group .group-add { font-size: 11px; font-weight: 400; }
.library-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.library-row .el-input:first-child { flex: 0 0 130px; }
.library-row .el-input { flex: 1; }
.library-row .el-button { flex: 0 0 auto; }
.library-group-head { display: flex; align-items: center; gap: 8px; padding: 6px 8px; margin-bottom: 8px; border: 1px solid rgba(216,180,90,.25); border-radius: 8px; background: rgba(216,180,90,.05); }
.library-group-head .group-name-input { flex: 0 0 160px; }
.library-group-head .group-category-select { flex: 0 0 130px; }
.library-group-head .el-input { flex: 1; }
.library-group-head .el-button { flex: 0 0 auto; font-size: 11px; }
.option-row { padding-left: 12px; border-left: 1px dashed var(--border); }
.option-row .option-name-input.el-input { flex: 0 0 160px; }
.option-row .option-group-select { flex: 0 0 190px; }
.option-empty { padding-left: 12px; font-size: 11px; }
@media (max-width: 960px) {
  .faith-sidebar { width: 220px; }
  .form-grid, .axis-grid { grid-template-columns: 1fr; }
  .hub-layout { grid-template-columns: 1fr; }
  .hub-side { border-right: 0; border-bottom: 1px solid var(--border); padding-right: 0; padding-bottom: 10px; }
}
@media (max-width: 1240px) {
  .library-hub-dialog.el-dialog { width: calc(100vw - 48px) !important; }
}
</style>

<style>
/* 遮罩被 teleport 到 body，用全局样式让主页面透出，强化浮动感 */
.library-hub-overlay { background-color: rgba(6,8,18,.55) !important; backdrop-filter: blur(2px); }

/* 弹窗根元素：class 直接挂在 .el-dialog 上，必须用全局样式精确选择（scoped 后代选择器匹配不到自身）。
   固定高度 + flex 列布局，使 header 常驻、body 内部两栏各自滚动。 */
.library-hub-dialog.el-dialog {
  display: flex !important;
  flex-direction: column !important;
  height: min(82vh, 860px) !important;
  max-height: calc(100vh - 64px) !important;
  margin: auto !important;
  border: 1px solid rgba(216,180,90,.28) !important;
  border-radius: 14px !important;
  overflow: hidden !important;
  box-shadow: 0 24px 80px rgba(0,0,0,.55), 0 0 0 1px rgba(216,180,90,.08) !important;
}
/* body 定高，两栏在内部滚动；header/footer 不参与滚动 */
.library-hub-dialog.el-dialog .el-dialog__body { flex: 1 1 auto !important; min-height: 0 !important; overflow: hidden !important; }
.library-hub-dialog.el-dialog .el-dialog__header { flex: 0 0 auto !important; }

/* 派系组织库管理弹窗：同款浮动居中，header（标题+工具栏）固定，body 单栏滚动 */
.library-org-dialog.el-dialog {
  display: flex !important;
  flex-direction: column !important;
  height: min(82vh, 860px) !important;
  max-height: calc(100vh - 64px) !important;
  margin: auto !important;
  border: 1px solid rgba(216,180,90,.28) !important;
  border-radius: 14px !important;
  overflow: hidden !important;
  box-shadow: 0 24px 80px rgba(0,0,0,.55), 0 0 0 1px rgba(216,180,90,.08) !important;
}
.library-org-dialog.el-dialog .el-dialog__header { flex: 0 0 auto !important; padding: 0 !important; margin-right: 0 !important; }
.library-org-dialog.el-dialog .el-dialog__body { flex: 1 1 auto !important; min-height: 0 !important; overflow: auto !important; padding: 4px 24px 24px !important; }
@media (max-width: 1160px) {
  .library-org-dialog.el-dialog { width: calc(100vw - 48px) !important; }
}
</style>
