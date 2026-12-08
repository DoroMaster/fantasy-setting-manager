<template>
  <div class="app-shell alliance-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">✧</span>
        <div>
          <h1>阵营联盟</h1>
          <p>FANTASY CODEX · 多阵营组织</p>
        </div>
      </div>
      <div class="topbar-meta">
        原则决定成员理念加成 · 团结度决定等级与原则槽位
      </div>
    </header>

    <div class="alliance-tabs">
      <button :class="['alliance-tab', { active: activeTab === 'alliance' }]" @click="activeTab = 'alliance'">
        联盟管理
      </button>
      <button :class="['alliance-tab', { active: activeTab === 'purpose' }]" @click="activeTab = 'purpose'">
        联盟目的库
      </button>
      <button :class="['alliance-tab', { active: activeTab === 'cohesion' }]" @click="activeTab = 'cohesion'">
        团结度管理
      </button>
      <button :class="['alliance-tab', { active: activeTab === 'ideology' }]" @click="activeTab = 'ideology'">
        联盟原则库
      </button>
      <button :class="['alliance-tab', { active: activeTab === 'war' }]" @click="activeTab = 'war'">
        事件
      </button>
      <button :class="['alliance-tab', { active: activeTab === 'reference' }]" @click="activeTab = 'reference'">
        条目说明
      </button>
      <span class="tab-meta">
        {{ alliances.length }} 个联盟 · {{ purposes.length }} 项目的 · {{ ideologies.length }} 项原则
      </span>
    </div>

    <main class="alliance-body">
      <!-- ==================== 联盟管理 ==================== -->
      <template v-if="activeTab === 'alliance'">
        <aside class="sidebar alliance-sidebar">
          <div class="panel-head">
            <h2>联盟</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="allianceCreator.creating.value"
              @click="allianceCreator.create()">新建</el-button>
          </div>
          <div class="list-search">
            <el-input v-model="allianceSearch" placeholder="搜索联盟名称" clearable size="small" :prefix-icon="Search" />
          </div>
          <div class="faction-list alliance-list" v-loading="loading">
            <div v-for="row in filteredAlliances" :key="row.id" class="faction-item alliance-list-item"
              :class="{ active: form && form.id === row.id }" @click="selectAlliance(row)">
              <span class="alliance-dot" :style="{ background: row.color || '#d8b45a' }"></span>
              <div class="item-main">
                <div class="item-title">{{ row.name }}</div>
                <div class="item-desc">{{ row.description || '暂无描述' }}</div>
                <div class="item-meta alliance-meta">
                  <span class="level-badge">Lv.{{ row.level }}</span>
                  <span class="meta-pair">
                    <span class="meta-label">团结</span><strong>{{ row.cohesion }}/100</strong>
                  </span>
                  <span class="meta-pair">
                    <span class="meta-label">成员</span><strong>{{ (row.memberFactionIds || []).length }}</strong>
                  </span>
                </div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete"
                @click.stop="handleDeleteAlliance(row)" />
            </div>
            <el-empty v-if="!filteredAlliances.length && !loading" description="尚无联盟" />
          </div>
        </aside>

        <section class="editor alliance-editor">
          <template v-if="form">
            <div class="editor-head">
              <div>
                <h2>编辑联盟</h2>
                <p>ID #{{ form.id }} · 基础设定修改后自动保存</p>
              </div>
              <div class="head-actions">
                <span class="autosave-state" :class="allianceAutoStatus"><i></i>{{ allianceStatusText }}</span>
              </div>
            </div>

            <!-- 基础设定 -->
            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基础设定</div>
              <el-row :gutter="16">
                <el-col :span="6">
                  <el-form-item label="联盟名称">
                    <el-input v-model="form.name" maxlength="80" @blur="allianceAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="代号">
                    <el-input v-model="form.code" maxlength="40" @blur="allianceAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="发起阵营">
                    <el-select v-model="form.founderFactionId" filterable style="width: 100%"
                      @change="allianceAuto.commit()">
                      <el-option v-for="item in founderOptions" :key="item.id" :label="item.name" :value="item.id" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="展示色">
                    <el-color-picker v-model="form.color" @change="allianceAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="联盟目的">
                    <div class="purpose-card-grid">
                      <button
                        v-for="item in purposes"
                        :key="item.code"
                        type="button"
                        class="purpose-card"
                        :class="{ selected: isPurposeSelected(item.code) }"
                        :style="{ '--purpose-color': purposeColor(item.code) }"
                        @click="togglePurpose(item.code)"
                      >
                        <span class="purpose-card-mark">{{ purposeMark(item.code) }}</span>
                        <span class="purpose-card-body">
                          <span class="purpose-card-name">{{ item.name }}</span>
                          <span class="purpose-card-desc">{{ item.description }}</span>
                          <span class="purpose-card-foot">
                            <template v-if="purposeLevelEffects(item, form.level || 1).length">
                              <span v-for="effect in purposeLevelEffects(item, form.level || 1)" :key="effect.key">
                                {{ effect.label }} {{ formatSigned(effect.value) }}
                              </span>
                            </template>
                            <span v-else>当前等级无加成</span>
                          </span>
                        </span>
                        <span class="purpose-card-check">{{ isPurposeSelected(item.code) ? '✓' : '+' }}</span>
                      </button>
                    </div>
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明">
                    <el-input v-model="form.description" type="textarea" :rows="2" resize="none"
                      placeholder="解释这个联盟的性质与内容" @blur="allianceAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
              <div class="purpose-selection-hint">已选 {{ (form.purposeCodes || []).length }} 项目的 · 点击卡牌切换，修改后自动保存</div>
            </div>

            <!-- 成员 -->
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">✥</span> 联盟成员
                <small>同一阵营不能加入拥有重复目的的联盟</small>
              </div>
              <div class="join-row">
                <el-select v-model="joinFactionId" filterable clearable placeholder="选择可加入的阵营"
                  style="width: 280px">
                  <el-option v-for="item in availableFactions" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
                <el-button type="primary" size="small" :disabled="!joinFactionId" @click="handleAddMember">加入联盟</el-button>
                <span class="join-hint">发起阵营自动成为成员，且不可退出</span>
              </div>
              <div class="member-grid">
                <div v-for="member in form.members || []" :key="member.factionId" class="member-chip member-with-date"
                  :class="{ founder: member.founder }">
                  <div class="member-chip-head">
                    <span class="member-name">{{ member.factionName }}</span>
                    <span v-if="member.founder" class="founder-tag">发起</span>
                    <el-button v-else link type="danger" size="small" @click="handleRemoveMember(member)">退出</el-button>
                  </div>
                  <div class="member-join-date">
                    <span class="join-date-label">加入时间</span>
                    <el-select :model-value="member.joinCalendarId" size="small" clearable placeholder="历法"
                      style="width: 118px" @update:model-value="(v) => onMemberJoinDateChange(member, 'calendarId', v)">
                      <el-option v-for="c in memberCalendarOptions" :key="c.id" :label="c.name" :value="c.id" />
                    </el-select>
                    <el-input-number :model-value="member.joinCalendarYear" :controls="false" size="small" placeholder="年份"
                      style="width: 92px" @update:model-value="(v) => onMemberJoinDateChange(member, 'year', v)" />
                    <span class="join-date-hint">留空表示未设定</span>
                  </div>
                </div>
                <el-empty v-if="!(form.members || []).length" description="暂无成员" :image-size="50" />
              </div>
            </div>

            <!-- 团结度 -->
            <div class="section-card cohesion-card">
              <div class="section-title">
                <span class="section-icon">◎</span> 团结度
                <small>每项以首个目的修正为增长基准，按目的数量衰减；后续目的不抬高单项，自定义增减最后叠加；分数不设上限，进度条按 100 分封顶显示</small>
                <el-button class="cohesion-recalc" size="small" :loading="recalculating"
                  @click="handleRecalculate">重算团结度</el-button>
              </div>
              <div class="cohesion-summary">
                <div class="cohesion-level">
                  <span class="level-number">{{ form.level || 1 }}</span>
                  <span class="level-caption">联盟等级</span>
                </div>
                <div class="cohesion-value">
                  <strong>{{ form.cohesion ?? 0 }}</strong><span>/100</span>
                  <el-progress :percentage="Math.min(100, Math.max(0, form.cohesion || 0))"
                    :show-text="false" :stroke-width="8"
                    :color="cohesionColor" />
                </div>
                <div class="cohesion-slots">
                  <span>原则槽位</span>
                  <strong>{{ ideologyCapacity }}/4</strong>
                  <small>2 级起每级 1 个</small>
                </div>
              </div>
              <div v-if="form?.cohesionGrowth" class="growth-summary">
                <span>采用目的 <strong>{{ form.cohesionGrowth.purposeCount }}</strong></span>
                <span>增长基准 <strong>{{ form.cohesionGrowth.primaryPurposeName || '无' }}</strong></span>
                <span v-if="form.cohesionGrowth.purposeCount > 1">
                  增长衰减 ×{{ form.cohesionGrowth.attenuation }}%（每多 1 目的 -10%，最低 60%）
                </span>
                <span>后续目的只展示百分比，不抬高任何单项条目</span>
              </div>
              <div class="cohesion-rows">
                <div v-for="row in cohesionRows" :key="row.code" class="cohesion-row">
                  <span class="cohesion-label">{{ row.name }}</span>
                  <el-progress :percentage="Math.min(100, Math.max(0, row.value))" :show-text="false"
                    :stroke-width="6" :color="cohesionColor" />
                  <span class="cohesion-num">{{ formatSigned(row.value) }}</span>
                  <span class="cohesion-desc">{{ row.description }}</span>
                  <div class="cohesion-process">
                    <span class="process-part">基础 {{ row.base }}</span>
                    <span v-if="row.modifiers.length" class="process-part process-modifiers">
                      <template v-for="(modifier, index) in row.modifiers" :key="modifier.purposeCode">
                        <span class="process-modifier">{{ modifier.purposeName }} {{ formatPercent(modifier.percent) }}</span>
                        <span v-if="index < row.modifiers.length - 1" class="process-plus">+</span>
                      </template>
                    </span>
                    <span v-else class="process-part muted">无目的修正</span>
                    <span class="process-part">合计 {{ formatPercent(row.percent) }}</span>
                    <span v-if="row.primaryPurposeCode" class="process-part primary">
                      基准 {{ row.primaryPurposeName }} {{ formatPercent(row.primaryPercent) }}
                    </span>
                    <span v-if="row.attenuation < 100" class="process-part attenuation">
                      {{ row.purposeCount }} 目的 · 增长 ×{{ row.attenuation }}%
                    </span>
                    <span class="process-part">有效 {{ formatPercent(row.effectivePercent) }}（{{ formatSigned(row.delta) }}）</span>
                    <span class="process-part result">
                      调整后 {{ row.adjusted }}<span v-if="row.clamped" class="process-clamp"> · 已截断至 0</span>
                    </span>
                  </div>
                </div>
              </div>
              <div class="bonus-row">
                <span class="bonus-label">成员理念加成</span>
                <span v-for="item in bonusRows" :key="item.key" class="bonus-chip"
                  :style="{ color: item.color, borderColor: item.color }">
                  {{ item.label }} +{{ item.value }}
                </span>
              </div>

              <div class="sub-head">自定义团结度条目</div>
              <div class="factor-create">
                <el-input v-model="factorDraft.name" placeholder="条目名称" style="width: 180px" />
                <el-input v-model="factorDraft.description" placeholder="说明" style="width: 240px" />
                <el-input-number v-model="factorDraft.value" :min="-50" :max="50" controls-position="right" />
                <el-button type="primary" size="small" :disabled="!factorDraft.name" @click="handleAddFactor">添加</el-button>
              </div>
              <div class="factor-list">
                <div v-for="row in form.cohesionFactors || []" :key="row.id" class="factor-row">
                  <el-input v-model="row.name" size="small" style="width: 160px" @blur="handleUpdateFactor(row)" />
                  <el-input v-model="row.description" size="small" style="width: 250px" @blur="handleUpdateFactor(row)" />
                  <el-input-number v-model="row.value" :min="-50" :max="50" size="small" controls-position="right"
                    @change="handleUpdateFactor(row)" />
                  <el-button link type="danger" size="small" @click="handleDeleteFactor(row)">删除</el-button>
                </div>
                <div v-if="!(form.cohesionFactors || []).length" class="empty-hint">尚未添加自定义条目</div>
              </div>
            </div>

            <!-- 联盟原则 -->
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">✦</span> 联盟原则
                <small>成员可获得的利益；每项原则 5 级，暂为文字效果</small>
                <span class="autosave-state selection-autosave" :class="selectionAutoStatus"><i></i>{{ selectionStatusText }}</span>
              </div>
              <AllianceIdeologyField
                v-model="selectionDraft"
                :ideologies="ideologies"
                :max-selected="ideologyCapacity"
                :allowed-purpose-codes="form?.purposeCodes || []"
                :purposes="purposes"
                placeholder="点击添加联盟原则"
                hint="成员可获得的利益；每项原则 5 级，等级越高效果越强。仅显示当前联盟目的可用的原则，选择或调整等级后自动保存。"
                @change="selectionAuto.commit()"
              />
            </div>

            <!-- 联盟价值观 -->
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">⚖</span> 联盟价值观
                <small>通用价值观轴 + 联盟目的特有价值观轴；默认选中中立，一条轴选一档，选择后自动保存</small>
                <span class="autosave-state" :class="valueAutoStatus"><i></i>{{ valueStatusText }}</span>
              </div>
              <div v-if="valueAxes.length" class="alliance-value-grid">
                <article v-for="axis in valueAxes" :key="axis.id" class="alliance-value-card"
                  :class="{ chosen: !!valueDraft[axis.id] }">
                  <div class="av-head">
                    <strong>{{ axis.name }}</strong>
                    <span class="av-tag" :class="{ specific: axis.category !== 'COMMON' }">
                      {{ CATEGORY_LABELS[axis.category] || '通用' }}
                    </span>
                    <span v-if="axis.purposeId" class="av-purpose">{{ purposeNameById(axis.purposeId) }}</span>
                  </div>
                  <p class="av-desc">{{ axis.description || '暂无轴说明' }}</p>
                  <div class="av-direction"><span>{{ axis.leftName }}</span><span>↔</span><span>{{ axis.rightName }}</span></div>
                  <div class="av-options">
                    <button v-for="option in axis.options || []" :key="option.id" type="button"
                      class="av-option" :class="[valueLevelClass(option.code), { active: valueDraft[axis.id] === option.id }]"
                      :title="option.description || '暂无说明'" @click="selectValueOption(axis.id, option.id)">
                      <span>{{ option.name }}</span>
                      <small>{{ scaleLevel(option.code).label }}</small>
                    </button>
                  </div>
                </article>
              </div>
              <el-empty v-else description="当前联盟暂无可用价值观轴" />
            </div>

            <!-- 联盟规则 -->
            <div class="section-card">
              <div class="section-title"><span class="section-icon">▤</span> 联盟规则 <small>纯文字条目</small></div>
              <div class="rule-create">
                <el-input v-model="ruleDraft" placeholder="新增一条联盟规则" @keyup.enter="handleAddRule" />
                <el-button type="primary" size="small" :disabled="!ruleDraft.trim()" @click="handleAddRule">添加</el-button>
              </div>
              <div class="rule-list">
                <div v-for="row in form.rules || []" :key="row.id" class="rule-row">
                  <span class="rule-index">{{ row.sortOrder || 1 }}</span>
                  <el-input v-model="row.content" size="small" @blur="handleUpdateRule(row)" />
                  <el-button link type="danger" size="small" @click="handleDeleteRule(row)">删除</el-button>
                </div>
                <div v-if="!(form.rules || []).length" class="empty-hint">尚未设置联盟规则</div>
              </div>
            </div>
          </template>
          <el-empty v-else description="请新建联盟" />
        </section>
      </template>

      <!-- ==================== 联盟目的库 ==================== -->
      <template v-else-if="activeTab === 'purpose'">
        <aside class="sidebar alliance-sidebar">
          <div class="panel-head">
            <h2>联盟目的库</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="purposeCreator.creating.value"
              @click="purposeCreator.create()">新建</el-button>
          </div>
          <div class="faction-list alliance-list">
            <div v-for="row in purposes" :key="row.id" class="faction-item alliance-list-item"
              :class="{ active: purposeForm && purposeForm.id === row.id }" @click="selectPurpose(row)">
              <div class="item-main">
                <div class="item-title">{{ row.name }}</div>
                <div class="item-desc">{{ row.description || '暂无描述' }}</div>
                <div class="item-meta">
                  <span class="restriction-tag unlimited">{{ row.code }}</span>
                </div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete"
                @click.stop="handleDeletePurpose(row)" />
            </div>
          </div>
        </aside>
        <section class="editor alliance-editor">
          <template v-if="purposeForm">
            <div class="editor-head">
              <div>
                <h2>编辑联盟目的</h2>
                <p>ID #{{ purposeForm.id }} · 目的按联盟等级配置成员获得的五项社会理念加成</p>
              </div>
              <span class="autosave-state" :class="purposeAutoStatus"><i></i>{{ purposeStatusText }}</span>
            </div>
            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="目的名称">
                    <el-input v-model="purposeForm.name" maxlength="50" @blur="purposeAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="代号">
                    <el-input v-model="purposeForm.code" maxlength="40" @blur="purposeAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="展示顺序">
                    <el-input-number v-model="purposeForm.sortOrder" :min="0" :max="999"
                      controls-position="right" @change="purposeAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明">
                    <el-input v-model="purposeForm.description" type="textarea" :rows="2" resize="none"
                      placeholder="解释这项目的的含义与内容" @blur="purposeAuto.commit()" />
                  </el-form-item>
                </el-col>
              </el-row>
              <div class="purpose-selection-hint">
                修改代号会同步更新所有联盟与原则限制中的引用；已被联盟使用的目的不能删除。
              </div>
            </div>
            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">◉</span> 团结度百分比修正
                <small>七项非自定义条目；每项以首个目的修正为增长基准，按目的数量衰减</small>
                <span class="autosave-state modifier-autosave" :class="modifierAutoStatus"><i></i>{{ modifierStatusText }}</span>
              </div>
              <div class="modifier-list">
                <div v-for="item in cohesionItems" :key="item.code" class="modifier-row">
                  <span class="modifier-name">{{ item.name }}</span>
                  <el-input-number v-model="modifierDraft[item.code]" :min="-50" :max="50" :step="5"
                    controls-position="right" size="small" @change="modifierAuto.commit()" />
                  <span class="modifier-unit">%</span>
                  <span class="modifier-desc">{{ item.description }}</span>
                </div>
              </div>
              <div class="purpose-selection-hint">
                单项范围 -50~50；修改后自动保存，并立即重算采用该目的的联盟团结度与等级。0 表示不影响。
              </div>
            </div>
            <div v-if="ideologyEnabled" class="section-card">
              <div class="section-title">
                <span class="section-icon">✧</span> 等级社会理念加成
                <small>联盟达到对应团结度等级时，成员从该目的获得的五项理念</small>
                <span class="autosave-state level-effect-autosave" :class="levelEffectAutoStatus">
                  <i></i>{{ levelEffectStatusText }}
                </span>
              </div>
              <div class="level-effect-table">
                <div class="level-effect-head">
                  <span>联盟等级</span>
                  <span v-for="item in IDEOLOGIES" :key="item.key"
                    :style="{ color: item.color, textShadow: item.glow }">{{ item.label }}</span>
                </div>
                <div v-for="row in levelEffectDraft" :key="row.level" class="level-effect-row">
                  <span class="level-effect-level">Lv.{{ row.level }}</span>
                  <el-input-number v-for="item in IDEOLOGIES" :key="item.key" v-model="row[item.key]"
                    :class="{ 'level-effect-zero': !row[item.key] }"
                    :min="-50" :max="50" :step="1" controls-position="right" size="small"
                    @change="levelEffectAuto.commit()" />
                </div>
              </div>
              <div class="purpose-selection-hint">
                单项范围 -50~50；修改后自动保存。联盟实际加成按当前等级取对应一行，同一联盟的多个目的逐项累加。
              </div>
            </div>
            <div class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 用途说明</div>
              <div class="reference-note">
                {{ ideologyEnabled ? '目的决定成员获得的理念加成：联盟按当前团结度等级读取每项目的在该等级配置的五项社会理念，并逐目的累加。' : '当前已关闭社会理念：等级理念加成不再生效，数据保留。' }}
                目的还可对七项非自定义团结度条目设置百分比修正；同一联盟采用多个目的时，每项只取首个目的在该条目的修正作为增长基准，
                正向修正按目的数量衰减（2 目的 ×90%、3 目的 ×80%、4 目的 ×70%、5 目的及以上 ×60%），
                后续目的只展示百分比、不抬高该项，负向修正不衰减；最后用「基础分 ×（1 + 有效百分比）」得到该条目得分。
              </div>
            </div>
          </template>
          <el-empty v-else description="请新建联盟目的" />
        </section>
      </template>

      <!-- ==================== 团结度管理 ==================== -->
      <template v-else-if="activeTab === 'cohesion'">
        <aside class="sidebar cohesion-sidebar">
          <div class="panel-head">
            <h2>团结度条目</h2>
          </div>
          <div class="faction-list">
            <div v-for="item in cohesionItems" :key="item.code" class="faction-item cohesion-item"
              :class="{ active: cohesionRuleDraft && cohesionRuleDraft.id === item.id }"
              @click="selectCohesionItem(item)">
              <div class="item-main">
                <div class="item-title">{{ item.name }}</div>
                <div class="item-desc">{{ item.description }}</div>
                <div class="item-meta">
                  <span class="meta-pair">
                    <span class="meta-label">基础</span><strong>{{ item.baseValue ?? 0 }}</strong>
                  </span>
                </div>
              </div>
            </div>
          </div>
        </aside>

        <section class="editor cohesion-editor" v-loading="loading">
          <template v-if="cohesionRuleDraft">
            <div class="editor-head">
              <div>
                <h2>{{ cohesionRuleDraft.name }} · 计算规则</h2>
                <p>{{ cohesionRuleDraft.description }}</p>
              </div>
              <span class="autosave-state" :class="cohesionRuleAutoStatus">
                <i></i>{{ cohesionRuleStatusText }}
              </span>
            </div>

            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">◎</span> 基础值
                <small>该条目特有规则的计算起点，修改后自动保存并重算全部联盟</small>
              </div>
              <div class="cohesion-rule-row">
                <span class="rule-label">基础值</span>
                <el-input-number v-model="cohesionRuleDraft.baseValue" :min="0" :step="1"
                  controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                <span class="rule-hint">0~100</span>
              </div>
            </div>

            <div class="section-card">
              <div class="section-title">
                <span class="section-icon">⚙</span> 特有计算规则
                <small>按条目类型显示对应设置，修改后自动保存</small>
              </div>

              <template v-if="cohesionRuleDraft.code === 'CULTURE'">
                <div class="cohesion-rule-row">
                  <span class="rule-label">每多一种文化减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.extraCulturePenalty" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">基础值点数</span>
                </div>
                <div class="cohesion-rule-row">
                  <span class="rule-label">亚文化减少比例</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.subcultureFactorPercent" :min="0" :max="200"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">%</span>
                </div>
                <div class="rule-note">亚文化按「每多一种文化减少 × 该比例」计入；100% 表示与主文化同等减少。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'FAITH'">
                <div class="cohesion-rule-row">
                  <span class="rule-label">每多一种派系减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.extraSectPenalty" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">基础值点数</span>
                </div>
                <div class="cohesion-rule-row">
                  <span class="rule-label">宣布异端额外减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.heresyPenalty" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">每对异端关系</span>
                </div>
                <div class="rule-note">异端关系来自信仰派系关系中的「异端」态度，按成员间成对关系累计。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'RACE'">
                <div class="cohesion-rule-row">
                  <span class="rule-label">每多一个种族减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.extraRacePenalty" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">基础值点数</span>
                </div>
                <div class="cohesion-rule-row">
                  <span class="rule-label">亚种减少比例</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.subraceFactorPercent" :min="0" :max="200"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">%</span>
                </div>
                <div class="rule-note">亚种按「每多一个种族减少 × 该比例」计入；100% 表示与主种族同等减少。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'IDEOLOGY' && ideologyEnabled">
                <div class="cohesion-rule-row">
                  <span class="rule-label">相同最高理念增加</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.sameTopIdeologyBonus" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">每对阵营</span>
                </div>
                <div class="cohesion-rule-row">
                  <span class="rule-label">相对最高理念减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.differentTopIdeologyPenalty" :min="0" :max="100"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">每对阵营</span>
                </div>
                <div class="rule-note">最高社会理念相同的一对增加，最高理念不同的一对减少；无明确最高理念的一对不参与计算。</div>
              </template>
              <template v-else-if="cohesionRuleDraft.code === 'IDEOLOGY'">
                <div class="rule-note">当前已关闭社会理念：该团结度条目已停用，其余六项按 7/6 权重归一；配置保留，重新开启后自动恢复。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'DIPLOMACY'">
                <div v-for="attitude in diplomacyAttitudes" :key="attitude.code" class="cohesion-rule-row">
                  <span class="rule-label" :style="{ color: attitude.color || undefined }">
                    {{ attitude.name }}（{{ attitude.code }}）
                  </span>
                  <el-input-number v-model="cohesionRuleDraft.rule.attitudeImpacts[attitude.code]" :min="-50" :max="50"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">基础值点数</span>
                </div>
                <div class="rule-note">按成员之间每种有向外交态度的影响取平均，未建立关系按「漠不关心」计 0。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'SCALE'">
                <div v-for="era in eraOptions" :key="era.code" class="cohesion-rule-row">
                  <span class="rule-label">{{ era.name }}（{{ era.range }}）</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.eraPenalties[era.code]" :min="-50" :max="50"
                    controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">基础值点数</span>
                </div>
                <div class="rule-note">除首个成员外，每多一个成员按其当前时代增减对应基础值；负数表示增加。</div>
              </template>

              <template v-else-if="cohesionRuleDraft.code === 'VALUE'">
                <div v-for="deviation in [1, 2, 3, 4]" :key="deviation" class="cohesion-rule-row">
                  <span class="rule-label">偏离 {{ deviation }} 档减少</span>
                  <el-input-number v-model="cohesionRuleDraft.rule.valueDeviationPenalties[deviation]" :min="0"
                    :max="100" controls-position="right" size="small" @change="cohesionRuleAuto.commit()" />
                  <span class="rule-hint">每成员每轴</span>
                </div>
                <div class="rule-note">
                  逐成员、逐价值观轴比较阵营所选尺度与联盟尺度，按五档顺序计算档位差；偏离 1~4 档分别扣分后全部累加，完全一致不扣分。
                </div>
              </template>
            </div>
          </template>
          <el-empty v-else description="暂无团结度条目" />
        </section>
      </template>

      <!-- ==================== 联盟原则库 ==================== -->
      <template v-else-if="activeTab === 'ideology'">
        <aside class="sidebar alliance-sidebar">
          <div class="panel-head">
            <h2>联盟原则库</h2>
            <el-button type="primary" size="small" :icon="Plus" :loading="ideologyCreator.creating.value"
              @click="ideologyCreator.create()">新建</el-button>
          </div>
          <div class="faction-list alliance-list">
            <div v-for="row in ideologies" :key="row.id" class="faction-item alliance-list-item"
              :class="{ active: ideologyForm && ideologyForm.id === row.id }" @click="selectIdeology(row)">
              <div class="item-main">
                <div class="item-title">{{ row.name }}</div>
                <div class="item-desc">{{ row.description || '暂无描述' }}</div>
                <div class="item-meta">
                  <span v-if="(row.purposeCodes || []).length" class="restriction-tag">
                    {{ (row.purposeCodes || []).map(purposeName).join(' / ') }}
                  </span>
                  <span v-else class="restriction-tag unlimited">不限目的</span>
                </div>
              </div>
              <el-button class="item-delete" link type="danger" :icon="Delete"
                @click.stop="handleDeleteIdeology(row)" />
            </div>
          </div>
        </aside>
        <section class="editor alliance-editor">
          <template v-if="ideologyForm">
            <div class="editor-head">
              <div>
                <h2>编辑联盟原则</h2>
                <p>ID #{{ ideologyForm.id }} · 五级效果仅作文字说明</p>
              </div>
              <span class="autosave-state" :class="ideologyAutoStatus"><i></i>{{ ideologyStatusText }}</span>
            </div>
            <div class="section-card">
              <div class="section-title"><span class="section-icon">◈</span> 基本信息</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="原则名称">
                    <el-input v-model="ideologyForm.name" maxlength="60" @blur="ideologyAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="代号">
                    <el-input v-model="ideologyForm.code" maxlength="40" @blur="ideologyAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="展示顺序">
                    <el-input-number v-model="ideologyForm.sortOrder" :min="0" :max="999"
                      controls-position="right" @change="ideologyAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="说明">
                    <el-input v-model="ideologyForm.description" type="textarea" :rows="3" resize="none"
                      placeholder="解释这项联盟原则的含义与内容" @blur="ideologyAuto.commit()" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="适用联盟目的">
                    <div class="purpose-card-grid restriction-card-grid">
                      <button
                        v-for="item in purposes"
                        :key="item.code"
                        type="button"
                        class="purpose-card"
                        :class="{ selected: isIdeologyPurposeSelected(item.code) }"
                        :style="{ '--purpose-color': purposeColor(item.code) }"
                        @click="toggleIdeologyPurpose(item.code)"
                      >
                        <span class="purpose-card-mark">{{ purposeMark(item.code) }}</span>
                        <span class="purpose-card-body">
                          <span class="purpose-card-name">{{ item.name }}</span>
                          <span class="purpose-card-desc">{{ item.description }}</span>
                          <span class="purpose-card-foot">{{ item.code }}</span>
                        </span>
                        <span class="purpose-card-check">{{ isIdeologyPurposeSelected(item.code) ? '✓' : '+' }}</span>
                      </button>
                    </div>
                    <div class="purpose-selection-hint">
                      留空表示不限目的，任何联盟均可使用；选择后只有采用对应目的的联盟才能设置该原则。点击卡牌切换，修改后自动保存。
                    </div>
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
            <div class="section-card">
              <div class="section-title"><span class="section-icon">✦</span> 五级效果</div>
              <div class="effect-list">
                <div v-for="(effect, index) in ideologyForm.effects" :key="index" class="effect-row">
                  <span class="effect-level">Lv.{{ index + 1 }}</span>
                  <el-input v-model="ideologyForm.effects[index]" :placeholder="`输入 Lv.${index + 1} 效果说明`"
                    @blur="ideologyAuto.commit()" />
                </div>
              </div>
            </div>
          </template>
          <el-empty v-else description="请新建联盟原则" />
        </section>
      </template>

      <!-- ==================== 战争与合约 ==================== -->
      <template v-else-if="activeTab === 'war'">
        <section class="editor alliance-war-editor">
          <div class="war-alliance-toolbar">
            <span class="toolbar-label">选择联盟</span>
            <el-select v-model="warAllianceId" size="small" style="width: 260px" placeholder="选择联盟查看其事件">
              <el-option v-for="a in alliances" :key="a.id" :label="a.name" :value="a.id" />
            </el-select>
          </div>
          <WarTimelineSection :party-type="'ALLIANCE'" :party-id="warAllianceId" :embed="true" />
        </section>
      </template>

      <!-- ==================== 条目说明 ==================== -->
      <template v-else>
        <section class="editor alliance-editor reference-editor">
          <div class="section-card">
            <div class="section-title"><span class="section-icon">◆</span> 联盟目的</div>
            <table class="reference-table">
              <thead>
                <tr><th>目的</th><th>说明</th></tr>
              </thead>
              <tbody>
                <tr v-for="row in purposes" :key="row.code">
                  <td>{{ row.name }}</td>
                  <td>{{ row.description }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <div class="section-card">
            <div class="section-title"><span class="section-icon">◎</span> 团结度条目</div>
            <table class="reference-table">
              <thead>
                <tr><th>条目</th><th>说明</th></tr>
              </thead>
              <tbody>
                <tr v-for="row in cohesionItems" :key="row.code">
                  <td>{{ row.name }}</td>
                  <td>{{ row.description }}</td>
                </tr>
              </tbody>
            </table>
            <div class="reference-note">
              等级：团结度 &lt;40 为 1 级，40~59 为 2 级，60~74 为 3 级，75~89 为 4 级，90 以上为 5 级。
              每个联盟目的按当前等级读取目的库中配置的五项社会理念加成，并在成员上逐目的累加。七项团结度条目按目的百分比修正：
              每项只取首个目的在该条目的修正作为增长基准，正向修正按目的数量衰减（每多 1 目的降低 10 个百分点，最低 60%），
              后续目的只展示百分比、不抬高该项；再按「基础分 ×（1 + 有效百分比）」计算并截断到下限 0，
              其中价值观一致性按成员逐轴偏离联盟所选尺度的档数扣分；七项相加后再叠加自定义条目增减得到团结度（分数不设上限，界面按 100 分封顶显示进度，例如 189 分显示为 189/100）；负向修正不衰减。
            </div>
          </div>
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
import AllianceIdeologyField from '../components/AllianceIdeologyField.vue'
import WarTimelineSection from '../components/WarTimelineSection.vue'
import { listCalendars } from '../api/calendar'
import { updateMemberJoinDate } from '../api/war'
import { IDEOLOGIES } from '../utils/ideologies'
import { ERAS } from '../utils/eras'
import { CATEGORY_LABELS, scaleLevel } from '../utils/values'
import { ideologyEnabled } from '../utils/globalConfig'
import { listFactions } from '../api/faction'
import { listDiplomacyAttitudes } from '../api/diplomacy'
import {
  getAllianceBootstrap, getAlliance, createAlliance, updateAlliance, deleteAlliance, recalculateAlliances,
  addAllianceMember, removeAllianceMember,
  createAlliancePurpose, updateAlliancePurpose, deleteAlliancePurpose, saveAlliancePurposeModifiers,
  saveAlliancePurposeLevelEffects, saveAllianceCohesionItemRule,
  createAllianceIdeology, updateAllianceIdeology, deleteAllianceIdeology,
  saveAllianceIdeologySelections,
  listAllianceValueAxes, saveAllianceValues,
  createAllianceFactor, updateAllianceFactor, deleteAllianceFactor,
  createAllianceRule, updateAllianceRule, deleteAllianceRule
} from '../api/alliance'

const activeTab = ref('alliance')
const warAllianceId = ref(null)
const memberCalendars = ref([])
const memberCalendarOptions = computed(() => memberCalendars.value)
const loading = ref(false)
const recalculating = ref(false)
const allianceSearch = ref('')
const alliances = ref([])
const purposes = ref([])
const cohesionItems = ref([])
const diplomacyAttitudes = ref([])
const eraOptions = ERAS
const cohesionRuleDraft = ref(null)
const ideologies = ref([])
const factions = ref([])
const form = ref(null)
const purposeForm = ref(null)
const modifierDraft = ref({})
const levelEffectDraft = ref([])
const ideologyForm = ref(null)
const joinFactionId = ref(null)
const factorDraft = ref({ name: '', description: '', value: 0 })
const ruleDraft = ref('')
const selectionDraft = ref([])
const valueLoadedForId = ref(null)
const valueAxes = ref([])
const valueDraft = ref({})

function clone(value) {
  return JSON.parse(JSON.stringify(value ?? null))
}

function formatSigned(value) {
  const num = Number(value) || 0
  return num > 0 ? `+${num}` : String(num)
}

function formatPercent(value) {
  const num = Number(value) || 0
  return `${num > 0 ? '+' : ''}${num}%`
}

function purposeLevelEffects(purpose, level) {
  const row = (purpose?.levelEffectRows || []).find((item) => Number(item.level) === Number(level))
  if (!row) return []
  return IDEOLOGIES
    .map((item) => ({ key: item.key, label: item.label, value: Number(row[item.key]) || 0 }))
    .filter((item) => item.value !== 0)
}

function defaultLevelEffectRows() {
  return [1, 2, 3, 4, 5].map((level) => ({
    level,
    destruction: 0,
    fusion: 0,
    order: 0,
    reason: 0,
    nature: 0
  }))
}

function purposeName(code) {
  return purposes.value.find((item) => item.code === code)?.name || code
}

function purposeNameById(id) {
  return purposes.value.find((item) => item.id === id)?.name || `目的 #${id}`
}

function valueLevelClass(code) {
  const label = scaleLevel(code).label
  return `level-${label === '极端' ? 'extreme' : label === '一般' ? 'moderate' : 'neutral'}`
}

function isIdeologyPurposeSelected(code) {
  return (ideologyForm.value?.purposeCodes || []).includes(code)
}

function toggleIdeologyPurpose(code) {
  if (!ideologyForm.value) return
  const current = ideologyForm.value.purposeCodes || []
  ideologyForm.value.purposeCodes = current.includes(code)
    ? current.filter((item) => item !== code)
    : [...current, code]
  ideologyAuto.commit()
}

function purposeMark(code) {
  const marks = {
    MILITARY_PACT: '⚔',
    TRADE_UNION: '⚖',
    SACRED_COVENANT: '✦',
    RESEARCH_COOP: '⌬',
    SUPREME_ORDER: '❖'
  }
  return marks[code] || '◈'
}

function purposeColor(code) {
  const palette = ['#d8b45a', '#e5484d', '#22c55e', '#3b82f6', '#a78bfa', '#f97316']
  const text = String(code || '')
  let hash = 0
  for (const char of text) hash = (hash * 31 + char.charCodeAt(0)) >>> 0
  return palette[hash % palette.length]
}

function isPurposeSelected(code) {
  return (form.value?.purposeCodes || []).includes(code)
}

function togglePurpose(code) {
  if (!form.value) return
  const current = form.value.purposeCodes || []
  form.value.purposeCodes = current.includes(code)
    ? current.filter((item) => item !== code)
    : [...current, code]
  allianceAuto.commit()
}

const cohesionColor = (value) => (value >= 75 ? '#22c55e' : value >= 40 ? '#d8b45a' : '#e5484d')

// ==================== 数据加载 ====================
async function loadAll(preferredAllianceId = null, preferredIdeologyId = null, preferredPurposeId = null) {
  loading.value = true
  try {
    const [data, factionRows, attitudeRows, calendarRows] = await Promise.all([
      getAllianceBootstrap(), listFactions(), listDiplomacyAttitudes(), listCalendars()
    ])
    purposes.value = data.purposes || []
    cohesionItems.value = data.cohesionItems || []
    diplomacyAttitudes.value = attitudeRows || []
    ideologies.value = (data.ideologies || []).map((item) => ({
      ...item,
      purposeCodes: item.purposeCodeList || [],
      effects: item.effectList?.length === 5 ? [...item.effectList] : Array(5).fill('')
    }))
    alliances.value = data.alliances || []
    factions.value = factionRows || []
    memberCalendars.value = calendarRows || []
    if (!warAllianceId.value && alliances.value.length) warAllianceId.value = alliances.value[0].id

    const alliance = alliances.value.find((item) => item.id === preferredAllianceId)
      || alliances.value.find((item) => item.id === form.value?.id)
      || alliances.value[0]
    selectAlliance(alliance || null)

    const purpose = purposes.value.find((item) => item.id === preferredPurposeId)
      || purposes.value.find((item) => item.id === purposeForm.value?.id)
      || purposes.value[0]
    selectPurpose(purpose || null)

    const ideology = ideologies.value.find((item) => item.id === preferredIdeologyId)
      || ideologies.value.find((item) => item.id === ideologyForm.value?.id)
      || ideologies.value[0]
    selectIdeology(ideology || null)

    const cohesionItem = cohesionItems.value.find((item) => item.id === cohesionRuleDraft.value?.id)
      || cohesionItems.value[0]
    selectCohesionItem(cohesionItem || null)
  } finally {
    loading.value = false
  }
}

function selectAlliance(row) {
  form.value = row ? clone(row) : null
  if (row?.id && valueLoadedForId.value !== row.id) loadValueAxes(row.id)
  else if (!row) loadValueAxes(null)
  joinFactionId.value = null
  factorDraft.value = { name: '', description: '', value: 0 }
  ruleDraft.value = ''
  selectionDraft.value = row
    ? (row.ideologySelections || []).map((item) => ({ ...item }))
    : []
  allianceAuto.reset()
  selectionAuto.reset()
}

function selectPurpose(row) {
  purposeForm.value = row ? clone(row) : null
  const modifiers = {}
  for (const item of cohesionItems.value || []) {
    modifiers[item.code] = Number(purposeForm.value?.cohesionModifiers?.[item.code]) || 0
  }
  modifierDraft.value = modifiers
  levelEffectDraft.value = clone(purposeForm.value?.levelEffectRows?.length
    ? purposeForm.value.levelEffectRows : defaultLevelEffectRows())
  purposeAuto.reset()
  modifierAuto.reset()
  levelEffectAuto.reset()
}

function selectIdeology(row) {
  ideologyForm.value = row ? clone(row) : null
  ideologyAuto.reset()
}

function selectCohesionItem(row) {
  const draft = row ? clone(row) : null
  if (draft) {
    draft.rule = draft.rule || {}
    draft.rule.attitudeImpacts = draft.rule.attitudeImpacts || {}
    draft.rule.eraPenalties = draft.rule.eraPenalties || {}
    draft.rule.valueDeviationPenalties = draft.rule.valueDeviationPenalties || {}
    for (const attitude of diplomacyAttitudes.value || []) {
      if (draft.rule.attitudeImpacts[attitude.code] == null) {
        draft.rule.attitudeImpacts[attitude.code] = 0
      }
    }
    for (const era of eraOptions || []) {
      if (draft.rule.eraPenalties[era.code] == null) {
        draft.rule.eraPenalties[era.code] = 0
      }
    }
    for (const deviation of [1, 2, 3, 4]) {
      if (draft.rule.valueDeviationPenalties[deviation] == null) {
        draft.rule.valueDeviationPenalties[deviation] = 0
      }
    }
  }
  cohesionRuleDraft.value = draft
  cohesionRuleAuto.reset()
}

const filteredAlliances = computed(() => {
  const keyword = allianceSearch.value.trim().toLowerCase()
  if (!keyword) return alliances.value
  return alliances.value.filter((item) => (item.name || '').toLowerCase().includes(keyword))
})

// ==================== 联盟自动保存 ====================
const allianceAuto = createAutoSaver({
  label: '联盟',
  read: () => form.value,
  validate: (value) => {
    if (!value?.id) return '请先创建联盟'
    if (!value.name?.trim()) return '联盟名称不能为空'
    if (!(value.purposeCodes || []).length) return '至少选择一个联盟目的'
    if (!value.founderFactionId) return '请选择发起阵营'
    return true
  },
  build: (value) => ({
    id: value.id,
    code: value.code,
    name: value.name,
    description: value.description,
    founderFactionId: value.founderFactionId,
    purposeCodes: value.purposeCodes,
    color: value.color
  }),
  save: ({ id, ...payload }) => updateAlliance(id, payload),
  onSaved: async (saved) => {
    valueLoadedForId.value = null
    await loadAll(saved?.id ?? form.value?.id)
  },
  restore: (snapshot) => {
    if (form.value?.id === snapshot?.id) form.value = { ...snapshot }
  }
})

const allianceCreator = createAutoCreator({
  label: '联盟',
  create: () => createAlliance({
    name: '未命名联盟',
    code: '',
    description: '',
    founderFactionId: factions.value[0]?.id,
    purposeCodes: purposes.value[0] ? [purposes.value[0].code] : [],
    color: '#d8b45a'
  }),
  onCreated: async (created) => loadAll(created?.id)
})

const allianceAutoStatus = computed(() => allianceAuto.status.value)
const allianceStatusText = computed(() => AUTOSAVE_STATUS_TEXT[allianceAutoStatus.value] || '')

// ==================== 联盟目的库自动保存 ====================
const purposeAuto = createAutoSaver({
  label: '联盟目的',
  read: () => purposeForm.value,
  validate: (value) => {
    if (!value?.id) return '请先创建联盟目的'
    if (!value.name?.trim()) return '联盟目的名称不能为空'
    return true
  },
  build: (value) => ({
    id: value.id,
    code: value.code,
    name: value.name,
    description: value.description,
    sortOrder: value.sortOrder
  }),
  save: ({ id, ...payload }) => updateAlliancePurpose(id, payload),
  onSaved: async (saved) => {
    await loadAll(form.value?.id, ideologyForm.value?.id, saved?.id ?? purposeForm.value?.id)
  },
  restore: (snapshot) => {
    if (purposeForm.value?.id === snapshot?.id) purposeForm.value = { ...snapshot }
  }
})

const purposeCreator = createAutoCreator({
  label: '联盟目的',
  create: () => createAlliancePurpose({
    name: '未命名目的', code: '', description: '', sortOrder: 99
  }),
  onCreated: async (created) => loadAll(form.value?.id, ideologyForm.value?.id, created?.id)
})

const purposeAutoStatus = computed(() => purposeAuto.status.value)
const purposeStatusText = computed(() => AUTOSAVE_STATUS_TEXT[purposeAutoStatus.value] || '')

// ==================== 联盟目的团结度修正自动保存 ====================
const modifierAuto = createAutoSaver({
  label: '联盟目的团结度修正',
  read: () => purposeForm.value?.id
    ? { purposeId: purposeForm.value.id, modifiers: modifierDraft.value }
    : null,
  validate: (value) => {
    if (!value?.purposeId) return '请先创建联盟目的'
    for (const [code, percentage] of Object.entries(value.modifiers || {})) {
      const num = Number(percentage)
      if (Number.isNaN(num) || num < -50 || num > 50) {
        return `${code} 的百分比必须在 -50~50 之间`
      }
    }
    return true
  },
  build: (value) => {
    const modifiers = {}
    for (const [code, percentage] of Object.entries(value.modifiers || {})) {
      modifiers[code] = Number(percentage) || 0
    }
    return { purposeId: value.purposeId, modifiers }
  },
  save: ({ purposeId, modifiers }) => saveAlliancePurposeModifiers(purposeId, modifiers),
  onSaved: async (saved) => {
    await loadAll(form.value?.id, ideologyForm.value?.id, saved?.id ?? purposeForm.value?.id)
  },
  restore: (snapshot) => {
    if (purposeForm.value?.id === snapshot?.purposeId) {
      modifierDraft.value = { ...(snapshot?.modifiers || {}) }
    }
  }
})

const modifierAutoStatus = computed(() => modifierAuto.status.value)
const modifierStatusText = computed(() => AUTOSAVE_STATUS_TEXT[modifierAutoStatus.value] || '')

// ==================== 联盟目的等级理念加成自动保存 ====================
const levelEffectAuto = createAutoSaver({
  label: '联盟目的等级理念加成',
  read: () => purposeForm.value?.id
    ? { purposeId: purposeForm.value.id, effects: levelEffectDraft.value }
    : null,
  validate: (value) => {
    if (!value?.purposeId) return '请先创建联盟目的'
    if ((value.effects || []).length !== 5) return '必须配置 1~5 级共五行加成'
    for (const row of value.effects) {
      for (const item of IDEOLOGIES) {
        const num = Number(row[item.key])
        if (Number.isNaN(num) || num < -50 || num > 50) {
          return `${item.label}加成必须在 -50~50 之间`
        }
      }
    }
    return true
  },
  build: (value) => ({
    purposeId: value.purposeId,
    effects: value.effects.map((row) => ({
      level: Number(row.level),
      destruction: Number(row.destruction) || 0,
      fusion: Number(row.fusion) || 0,
      order: Number(row.order) || 0,
      reason: Number(row.reason) || 0,
      nature: Number(row.nature) || 0
    }))
  }),
  save: ({ purposeId, effects }) => saveAlliancePurposeLevelEffects(purposeId, effects),
  onSaved: async () => {
    await loadAll(form.value?.id, ideologyForm.value?.id, purposeForm.value?.id)
  },
  restore: (snapshot) => {
    if (purposeForm.value?.id === snapshot?.purposeId) {
      levelEffectDraft.value = clone(snapshot?.effects || defaultLevelEffectRows())
    }
  }
})

const levelEffectAutoStatus = computed(() => levelEffectAuto.status.value)
const levelEffectStatusText = computed(() => AUTOSAVE_STATUS_TEXT[levelEffectAutoStatus.value] || '')

// ==================== 团结度计算规则自动保存 ====================
const cohesionRuleAuto = createAutoSaver({
  label: '团结度计算规则',
  read: () => cohesionRuleDraft.value?.id
    ? {
        itemId: cohesionRuleDraft.value.id,
        baseValue: Number(cohesionRuleDraft.value.baseValue),
        rule: clone(cohesionRuleDraft.value.rule || {})
      }
    : null,
  validate: (value) => {
    if (!value?.itemId) return '请先选择团结度条目'
    if (!Number.isFinite(value.baseValue) || value.baseValue < 0) {
      return '基础值不能为负数'
    }
    const rule = value.rule || {}
    const ranges = [
      ['extraCulturePenalty', 0, 100], ['subcultureFactorPercent', 0, 200],
      ['extraSectPenalty', 0, 100], ['heresyPenalty', 0, 100],
      ['extraRacePenalty', 0, 100], ['subraceFactorPercent', 0, 200],
      ['sameTopIdeologyBonus', 0, 100], ['differentTopIdeologyPenalty', 0, 100]
    ]
    for (const [key, min, max] of ranges) {
      if (rule[key] == null) continue
      const num = Number(rule[key])
      if (!Number.isFinite(num) || num < min || num > max) return `${key} 必须在 ${min}~${max} 之间`
    }
    for (const [code, impact] of Object.entries(rule.attitudeImpacts || {})) {
      const num = Number(impact)
      if (!Number.isFinite(num) || num < -50 || num > 50) return `${code} 的外交影响必须在 -50~50 之间`
    }
    for (const [code, penalty] of Object.entries(rule.eraPenalties || {})) {
      const num = Number(penalty)
      if (!Number.isFinite(num) || num < -50 || num > 50) return `${code} 的时代增减必须在 -50~50 之间`
    }
    return true
  },
  build: (value) => {
    const rule = value.rule || {}
    const numeric = (input) => Number.isFinite(Number(input)) ? Number(input) : 0
    const impacts = {}
    for (const [code, impact] of Object.entries(rule.attitudeImpacts || {})) impacts[code] = numeric(impact)
    const penalties = {}
    for (const [code, penalty] of Object.entries(rule.eraPenalties || {})) penalties[code] = numeric(penalty)
    return {
      itemId: value.itemId,
      baseValue: numeric(value.baseValue),
      rule: {
        extraCulturePenalty: numeric(rule.extraCulturePenalty),
        subcultureFactorPercent: numeric(rule.subcultureFactorPercent),
        extraSectPenalty: numeric(rule.extraSectPenalty),
        heresyPenalty: numeric(rule.heresyPenalty),
        extraRacePenalty: numeric(rule.extraRacePenalty),
        subraceFactorPercent: numeric(rule.subraceFactorPercent),
        sameTopIdeologyBonus: numeric(rule.sameTopIdeologyBonus),
        differentTopIdeologyPenalty: numeric(rule.differentTopIdeologyPenalty),
        attitudeImpacts: impacts,
        eraPenalties: penalties
      }
    }
  },
  save: (value) => saveAllianceCohesionItemRule(value.itemId, {
    baseValue: value.baseValue,
    rule: value.rule
  }),
  onSaved: async (saved) => {
    await loadAll(form.value?.id, ideologyForm.value?.id, purposeForm.value?.id)
    if (saved) selectCohesionItem(saved)
  },
  restore: (snapshot) => {
    const item = cohesionItems.value.find((row) => row.id === snapshot?.id)
    if (item) selectCohesionItem(item)
  }
})

const cohesionRuleAutoStatus = computed(() => cohesionRuleAuto.status.value)
const cohesionRuleStatusText = computed(() => AUTOSAVE_STATUS_TEXT[cohesionRuleAutoStatus.value] || '')

// ==================== 联盟原则选择自动保存 ====================
const selectionAuto = createAutoSaver({
  label: '联盟原则设置',
  read: () => selectionDraft.value,
  validate: (value) => {
    if (!form.value?.id) return '请先创建联盟'
    const level = Number(form.value.level) || 1
    const capacity = level >= 2 ? Math.min(4, level - 1) : 0
    if ((value || []).length > capacity) return `联盟 ${level} 级最多设置 ${capacity} 个原则`
    return true
  },
  build: (value) => (value || []).map((item) => ({
    ideologyId: item.ideologyId,
    level: Number(item.level) || 1
  })),
  save: (payload) => saveAllianceIdeologySelections(form.value.id, payload),
  onSaved: (saved) => {
    if (!saved) return
    const index = alliances.value.findIndex((item) => item.id === saved.id)
    if (index >= 0) alliances.value.splice(index, 1, saved)
    if (form.value?.id === saved.id) form.value = clone(saved)
  },
  restore: (snapshot) => {
    selectionDraft.value = (snapshot || []).map((item) => ({ ...item }))
  }
})

const selectionAutoStatus = computed(() => selectionAuto.status.value)
const selectionStatusText = computed(() => AUTOSAVE_STATUS_TEXT[selectionAutoStatus.value] || '')

// ==================== 联盟价值观选择自动保存 ====================
const valueAuto = createAutoSaver({
  label: '联盟价值观',
  read: () => ({
    allianceId: form.value?.id,
    selections: Object.entries(valueDraft.value).map(([axisId, optionId]) => ({
      axisId: Number(axisId), optionId: Number(optionId)
    }))
  }),
  validate: (value) => (value.allianceId ? true : '请先选择联盟'),
  build: (value) => ({ allianceId: value.allianceId, selections: value.selections }),
  save: ({ allianceId, selections }) => saveAllianceValues(allianceId, selections),
  onSaved: (saved) => {
    if (!saved) return
    const index = alliances.value.findIndex((item) => item.id === saved.id)
    if (index >= 0) alliances.value.splice(index, 1, saved)
    if (form.value?.id === saved.id) form.value = clone(saved)
    valueDraft.value = selectionsToDraft(saved.valueSelections || [])
    valueLoadedForId.value = saved.id
  },
  restore: (snapshot) => {
    valueDraft.value = selectionsToDraft(snapshot?.selections || [])
  }
})

const valueAutoStatus = computed(() => valueAuto.status.value)
const valueStatusText = computed(() => AUTOSAVE_STATUS_TEXT[valueAutoStatus.value] || '')

function selectionsToDraft(selections) {
  const draft = {}
  for (const item of selections) {
    if (item.axisId != null && item.optionId != null) draft[item.axisId] = item.optionId
  }
  return draft
}

async function loadValueAxes(id = form.value?.id) {
  if (!id) {
    valueAxes.value = []
    valueDraft.value = {}
    valueLoadedForId.value = null
    return
  }
  try {
    const axes = await listAllianceValueAxes(id)
    valueAxes.value = axes || []
    let alliance = alliances.value.find((item) => item.id === id)
    if (!alliance || !alliance.valueSelections) alliance = await getAlliance(id)
    valueDraft.value = selectionsToDraft(alliance?.valueSelections || [])
    valueLoadedForId.value = id
    valueAuto.reset()
  } catch (e) {
    ElMessage.error('加载联盟价值观失败：' + e.message)
  }
}

function selectValueOption(axisId, optionId) {
  if (valueDraft.value[axisId] === optionId) return
  valueDraft.value = { ...valueDraft.value, [axisId]: optionId }
  valueAuto.commit()
}

// ==================== 联盟原则库自动保存 ====================
const ideologyAuto = createAutoSaver({
  label: '联盟原则',
  read: () => ideologyForm.value,
  validate: (value) => {
    if (!value?.id) return '请先创建联盟原则'
    if (!value.name?.trim()) return '联盟原则名称不能为空'
    return true
  },
  build: (value) => ({
    id: value.id,
    code: value.code,
    name: value.name,
    description: value.description,
    purposeCodeList: value.purposeCodes || [],
    effectList: value.effects || Array(5).fill(''),
    sortOrder: value.sortOrder
  }),
  save: ({ id, ...payload }) => updateAllianceIdeology(id, payload),
  onSaved: async (saved) => {
    await loadAll(form.value?.id, saved?.id ?? ideologyForm.value?.id)
  },
  restore: (snapshot) => {
    if (ideologyForm.value?.id === snapshot?.id) ideologyForm.value = { ...snapshot }
  }
})

const ideologyCreator = createAutoCreator({
  label: '联盟原则',
  create: () => createAllianceIdeology({
    name: '未命名原则', code: '', description: '',
    purposeCodeList: [], effectList: Array(5).fill(''), sortOrder: 99
  }),
  onCreated: async (created) => loadAll(form.value?.id, created?.id)
})

const ideologyAutoStatus = computed(() => ideologyAuto.status.value)
const ideologyStatusText = computed(() => AUTOSAVE_STATUS_TEXT[ideologyAutoStatus.value] || '')

// ==================== 派生数据 ====================
const founderOptions = computed(() => {
  if (!form.value) return []
  const ids = new Set([...(form.value.memberFactionIds || []), form.value.founderFactionId].filter(Boolean))
  return factions.value.filter((item) => ids.has(item.id))
})

const availableFactions = computed(() => {
  if (!form.value) return []
  const memberIds = new Set(form.value.memberFactionIds || [])
  const ownPurposes = new Set(form.value.purposeCodes || [])
  return factions.value.filter((faction) => {
    if (memberIds.has(faction.id)) return false
    return !alliances.value.some((alliance) => {
      if (!(alliance.memberFactionIds || []).includes(faction.id)) return false
      return (alliance.purposeCodes || []).some((code) => ownPurposes.has(code))
    })
  })
})

const ideologyCapacity = computed(() => {
  const level = Number(form.value?.level) || 1
  return level >= 2 ? Math.min(4, level - 1) : 0
})

const cohesionRows = computed(() => {
  const details = form.value?.cohesionDetails || {}
  const steps = new Map((form.value?.cohesionSteps || []).map((step) => [step.code, step]))
  return (cohesionItems.value || []).map((item) => {
    const step = steps.get(item.code)
    const base = step?.base ?? details[item.code] ?? 0
    const delta = step?.delta ?? 0
    const adjusted = step?.adjusted ?? base
    return {
      code: item.code,
      name: item.name,
      description: item.description,
      value: adjusted,
      base,
      percent: step?.percent ?? 0,
      primaryPurposeCode: step?.primaryPurposeCode || '',
      primaryPurposeName: step?.primaryPurposeName || '',
      primaryPercent: step?.primaryPercent ?? 0,
      purposeCount: step?.purposeCount ?? 0,
      attenuation: step?.attenuation ?? 100,
      effectivePercent: step?.effectivePercent ?? step?.primaryPercent ?? 0,
      delta,
      adjusted,
      modifiers: step?.modifiers || [],
      clamped: !!step && base + delta !== adjusted
    }
  })
})

const bonusRows = computed(() => {
  const bonus = form.value?.ideologyBonus || {}
  return IDEOLOGIES.map((item) => ({ ...item, value: Number(bonus[item.key]) || 0 }))
})

// ==================== 成员 / 团结度 ====================
async function onMemberJoinDateChange(member, field, value) {
  if (!form.value?.id || !member?.factionId) return
  const next = {
    calendarId: member.joinCalendarId,
    year: member.joinCalendarYear,
    month: member.joinCalendarMonth,
    day: member.joinCalendarDay
  }
  if (field === 'calendarId') next.calendarId = value
  if (field === 'year') next.year = value
  try {
    await updateMemberJoinDate(form.value.id, member.factionId, next)
    member.joinCalendarId = next.calendarId
    member.joinCalendarYear = next.year
    member.joinCalendarMonth = next.month
    member.joinCalendarDay = next.day
  } catch (e) {
    ElMessage.error(`保存加入时间失败：${e.message || e}`)
  }
}

async function handleAddMember() {
  if (!form.value?.id || !joinFactionId.value) return
  try {
    const saved = await addAllianceMember(form.value.id, joinFactionId.value)
    await applySavedAlliance(saved, '已加入联盟')
  } catch (e) {
    ElMessage.error(e.message || e)
  }
}

function handleRemoveMember(member) {
  ElMessageBox.confirm(`确定让「${member.factionName}」退出联盟？`, '退出联盟', { type: 'warning' })
    .then(async () => {
      const saved = await removeAllianceMember(form.value.id, member.factionId)
      await applySavedAlliance(saved, '已退出联盟')
    }).catch(() => {})
}

async function handleRecalculate() {
  if (!form.value?.id) return
  recalculating.value = true
  try {
    const rows = await recalculateAlliances()
    alliances.value = rows
    const saved = rows.find((item) => item.id === form.value.id)
    if (saved) {
      selectAlliance(saved)
      ElMessage.success('团结度已按最新阵营数据重算')
    }
  } catch (e) {
    ElMessage.error(e.message || e)
  } finally {
    recalculating.value = false
  }
}

async function applySavedAlliance(saved, message) {
  await loadAll(saved?.id ?? form.value?.id)
  if (message) ElMessage.success(message)
}

function handleDeleteAlliance(row) {
  ElMessageBox.confirm(`确定删除联盟「${row.name}」？成员关系、原则、价值观、规则与自定义条目会一并移除。`, '删除联盟', {
    type: 'warning'
  }).then(async () => {
    await deleteAlliance(row.id)
    ElMessage.success('联盟已删除')
    if (valueLoadedForId.value === row.id) valueLoadedForId.value = null
    await loadAll()
  }).catch(() => {})
}

// ==================== 自定义团结度条目 ====================
async function handleAddFactor() {
  if (!form.value?.id || !factorDraft.value.name?.trim()) return
  try {
    await createAllianceFactor(form.value.id, { ...factorDraft.value })
    factorDraft.value = { name: '', description: '', value: 0 }
    await loadAll(form.value.id)
    ElMessage.success('团结度条目已添加')
  } catch (e) {
    ElMessage.error(e.message || e)
  }
}

async function handleUpdateFactor(row) {
  try {
    await updateAllianceFactor(form.value.id, row.id, {
      name: row.name, description: row.description, value: row.value, sortOrder: row.sortOrder
    })
    await loadAll(form.value.id)
  } catch (e) {
    ElMessage.error(e.message || e)
  }
}

function handleDeleteFactor(row) {
  ElMessageBox.confirm(`删除自定义条目「${row.name}」？`, '删除条目', { type: 'warning' })
    .then(async () => {
      await deleteAllianceFactor(form.value.id, row.id)
      await loadAll(form.value.id)
      ElMessage.success('条目已删除')
    }).catch(() => {})
}

// ==================== 联盟规则 ====================
async function handleAddRule() {
  if (!form.value?.id || !ruleDraft.value.trim()) return
  try {
    await createAllianceRule(form.value.id, { content: ruleDraft.value.trim(), sortOrder: (form.value.rules || []).length })
    ruleDraft.value = ''
    await loadAll(form.value.id)
    ElMessage.success('规则已添加')
  } catch (e) {
    ElMessage.error(e.message || e)
  }
}

async function handleUpdateRule(row) {
  try {
    await updateAllianceRule(form.value.id, row.id, { content: row.content, sortOrder: row.sortOrder })
    await loadAll(form.value.id)
  } catch (e) {
    ElMessage.error(e.message || e)
  }
}

function handleDeleteRule(row) {
  ElMessageBox.confirm('删除这条联盟规则？', '删除规则', { type: 'warning' })
    .then(async () => {
      await deleteAllianceRule(form.value.id, row.id)
      await loadAll(form.value.id)
      ElMessage.success('规则已删除')
    }).catch(() => {})
}

// ==================== 目的库操作 ====================
function handleDeletePurpose(row) {
  ElMessageBox.confirm(
    `删除联盟目的「${row.name}」？已被联盟使用的目的无法删除；原则限制中的引用会自动移除。`,
    '删除联盟目的', { type: 'warning' }
  ).then(async () => {
    await deleteAlliancePurpose(row.id)
    ElMessage.success('联盟目的已删除')
    await loadAll(form.value?.id, ideologyForm.value?.id)
  }).catch(() => {})
}

// ==================== 原则库操作 ====================
function handleDeleteIdeology(row) {
  ElMessageBox.confirm(`删除联盟原则「${row.name}」？所有联盟中已设置的该原则也会移除。`, '删除联盟原则', {
    type: 'warning'
  }).then(async () => {
    await deleteAllianceIdeology(row.id)
    ElMessage.success('联盟原则已删除')
    await loadAll(form.value?.id)
  }).catch(() => {})
}

onMounted(() => loadAll())
</script>

<style scoped>
.alliance-tabs {
  height: 44px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 24px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.alliance-tab {
  padding: 8px 16px;
  border: 1px solid transparent;
  border-radius: 7px;
  background: transparent;
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
}

.alliance-tab.active {
  color: var(--gold);
  border-color: var(--border);
  background: rgba(216, 180, 90, 0.1);
}

.tab-meta {
  margin-left: auto;
  font-size: 11px;
  color: var(--muted);
}

.alliance-body {
  flex: 1;
  min-height: 0;
  display: flex;
}

.alliance-sidebar {
  width: 280px;
}

.alliance-list-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.alliance-dot {
  width: 10px;
  height: 10px;
  margin-top: 5px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: 0 0 8px currentColor;
}

.item-main {
  flex: 1;
  min-width: 0;
}

.level-badge {
  padding: 1px 6px;
  border: 1px solid var(--gold);
  border-radius: 8px;
  color: var(--gold);
  font-size: 10px;
}

.alliance-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 8px;
}

.alliance-meta .meta-pair {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding-left: 8px;
  border-left: 1px solid var(--border);
  font-size: 10px;
  color: var(--muted);
}

.alliance-meta .meta-pair strong {
  font-size: 12px;
  font-weight: 600;
  color: var(--text);
}

.purpose-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 10px;
  width: 100%;
}

.alliance-editor {
  padding: 18px 22px;
  overflow-y: auto;
}

.section-card {
  margin-bottom: 16px;
  padding: 16px 18px;
  border: 1px solid var(--border);
  border-radius: 12px;
  background: rgba(22, 26, 46, 0.78);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
}

.section-title small {
  font-weight: 400;
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0;
}

.section-icon {
  color: var(--gold);
}

.purpose-card {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  min-height: 92px;
  padding: 12px 34px 12px 12px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--purpose-color);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.55);
  color: var(--text);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s, background 0.18s, transform 0.18s;
}

.purpose-card:hover {
  transform: translateY(-1px);
  border-color: var(--purpose-color);
  background: rgba(29, 34, 57, 0.85);
}

.purpose-card.selected {
  border-color: var(--purpose-color);
  background: rgba(29, 34, 57, 0.92);
  box-shadow: inset 0 0 0 1px var(--purpose-color);
}

.purpose-card-mark {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--purpose-color);
  border-radius: 8px;
  color: var(--purpose-color);
  font-size: 15px;
  background: rgba(0, 0, 0, 0.2);
}

.purpose-card-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.purpose-card-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
}

.purpose-card-desc {
  font-size: 10px;
  line-height: 1.45;
  color: var(--muted);
}

.purpose-card-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 2px 8px;
  font-size: 10px;
  color: var(--purpose-color);
}

.purpose-card-check {
  position: absolute;
  top: 10px;
  right: 10px;
  font-size: 12px;
  color: var(--muted);
}

.purpose-card.selected .purpose-card-check {
  color: var(--purpose-color);
  font-weight: 700;
}

.purpose-selection-hint {
  margin-top: 2px;
  color: var(--muted);
  font-size: 11px;
}

.restriction-card-grid .purpose-card {
  min-height: 82px;
  padding: 10px 30px 10px 10px;
}

.restriction-card-grid .purpose-card-desc {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.restriction-card-grid .purpose-card-check {
  top: 8px;
  right: 8px;
}

.restriction-tag {
  display: inline-block;
  padding: 1px 7px;
  border: 1px solid rgba(216, 180, 90, 0.45);
  border-radius: 9px;
  color: var(--gold);
  font-size: 10px;
}

.restriction-tag.unlimited {
  border-color: var(--border);
  color: var(--muted);
}

.modifier-autosave,
.level-effect-autosave {
  margin-left: auto;
}

.modifier-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.modifier-row {
  display: grid;
  grid-template-columns: 96px 110px 16px 1fr;
  align-items: center;
  gap: 8px;
  padding: 5px 8px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.45);
  font-size: 11px;
}

.modifier-name {
  color: var(--text);
  font-weight: 600;
}

.modifier-unit {
  color: var(--gold);
  font-size: 11px;
}

.modifier-desc {
  color: var(--muted);
  font-size: 10px;
  line-height: 1.35;
}

.level-effect-table {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.level-effect-head,
.level-effect-row {
  display: grid;
  grid-template-columns: 84px repeat(5, minmax(0, 1fr));
  align-items: center;
  gap: 10px;
}

.level-effect-head {
  padding: 0 10px 2px;
  font-size: 10px;
  letter-spacing: 0.04em;
  color: var(--muted);
}

.level-effect-head span {
  justify-self: center;
  text-align: center;
}

.level-effect-head span:first-child {
  justify-self: start;
  text-align: left;
}

.level-effect-row {
  padding: 6px 10px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(13, 15, 28, 0.45);
}

.level-effect-level {
  justify-self: start;
  color: var(--gold);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.04em;
}

.level-effect-row .el-input-number {
  width: 100%;
}

.level-effect-row .level-effect-zero :deep(.el-input__wrapper) {
  background: rgba(10, 12, 22, 0.55);
  box-shadow: 0 0 0 1px var(--border) inset;
}

.level-effect-row .level-effect-zero :deep(.el-input__inner) {
  color: var(--muted);
}

.join-row,
.factor-create,
.rule-create {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.join-hint {
  color: var(--muted);
  font-size: 11px;
}

.member-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.member-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: rgba(13, 15, 28, 0.6);
  font-size: 12px;
}

.member-with-date {
  flex-direction: column;
  align-items: stretch;
  gap: 6px;
}
.member-chip-head { display: flex; align-items: center; gap: 6px; }
.member-join-date { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.join-date-label { color: var(--muted); font-size: 11px; }
.join-date-hint { color: var(--muted); font-size: 11px; }
.war-alliance-toolbar { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.alliance-war-editor :deep(.war-timeline-section) { padding: 0; }

.member-chip.founder {
  border-color: var(--gold);
  background: rgba(216, 180, 90, 0.1);
}

.founder-tag {
  color: var(--gold);
  font-size: 10px;
}

.cohesion-recalc {
  margin-left: auto;
}

.cohesion-summary {
  display: flex;
  align-items: center;
  gap: 28px;
  margin-bottom: 16px;
}

.cohesion-item {
  cursor: pointer;
}

.cohesion-rule-row {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 40px;
  padding: 4px 0;
}

.cohesion-rule-row + .cohesion-rule-row {
  border-top: 1px solid rgba(216, 180, 90, 0.12);
}

.rule-label {
  flex: 0 0 180px;
  color: var(--text);
  font-size: 12px;
}

.rule-hint {
  color: var(--muted);
  font-size: 10px;
}

.rule-note {
  margin-top: 8px;
  padding: 8px 10px;
  border-left: 2px solid rgba(216, 180, 90, 0.35);
  border-radius: 0 6px 6px 0;
  background: rgba(216, 180, 90, 0.05);
  color: var(--muted);
  font-size: 10px;
  line-height: 1.5;
}

.growth-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin: -6px 0 12px;
  padding: 7px 10px;
  border: 1px solid rgba(216, 180, 90, 0.28);
  border-radius: 8px;
  background: rgba(216, 180, 90, 0.05);
  color: var(--muted);
  font-size: 10px;
}

.growth-summary strong {
  color: var(--gold);
  font-weight: 600;
}

.cohesion-level {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.level-number {
  font-size: 38px;
  line-height: 1;
  color: var(--gold);
  font-weight: 700;
}

.level-caption,
.cohesion-slots small {
  font-size: 10px;
  color: var(--muted);
}

.cohesion-value {
  width: 260px;
}

.cohesion-value strong {
  font-size: 24px;
  color: var(--text);
}

.cohesion-value span {
  margin-left: 4px;
  color: var(--muted);
  font-size: 11px;
}

.cohesion-slots {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 24px;
  border-left: 1px solid var(--border);
  font-size: 12px;
  color: var(--muted);
}

.cohesion-slots strong {
  color: var(--text);
  font-size: 18px;
}

.cohesion-rows {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 22px;
}

.cohesion-row {
  display: grid;
  grid-template-columns: 78px 1fr 36px;
  align-items: center;
  gap: 8px;
  font-size: 11px;
}

.cohesion-label {
  color: var(--text);
}

.cohesion-num {
  text-align: right;
  color: var(--gold);
}

.cohesion-desc {
  grid-column: 1 / -1;
  color: var(--muted);
  font-size: 10px;
  line-height: 1.3;
}

.cohesion-process {
  grid-column: 1 / -1;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 8px;
  padding: 4px 8px;
  border-left: 2px solid rgba(216, 180, 90, 0.35);
  border-radius: 0 6px 6px 0;
  background: rgba(216, 180, 90, 0.05);
  font-size: 10px;
  color: var(--muted);
}

.process-part {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.process-modifiers {
  flex-wrap: wrap;
}

.process-modifier {
  padding: 1px 6px;
  border: 1px solid rgba(216, 180, 90, 0.35);
  border-radius: 8px;
  color: var(--gold);
}

.process-plus {
  color: var(--muted);
  font-weight: 700;
}

.process-part.muted {
  color: var(--muted);
  opacity: 0.75;
}

.process-part.primary {
  padding: 1px 6px;
  border: 1px solid rgba(59, 130, 246, 0.35);
  border-radius: 8px;
  color: #7cb0ff;
}

.process-part.attenuation {
  padding: 1px 6px;
  border: 1px solid rgba(216, 180, 90, 0.35);
  border-radius: 8px;
  color: var(--gold);
}

.process-part.result {
  color: var(--text);
  font-weight: 600;
}

.process-clamp {
  color: var(--muted);
  font-weight: 400;
}

.bonus-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
}

.bonus-label {
  color: var(--muted);
  font-size: 11px;
}

.bonus-chip {
  padding: 2px 8px;
  border: 1px solid;
  border-radius: 10px;
  font-size: 11px;
}

.sub-head {
  margin: 16px 0 8px;
  font-size: 12px;
  color: var(--gold);
}

.factor-list,
.rule-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.factor-row,
.rule-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rule-index {
  width: 20px;
  text-align: center;
  color: var(--muted);
  font-size: 11px;
}

.selection-autosave {
  margin-left: auto;
}

.empty-hint {
  padding: 8px 0;
  color: var(--muted);
  font-size: 11px;
}

.effect-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.effect-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.effect-level {
  width: 42px;
  color: var(--gold);
  font-size: 11px;
}

.reference-editor {
  max-width: 980px;
}

.reference-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.reference-table th,
.reference-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--border);
  text-align: left;
  vertical-align: top;
}

.reference-table th {
  color: var(--gold);
  font-weight: 600;
}

.reference-note {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: rgba(216, 180, 90, 0.08);
  color: var(--muted);
  font-size: 11px;
  line-height: 1.6;
}

.alliance-value-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 12px;
}

.alliance-value-card {
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: rgba(12, 15, 28, 0.55);
}

.alliance-value-card.chosen {
  border-color: rgba(216, 180, 90, 0.55);
  box-shadow: 0 0 0 1px rgba(216, 180, 90, 0.16) inset;
}

.av-head {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.av-head strong {
  color: var(--text);
  font-size: 13px;
}

.av-tag,
.av-purpose {
  padding: 1px 6px;
  border-radius: 8px;
  border: 1px solid var(--border);
  color: var(--muted);
  font-size: 10px;
}

.av-tag.specific {
  color: var(--gold);
  border-color: rgba(216, 180, 90, 0.4);
}

.av-purpose {
  color: #7dd3fc;
  border-color: rgba(125, 211, 252, 0.35);
}

.av-desc {
  margin: 6px 0;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.5;
}

.av-direction {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--gold);
  font-size: 10px;
}

.av-options {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 4px;
  margin-top: 10px;
}

.av-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 6px 2px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: transparent;
  color: var(--text);
  font-size: 10px;
  cursor: pointer;
}

.av-option small {
  color: var(--muted);
  font-size: 9px;
}

.av-option.active {
  border-color: var(--gold);
  background: rgba(216, 180, 90, 0.16);
  color: var(--gold);
}

.av-option.level-extreme {
  border-color: rgba(229, 72, 77, 0.35);
}

.av-option.level-moderate {
  border-color: rgba(216, 180, 90, 0.28);
}
</style>
