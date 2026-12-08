<template>
  <div class="app-shell character-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">✧</span>
        <div>
          <h1>角色</h1>
          <p>FANTASY CODEX · 角色志</p>
        </div>
      </div>
      <div class="topbar-meta">角色列表 · 传奇类型 · 职业 · 理念特技 · 身份 · 特质 · 野心 · 改动自动保存</div>
    </header>

    <div class="unit-tabs">
      <button :class="['unit-tab-btn', { active: activeTab === 'character' }]" @click="activeTab = 'character'">
        角色列表 <span class="tab-num">{{ rows.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'legend' }]" @click="activeTab = 'legend'">
        传奇类型 <span class="tab-num">{{ legends.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'career' }]" @click="activeTab = 'career'">
        职业 <span class="tab-num">{{ careers.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'perk' }]" @click="activeTab = 'perk'">
        理念特技 <span class="tab-num">{{ perks.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'identity' }]" @click="activeTab = 'identity'">
        身份 <span class="tab-num">{{ identities.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'trait' }]" @click="activeTab = 'trait'">
        特质 <span class="tab-num">{{ traits.length }}</span>
      </button>
      <button :class="['unit-tab-btn', { active: activeTab === 'ambition' }]" @click="activeTab = 'ambition'">
        野心 <span class="tab-num">{{ ambitions.length }}</span>
      </button>
      <span class="unit-tabs-meta">{{ rows.length }} 位角色 · {{ careers.length }} 个职业 · {{ legends.length }} 个传奇类型 · {{ perks.length }} 个理念特技</span>
    </div>

    <main v-if="activeTab === 'character'" class="unit-body character-body" v-loading="loading">
      <aside class="sidebar unit-sidebar">
        <div class="panel-head">
          <h2>角色列表</h2>
          <el-button type="primary" size="small" :icon="Plus" :loading="creator.creating.value"
                     @click="creator.create()">新建角色</el-button>
        </div>
        <div class="list-search">
          <el-input v-model="search" placeholder="搜索姓名、称号或职业" clearable size="small" :prefix-icon="Search" />
        </div>
        <div class="faction-list">
          <div v-for="row in filteredCharacters" :key="row.id" class="faction-item character-node"
               :class="{ active: form && Number(form.id) === Number(row.id) }" @click="selectRow(row)">
            <span class="rank-dot" :style="{ background: rankStyle(row.rank).color }"></span>
            <div class="character-node-body">
              <div class="item-title">
                {{ row.name }}
                <span class="rank-tag" :style="rankStyle(row.rank)">{{ rankName(row.rank) }}</span>
              </div>
              <div class="character-node-sub">
                {{ row.title || '无称号' }} · {{ cultureName(row.cultureId) }}<template v-if="row.faithId"> · {{ faithName(row.faithId) }}</template> · {{ careerName(row.careerId) }}
              </div>
            </div>
            <el-button class="item-delete" link type="danger" :icon="Delete" @click.stop="handleDelete(row)" />
          </div>
          <el-empty v-if="!filteredCharacters.length && !loading" :description="search ? '没有匹配的角色' : '暂无角色'" />
        </div>
      </aside>

      <section class="editor">
        <template v-if="form">
          <div class="editor-head">
            <div>
              <h2>编辑角色</h2>
              <p>ID #{{ form.id }} · 修改后自动保存</p>
            </div>
            <div class="head-actions">
              <el-button @click="reset">还原</el-button>
              <span class="autosave-state" :class="auto.status.value"><i></i>{{ autosaveText(auto.status.value) }}</span>
            </div>
          </div>

          <el-tabs v-model="activeSection" class="character-section-tabs">
            <el-tab-pane name="basic">
              <template #label>基础设定</template>
          <div class="section-card">
            <div class="section-title"><span class="section-icon">✧</span> 基本信息</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="姓名">
                  <el-input v-model="form.name" maxlength="60" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="称号">
                  <el-input v-model="form.title" maxlength="60" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="角色位阶">
                  <el-select v-model="form.rank" style="width:100%" @change="onRankChange">
                    <el-option v-for="rank in CHARACTER_RANKS" :key="rank.value" :label="rank.label" :value="rank.value">
                      <span>{{ rank.label }}</span>
                      <span class="rank-option-desc"> · {{ rank.description }}</span>
                    </el-option>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="性别">
                  <el-select v-model="form.gender" style="width:100%" @change="auto.commit()">
                    <el-option v-for="g in CHARACTER_GENDERS" :key="g.value" :label="g.label" :value="g.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="种族">
                  <el-select v-model="form.raceId" clearable filterable style="width:100%" placeholder="可留空" @change="auto.commit()">
                    <el-option v-for="race in races" :key="race.id" :label="race.name" :value="race.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="外貌">
                  <el-input v-model="form.appearance" type="textarea" :rows="2" resize="none" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="人物小传">
                  <el-input v-model="form.description" type="textarea" :rows="3" resize="none"
                            placeholder="记录角色的经历、声望与关键关系……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
            <div v-if="ideologyEnabled" class="basic-ideology">
              <div class="ideology-display-head">
                <span>五项社会理念由技能加点、价值观、种族特性、身份、特质、理念特技与野心共同决定</span>
                <div class="total-badge"><span>理念合计</span><strong>{{ previewIdeologyTotal }}</strong></div>
              </div>
              <div class="development-layout character-development-layout">
                <div class="radar-panel">
                  <svg class="radar-svg" viewBox="0 0 260 260" role="img" aria-label="角色五项社会理念五维图">
                    <g class="radar-grid">
                      <polygon v-for="(poly, index) in characterRadarGrid" :key="'grid-' + index" :points="poly" />
                      <line
                        v-for="axis in characterRadarAxes"
                        :key="'axis-' + axis.key"
                        :x1="radarCenter"
                        :y1="radarCenter"
                        :x2="axis.x"
                        :y2="axis.y"
                      />
                      <polygon class="radar-zero" :points="characterRadarZeroRing" />
                    </g>
                    <polygon class="radar-area" :points="characterRadarData.points" />
                    <circle
                      v-for="point in characterRadarData.items"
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
                      v-for="point in characterRadarData.items"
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
                <div class="ideology-grid ideology-readonly development-values character-ideology-values">
                  <div
                    v-for="item in ideologyFieldRows"
                    :key="item.key"
                    class="ideology-item"
                    :style="{ '--accent': item.color, '--glow': item.glow }"
                  >
                    <div class="ideology-head">
                      <span class="ideology-name">{{ item.label }}</span>
                      <strong class="effective-value">{{ item.value }}</strong>
                    </div>
                    <div class="readonly-track">
                      <div
                        v-for="source in item.sources"
                        :key="source.key"
                        class="readonly-segment"
                        :class="`readonly-${source.key}`"
                        :style="{ width: Math.min(100, Math.max(0, source.value) * 5) + '%' }"
                        :title="`${source.label} ${signed(source.value)}`"
                      ></div>
                    </div>
                    <div class="source-formula character-source-formula">
                      <span v-for="source in item.sources" :key="source.key" class="source-part" :class="`source-${source.key}`">
                        {{ source.short }} <b>{{ signed(source.value) }}</b>
                      </span>
                    </div>
                  </div>
                </div>
              </div>
              <div class="development-legend character-legend">
                <span v-for="source in CHARACTER_IDEOLOGY_SOURCES" :key="source.key">
                  <i class="legend-swatch" :class="`swatch-${source.key}`"></i>{{ source.label }}
                </span>
              </div>
              <div class="readonly-note">每项理念 = 职业技能 + 传奇技能 + 价值观 + 种族特性 + 身份 + 特质 + 理念特技 + 野心；进度条按来源分段，负值不计入条宽。</div>
            </div>
            <div v-else class="ideology-disabled-note">当前已关闭社会理念：个人理念、理念影响与理念限制均停用，历史数据保留。</div>
          </div>
            </el-tab-pane>

            <el-tab-pane name="profile">
              <template #label>归属与特质</template>
          <div class="section-card">
            <div class="section-title"><span class="section-icon">◈</span> 归属、身份与特质</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="所属文化">
                  <div class="ref-field" @click="openRefDialog('culture')">
                    <span v-if="form.cultureId" class="ref-chip"><i class="ref-chip-dot"></i>{{ cultureName(form.cultureId) }}</span>
                    <span v-else class="polity-field-placeholder">点击选择所属文化</span>
                    <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="信仰">
                  <div class="ref-field" @click="openRefDialog('faith')">
                    <span v-if="form.faithId" class="ref-chip"><i class="ref-chip-dot"></i>{{ faithName(form.faithId) }}</span>
                    <span v-else class="polity-field-placeholder">点击选择信仰（可留空）</span>
                    <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="所属阵营">
                  <div class="ref-field" @click="openRefDialog('faction')">
                    <template v-if="form.factionIdList.length">
                      <span v-for="id in form.factionIdList" :key="id" class="ref-chip"><i class="ref-chip-dot"></i>{{ factionName(id) }}</span>
                    </template>
                    <span v-else class="polity-field-placeholder">不属于任何阵营 · 点击选择</span>
                    <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="身份">
                  <div class="ref-field" @click="openRefDialog('identity')">
                    <template v-if="form.identityIdList.length">
                      <span v-for="id in form.identityIdList" :key="id" class="ref-chip"
                            :style="{ '--ref-chip-color': identityColor(id) }">
                        <i class="ref-chip-dot"></i>{{ identityName(id) }}
                      </span>
                    </template>
                    <span v-else class="polity-field-placeholder">点击选择身份（可多选）</span>
                    <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="特质">
                  <div class="ref-field" @click="openRefDialog('trait')">
                    <template v-if="form.traitIdList.length">
                      <span v-for="id in form.traitIdList" :key="id" class="ref-chip"
                            :style="{ '--ref-chip-color': traitColor(id) }">
                        <i class="ref-chip-dot"></i>{{ traitName(id) }}
                      </span>
                    </template>
                    <span v-else class="polity-field-placeholder">点击选择特质（可多选，互斥项不可同时选择）</span>
                    <el-icon class="polity-field-icon"><ArrowRight /></el-icon>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="价值观">
                  <div class="value-field">
                    <div class="value-field-summary">
                      <template v-if="valueSummary.length">
                        <span v-for="item in valueSummary" :key="item.axisId" class="value-chip">
                          <span class="value-chip-axis">{{ item.axisName }}</span>
                          <span class="value-chip-option">{{ item.optionName }}</span>
                        </span>
                      </template>
                      <span v-else class="muted">尚未选择，可从通用价值观、所属文化特色价值观与所属信仰特色价值观中挑选</span>
                    </div>
                    <el-button size="small" :loading="valueLoading" @click="openValueDialog">选择价值观</el-button>
                  </div>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="个人信条">
                  <el-input v-model="form.valueBeliefs" type="textarea" :rows="2" resize="none"
                            placeholder="用一句话记录角色自己认定的行事准则……" @blur="auto.commit()" />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">所属文化必选且唯一；信仰至多一个，可留空；阵营、身份与特质均可多选或留空，点击字段打开选择窗口。当前已选 {{ form.traitIdList.length }} 项特质，互斥项会自动禁用。</p>
          </div>
            </el-tab-pane>

            <el-tab-pane name="portrait">
              <template #label>角色形象</template>
              <div class="section-card">
                <div class="section-title">
                  <span class="section-icon">◉</span> 角色形象
                  <small>按种族模板选择头部与身体服饰，实时预览（不生成图片文件）</small>
                </div>
                <p v-if="!form.raceId" class="hint-text">请先在「基础设定」中选择种族，再为该角色搭配形象。</p>
                <div v-else-if="portraitLoading" class="hint-text">正在载入形象模板……</div>
                <p v-else-if="!portraitResolved?.templateId" class="hint-text">
                  该种族尚未绑定形象模板，请前往「种族设定 → 角色形象」绑定或新建模板。
                </p>
                <div v-else class="portrait-layout">
                  <div class="portrait-preview-col">
                    <PortraitPreview
                      :template="portraitResolved.template"
                      :parts="portraitResolved.parts || []"
                      :universal-parts="portraitResolved.universalParts || []"
                      :head-part-id="portraitSelection.headPartId"
                      :body-part-id="portraitSelection.bodyPartId"
                      :background-part-id="portraitSelection.backgroundPartId"
                      :accessory-part-ids="portraitSelection.accessoryPartIds"
                      :accessory-offsets="portraitSelection.accessoryOffsets"
                      :adjustable="true"
                      :active-accessory-id="portraitActiveAccessoryId"
                      @accessory-activate="portraitActiveAccessoryId = $event"
                      @accessory-offset-change="onAccessoryOffsetChange"
                      :height="360"
                    />
                    <p class="portrait-hint">
                      {{ portraitResolved.inherited ? '继承自主种族模板' : '种族绑定模板' }} ·
                      {{ portraitResolved.template?.canvasWidth }}×{{ portraitResolved.template?.canvasHeight }}
                      · 性别限制：{{ genderLimitLabel(portraitResolved.genderLimit) }}
                    </p>
                    <div v-if="portraitSelectedAccessories.length" class="portrait-drag-tools">
                      <div class="portrait-drag-chips">
                        <span class="portrait-drag-label">拖动配件</span>
                        <button
                          v-for="p in portraitSelectedAccessories"
                          :key="p.id"
                          :class="['portrait-drag-chip', { on: String(portraitActiveAccessoryId) === String(p.id) }]"
                          @click="portraitActiveAccessoryId = p.id"
                        >
                          {{ p.name }}
                        </button>
                      </div>
                      <div class="portrait-drag-help">
                        <span>
                          {{ portraitActiveAccessoryId ? '在画布上拖动该配件即可调整位置' : '先选择配件，再在画布上拖动' }}
                        </span>
                        <el-button
                          v-if="portraitActiveAccessoryId && hasAccessoryOffset(portraitActiveAccessoryId)"
                          link
                          type="primary"
                          @click="resetAccessoryOffset"
                        >
                          重置位置
                        </el-button>
                      </div>
                    </div>
                  </div>
                  <div class="portrait-picker-col">
                    <div v-for="group in portraitGroups" :key="group.value" class="portrait-group">
                      <h4>{{ group.label }} <small>（{{ group.parts.length }} 项可选）</small></h4>
                      <div class="portrait-option-grid">
                        <button
                          v-for="p in group.parts"
                          :key="p.id"
                          :class="['portrait-option', { on: String(portraitSelection[group.value === 'HEAD' ? 'headPartId' : 'bodyPartId']) === String(p.id) }]"
                          @click="choosePortraitPart(p)"
                        >
                          <img :src="p.imageUrl" :alt="p.name" />
                          <span>{{ p.name }}</span>
                          <small>{{ partGenderLabel(p.gender) }}</small>
                        </button>
                        <div v-if="!group.parts.length" class="hint-text">当前性别限制下暂无可选{{ group.label }}部件</div>
                      </div>
                    </div>
                    <div class="portrait-group">
                      <h4>背景 <small>（单选，可留空）</small></h4>
                      <div class="portrait-option-grid">
                        <button
                          :class="['portrait-option', { on: !portraitSelection.backgroundPartId }]"
                          @click="portraitSelection.backgroundPartId = null"
                        >
                          <span class="portrait-none">无</span><span>无背景</span>
                        </button>
                        <button
                          v-for="p in portraitUniversalGroups.BACKGROUND"
                          :key="p.id"
                          :class="['portrait-option', { on: String(portraitSelection.backgroundPartId) === String(p.id) }]"
                          @click="choosePortraitPart(p)"
                        >
                          <img :src="p.imageUrl" :alt="p.name" />
                          <span>{{ p.name }}</span>
                          <small>Z{{ p.zIndex ?? 0 }}</small>
                        </button>
                      </div>
                    </div>
                    <div class="portrait-group">
                      <h4>通用配件 <small>（多选，可留空）</small></h4>
                      <div class="portrait-option-grid">
                        <button
                          v-for="p in portraitUniversalGroups.ACCESSORY"
                          :key="p.id"
                          :class="['portrait-option', { on: isAccessoryOn(p) }]"
                          @click="choosePortraitPart(p)"
                        >
                          <img :src="p.imageUrl" :alt="p.name" />
                          <span>{{ p.name }}</span>
                          <small>Z{{ p.zIndex ?? 0 }}</small>
                        </button>
                        <div v-if="!portraitUniversalGroups.ACCESSORY.length" class="hint-text">暂无可用配件</div>
                      </div>
                    </div>
                    <div class="portrait-actions">
                      <el-button type="primary" :loading="portraitSaving" @click="savePortrait">保存形象</el-button>
                      <el-button @click="clearPortrait">清除选择</el-button>
                    </div>
                  </div>
                </div>
              </div>
            </el-tab-pane>

            <el-tab-pane name="skill">
              <template #label>技能构成</template>
          <div class="section-card">
            <div class="section-title"><span class="section-icon">⚔</span> 技能构成</div>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="职业（必选其一）">
                  <el-select v-model="form.careerId" filterable style="width:100%" @change="onCareerChange">
                    <el-option v-for="item in careers" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="传奇类型（传奇及以上）">
                  <el-select v-model="form.legendId" clearable filterable style="width:100%" :disabled="!canSelectLegend(form.rank)"
                             :placeholder="canSelectLegend(form.rank) ? '可选一个' : '当前位阶不可选择'" @change="onLegendChange">
                    <el-option v-for="item in legends" :key="item.id" :label="legendOptionLabel(item)" :value="item.id"
                               :disabled="!legendAllowed(item)" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="理念特技">
                  <UnitSkillField
                    v-model="form.perkIdList"
                    :skills="perkSkillItems"
                    :max-selected="perkSlotCount"
                    :disabled-ids="disabledPerkIds"
                    variant="card"
                    dialog-title="选择理念特技"
                    badge="理念"
                    placeholder="点击添加理念特技"
                    :hint="`当前位阶最多 ${perkSlotCount} 个槽位，已选 ${form.perkIdList.length} 个；不满足来源或理念限制的选项不可用。`"
                    @change="auto.commit()"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <p class="hint-text">
              {{ rankName(form.rank) }}位阶提供 {{ perkSlotCount }} 个理念特技槽位，已选 {{ form.perkIdList.length }} 个。
              不符合种族 / 职业 / 传奇 / 理念限制的选项会禁用。
            </p>

            <div class="tree-section">
              <div class="tree-head">
                <strong>职业技能树</strong>
                <IdeologySummary :values="previewIdeology" label="实时理念" />
              </div>
              <CharacterSkillGraph v-if="careerNodes.length" :nodes="careerNodes" :levels="form.careerSkillMap"
                                   mode="allocate" @level-change="changeSkill('career', $event)" />
              <el-empty v-else description="当前职业还没有技能节点" :image-size="50" />
            </div>

            <div v-if="form.legendId" class="tree-section">
              <div class="tree-head">
                <strong>传奇技能树 · {{ legendName(form.legendId) }}</strong>
                <span class="tree-hint">仅传奇及以上位阶可加点</span>
              </div>
              <CharacterSkillGraph v-if="legendNodes.length" :nodes="legendNodes" :levels="form.legendSkillMap"
                                   mode="allocate" @level-change="changeSkill('legend', $event)" />
              <el-empty v-else description="当前传奇类型还没有技能节点" :image-size="50" />
            </div>
          </div>
            </el-tab-pane>

            <el-tab-pane name="ambition">
              <template #label>野心与目标</template>
          <div class="section-card">
            <div class="section-title"><span class="section-icon">◎</span> 野心与目标</div>
            <el-row :gutter="20">
              <el-col :span="24">
                <el-form-item label="野心">
                  <el-select v-model="form.ambitionId" clearable filterable style="width:100%" @change="changeAmbition">
                    <el-option v-for="item in ambitions" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <div v-if="selectedAmbition" class="ambition-panel">
              <div class="ambition-badge">
                <div class="ambition-level-line">
                  <strong>{{ ambitionLevelName(ambitionLevel) }}</strong>
                  <span>野心等级 {{ ambitionLevel }} / 5</span>
                  <span>已完成小目标 {{ goalSummary.smallCount }} 次</span>
                </div>
                <div class="renown-bar">
                  <div class="renown-bar-head">
                    <span>声望经验</span>
                    <strong>{{ goalSummary.renown }} / {{ renownTarget }}</strong>
                    <span v-if="renownToNext !== null">距下一级 {{ renownToNext }}</span>
                    <span v-else>声望已满级</span>
                  </div>
                  <div class="renown-track">
                    <el-progress :percentage="renownProgressPercent" :stroke-width="10" :show-text="false"
                                 color="#d8b45a" />
                    <div class="renown-ticks">
                      <div v-for="tick in renownTicks" :key="tick.level" class="renown-tick"
                           :class="{ reached: ambitionLevel >= tick.level }"
                           :style="{ left: tick.percent + '%' }"
                           :title="`${tick.level} 级 ${tick.name}：${tick.threshold} 声望`">
                        <span class="tick-mark" />
                        <span class="tick-label">{{ tick.level }}级 · {{ tick.threshold }}</span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
              <div class="goal-grid">
                <div v-for="(goal, index) in smallGoals" :key="index" class="goal-card"
                     :class="{ done: smallGoalEntry(index).completed }">
                  <span class="goal-number">{{ index + 1 }}</span>
                  <div class="goal-info">
                    <strong>{{ goal.name || `小目标 ${index + 1}` }}<em class="goal-exp">+{{ goal.experience }}</em></strong>
                    <p class="goal-desc" :title="goal.description || '暂无说明'">{{ goal.description || '暂无说明' }}</p>
                  </div>
                  <el-checkbox :model-value="smallGoalEntry(index).completed"
                               @change="updateGoal('small', index, { completed: $event })">
                    已完成
                  </el-checkbox>
                  <div class="goal-edit-row">
                    <span>次数</span>
                    <el-input-number :model-value="smallGoalEntry(index).count" :min="1" :max="20"
                                     size="small" controls-position="right"
                                     :disabled="!smallGoalEntry(index).completed"
                                     @change="updateGoal('small', index, { count: Number($event) || 0 })" />
                  </div>
                  <div class="goal-edit-row">
                    <span>说明</span>
                    <el-input :model-value="smallGoalEntry(index).note" size="small"
                              :disabled="!smallGoalEntry(index).completed" placeholder="填写完成说明"
                              @change="updateGoal('small', index, { note: $event })" />
                  </div>
                </div>
                <div class="goal-card final" :class="{ done: finalGoalEntry().completed }">
                  <span class="goal-number">终</span>
                  <div class="goal-info">
                    <strong>{{ finalGoal.name || '终极目标' }}<em class="goal-exp">+{{ finalGoal.experience }}</em></strong>
                    <p class="goal-desc" :title="finalGoal.description || '暂无说明'">{{ finalGoal.description || '暂无说明' }}</p>
                  </div>
                  <el-checkbox :model-value="finalGoalEntry().completed"
                               @change="updateGoal('final', null, { completed: $event })">
                    已完成
                  </el-checkbox>
                  <div class="goal-edit-row">
                    <span>次数</span>
                    <el-input-number :model-value="finalGoalEntry().count" :min="1" :max="20"
                                     size="small" controls-position="right"
                                     :disabled="!finalGoalEntry().completed"
                                     @change="updateGoal('final', null, { count: Number($event) || 0 })" />
                  </div>
                  <div class="goal-edit-row">
                    <span>说明</span>
                    <el-input :model-value="finalGoalEntry().note" size="small"
                              :disabled="!finalGoalEntry().completed" placeholder="填写完成说明"
                              @change="updateGoal('final', null, { note: $event })" />
                  </div>
                </div>
              </div>
              <div class="ambition-effect">
                <IdeologySummary :values="levelEffectPreview" label="本级理念影响" />
                <span class="hint-text">勾选目标并填写次数与说明；每次完成按野心库中该目标的经验累计声望，达到 100 / 250 / 450 / 700 / 1000 声望获得 1~5 级，切换野心会清空原进度。</span>
              </div>
            </div>
            <el-empty v-else description="尚未设置野心" :image-size="45" />
          </div>
            </el-tab-pane>

            <el-tab-pane name="event">
              <template #label>事件</template>
          <div class="section-card character-event-card">
            <div class="character-event-head">
              <span class="character-event-title">{{ form?.name || '当前角色' }} 参与的历史事件</span>
              <el-button type="primary" size="small" :icon="Plus" :disabled="!form?.id"
                @click="openEventCreate">新增事件</el-button>
            </div>
            <div v-if="characterEvents.length" class="character-event-list">
              <div v-for="ev in characterEvents" :key="ev.id" class="character-event-row">
                <span class="event-dot" :style="{ background: ev.color || '#a78bfa' }" />
                <span class="event-row-name">{{ ev.name }}</span>
                <span class="event-row-year">{{ ev.absoluteYear != null ? absoluteYearLabel(ev.absoluteYear) : '未设时间' }}</span>
                <el-button link type="primary" size="small" :icon="Edit" @click="openEventEdit(ev)">编辑</el-button>
                <el-button link type="danger" size="small" :icon="Delete" @click="removeCharacterEvent(ev)" />
              </div>
            </div>
            <WarTimelineSection :key="eventTimelineKey" party-type="CHARACTER" :party-id="form?.id || null" embed hide-title />
          </div>
          <CharacterEventDialog v-model="eventCreateVisible" :character-id="form?.id || null"
            :character-name="form?.name || ''" :event="eventEditTarget" @saved="onEventSaved" />
            </el-tab-pane>
          </el-tabs>

        </template>
        <el-empty v-else description="从左侧选择角色，或点击「新建角色」" />
      </section>
    </main>

    <CharacterValuePickerDialog
      v-if="form"
      v-model:open="valueDialogOpen"
      :loading="valueLoading"
      :axes="valueAxes"
      :selections="form.valueSelectionMap"
      @save="onValuesSaved"
    />

    <CharacterReferencePickerDialog
      v-if="form && refDialogType"
      :open="!!refDialogType"
      :title="refDialogConfig.title"
      :items="refDialogConfig.items"
      :multiple="refDialogConfig.multiple"
      :clearable="refDialogConfig.clearable"
      :selected="refDialogConfig.selected"
      :hint="refDialogConfig.hint"
      @update:open="refDialogType = ''"
      @save="onRefPicked"
    />

    <CharacterLibraryView v-else-if="activeTab === 'legend'" type="legend" embedded />
    <CharacterLibraryView v-else-if="activeTab === 'career'" type="career" embedded />
    <CharacterLibraryView v-else-if="activeTab === 'perk'" type="perk" embedded />
    <CharacterLibraryView v-else-if="activeTab === 'identity'" type="identity" embedded />
    <CharacterLibraryView v-else-if="activeTab === 'trait'" type="trait" embedded />
    <CharacterLibraryView v-else-if="activeTab === 'ambition'" type="ambition" embedded />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight, Delete, Edit, Plus, Search } from '@element-plus/icons-vue'
import CharacterLibraryView from './CharacterLibraryView.vue'
import CharacterSkillGraph from '../components/CharacterSkillGraph.vue'
import CharacterValuePickerDialog from '../components/CharacterValuePickerDialog.vue'
import CharacterReferencePickerDialog from '../components/CharacterReferencePickerDialog.vue'
import UnitSkillField from '../components/UnitSkillField.vue'
import IdeologySummary from '../components/IdeologySummary.vue'
import WarTimelineSection from '../components/WarTimelineSection.vue'
import CharacterEventDialog from '../components/CharacterEventDialog.vue'
import { listEvents, deleteEvent } from '../api/event'
import { absoluteYearLabel } from '../utils/war'
import {
  listCharacters, createCharacter, updateCharacter, deleteCharacter,
  identityApi, traitApi, careerApi, legendApi, perkApi, ambitionApi,
  listCharacterSkillNodes, listCharacterValueAxes, saveCharacterValues
} from '../api/character'
import { listFactions } from '../api/faction'
import { listRaces } from '../api/race'
import { listCultures } from '../api/culture'
import { listFaiths } from '../api/faith'
import { createAutoSaver, createAutoCreator, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import { ideologyEnabled } from '../utils/globalConfig'
import { unitRankIndex, unitRankName, unitRankStyle } from '../utils/units'
import { IDEOLOGIES } from '../utils/ideologies'
import {
  AMBITION_RENOWN_THRESHOLDS, CHARACTER_IDEOLOGY_SOURCES, CHARACTER_RANKS,
  ambitionLevelFromProgress, ambitionLevelName, ambitionNextRenown, ambitionProgressSummary,
  canSelectLegend, computeCharacterIdeologyBreakdown, emptyGoalEntry,
  meetsMinIdeology, n, normalizeGoalProgress, parseFinalGoal, parseGoals, parseGoalProgress,
  parseIds, parseLevelEffects, parsePreLevelRequirements, parseSkillLevels, parseValueSelections,
  perkSlots, sourceRestrictionsMet, writeGoalProgress, writeIds, writeSkillLevels,
  writeValueSelections, TRAIT_KINDS
} from '../utils/characters'
import PortraitPreview from '../components/PortraitPreview.vue'
import { resolvePortrait, getCharacterPortrait, saveCharacterPortrait } from '../api/portrait'
import { CHARACTER_GENDERS, PART_TYPES, partGenderLabel, genderLimitLabel } from '../utils/portrait'
const activeTab = ref('character')
const activeSection = ref('basic')
const portraitResolved = ref(null)
const portraitSelection = ref({
  templateId: null, headPartId: null, bodyPartId: null,
  backgroundPartId: null, accessoryPartIds: [], accessoryOffsets: {}
})
const portraitLoading = ref(false)
const portraitSaving = ref(false)
const portraitActiveAccessoryId = ref(null)
const portraitGroups = computed(() => PART_TYPES.map((t) => ({
  ...t,
  parts: (portraitResolved.value?.parts || []).filter((p) => p.partType === t.value)
})))
const portraitUniversalGroups = computed(() => {
  const all = portraitResolved.value?.universalParts || []
  return {
    BACKGROUND: all.filter((p) => p.library === 'BACKGROUND'),
    ACCESSORY: all.filter((p) => p.library === 'ACCESSORY')
  }
})
const portraitSelectedAccessories = computed(() => {
  const selected = (portraitSelection.value.accessoryPartIds || []).map(String)
  return (portraitUniversalGroups.value.ACCESSORY || [])
    .filter((p) => selected.includes(String(p.id)))
})
const search = ref('')
const eventCreateVisible = ref(false)
const eventEditTarget = ref(null)
const eventTimelineKey = ref(0)
const characterEvents = ref([])
const loading = ref(false)
const rows = ref([])
const factions = ref([])
const races = ref([])
const cultures = ref([])
const faiths = ref([])
const identities = ref([])
const traits = ref([])
const careers = ref([])
const legends = ref([])
const perks = ref([])
const ambitions = ref([])
const careerNodes = ref([])
const legendNodes = ref([])
const valueAxes = ref([])
const valueDialogOpen = ref(false)
const valueLoading = ref(false)
const refDialogType = ref('')
const form = ref(null)

const autosaveText = (status) => AUTOSAVE_STATUS_TEXT[status] || ''
const rankStyle = (rank) => unitRankStyle(rank)
const rankName = (rank) => unitRankName(rank)
const canUseLegend = (rank) => canSelectLegend(rank)
const perkSlotCount = computed(() => form.value ? perkSlots(form.value.rank) : 0)
const perkSkillItems = computed(() => perks.value.map((item) => ({
  id: item.id,
  name: item.name,
  description: item.description || '',
  color: item.color || '#8b5cf6',
  sortOrder: item.sortOrder ?? 0
})))
const disabledPerkIds = computed(() =>
  perks.value.filter((item) => !perkAllowed(item)).map((item) => item.id))

const filteredCharacters = computed(() => {
  const q = search.value.trim().toLowerCase()
  const sorted = [...rows.value].sort((a, b) =>
    unitRankIndex(a.rank) - unitRankIndex(b.rank) || Number(a.id) - Number(b.id))
  if (!q) return sorted
  return sorted.filter((row) => [row.name, row.title, rankName(row.rank), cultureName(row.cultureId),
    faithName(row.faithId), careerName(row.careerId)]
    .some((value) => String(value || '').toLowerCase().includes(q)))
})

function cultureName(id) {
  return cultures.value.find((item) => Number(item.id) === Number(id))?.name || '未定文化'
}
function faithName(id) {
  return faiths.value.find((item) => Number(item.id) === Number(id))?.name || ''
}
function factionName(id) {
  return factions.value.find((item) => Number(item.id) === Number(id))?.name || ''
}
function identityName(id) {
  return identities.value.find((item) => Number(item.id) === Number(id))?.name || ''
}
function identityColor(id) {
  return identities.value.find((item) => Number(item.id) === Number(id))?.color || '#d8b45a'
}
function traitName(id) {
  return traitById(id)?.name || ''
}
function traitColor(id) {
  const trait = traitById(id)
  return trait?.color || TRAIT_KINDS.find((item) => item.value === trait?.kind)?.color || '#d8b45a'
}

/** 五个引用字段的弹窗选项：名称 + 副标题 + 说明 */
const refDialogConfig = computed(() => {
  if (refDialogType.value === 'culture') {
    return {
      title: '选择所属文化',
      multiple: false,
      clearable: false,
      selected: form.value?.cultureId,
      items: cultures.value.map((item) => ({
        id: item.id,
        name: item.name,
        subtitle: [item.parentName ? `亚文化 · 主文化 ${item.parentName}` : '主文化',
          item.communityScale, item.region].filter(Boolean).join(' · '),
        description: item.description || item.creed || ''
      }))
    }
  }
  if (refDialogType.value === 'faith') {
    return {
      title: '选择信仰',
      multiple: false,
      clearable: true,
      selected: form.value?.faithId,
      items: faiths.value.map((item) => ({
        id: item.id,
        name: item.name,
        subtitle: [faithTypeLabel(item.faithType), item.region].filter(Boolean).join(' · '),
        description: item.description || ''
      }))
    }
  }
  if (refDialogType.value === 'faction') {
    return {
      title: '选择所属阵营',
      multiple: true,
      clearable: true,
      selected: form.value?.factionIdList || [],
      items: factions.value.map((item) => ({
        id: item.id,
        name: item.name,
        subtitle: [item.organizationForm, item.powerSystem].filter(Boolean).join(' · '),
        description: item.description || ''
      }))
    }
  }
  if (refDialogType.value === 'identity') {
    return {
      title: '选择身份',
      multiple: true,
      clearable: true,
      hint: '身份可多选，也可留空。',
      selected: form.value?.identityIdList || [],
      items: identities.value.map((item) => ({
        id: item.id,
        name: item.name,
        subtitle: item.code || '',
        description: item.description || '',
        color: item.color || ''
      }))
    }
  }
  return {
    title: '选择特质',
    multiple: true,
    clearable: true,
    hint: '互斥特质不能同时选择，已选特质的互斥项会自动置灰。',
    selected: form.value?.traitIdList || [],
    items: traits.value.map((item) => ({
      id: item.id,
      name: item.name,
      subtitle: [TRAIT_KINDS.find((kind) => kind.value === item.kind)?.label, item.code]
        .filter(Boolean).join(' · '),
      description: item.description || '',
      color: item.color || TRAIT_KINDS.find((kind) => kind.value === item.kind)?.color || '',
      conflictIds: parseIds(item.conflictIds)
    }))
  }
})

function faithTypeLabel(code) {
  const names = {
    MONOTHEISM: '一神信仰', POLYTHEISM: '多神信仰', PANTHEISM: '泛神信仰',
    ATHEISM: '无神论', AGNOSTICISM: '不可知论', OTHER: '其他'
  }
  return names[code] || ''
}

function openRefDialog(type) {
  if (!form.value?.id) return
  refDialogType.value = type
}

function onRefPicked(value) {
  if (!form.value || !refDialogType.value) return
  if (refDialogType.value === 'culture') {
    form.value.cultureId = value || null
  } else if (refDialogType.value === 'faith') {
    form.value.faithId = value || null
  } else if (refDialogType.value === 'faction') {
    form.value.factionIdList = value || []
  } else if (refDialogType.value === 'identity') {
    form.value.identityIdList = value || []
  } else if (refDialogType.value === 'trait') {
    form.value.traitIdList = value || []
  }
  auto.commit()
  refDialogType.value = ''
}
function careerName(id) {
  return careers.value.find((item) => Number(item.id) === Number(id))?.name || '未定职业'
}
function legendName(id) {
  return legends.value.find((item) => Number(item.id) === Number(id))?.name || '未定传奇'
}
function traitById(id) {
  return traits.value.find((item) => Number(item.id) === Number(id))
}

function toForm(row) {
  return {
    id: row.id,
    code: row.code || '',
    name: row.name || '',
    title: row.title || '',
    rank: row.rank || 'CORE',
    gender: row.gender || 'UNDEFINED',
    raceId: row.raceId ?? null,
    cultureId: row.cultureId ?? null,
    faithId: row.faithId ?? null,
    appearance: row.appearance || '',
    valueSelectionMap: parseValueSelections(row.valueSelections),
    valueBeliefs: row.valueBeliefs || '',
    description: row.description || '',
    factionIdList: parseIds(row.factionIds),
    identityIdList: parseIds(row.identityIds),
    traitIdList: parseIds(row.traitIds),
    careerId: row.careerId ?? null,
    legendId: row.legendId ?? null,
    perkIdList: parseIds(row.perkIds),
    ambitionId: row.ambitionId ?? null,
    ambitionLevel: row.ambitionLevel ?? 1,
    goalProgress: parseGoalProgress(row.goalProgress),
    careerSkillMap: parseSkillLevels(row.careerSkills),
    legendSkillMap: parseSkillLevels(row.legendSkills),
    sortOrder: row.sortOrder ?? 0,
    ideology: row.ideology || null
  }
}

function buildPayload(value) {
  const goalState = normalizeGoalProgress(value.goalProgress, value.ambitionId, goalsOfAmbition(value.ambitionId).length)
  const summary = ambitionProgressSummary(goalState)
  return {
    id: value.id,
    code: value.code,
    name: value.name,
    title: value.title || null,
    rank: value.rank || 'CORE',
    gender: value.gender || 'UNDEFINED',
    raceId: value.raceId || null,
    cultureId: value.cultureId || null,
    faithId: value.faithId || null,
    appearance: value.appearance || null,
    valueSelections: writeValueSelections(value.valueSelectionMap),
    valueBeliefs: value.valueBeliefs || '',
    description: value.description || null,
    factionIds: writeIds(value.factionIdList),
    identityIds: writeIds(value.identityIdList),
    traitIds: writeIds(value.traitIdList),
    careerId: value.careerId || null,
    legendId: value.legendId || null,
    perkIds: writeIds(value.perkIdList),
    ambitionId: value.ambitionId || null,
    goalProgress: writeGoalProgress(goalState),
    smallGoalCompletions: summary.smallCount,
    finalGoalCompleted: summary.finalCompleted,
    careerSkills: writeSkillLevels(value.careerSkillMap),
    legendSkills: writeSkillLevels(value.legendSkillMap),
    sortOrder: value.sortOrder ?? 0
  }
}

const ideologyLibs = computed(() => ({
  races: races.value,
  identities: identities.value,
  traits: traits.value,
  perks: perks.value,
  ambitions: ambitions.value,
  careerNodes: careerNodes.value,
  legendNodes: legendNodes.value,
  valueAxes: valueAxes.value
}))
const ideologyBreakdown = computed(() => computeCharacterIdeologyBreakdown(form.value, ideologyLibs.value))
const previewIdeology = computed(() => ideologyBreakdown.value.total)
const previewIdeologyTotal = computed(() =>
  IDEOLOGIES.reduce((sum, item) => sum + n(previewIdeology.value[item.key]), 0))
const signed = (value) => {
  const num = Number(value) || 0
  return num > 0 ? `+${num}` : String(num)
}
const ideologyFieldRows = computed(() => IDEOLOGIES.map((item) => ({
  ...item,
  value: previewIdeology.value[item.key] || 0,
  sources: CHARACTER_IDEOLOGY_SOURCES.map((source) => ({
    ...source,
    value: ideologyBreakdown.value.sources[source.key]?.[item.key] || 0
  }))
})))

// 五维图：以 0 为虚线基准，按当前最强/最弱理念自适应刻度
const radarCenter = 130
const radarRadius = 84
const radarExtent = computed(() => {
  const values = IDEOLOGIES.map((item) => previewIdeology.value[item.key] || 0)
  return { min: Math.min(0, ...values), max: Math.max(10, ...values) }
})
function radarPoint(index, ratio) {
  const angle = -Math.PI / 2 + index * Math.PI * 2 / IDEOLOGIES.length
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
  return IDEOLOGIES.map((_, index) => {
    const point = radarPoint(index, ratio)
    return `${point.x.toFixed(2)},${point.y.toFixed(2)}`
  }).join(' ')
}
const characterRadarGrid = computed(() => [0.25, 0.5, 0.75, 1].map(radarPolygon))
const characterRadarZeroRing = computed(() => radarPolygon(radarRatio(0)))
const characterRadarAxes = computed(() => IDEOLOGIES.map((item, index) => ({ ...item, ...radarPoint(index, 1) })))
const characterRadarData = computed(() => {
  const items = IDEOLOGIES.map((item, index) => {
    const value = previewIdeology.value[item.key] || 0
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

/** 已选价值观摘要：轴名 + 档位名，供归属区展示 */
const valueSummary = computed(() => {
  const map = form.value?.valueSelectionMap || {}
  return Object.entries(map).map(([axisId, optionId]) => {
    const axis = valueAxes.value.find((item) => Number(item.id) === Number(axisId))
    const option = (axis?.options || []).find((item) => Number(item.id) === Number(optionId))
    return {
      axisId: Number(axisId),
      axisName: axis?.name || `轴 #${axisId}`,
      optionName: option?.name || `档位 #${optionId}`
    }
  })
})

const selectedAmbition = computed(() =>
  ambitions.value.find((item) => Number(item.id) === Number(form.value?.ambitionId)))
const smallGoals = computed(() => parseGoals(selectedAmbition.value?.smallGoals))
const finalGoal = computed(() => parseFinalGoal(selectedAmbition.value?.finalGoal))
const goalSummary = computed(() => ambitionProgressSummary(form.value?.goalProgress, selectedAmbition.value))
const ambitionLevel = computed(() => ambitionLevelFromProgress(form.value?.goalProgress, selectedAmbition.value))
const nextRenown = computed(() => ambitionNextRenown(ambitionLevel.value))
const renownToNext = computed(() => nextRenown.value == null
  ? null : Math.max(0, nextRenown.value - goalSummary.value.renown))
const maxRenown = AMBITION_RENOWN_THRESHOLDS[AMBITION_RENOWN_THRESHOLDS.length - 1]
const renownTarget = computed(() => maxRenown)
const renownProgressPercent = computed(() => Math.max(0, Math.min(100,
  Math.round((goalSummary.value.renown / maxRenown) * 100))))
const renownTicks = computed(() => AMBITION_RENOWN_THRESHOLDS.map((threshold, index) => ({
  level: index + 1,
  threshold,
  percent: Math.round((threshold / maxRenown) * 100),
  name: ambitionLevelName(index + 1)
})))
const levelEffectPreview = computed(() => ambitionLevel.value > 0
  ? (parseLevelEffects(selectedAmbition.value?.levelEffects)[ambitionLevel.value - 1] || {})
  : {})

function goalsOfAmbition(id) {
  return parseGoals(ambitions.value.find((item) => Number(item.id) === Number(id))?.smallGoals)
}

function ensureGoalProgress() {
  if (!form.value) return null
  const progress = normalizeGoalProgress(form.value.goalProgress, form.value.ambitionId, smallGoals.value.length)
  form.value.goalProgress = progress
  return progress
}

function smallGoalEntry(index) {
  const entry = form.value?.goalProgress?.small?.[String(index)]
  return entry && typeof entry === 'object' ? { ...emptyGoalEntry(), ...entry } : emptyGoalEntry()
}

function finalGoalEntry() {
  const entry = form.value?.goalProgress?.final
  return entry && typeof entry === 'object' ? { ...emptyGoalEntry(), ...entry } : emptyGoalEntry()
}

function updateGoal(type, index, patch) {
  const progress = ensureGoalProgress()
  if (!progress) return
  if (patch.completed === false) patch = { ...patch, count: 0, note: '' }
  if (type === 'small') {
    const key = String(index)
    progress.small[key] = { ...smallGoalEntry(index), ...patch }
  } else {
    progress.final = { ...finalGoalEntry(), ...patch }
  }
  form.value.goalProgress = { ...progress }
  auto.commit()
}

function changeAmbition() {
  if (!form.value) return
  form.value.goalProgress = normalizeGoalProgress({}, form.value.ambitionId, smallGoals.value.length)
  auto.commit()
}

watch(() => form.value?.ambitionId, () => {
  if (form.value) ensureGoalProgress()
})

function legendAllowed(row) {
  if (!form.value) return true
  return sourceRestrictionsMet(row, form.value, previewIdeology.value)
}
function perkAllowed(row) {
  if (!form.value) return true
  return sourceRestrictionsMet(row, form.value, previewIdeology.value)
}
function legendOptionLabel(row) {
  return legendAllowed(row) ? row.name : `${row.name}（不满足限制）`
}

const auto = createAutoSaver({
  label: '角色',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先创建角色'
    if (!value.name || !value.name.trim()) return '角色姓名不能为空'
    if (!value.cultureId) return '请选择所属文化'
    if (!value.careerId) return '请选择一个职业'
    if (value.legendId && !canSelectLegend(value.rank)) return '只有传奇及以上位阶才能选择传奇类型'
    if ((value.perkIdList || []).length > perkSlots(value.rank)) {
      return `当前位阶最多可配置 ${perkSlots(value.rank)} 个理念特技`
    }
    return true
  },
  build: (value) => buildPayload(value),
  save: (payload) => updateCharacter(payload.id, payload),
  onSaved: async (saved) => {
    await refreshCharacters()
    selectById(saved.id)
  },
  restore: (snapshot) => { if (form.value?.id) form.value = { ...snapshot } }
})

const creator = createAutoCreator({
  label: '角色',
  create: async () => {
    if (!careers.value.length) throw new Error('请先在「职业」标签页创建一个职业')
    if (!cultures.value.length) throw new Error('请先创建一个文化，角色必须选择所属文化')
    return createCharacter({
      name: '未命名角色',
      title: '',
      rank: 'CORE',
      gender: 'UNDEFINED',
      cultureId: cultures.value[0].id,
      careerId: careers.value[0].id,
      factionIds: '[]',
      identityIds: '[]',
      traitIds: '[]',
      perkIds: '[]',
      valueSelections: '{}',
      careerSkills: '{}',
      legendSkills: '{}',
      goalProgress: '{}'
    })
  },
  onCreated: async (created) => {
    await refreshCharacters()
    selectById(created.id)
  }
})

function selectRow(row) {
  form.value = toForm(row)
  auto.reset()
  loadValueAxes()
}

/* ===== 角色事件管理 ===== */
async function loadCharacterEvents() {
  if (!form.value?.id) { characterEvents.value = []; return }
  try {
    const all = await listEvents()
    characterEvents.value = (all || [])
      .filter(ev => (ev.parties || []).some(p => p.partyType === 'CHARACTER' && Number(p.partyId) === Number(form.value.id)))
      .sort((a, b) => (a.absoluteYear ?? Number.MAX_SAFE_INTEGER) - (b.absoluteYear ?? Number.MAX_SAFE_INTEGER))
  } catch { characterEvents.value = [] }
}
function openEventCreate() { eventEditTarget.value = null; eventCreateVisible.value = true }
function openEventEdit(ev) { eventEditTarget.value = ev; eventCreateVisible.value = true }
function onEventSaved() { eventTimelineKey.value++; loadCharacterEvents() }
async function removeCharacterEvent(ev) {
  try { await ElMessageBox.confirm(`确定删除事件「${ev.name}」吗？`, '删除确认', { type: 'warning' }) } catch { return }
  try {
    await deleteEvent(ev.id)
    ElMessage.success('事件已删除')
    onEventSaved()
  } catch (error) { ElMessage.error(`删除失败：${error.message || error}`) }
}
/* ===== 角色形象：按种族绑定模板解析 + 实时预览 ===== */
function parseAccessoryOffsets (raw) {
  if (!raw) return {}
  if (typeof raw === 'object') return raw
  try { return JSON.parse(raw) || {} } catch (e) { return {} }
}

async function loadPortrait () {
  const id = form.value?.id
  if (!id || !form.value.raceId) {
    portraitResolved.value = null
    portraitSelection.value = { templateId: null, headPartId: null, bodyPartId: null, backgroundPartId: null, accessoryPartIds: [], accessoryOffsets: {} }
    portraitActiveAccessoryId.value = null
    return
  }
  portraitLoading.value = true
  try {
    const [resolved, saved] = await Promise.all([
      resolvePortrait(form.value.raceId, form.value.gender),
      getCharacterPortrait(id)
    ])
    portraitResolved.value = resolved
    let savedAccessories = []
    if (saved?.accessoryPartIds) {
      try { savedAccessories = JSON.parse(saved.accessoryPartIds) || [] } catch (e) { savedAccessories = [] }
    }
    const savedOffsets = parseAccessoryOffsets(saved?.accessoryOffsets)
    portraitSelection.value = {
      templateId: resolved.templateId || saved?.templateId || null,
      headPartId: saved?.headPartId ?? null,
      bodyPartId: saved?.bodyPartId ?? null,
      backgroundPartId: saved?.backgroundPartId ?? null,
      accessoryPartIds: savedAccessories,
      accessoryOffsets: savedOffsets
    }
    portraitActiveAccessoryId.value = savedAccessories.length ? savedAccessories[0] : null
  } catch (error) {
    portraitResolved.value = null
    portraitActiveAccessoryId.value = null
    ElMessage.error(`形象模板加载失败：${error.message || error}`)
  } finally {
    portraitLoading.value = false
  }
}

function choosePortraitPart (part) {
  if (part.partType === 'HEAD') portraitSelection.value.headPartId = part.id
  else if (part.partType === 'BODY') portraitSelection.value.bodyPartId = part.id
  else if (part.library === 'BACKGROUND') {
    portraitSelection.value.backgroundPartId = String(portraitSelection.value.backgroundPartId) === String(part.id) ? null : part.id
  } else if (part.library === 'ACCESSORY') {
    const ids = portraitSelection.value.accessoryPartIds.map(String)
    const key = String(part.id)
    const removing = ids.includes(key)
    portraitSelection.value.accessoryPartIds = removing
      ? ids.filter((x) => x !== key) : [...ids, key]
    if (removing) {
      const offsets = { ...portraitSelection.value.accessoryOffsets }
      delete offsets[key]
      portraitSelection.value.accessoryOffsets = offsets
      if (String(portraitActiveAccessoryId.value) === key) {
        portraitActiveAccessoryId.value = portraitSelection.value.accessoryPartIds[0] || null
      }
    } else {
      portraitActiveAccessoryId.value = part.id
    }
  }
}

function isAccessoryOn (part) {
  return (portraitSelection.value.accessoryPartIds || []).map(String).includes(String(part.id))
}

function clearPortrait () {
  portraitSelection.value.headPartId = null
  portraitSelection.value.bodyPartId = null
  portraitSelection.value.backgroundPartId = null
  portraitSelection.value.accessoryPartIds = []
  portraitSelection.value.accessoryOffsets = {}
  portraitActiveAccessoryId.value = null
}

function hasAccessoryOffset (partId) {
  const value = portraitSelection.value.accessoryOffsets?.[String(partId)]
  return !!value && (Number(value.offsetX) !== 0 || Number(value.offsetY) !== 0)
}

function onAccessoryOffsetChange ({ id, offsetX, offsetY }) {
  if (id == null) return
  const key = String(id)
  const offsets = { ...portraitSelection.value.accessoryOffsets }
  if (Number(offsetX) === 0 && Number(offsetY) === 0) delete offsets[key]
  else offsets[key] = { offsetX: Number(offsetX), offsetY: Number(offsetY) }
  portraitSelection.value.accessoryOffsets = offsets
  portraitActiveAccessoryId.value = id
}

function resetAccessoryOffset () {
  if (portraitActiveAccessoryId.value == null) return
  const offsets = { ...portraitSelection.value.accessoryOffsets }
  delete offsets[String(portraitActiveAccessoryId.value)]
  portraitSelection.value.accessoryOffsets = offsets
}

async function savePortrait () {
  if (!form.value?.id || !portraitSelection.value.templateId) {
    ElMessage.warning('当前角色没有可用的形象模板')
    return
  }
  portraitSaving.value = true
  try {
    const saved = await saveCharacterPortrait(form.value.id, {
      templateId: portraitSelection.value.templateId,
      headPartId: portraitSelection.value.headPartId,
      bodyPartId: portraitSelection.value.bodyPartId,
      backgroundPartId: portraitSelection.value.backgroundPartId,
      accessoryPartIds: portraitSelection.value.accessoryPartIds,
      accessoryOffsets: portraitSelection.value.accessoryOffsets
    })
    let savedAccessories = []
    if (saved.accessoryPartIds) {
      try { savedAccessories = JSON.parse(saved.accessoryPartIds) || [] } catch (e) { savedAccessories = [] }
    }
    portraitSelection.value = {
      templateId: saved.templateId,
      headPartId: saved.headPartId,
      bodyPartId: saved.bodyPartId,
      backgroundPartId: saved.backgroundPartId,
      accessoryPartIds: savedAccessories,
      accessoryOffsets: parseAccessoryOffsets(saved.accessoryOffsets)
    }
    if (!savedAccessories.map(String).includes(String(portraitActiveAccessoryId.value))) {
      portraitActiveAccessoryId.value = savedAccessories[0] || null
    }
    ElMessage.success('形象已保存')
  } catch (error) {
    ElMessage.error(`保存失败：${error.message || error}`)
  } finally {
    portraitSaving.value = false
  }
}

watch(() => [form.value?.id, form.value?.raceId, form.value?.gender], loadPortrait, { immediate: true })

watch(() => [form.value?.id, activeSection.value], ([id, section]) => {
  if (section === 'event' && id) loadCharacterEvents()
}, { immediate: true })

function selectById(id) {
  const found = rows.value.find((row) => Number(row.id) === Number(id))
  if (found) selectRow(found)
}

/** 载入角色可用价值观轴：通用轴 + 所属文化特有轴 + 所属信仰特有轴 */
async function loadValueAxes() {
  if (!form.value?.id) {
    valueAxes.value = []
    return
  }
  valueLoading.value = true
  try {
    valueAxes.value = await listCharacterValueAxes(form.value.id)
  } catch (e) {
    valueAxes.value = []
  } finally {
    valueLoading.value = false
  }
}

function openValueDialog() {
  if (!form.value?.id) return
  valueDialogOpen.value = true
  loadValueAxes()
}

async function onValuesSaved({ selections }) {
  if (!form.value?.id) return
  try {
    const saved = await saveCharacterValues(form.value.id, { selections })
    await refreshCharacters()
    selectById(saved.id)
    ElMessage.success('价值观已保存')
  } catch (e) {
    ElMessage.error('保存价值观失败：' + e.message)
  }
}

function reset() {
  if (form.value?.id) selectById(form.value.id)
}

function onRankChange() {
  if (!form.value) return
  if (!canSelectLegend(form.value.rank)) form.value.legendId = null
  const slots = perkSlots(form.value.rank)
  if (form.value.perkIdList.length > slots) form.value.perkIdList = form.value.perkIdList.slice(0, slots)
  auto.commit()
}

function onCareerChange() {
  if (!form.value) return
  form.value.careerSkillMap = {}
  auto.commit()
}

function onLegendChange() {
  if (!form.value) return
  form.value.legendSkillMap = {}
  auto.commit()
}

/** 取消某技能时，同步移除所有依赖它的后代技能加点 */
function descendantSkillIds(nodes, rootId) {
  const result = new Set()
  let changed = true
  while (changed) {
    changed = false
    nodes.forEach((item) => {
      if (result.has(Number(item.id))) return
      const preIds = parseIds(item.preIds).map(Number)
      if (preIds.includes(Number(rootId)) || preIds.some((id) => result.has(id))) {
        result.add(Number(item.id))
        changed = true
      }
    })
  }
  return result
}

function changeSkill(kind, { id, delta }) {
  if (!form.value) return
  const isCareer = kind === 'career'
  const nodes = isCareer ? careerNodes.value : legendNodes.value
  const node = nodes.find((item) => Number(item.id) === Number(id))
  if (!node) return
  const key = isCareer ? 'careerSkillMap' : 'legendSkillMap'
  const map = { ...(form.value[key] || {}) }
  const current = Number(map[id] || map[String(id)] || 0)
  const next = current + Number(delta)
  if (next < 0 || next > (node.maxLevel ?? 1)) return
  if (delta > 0) {
    const requirements = parsePreLevelRequirements(node.preLevelRequirements)
    const unmet = parseIds(node.preIds).find((preId) => {
      const required = requirements[Number(preId)] || 1
      return Number(map[preId] || map[String(preId)] || 0) < required
    })
    if (unmet != null) {
      const pre = nodes.find((item) => Number(item.id) === Number(unmet))
      const required = requirements[Number(unmet)] || 1
      ElMessage.warning(`需要前置技能「${pre?.name || `#${unmet}`}」达到 Lv${required}`)
      return
    }
  }
  if (next === 0) {
    const removed = new Set([Number(id), ...descendantSkillIds(nodes, id)])
    removed.forEach((skillId) => {
      delete map[skillId]
      delete map[String(skillId)]
    })
  } else {
    map[id] = next
  }
  form.value[key] = map
  auto.commit()
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${row.name}」吗？该操作不可撤销。`, '删除角色', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteCharacter(row.id)
  ElMessage.success('角色已删除')
  if (form.value && Number(form.value.id) === Number(row.id)) form.value = null
  await refreshCharacters()
}

async function loadCareerNodes() {
  if (!form.value?.careerId) { careerNodes.value = []; return }
  careerNodes.value = await listCharacterSkillNodes('CAREER', form.value.careerId)
}

async function loadLegendNodes() {
  if (!form.value?.legendId) { legendNodes.value = []; return }
  legendNodes.value = await listCharacterSkillNodes('LEGEND', form.value.legendId)
}

async function refreshCharacters() {
  rows.value = await listCharacters()
}

async function refreshAll() {
  loading.value = true
  try {
    const [characterRows, factionRows, raceRows, cultureRows, faithRows, identityRows, traitRows, careerRows,
      legendRows, perkRows, ambitionRows] = await Promise.all([
      listCharacters(), listFactions().catch(() => []), listRaces().catch(() => []),
      listCultures().catch(() => []), listFaiths().catch(() => []),
      identityApi.list().catch(() => []), traitApi.list().catch(() => []),
      careerApi.list().catch(() => []), legendApi.list().catch(() => []),
      perkApi.list().catch(() => []), ambitionApi.list().catch(() => [])
    ])
    rows.value = characterRows
    factions.value = factionRows
    races.value = raceRows
    cultures.value = cultureRows
    faiths.value = faithRows
    identities.value = identityRows
    traits.value = traitRows
    careers.value = careerRows
    legends.value = legendRows
    perks.value = perkRows
    ambitions.value = ambitionRows
    if (rows.value.length) selectRow(rows.value[0])
    else form.value = null
    await Promise.all([loadCareerNodes(), loadLegendNodes()])
  } catch (e) {
    ElMessage.error(`加载角色模块失败：${e.message}`)
  } finally {
    loading.value = false
  }
}

watch(() => form.value?.careerId, () => { loadCareerNodes() })
watch(() => form.value?.legendId, () => { loadLegendNodes() })
watch(activeTab, (tab) => { if (tab === 'character') refreshAll() })
onMounted(refreshAll)
</script>

<style scoped>
/* 归属字段：参考训练操典的单位标签字段 */
.ref-field {
  width: 100%;
  min-height: 40px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  padding: 5px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: rgba(13, 15, 28, 0.6);
  cursor: pointer;
  transition: 0.15s;
}

.ref-field:hover {
  border-color: var(--gold);
  background: rgba(216, 180, 90, 0.06);
}

.ref-field .polity-field-placeholder {
  margin-right: auto;
}

.ref-field .polity-field-icon {
  margin-left: auto;
}

.ref-chip {
  --ref-chip-color: var(--gold);
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  line-height: 18px;
  border: 1px solid var(--ref-chip-color);
  color: var(--ref-chip-color);
  background: rgba(255, 255, 255, 0.05);
}

.ref-chip-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--ref-chip-color);
  box-shadow: 0 0 6px var(--ref-chip-color);
}

/* 价值观字段：摘要 + 弹窗入口 */
.value-field {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.value-field-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  flex: 1;
  min-width: 0;
}

.value-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 8px;
  border: 1px solid rgba(216, 180, 90, 0.4);
  border-radius: 10px;
  background: rgba(216, 180, 90, 0.08);
  font-size: 11px;
}

.value-chip-axis {
  color: var(--muted);
}

.value-chip-option {
  color: var(--gold);
}

/* 与「单位与装备」页一致的标签栏样式 */
.character-shell { min-height: 0; }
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

.character-body {
  flex: 1; min-width: 0; min-height: 0; display: flex; gap: 20px;
  padding: 18px 28px 26px;
}
.character-body .unit-sidebar {
  width: 290px; border: 1px solid var(--border); border-radius: 12px;
  overflow: hidden; background: rgba(22, 26, 46, .7);
}
.character-body .faction-list { padding: 6px 8px; }
.character-body .editor { flex: 1; min-width: 0; padding: 0 4px; }
/* 编辑区标签栏：与阵营编辑页一致 */
.character-section-tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.character-section-tabs :deep(.el-tabs__nav-wrap::after) { background: var(--border); }
.character-section-tabs :deep(.el-tabs__item) { font-size: 13px; }
.character-section-tabs :deep(.el-tabs__content) { min-height: 0; }
.character-body .panel-head { padding: 14px 14px 10px; }
.character-body .list-search { padding: 10px 10px 6px; }
.character-node { display: flex; align-items: center; gap: 8px; padding: 8px 10px; margin-bottom: 4px; border-radius: 8px; }
.character-node-body { flex: 1; min-width: 0; }
.character-node-sub { font-size: 10px; color: var(--muted); margin-top: 2px; }
.rank-dot { flex-shrink: 0; width: 10px; height: 10px; border-radius: 50%; box-shadow: 0 0 6px currentColor; }
.rank-tag {
  font-size: 10px; line-height: 1.3; white-space: nowrap; padding: 1px 6px;
  border-radius: 8px; border: 1px solid currentColor;
}
.rank-option-desc { font-size: 11px; color: var(--muted); }
.hint-text { font-size: 11px; line-height: 1.5; color: var(--muted); margin: 8px 0 0; }
.basic-ideology {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--border);
}
.ideology-display-head { display: flex; align-items: center; gap: 12px; font-size: 11px; color: var(--muted); }
.ideology-display-head .total-badge { margin-left: auto; }
.character-development-layout { margin-top: 6px; }
.character-ideology-values .ideology-item { padding: 9px 10px; }
.character-ideology-values .readonly-segment { height: 100%; }
.character-ideology-values .readonly-career { background: rgba(154, 163, 199, 0.75); }
.character-ideology-values .readonly-legend { background: var(--gold); opacity: 0.85; }
.character-ideology-values .readonly-value { background: #8bb9ff; }
.character-ideology-values .readonly-raceTrait { background: #2dd4bf; opacity: 0.85; }
.character-ideology-values .readonly-identity { background: #f472b6; opacity: 0.85; }
.character-ideology-values .readonly-trait { background: #4ade80; opacity: 0.85; }
.character-ideology-values .readonly-perk { background: #c4b5fd; opacity: 0.85; }
.character-ideology-values .readonly-ambition { background: #fb923c; opacity: 0.85; }
.character-source-formula { margin-top: 6px; font-size: 10px; gap: 2px 5px; }
.character-source-formula .source-career b { color: var(--text); }
.character-source-formula .source-legend b { color: var(--gold); }
.character-source-formula .source-value b { color: #8bb9ff; }
.character-source-formula .source-raceTrait b { color: #2dd4bf; }
.character-source-formula .source-identity b { color: #f472b6; }
.character-source-formula .source-trait b { color: #4ade80; }
.character-source-formula .source-perk b { color: #c4b5fd; }
.character-source-formula .source-ambition b { color: #fb923c; }
.character-legend { margin-top: 10px; }
.character-legend .swatch-career { background: rgba(154, 163, 199, 0.75); }
.character-legend .swatch-legend { background: var(--gold); }
.character-legend .swatch-value { background: #8bb9ff; }
.character-legend .swatch-raceTrait { background: #2dd4bf; }
.character-legend .swatch-identity { background: #f472b6; }
.character-legend .swatch-trait { background: #4ade80; }
.character-legend .swatch-perk { background: #c4b5fd; }
.character-legend .swatch-ambition { background: #fb923c; }
.tree-section { margin-top: 18px; }
.tree-head { display: flex; align-items: center; gap: 14px; margin-bottom: 8px; }
.tree-hint { font-size: 11px; color: var(--muted); }
.ambition-panel {
  margin-top: 14px; padding: 12px; border: 1px solid var(--border);
  border-radius: 10px; background: rgba(18, 22, 42, .65);
}
.ambition-badge { display: flex; flex-direction: column; gap: 8px; margin-bottom: 10px; }
.ambition-level-line { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.ambition-badge strong { color: #d8b45a; font-size: 14px; }
.ambition-badge span { color: var(--muted); font-size: 11px; }
.renown-bar {
  padding: 6px 8px; border: 1px solid var(--border); border-radius: 8px;
  background: rgba(255,255,255,.02);
}
.renown-bar-head { display: flex; align-items: center; gap: 10px; margin-bottom: 5px; }
.renown-bar-head strong { font-size: 12px; }
.renown-bar-head span:last-child { margin-left: auto; }
.renown-bar :deep(.el-progress-bar__outer) { background: rgba(255,255,255,.08); }
.renown-track { position: relative; padding-bottom: 18px; }
.renown-ticks { position: absolute; left: 0; right: 0; top: 0; height: 100%; pointer-events: none; }
.renown-tick { position: absolute; top: 0; transform: translateX(-50%); text-align: center; }
.renown-tick:last-child { transform: translateX(-100%); }
.tick-mark { display: block; width: 2px; height: 12px; margin: 0 auto; border-radius: 1px; background: var(--muted); }
.tick-label { display: block; margin-top: 2px; font-size: 9px; color: var(--muted); white-space: nowrap; }
.renown-tick.reached .tick-mark, .renown-tick.reached .tick-label { color: #d8b45a; background-color: #d8b45a; }
.renown-tick.reached .tick-label { background: none; }
.goal-grid { display: flex; flex-direction: column; gap: 6px; }
.goal-card {
  display: grid;
  grid-template-columns: 24px minmax(160px, 1.6fr) 72px 130px minmax(160px, 1fr);
  align-items: center; gap: 8px; padding: 6px 10px;
  border: 1px solid var(--border); border-radius: 8px; background: rgba(255,255,255,.02);
}
.goal-card.done { border-color: rgba(34, 197, 94, .65); background: rgba(34, 197, 94, .08); }
.goal-card.final { border-style: dashed; }
.goal-number {
  width: 20px; height: 20px; border-radius: 50%;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 10px; color: var(--muted); border: 1px solid var(--border);
}
.goal-info { min-width: 0; }
.goal-info strong {
  display: block; font-size: 12px;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.goal-exp {
  margin-left: 6px; padding: 0 5px; border-radius: 8px;
  font-size: 10px; font-style: normal; color: #d8b45a;
  background: rgba(216, 180, 90, .12);
}
.goal-desc {
  margin: 2px 0 0; font-size: 10px; line-height: 1.4; color: var(--muted);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.goal-card .el-checkbox { margin-right: 0; }
.goal-edit-row { display: flex; align-items: center; gap: 6px; min-width: 0; }
.goal-edit-row > span { flex-shrink: 0; width: 30px; font-size: 10px; color: var(--muted); }
.goal-edit-row .el-input-number { width: 92px; }
.goal-edit-row .el-input { flex: 1; min-width: 0; }
.ambition-effect { display: flex; align-items: center; gap: 14px; margin-top: 12px; flex-wrap: wrap; }
.ambition-effect .hint-text { margin: 0; }
.character-event-card :deep(.war-timeline-section) { padding: 0; }
.character-event-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.character-event-title { color: var(--muted); font-size: 12px; }
.character-event-list { display: flex; flex-direction: column; gap: 6px; margin-bottom: 14px; }
.character-event-row {
  display: flex; align-items: center; gap: 10px; padding: 7px 10px;
  border: 1px solid var(--border); border-radius: 8px; background: var(--panel);
}
.character-event-row .event-dot { width: 9px; height: 9px; border-radius: 50%; flex-shrink: 0; }
.event-row-name { flex: 1; min-width: 0; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.event-row-year { color: var(--muted); font-size: 11px; }
.portrait-layout { display: grid; grid-template-columns: 380px minmax(0, 1fr); gap: 20px; }
.portrait-preview-col { min-width: 0; }
.portrait-hint { margin-top: 8px; text-align: center; font-size: 12px; color: var(--muted-foreground); }
.portrait-drag-tools {
  margin-top: 10px; padding: 10px 12px; border: 1px solid var(--border); border-radius: 10px;
  background: rgba(22, 26, 46, .6);
}
.portrait-drag-chips { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.portrait-drag-label { font-size: 12px; color: var(--muted-foreground); }
.portrait-drag-chip {
  padding: 4px 10px; border: 1px solid var(--border); border-radius: 999px;
  background: var(--card); color: var(--foreground); font-size: 12px; cursor: pointer;
}
.portrait-drag-chip.on { border-color: var(--gold); background: rgba(216, 180, 90, .12); color: var(--gold); }
.portrait-drag-help {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  margin-top: 8px; font-size: 11px; color: var(--muted-foreground);
}
.portrait-picker-col { display: flex; flex-direction: column; gap: 16px; min-width: 0; }
.portrait-group h4 { margin: 0 0 8px; font-size: 13px; font-weight: 500; }
.portrait-group h4 small { color: var(--muted-foreground); font-weight: 400; }
.portrait-option-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(96px, 1fr)); gap: 10px; }
.portrait-option {
  display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 8px;
  border: 1px solid var(--border); border-radius: 8px; background: var(--card);
  color: var(--foreground); cursor: pointer; font-size: 12px;
}
.portrait-option.on { border-color: var(--status-info); background: var(--status-info-surface); }
.portrait-option img { width: 72px; height: 72px; object-fit: contain; }
.portrait-option small { color: var(--muted-foreground); font-size: 11px; }
.portrait-none { width: 72px; height: 72px; display: flex; align-items: center; justify-content: center; border: 1px dashed var(--border); border-radius: 8px; color: var(--muted-foreground); }
.portrait-actions { display: flex; gap: 10px; }
.ideology-disabled-note { margin-top: 12px; padding: 12px 14px; border-radius: var(--border-radius-md); background: var(--status-warning-surface); color: var(--status-warning); font-size: 12px; }
@media (max-width: 1100px) {
  .character-body { padding: 14px 16px 20px; gap: 12px; }
  .character-body .unit-sidebar { width: 250px; }
  .portrait-layout { grid-template-columns: 1fr; }
}
</style>
