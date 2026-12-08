<template>
  <div class="hex-page">
  <div class="hex-toolbar">
    <div class="hex-toolbar-row">
      <span class="hex-title">世界地图设计器</span>
      <el-select v-model="selectedWorldId" size="small" class="hex-world-select" placeholder="选择世界">
        <el-option v-for="w in surfaceWorlds" :key="w.id" :label="w.name" :value="w.id" />
      </el-select>
      <template v-if="currentWorld">
        <el-input
          v-model="nameDraft"
          size="small"
          class="hex-name-input"
          title="修改世界名称，失焦自动保存"
          @blur="onNameBlur"
          @keyup.enter="onNameBlur"
        />
        <span v-if="worldNameAuto.status.value !== 'idle'" class="autosave-state" :class="worldNameAuto.status.value">
          <i></i>{{ worldNameStatusText }}
        </span>
        <el-button size="small" type="danger" plain :loading="deleting" @click="onDeleteWorld">删除世界</el-button>
        <div class="hex-layer-tabs" role="tablist" aria-label="世界层级切换">
          <button role="tab" :aria-selected="!isUnderground"
                  :class="['hex-layer-tab', { on: !isUnderground }]" @click="switchLayer('SURFACE')">地表世界</button>
          <button role="tab" :aria-selected="isUnderground" :disabled="switchingLayer"
                  :class="['hex-layer-tab', { on: isUnderground }]" @click="switchLayer('UNDERGROUND')">地下世界</button>
        </div>
        <div class="hex-style-tabs" role="group" aria-label="地图风格切换">
          <button role="button" :aria-pressed="renderStyle === '2d'"
                  :class="['hex-style-tab', { on: renderStyle === '2d' }]"
                  title="平面六边形地图" @click="setRenderStyle('2d')">2D</button>
          <button role="button" :aria-pressed="renderStyle === '3d'"
                  :class="['hex-style-tab', { on: renderStyle === '3d' }]"
                  title="等距立体地形模型地图" @click="setRenderStyle('3d')">3D</button>
        </div>
        <span class="hex-meta">
          {{ currentWorld.cols }} × {{ currentWorld.rows }} = {{ tileCount }} 地块 · 种子 {{ currentWorld.seed }}
        </span>
      </template>
      <span class="hex-spacer" />
      <el-button size="small" @click="catalogOpen = true">目录管理</el-button>
      <el-button size="small" type="primary" :loading="worldCreator.creating.value" @click="worldCreator.create()">新建世界</el-button>
    </div>
    <div class="hex-toolbar-row hex-gen-row">
      <template v-if="currentWorld">
        <el-button size="small" type="warning" plain @click="openGenerateDialog">
          <el-icon><RefreshRight /></el-icon>重新生成{{ isUnderground ? '地下' : '世界' }}
        </el-button>
        <span class="hex-hint">列数、行数、种子与自动编组在弹窗中配置</span>
      </template>
      <span v-else class="hex-hint">先新建或选择一个世界，再按种子生成。</span>
    </div>
  </div>

    <div class="hex-body">
      <aside class="hex-panel hex-left">
        <h3>绘制模式</h3>
        <div class="hex-hint">选笔刷后在画布拖动绘制；右键或空格拖动平移，滚轮缩放。</div>
        <div class="hex-btn-grid">
          <button v-for="m in MODES" :key="m.value" :class="['hex-tool', { on: mode === m.value }]" @click="chooseMode(m.value)">
            {{ m.label }}
          </button>
        </div>

        <template v-if="mode === 'province'">
          <h3>行省列表</h3>
          <div class="hex-hint">选中行省后用笔刷圈选地块；划入覆盖原归属，移出只清当前行省。陆地与海洋均可划入，同一行省可陆海混合。</div>
          <div class="hex-province-list">
            <button v-for="p in provinces" :key="p.id"
                    :class="['hex-province-item', { on: selectedProvinceId === p.id }]"
                    @click="chooseProvince(p)">
              <i class="hex-swatch" :style="{ background: p.color }" />
              <span class="hex-province-name">{{ p.name }}</span>
              <small>{{ p.tileCount || 0 }} 格</small>
            </button>
            <div v-if="!provinces.length" class="hex-hint">暂无行省，先新建一个。</div>
          </div>
          <el-button size="small" type="primary" plain class="hex-wide-btn"
                     :loading="provinceCreator.creating.value" @click="provinceCreator.create()">新建行省</el-button>
          <h3>行省笔刷</h3>
          <div class="hex-btn-grid">
            <button :class="['hex-tool', { on: provinceBrush === 'ADD' }]" @click="provinceBrush = 'ADD'">划入</button>
            <button :class="['hex-tool', { on: provinceBrush === 'REMOVE' }]" @click="provinceBrush = 'REMOVE'">移出</button>
          </div>
          <h3>笔刷半径</h3>
          <div class="hex-btn-grid">
            <button v-for="n in 3" :key="'p' + n" :class="['hex-tool', { on: provinceRadius === n }]" @click="provinceRadius = n">
              {{ n }} 格
            </button>
          </div>
          <div class="hex-field hex-toggle">
            <el-checkbox v-model="showProvinces" size="small" @change="redrawAll">显示行省着色</el-checkbox>
          </div>
          <div class="hex-field hex-toggle">
            <el-checkbox v-model="showBorders" size="small" @change="redrawAll">显示行省边境线</el-checkbox>
          </div>
          <div class="hex-hint">边境线：深色描边 + 金色内衬，沿相邻行省与海岸界线绘制。</div>
          <div class="hex-hint">行省状态：{{ provinceStatusText }} · 待提交 {{ provinceDirtyCount }} 格</div>
        </template>

        <template v-else-if="mode === 'settlement'">
          <h3>定居点列表</h3>
          <div class="hex-field hex-select-mode">
            <span>选中定位</span>
            <el-switch v-model="centerOnSettlementSelect"
                       active-text="高亮并居中" inactive-text="仅高亮"
                       size="small" />
          </div>
          <div class="hex-hint">规模由小到大：村庄 → 乡镇 → 城市 → 城市群；一个定居点可占多格。</div>
          <div class="hex-settlement-list">
            <div v-for="s in settlements" :key="s.id"
                 :class="['hex-settlement-item', { on: selectedSettlementId === s.id }]">
              <button class="hex-settlement-main" @click="chooseSettlement(s)">
                <SettlementIcon :type="s.type" :color="s.color" :size="16" />
                <span class="hex-rank" :style="{ background: s.color }">{{ settlementRank(s.type) }}</span>
                <span class="hex-settlement-name">{{ s.name }}</span>
                <small>{{ s.tileCount || 0 }} 格</small>
              </button>
              <el-button class="hex-settlement-goto" size="small" link
                         title="进入定居点地图" @click="emit('open-settlement-map', { worldId: selectedWorldId, settlementId: s.id, settlementName: s.name })">
                布置建筑 →
              </el-button>
            </div>
            <div v-if="!settlements.length" class="hex-hint">暂无定居点，先新建一个。</div>
          </div>
          <el-button size="small" type="primary" plain class="hex-wide-btn"
                     :loading="settlementCreator.creating.value" @click="settlementCreator.create()">新建定居点</el-button>
          <h3>定居点笔刷</h3>
          <div class="hex-btn-grid">
            <button :class="['hex-tool', { on: settlementBrush === 'ADD' }]" @click="settlementBrush = 'ADD'">划入</button>
            <button :class="['hex-tool', { on: settlementBrush === 'REMOVE' }]" @click="settlementBrush = 'REMOVE'">移出</button>
          </div>
          <h3>笔刷半径</h3>
          <div class="hex-btn-grid">
            <button v-for="n in 3" :key="'s' + n" :class="['hex-tool', { on: settlementRadius === n }]" @click="settlementRadius = n">
              {{ n }} 格
            </button>
          </div>
          <div class="hex-field hex-toggle">
            <el-checkbox v-model="showSettlements" size="small" @change="redrawAll">显示定居点着色</el-checkbox>
          </div>
          <div class="hex-field hex-toggle">
            <el-checkbox v-model="showSettlementBorders" size="small" @change="redrawAll">显示定居点边界线</el-checkbox>
          </div>
          <div class="hex-field hex-toggle">
            <el-checkbox v-model="showSettlementLabels" size="small" @change="render">显示定居点符号与名称</el-checkbox>
          </div>
          <div class="hex-hint">定居点状态：{{ settlementStatusText }} · 待提交 {{ settlementDirtyCount }} 格</div>
        </template>

        <template v-else-if="mode === 'terrain'">
          <h3>地形 · 每格一种</h3>
          <div class="hex-hint">仅显示{{ isUnderground ? '地下' : '地表' }}地形。</div>
          <div class="hex-btn-grid">
            <button v-for="t in terrainBrushItems" :key="t.code"
                    :class="['hex-tool', { on: brush === t.code }]"
                    @click="chooseBrush('terrain', t.code)">
              <i class="hex-swatch" :style="{ background: t.color }" />{{ t.label }}
            </button>
          </div>
        </template>

        <template v-else-if="mode === 'landform'">
          <h3>地貌 · 每格至多一种</h3>
          <div class="hex-hint">仅显示{{ isUnderground ? '地下' : '地表' }}地貌；按钮下方标注允许的地形。</div>
          <div class="hex-btn-grid">
            <button v-for="l in landformBrushItems" :key="l.code"
                    :class="['hex-tool', { on: brush === l.code }]"
                    :title="allowedLabels(l)" @click="chooseBrush('landform', l.code)">
              {{ l.label }}<small>{{ allowedLabels(l) }}</small>
            </button>
          </div>
        </template>

        <template v-else-if="mode === 'landmark'">
          <h3>地标 · 每格至多一个</h3>
          <div class="hex-hint">再次点击同一地标可清除。带「通道」标记的地标可往返地表与地下世界。</div>
          <div class="hex-btn-grid">
            <button v-for="l in landmarkBrushItems" :key="l.code"
                    :class="['hex-tool', { on: brush === l.code }]"
                    :title="`${l.label}（${allowedLabels(l)}）`"
                    @click="chooseBrush('landmark', l.code)">
              <i class="hex-swatch" :style="{ background: l.color }" />{{ l.label }}<small v-if="l.portal">通道</small>
            </button>
          </div>
          <div v-if="!landmarkBrushItems.length" class="hex-hint">当前层级暂无可用地标，可在目录管理中新增。</div>
        </template>

        <template v-else-if="isPaintMode">
          <h3>资源 · 每格可多种</h3>
          <div class="hex-hint">当前为「{{ mode === 'resource-remove' ? '减资源' : '加资源' }}」模式；仅显示{{ isUnderground ? '地下' : '地表' }}资源。</div>
          <div class="hex-btn-grid">
            <button v-for="r in resourceBrushItems" :key="r.code"
                    :class="['hex-tool', { on: brush === r.code }]"
                    :title="allowedLabels(r)" @click="chooseBrush(mode, r.code)">
              <i class="hex-dot" :style="{ background: r.color }" />{{ r.label }}<small>{{ allowedLabels(r) }}</small>
            </button>
          </div>
        </template>

        <template v-if="isPaintMode && mode !== 'landmark'">
          <h3>笔刷半径</h3>
          <div class="hex-btn-grid">
            <button v-for="n in 3" :key="n" :class="['hex-tool', { on: brushRadius === n }]" @click="brushRadius = n">
              {{ n }} 格
            </button>
          </div>
        </template>
        <div v-else-if="!isPaintMode" class="hex-hint">选择「地形 / 地貌 / 加资源 / 减资源 / 地标」后显示对应笔刷。</div>
      </aside>

      <main class="hex-main">
        <div class="hex-canvas-bar">
          <span>缩放 <b>{{ zoomText }}</b></span>
          <button @click="zoomAt(viewCenter[0], viewCenter[1], 1.2)">＋</button>
          <button @click="zoomAt(viewCenter[0], viewCenter[1], 1 / 1.2)">－</button>
          <button @click="fit">适配</button>
          <label class="hex-view-toggle"><input type="checkbox" v-model="showLandforms" @change="redrawAll"> 地貌符号</label>
          <label class="hex-view-toggle"><input type="checkbox" v-model="showResources" @change="redrawAll"> 资源标记</label>
          <label class="hex-view-toggle"><input type="checkbox" v-model="showLandmarks" @change="render"> 地标</label>
          <label class="hex-view-toggle"><input type="checkbox" v-model="showRivers" @change="redrawAll"> 河流</label>
          <span class="hex-spacer" />
          <span>悬停：<b>{{ hoverText }}</b></span>
        </div>
        <div ref="wrapRef" class="hex-canvas-wrap">
          <canvas ref="canvasRef" @contextmenu.prevent />
          <div v-if="!currentWorld" class="hex-empty">暂无世界，请点击右上角「新建世界」开始绘制。</div>
          <div class="hex-tooltip" :style="tooltipStyle" v-if="tooltipText">{{ tooltipText }}</div>
        </div>
        <div class="hex-status">{{ statusText }}</div>
      </main>

      <aside class="hex-panel hex-right">
        <section v-if="mode === 'settlement' && settlementView" class="hex-section">
          <h3>定居点详情</h3>
          <div class="hex-field">
            <label>名称（失焦保存）</label>
            <el-input size="small" :model-value="settlementView.name"
                      @input="v => onSettlementInput('name', v)" @blur="patchSettlement('name', settlementView.name)" />
          </div>
          <div class="hex-field">
            <label>代号（失焦保存）</label>
            <el-input size="small" :model-value="settlementView.code || ''"
                      @input="v => onSettlementInput('code', v)" @blur="patchSettlement('code', settlementView.code || '')" />
          </div>
          <div class="hex-field">
            <label>规模（选择即保存）</label>
            <el-select size="small" :model-value="settlementView.type" @change="v => patchSettlement('type', v)">
              <el-option v-for="t in SETTLEMENT_TYPES" :key="t.value" :label="t.label" :value="t.value">
                <div class="hex-type-option">
                  <SettlementIcon :type="t.value" :color="t.color" :size="16" />
                  <span>{{ t.label }}</span>
                </div>
              </el-option>
            </el-select>
          </div>
          <div class="hex-field">
            <label>颜色（选择即保存）</label>
            <el-color-picker :model-value="settlementView.color" @change="v => patchSettlement('color', v)" />
          </div>
          <div class="hex-field">
            <label>所属阵营（选择即保存）</label>
            <el-select size="small" clearable :model-value="settlementView.factionId || null"
                       @change="v => patchSettlement('factionId', v || 0)">
              <el-option v-for="f in factions" :key="f.id" :label="f.name" :value="f.id" />
            </el-select>
          </div>
          <div class="hex-field">
            <label>说明（失焦保存）</label>
            <el-input type="textarea" :rows="3" :model-value="settlementView.description || ''"
                      @input="v => onSettlementInput('description', v)" @blur="patchSettlement('description', settlementView.description || '')" />
          </div>
          <div class="hex-autosave" :class="settlementAuto.status.value">{{ AUTOSAVE_STATUS_TEXT[settlementAuto.status.value] || '' }}</div>
          <el-button size="small" type="danger" plain class="hex-wide-btn" @click="onDeleteSettlement">删除定居点</el-button>

          <div class="hex-subhead">定居点统计</div>
          <div v-if="settlementStats">
            <div class="hex-stat-line"><span>成员地块</span><b>{{ settlementStats.tileCount }}</b></div>
            <div class="hex-stat-line"><span>占世界</span><b>{{ (settlementStats.share * 100).toFixed(2) }}%</b></div>
            <div class="hex-hint hex-summary">地形：{{ settlementTerrainSummary }}</div>
            <div class="hex-hint hex-summary">资源：{{ settlementResourceSummary }}</div>
          </div>
          <div v-else class="hex-hint">暂无统计。</div>
        </section>

        <section v-if="mode === 'province' && provinceView" class="hex-section">
          <h3>行省详情</h3>
          <div class="hex-field">
            <label>名称（失焦保存）</label>
            <el-input size="small" :model-value="provinceView.name"
                      @input="v => onProvinceInput('name', v)" @blur="patchProvince('name', provinceView.name)" />
          </div>
          <div class="hex-field">
            <label>代号（失焦保存）</label>
            <el-input size="small" :model-value="provinceView.code || ''"
                      @input="v => onProvinceInput('code', v)" @blur="patchProvince('code', provinceView.code || '')" />
          </div>
          <div class="hex-field">
            <label>类型（选择即保存）</label>
            <el-select size="small" :model-value="provinceView.type" @change="v => patchProvince('type', v)">
              <el-option v-for="t in PROVINCE_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </div>
          <div class="hex-field">
            <label>颜色（选择即保存）</label>
            <el-color-picker :model-value="provinceView.color" @change="v => patchProvince('color', v)" />
          </div>
          <div class="hex-field">
            <label>所属阵营（选择即保存）</label>
            <el-select size="small" clearable :model-value="provinceView.factionId || null"
                       @change="v => patchProvince('factionId', v || 0)">
              <el-option v-for="f in factions" :key="f.id" :label="f.name" :value="f.id" />
            </el-select>
          </div>
          <div class="hex-field">
            <label>说明（失焦保存）</label>
            <el-input type="textarea" :rows="3" :model-value="provinceView.description || ''"
                      @input="v => onProvinceInput('description', v)" @blur="patchProvince('description', provinceView.description || '')" />
          </div>
          <div class="hex-autosave" :class="provinceAuto.status.value">{{ AUTOSAVE_STATUS_TEXT[provinceAuto.status.value] || '' }}</div>
          <el-button size="small" type="danger" plain class="hex-wide-btn" @click="onDeleteProvince">删除行省</el-button>

          <div class="hex-subhead">行省统计</div>
          <div v-if="provinceStats">
            <div class="hex-stat-line"><span>成员地块</span><b>{{ provinceStats.tileCount }}</b></div>
            <div class="hex-stat-line"><span>陆地 / 海域</span><b>{{ provinceLandOcean }}</b></div>
            <div class="hex-stat-line"><span>行省构成</span><b>{{ provinceComposition }}</b></div>
            <div class="hex-stat-line"><span>占世界</span><b>{{ (provinceStats.share * 100).toFixed(2) }}%</b></div>
            <div class="hex-hint hex-summary">地形：{{ terrainSummary }}</div>
            <div class="hex-hint hex-summary">资源：{{ resourceSummary }}</div>
          </div>
          <div v-else class="hex-hint">暂无统计。</div>
        </section>

        <section class="hex-section">
          <h3>地块详情</h3>
          <div v-if="selectedInfo" class="hex-inspector">
            <div class="hex-tile-head">
              地块 <b>({{ selectedInfo.col }}, {{ selectedInfo.row }})</b><br>
              轴坐标 q={{ selectedInfo.q }}, r={{ selectedInfo.row }}
            </div>
            <div class="hex-field">
              <label>地形</label>
              <el-select size="small" :model-value="selectedInfo.terrain" @change="onTerrainChange">
                <el-option v-for="t in catalog.terrains" :key="t.code" :label="t.label" :value="t.code" />
              </el-select>
            </div>
            <div class="hex-field">
              <label>地貌（按地形过滤）</label>
              <el-select size="small" clearable :model-value="selectedInfo.landform || ''" @change="onLandformChange">
                <el-option v-for="l in selectedInfo.allowedLandforms" :key="l.code" :label="l.label" :value="l.code" />
              </el-select>
            </div>
            <div class="hex-field">
              <label>资源（点击芯片移除）</label>
              <div class="hex-chip-row">
                <span v-for="r in selectedInfo.resources" :key="r.code" class="hex-chip" @click="removeResource(r.code)">
                  <i class="hex-dot" :style="{ background: r.color }" />{{ r.label }} ×
                </span>
                <span v-if="!selectedInfo.resources.length" class="hex-hint">无资源</span>
              </div>
            </div>
            <div class="hex-field">
              <label>添加资源（按地形过滤）</label>
              <div class="hex-chip-row">
                <span v-for="r in selectedInfo.allowedResources" :key="r.code" class="hex-chip" @click="addResource(r.code)">
                  + {{ r.label }}
                </span>
              </div>
            </div>
            <div class="hex-field">
              <label>地标（每格至多一个，选择即保存）</label>
              <el-select size="small" clearable :model-value="selectedInfo.landmark || ''" @change="onLandmarkChange">
                <el-option v-for="l in selectedInfo.allowedLandmarks" :key="l.code"
                           :label="`${l.portal ? '⇄ ' : ''}${l.label}`" :value="l.code" />
              </el-select>
            </div>
            <div v-if="selectedInfo.portalLandmark" class="hex-portal-action">
              <div class="hex-hint">{{ selectedInfo.portalLandmark.label }}：可通往{{ isUnderground ? '地表世界' : '对应地下世界' }}</div>
              <el-button size="small" type="warning" plain class="hex-wide-btn" @click="switchLayer(null, true)">
                {{ isUnderground ? '返回地表世界' : '进入地下世界' }}
              </el-button>
            </div>
            <div class="hex-field">
              <label>河流（点击六边形的边切换，选择即保存）</label>
              <div class="hex-river-editor">
                <svg viewBox="0 0 100 96" class="hex-river-svg" aria-label="河流边编辑器">
                  <polygon points="50,4 90,26 90,70 50,92 10,70 10,26" />
                  <line v-for="(e, k) in RIVER_EDGES" :key="k"
                        :x1="e.x1" :y1="e.y1" :x2="e.x2" :y2="e.y2"
                        :class="{ on: !!(selectedInfo.riverEdges & (1 << k)) }"
                        :title="`${e.label}边河流`" @click="toggleRiverEdge(k)" />
                  <text x="50" y="52" text-anchor="middle">{{ selectedInfo.riverEdges ? '河流' : '无' }}</text>
                </svg>
                <div class="hex-river-legend">
                  <span>已选 {{ riverEdgeCount(selectedInfo.riverEdges) }} / 6 条边</span>
                  <span>相邻地块的对应边会自动同步</span>
                </div>
              </div>
            </div>
            <div class="hex-field">
              <label>备注（失焦保存）</label>
              <el-input size="small" :model-value="selectedInfo.note" @input="onNoteInput" @blur="onNoteBlur" placeholder="地块备注" />
            </div>
            <div class="hex-field" v-if="provinces.length">
              <label>所属行省（选择即保存）</label>
              <el-select size="small" :model-value="selectedInfo.provinceId" @change="onTileProvinceChange">
                <el-option label="未划分" :value="0" />
                <el-option v-for="p in provinces" :key="p.id" :label="p.name" :value="p.id" />
              </el-select>
            </div>
            <div class="hex-field" v-if="settlements.length">
              <label>所属定居点（选择即保存）</label>
              <el-select size="small" :model-value="selectedInfo.settlementId" @change="onTileSettlementChange">
                <el-option label="未设置" :value="0" />
                <el-option v-for="s in settlements" :key="s.id" :label="`${settlementRank(s.type)} · ${s.name}`" :value="s.id" />
              </el-select>
            </div>
          </div>
          <div v-else class="hex-hint">点击任意地块查看详情。</div>
        </section>

        <section v-if="mode !== 'province' && mode !== 'settlement'" class="hex-section">
          <h3>统计</h3>
          <div class="hex-stat-line" v-for="s in stats" :key="s.code">
            <span><i class="hex-swatch" :style="{ background: s.color }" />{{ s.label }}</span><b>{{ s.count }}</b>
          </div>
          <div class="hex-stat-line"><span>有地貌</span><b>{{ landformCount }}</b></div>
          <div class="hex-stat-line"><span>资源条目</span><b>{{ resourceCount }}</b></div>
          <div class="hex-stat-line"><span>地标</span><b>{{ landmarkCount }}</b></div>
          <div class="hex-stat-line"><span>其中通道</span><b>{{ portalCount }}</b></div>
        </section>
        <div class="hex-footnote">地形变更时自动清除不匹配的地貌与资源；保存按停止绘制后 250ms 批量提交。</div>
      </aside>
    </div>

    <el-drawer v-model="catalogOpen" class="catalog-drawer" title="地形 / 地貌 / 资源 / 地标 / 地下目录管理" size="760px">
      <div class="catalog-manager">
        <div class="hex-hint">目录为全地图共用的定义：新增后即可在左侧笔刷中使用；代码与地图槽位创建后不可修改。<b>层级</b>决定条目属于地表、地下或两界通用；<b>通道地标</b>用于地表与地下世界之间往返。<b>地图显示</b>：地形=整格底色，地貌=格中心符号，资源=格下方彩色圆点，地标=带符号的徽章；左侧预览为对应的等距立体模型，方便直观辨认。</div>
        <el-tabs v-model="catalogTab">
          <el-tab-pane label="地形" name="terrain">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('terrain')">新增地形</el-button>
              <span class="hex-hint">共 {{ surfaceItems('terrains').length }} 种</span>
            </div>
            <div class="catalog-list">
              <div v-for="t in surfaceItems('terrains')" :key="t.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, t, 'terrain')" class="catalog-map-icon" />
                  <small>地形模型</small>
                </div>
                <div class="catalog-main">
                  <b>{{ t.label }}</b><small>{{ t.code }}</small>
                  <span v-if="t.description">{{ t.description }}</span>
                </div>
                <span class="catalog-display">底色 #{{ (t.color || '').replace('#', '').toUpperCase() }}</span>
                <el-button size="small" @click="openCatalogEditor('terrain', t)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('terrain', t)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="地貌" name="landform">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('landform')">新增地貌</el-button>
              <span class="hex-hint">共 {{ surfaceItems('landforms').length }} 种；每格至多一种地貌</span>
            </div>
            <div class="catalog-list">
              <div v-for="l in surfaceItems('landforms')" :key="l.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, l, 'landform')" class="catalog-map-icon"
                          :class="{ off: l.showOnMap === false }" />
                  <small>{{ l.showOnMap === false ? '地图隐藏' : '地貌模型' }}</small>
                </div>
                <div class="catalog-main">
                  <b>{{ l.label }}</b><small>{{ l.code }}</small>
                  <span>适用：{{ allowedLabels(l) }}</span>
                  <span v-if="l.description">{{ l.description }}</span>
                </div>
                <span class="catalog-display">{{ l.showOnMap === false ? '已隐藏' : '地图符号' }}</span>
                <el-button size="small" @click="openCatalogEditor('landform', l)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('landform', l)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="资源" name="resource">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('resource')">新增资源</el-button>
              <span class="hex-hint">共 {{ surfaceItems('resources').length }} 种，每界各限 31 种</span>
            </div>
            <div class="catalog-list">
              <div v-for="r in surfaceItems('resources')" :key="r.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, r, 'resource')" class="catalog-map-icon"
                          :class="{ off: r.showOnMap === false }" />
                  <small>{{ r.showOnMap === false ? '地图隐藏' : '资源模型' }}</small>
                </div>
                <div class="catalog-main">
                  <b>{{ r.label }}</b><small>{{ r.code }}</small>
                  <span>适用：{{ allowedLabels(r) }}</span>
                  <span v-if="r.description">{{ r.description }}</span>
                </div>
                <span class="catalog-display">{{ r.showOnMap === false ? '已隐藏' : '圆点标记' }}</span>
                <el-button size="small" @click="openCatalogEditor('resource', r)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('resource', r)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="地标" name="landmark">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('landmark')">新增地标</el-button>
              <span class="hex-hint">共 {{ catalog.landmarks.length }} 种；每格至多一个地标，通道地标可往返两界</span>
            </div>
            <div class="catalog-list">
              <div v-for="l in catalog.landmarks" :key="l.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, l, 'landmark')" class="catalog-map-icon"
                          :class="{ off: l.showOnMap === false }" />
                  <small>{{ l.showOnMap === false ? '地图隐藏' : '地标模型' }}</small>
                </div>
                <div class="catalog-main">
                  <b>{{ l.label }}</b><small>{{ l.code }}</small>
                  <span>层级：{{ layerLabel(l.layer) }}<b v-if="l.portal"> · 通道</b></span>
                  <span>适用：{{ allowedLabels(l) }}</span>
                  <span v-if="l.description">{{ l.description }}</span>
                </div>
                <span class="catalog-display">{{ l.showOnMap === false ? '已隐藏' : '地图徽章' }}</span>
                <el-button size="small" @click="openCatalogEditor('landmark', l)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('landmark', l)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="地下地形" name="u-terrain">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('terrain', null, 'UNDERGROUND')">新增地下地形</el-button>
              <span class="hex-hint">共 {{ undergroundItems('terrains').length }} 种</span>
            </div>
            <div class="catalog-list">
              <div v-for="t in undergroundItems('terrains')" :key="t.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, t, 'terrain')" class="catalog-map-icon" />
                  <small>地形模型</small>
                </div>
                <div class="catalog-main"><b>{{ t.label }}</b><small>{{ t.code }}</small><span v-if="t.description">{{ t.description }}</span></div>
                <span class="catalog-display">地下底色</span>
                <el-button size="small" @click="openCatalogEditor('terrain', t, 'UNDERGROUND')">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('terrain', t)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="地下地貌" name="u-landform">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('landform', null, 'UNDERGROUND')">新增地下地貌</el-button>
              <span class="hex-hint">共 {{ undergroundItems('landforms').length }} 种</span>
            </div>
            <div class="catalog-list">
              <div v-for="l in undergroundItems('landforms')" :key="l.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, l, 'landform')" class="catalog-map-icon"
                          :class="{ off: l.showOnMap === false }" />
                  <small>{{ l.showOnMap === false ? '地图隐藏' : '地貌模型' }}</small>
                </div>
                <div class="catalog-main"><b>{{ l.label }}</b><small>{{ l.code }}</small><span>适用：{{ allowedLabels(l) }}</span></div>
                <el-button size="small" @click="openCatalogEditor('landform', l, 'UNDERGROUND')">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('landform', l)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="地下资源" name="u-resource">
            <div class="catalog-toolbar">
              <el-button size="small" type="primary" plain @click="openCatalogEditor('resource', null, 'UNDERGROUND')">新增地下资源</el-button>
              <span class="hex-hint">共 {{ undergroundItems('resources').length }} 种</span>
            </div>
            <div class="catalog-list">
              <div v-for="r in undergroundItems('resources')" :key="r.code" class="catalog-row">
                <div class="catalog-preview">
                  <canvas :ref="el => paintCatalogIcon(el, r, 'resource')" class="catalog-map-icon"
                          :class="{ off: r.showOnMap === false }" />
                  <small>{{ r.showOnMap === false ? '地图隐藏' : '资源模型' }}</small>
                </div>
                <div class="catalog-main"><b>{{ r.label }}</b><small>{{ r.code }}</small><span>适用：{{ allowedLabels(r) }}</span></div>
                <el-button size="small" @click="openCatalogEditor('resource', r, 'UNDERGROUND')">编辑</el-button>
                <el-button size="small" type="danger" plain @click="askDeleteCatalog('resource', r)">删除</el-button>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>

    <el-dialog v-model="genDialogOpen" title="重新生成世界地图" width="540px"
               :close-on-click-modal="false" class="gen-dialog">
      <div v-if="currentWorld" class="gen-dialog-body">
        <div class="hex-hint gen-target">
          目标：{{ currentWorld.name }}（{{ isUnderground ? '地下世界' : '地表世界' }}，
          {{ currentWorld.cols }} × {{ currentWorld.rows }} = {{ tileCount }} 地块）
        </div>
        <el-form label-width="92px" size="small">
          <el-form-item label="列数 × 行数">
            <div class="gen-size-row">
              <el-input-number v-model="genCols" :min="1" :max="400" :controls="false" :disabled="isUnderground" />
              <span>×</span>
              <el-input-number v-model="genRows" :min="1" :max="400" :controls="false" :disabled="isUnderground" />
            </div>
            <span v-if="isUnderground" class="hex-hint">地下世界与地表同尺寸，不可单独修改。</span>
          </el-form-item>
          <el-form-item label="生成种子">
            <el-input v-model="genSeed" placeholder="生成种子">
              <template #append>
                <el-button title="生成随机种子" @click="randomizeSeed">随机</el-button>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="自动编组">
            <div class="gen-options">
              <el-checkbox v-model="autoProvinces" title="按新地形自动重新划分行省，替换原有行省定义与归属">
                自动划省
              </el-checkbox>
              <el-checkbox v-model="autoSettlements" title="按新地形自动生成四级定居点，替换原有定居点定义与归属">
                自动生成定居点
              </el-checkbox>
            </div>
          </el-form-item>
        </el-form>
        <div class="hex-hint gen-warning">
          重新生成会清空当前层级的全部手绘修改；未勾选自动编组时，原有行省 / 定居点定义保留但成员归属清空。
          {{ isUnderground ? '地表世界不受影响。' : '对应的地下世界会按派生种子同步重建。' }}
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="genDialogOpen = false">取消</el-button>
        <el-button size="small" type="warning" :loading="generating" @click="onGenerate">开始生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="catalogEditorOpen" class="catalog-dialog" :title="catalogEditorTitle" width="520px">
      <el-form :model="catalogForm" label-width="96px" size="small">
        <el-form-item label="代码">
          <el-input v-model="catalogForm.code" :disabled="catalogEditing" placeholder="如 VERDANT_FOREST" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="catalogForm.label" placeholder="显示名称" />
        </el-form-item>
        <el-form-item label="所属层级">
          <el-select v-model="catalogForm.layer" style="width: 100%">
            <el-option label="地表世界" value="SURFACE" />
            <el-option label="地下世界" value="UNDERGROUND" />
            <el-option v-if="catalogKind !== 'terrain'" label="两界通用" value="BOTH" />
          </el-select>
          <span class="catalog-color-text">{{ layerLabel(catalogForm.layer) }}</span>
        </el-form-item>
        <el-form-item v-if="catalogKind === 'landmark'" label="通道地标">
          <el-switch v-model="catalogForm.portal" />
          <span class="catalog-color-text">{{ catalogForm.portal ? '可往返地表与地下' : '普通地标' }}</span>
        </el-form-item>
        <el-form-item v-if="catalogKind !== 'landform'" label="颜色">
          <el-color-picker v-model="catalogForm.color" />
          <span class="catalog-color-text">{{ catalogForm.color }}</span>
        </el-form-item>
        <el-form-item v-if="catalogKind !== 'terrain'" label="地图符号">
          <el-input v-model="catalogForm.symbol" maxlength="4" placeholder="1-4 个字符，如 林 / 铁；留空用内置图案" />
        </el-form-item>
        <el-form-item v-if="catalogKind !== 'terrain'" label="地图显示">
          <el-switch v-model="catalogForm.showOnMap" />
          <span class="catalog-color-text">{{ catalogForm.showOnMap ? '绘制标记' : '隐藏标记' }}</span>
        </el-form-item>
        <el-form-item v-if="catalogKind !== 'terrain'" label="允许地形">
          <el-select v-model="catalogForm.allowedTerrains" multiple filterable placeholder="选择可用地形" style="width: 100%">
            <el-option v-for="t in catalogTerrainOptions" :key="t.code" :label="t.label" :value="t.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="catalogForm.description" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="catalogEditorOpen = false">取消</el-button>
        <el-button size="small" type="primary" :loading="catalogSaving" @click="saveCatalogItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="catalogDeleteOpen" :title="catalogDeleteTitle" width="440px">
      <div class="catalog-delete-body" v-if="catalogDeleteTarget">
        <p>确定删除「{{ catalogDeleteTarget.label }}」（{{ catalogDeleteTarget.code }}）吗？</p>
        <div v-if="catalogKind === 'terrain'" class="hex-field">
          <label>替换地形（该地形被地块使用时必选）</label>
          <el-select v-model="catalogDeleteReplacement" clearable placeholder="选择替换地形" style="width: 100%">
            <el-option v-for="t in catalog.terrains" :key="t.code" :label="t.label" :value="t.code"
                       :disabled="t.code === catalogDeleteTarget.code" />
          </el-select>
        </div>
        <div class="hex-hint">
          {{ catalogKind === 'terrain'
            ? '被使用的地块会改为替换地形，地貌、资源与地标中不再兼容的标记也会被清掉；其他目录项的适用地形会同步修正。'
            : '所有地块上的该地貌 / 资源 / 地标标记会被清除，地块本身不删除。' }}
          槽位不会回收复用。
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="catalogDeleteOpen = false">取消</el-button>
        <el-button size="small" type="danger" :loading="catalogDeleting" @click="confirmDeleteCatalog">删除</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'

const emit = defineEmits(['open-settlement-map'])
import { ElMessage, ElMessageBox } from 'element-plus'
import { RefreshRight } from '@element-plus/icons-vue'
import { listFactions } from '../api/faction'
import {
  getWorldCatalog, createCatalogItem, updateCatalogItem, deleteCatalogItem, listWorlds, createWorld,
  updateWorld, deleteWorld, ensureUndergroundWorld, getWorldTiles, batchUpdateWorldTiles, generateWorld,
  listProvinces, createProvince, updateProvince,
  deleteProvince, updateProvinceTiles, getProvinceStats,
  listSettlements, createSettlement, updateSettlement, deleteSettlement,
  updateSettlementTiles, getSettlementStats
} from '../api/worldMap'
import SettlementIcon from '../components/SettlementIcon.vue'
import { createAutoCreator, createAutoSaver, AUTOSAVE_STATUS_TEXT } from '../utils/autosave'
import {
  hexCenter, hexCorners, worldSize, pickHex, hexDistance, brushCells, allowedFor, labelOf, neighborsOf
} from '../utils/worldMapGeometry'
import { drawSettlementIcon } from '../utils/settlementIcons'
import { paintCatalogModel, getTerrainModelSprite, clearTerrainModelSprites } from '../utils/catalogModels'

const RADIUS = 8.2
/** 六条边与 neighborsOf 的顺序一致：右上、右、右下、左下、左、左上 */
const RIVER_EDGES = [
  { x1: 50, y1: 4, x2: 90, y2: 26, label: '右上' },
  { x1: 90, y1: 26, x2: 90, y2: 70, label: '右' },
  { x1: 90, y1: 70, x2: 50, y2: 92, label: '右下' },
  { x1: 50, y1: 92, x2: 10, y2: 70, label: '左下' },
  { x1: 10, y1: 70, x2: 10, y2: 26, label: '左' },
  { x1: 10, y1: 26, x2: 50, y2: 4, label: '左上' }
]
const OCEAN_TERRAINS = new Set(['COAST', 'DEEP_SEA', 'TRENCH', 'MID_OCEAN_RIDGE'])
const MODES = [
  { value: 'inspect', label: '查看' },
  { value: 'terrain', label: '地形' },
  { value: 'landform', label: '地貌' },
  { value: 'resource-add', label: '加资源' },
  { value: 'resource-remove', label: '减资源' },
  { value: 'landmark', label: '地标' },
  { value: 'province', label: '行省' },
  { value: 'settlement', label: '定居点' }
]
const PROVINCE_TYPES = [
  { value: 'PROVINCE', label: '行省' },
  { value: 'CAPITAL', label: '首都区' },
  { value: 'AUTONOMY', label: '自治区' },
  { value: 'COLONY', label: '殖民地' },
  { value: 'FRONTIER', label: '边疆区' }
]
/** 定居点规模由小到大；rank 用于列表徽标与符号大小 */
const SETTLEMENT_TYPES = [
  { value: 'VILLAGE', label: '村庄', rank: 1, color: '#a8875c', mark: 3.6 },
  { value: 'TOWN', label: '乡镇', rank: 2, color: '#c99a4e', mark: 4.8 },
  { value: 'CITY', label: '城市', rank: 3, color: '#cf6d4a', mark: 6.2 },
  { value: 'CITY_CLUSTER', label: '城市群', rank: 4, color: '#a163b5', mark: 8 }
]
function settlementRank (type) {
  return ({ VILLAGE: '村', TOWN: '镇', CITY: '市', CITY_CLUSTER: '群' })[type] || '村'
}
function settlementMeta (type) {
  return SETTLEMENT_TYPES.find((t) => t.value === type) || SETTLEMENT_TYPES[0]
}
function riverEdgeCount (mask) {
  let n = 0
  for (let k = 0; k < 6; k++) if (mask & (1 << k)) n++
  return n
}

const catalog = ref({ terrains: [], landforms: [], resources: [], landmarks: [] })
const catalogOpen = ref(false)
const catalogTab = ref('terrain')
const catalogEditorOpen = ref(false)
const catalogEditing = ref(false)
const catalogKind = ref('terrain')
const catalogSaving = ref(false)
const catalogForm = ref({ code: '', label: '', color: '#8f9ba8', allowedTerrains: [], description: '', symbol: '', showOnMap: true, layer: 'SURFACE', portal: false })
const catalogDeleteOpen = ref(false)
const catalogDeleteTarget = ref(null)
const catalogDeleteReplacement = ref('')
const catalogDeleting = ref(false)
const worlds = ref([])
const currentWorldId = ref(null)
const nameDraft = ref('')
const deleting = ref(false)
const switchingLayer = ref(false)
const genDialogOpen = ref(false)
const genCols = ref(60)
const genRows = ref(30)
const genSeed = ref('')
const autoProvinces = ref(false)
const autoSettlements = ref(false)
const generating = ref(false)
const showLandforms = ref(true)
const showResources = ref(true)
const showLandmarks = ref(true)
const showRivers = ref(true)
const renderStyle = ref('2d')
const mode = ref('inspect')
const brush = ref(null)
const brushRadius = ref(1)
const selected = ref(null)
const hover = ref(null)
const hoverText = ref('—')
const tooltipText = ref('')
const tooltipStyle = ref({ left: '0px', top: '0px' })
const zoomText = ref('100%')
const saveStatus = ref('idle')
const dirtyCount = ref(0)
const revision = ref(0)
const statsRevision = ref(0)

// 行省
const provinces = ref([])
const selectedProvinceId = ref(null)
const provinceEdits = ref({})
const provincePatch = ref({})
const provinceBrush = ref('ADD')
const provinceRadius = ref(1)
const showProvinces = ref(true)
const showBorders = ref(true)
const provinceSaveStatus = ref('idle')
const provinceDirtyCount = ref(0)
const provinceStats = ref(null)
const factions = ref([])
const deletingProvince = ref(false)

// 定居点
const settlements = ref([])
const selectedSettlementId = ref(null)
const settlementEdits = ref({})
const settlementPatch = ref({})
const settlementBrush = ref('ADD')
const settlementRadius = ref(1)
const showSettlements = ref(true)
const showSettlementBorders = ref(true)
const showSettlementLabels = ref(true)
/** 选中定居点时是否同时把地图平移居中：true=高亮并居中，false=仅高亮 */
const centerOnSettlementSelect = ref(true)
const settlementSaveStatus = ref('idle')
const settlementDirtyCount = ref(0)
const settlementStats = ref(null)
const deletingSettlement = ref(false)

const canvasRef = ref(null)
const wrapRef = ref(null)
let activeWorldId = null
let offscreen = null
let octx = null
let ctx = null
let observer = null
let terrain = new Uint8Array(0)
let landform = new Int16Array(0)
let rmask = new Uint32Array(0)
// 地标稀疏且每格至多一个，直接用代码数组保存；landmarkCells 供绘制与通道跳转使用
let landmarkCodes = []
let landmarkCells = []
let riverEdges = new Uint8Array(0)
let provinceOf = new Uint32Array(0)
let settlementOf = new Uint32Array(0)
let notes = []
let terrainIndex = {}
let landformIndex = {}
let resourceIndex = {}
let terrainBySlot = {}
let landformBySlot = {}
let resourceBySlot = {}
let cols = 0
let rows = 0
let total = 0
let size = [0, 0]
const view = { zoom: 1, tx: 0, ty: 0 }
let painting = false
let panning = false
let spaceDown = false
let panStart = null
const dirty = new Map()
let saveTimer = null
let saveQueue = Promise.resolve()
const provinceDirty = new Map()
let provinceSaveTimer = null
let provinceSaveQueue = Promise.resolve()
let provinceColor = new Map()
let provinceFirst = new Map()
let provinceCells = new Map()
const settlementDirty = new Map()
let settlementSaveTimer = null
let settlementSaveQueue = Promise.resolve()
let settlementColor = new Map()
let settlementType = new Map()
let settlementCenter = new Map()
let settlementCellCount = new Map()
/** 每个定居点 ID -> 成员格子索引数组，供选中时高亮定位（避免每帧全图遍历） */
let settlementCellsOf = new Map()

const currentWorld = computed(() => worlds.value.find((w) => w.id === currentWorldId.value) || null)
/** 下拉框只列地表世界；地下世界通过顶部标签切换，避免两界地图混在同一列表里 */
const surfaceWorlds = computed(() => worlds.value.filter((w) => w.surfaceWorldId == null && w.layer !== 'UNDERGROUND'))
const selectedWorldId = computed({
  get: () => {
    const w = currentWorld.value
    if (!w) return null
    return isUnderground.value ? w.surfaceWorldId : w.id
  },
  set: async (id) => {
    if (!id) return
    currentWorldId.value = id
    await selectWorld()
  }
})
const tileCount = computed(() => (currentWorld.value ? currentWorld.value.cols * currentWorld.value.rows : 0))
const isPaintMode = computed(() => ['terrain', 'landform', 'resource-add', 'resource-remove', 'landmark'].includes(mode.value))
const isUnderground = computed(() => !!currentWorld.value &&
  (currentWorld.value.layer === 'UNDERGROUND' || currentWorld.value.surfaceWorldId != null))
const viewCenter = computed(() => [wrapRef.value?.clientWidth / 2 || 400, wrapRef.value?.clientHeight / 2 || 300])
const activeLayer = computed(() => (isUnderground.value ? 'UNDERGROUND' : 'SURFACE'))
const mapBg = computed(() => (isUnderground.value ? '#15141d' : '#e8dec9'))
const canvasBg = computed(() => (isUnderground.value ? '#0f0e15' : '#ded3bd'))

/** 双层级条目（BOTH）在两界都显示 */
function inLayer (item, layer = activeLayer.value) {
  return !!item && (item.layer == null || item.layer === layer || item.layer === 'BOTH')
}
function layerLabel (layer) {
  return ({ SURFACE: '地表', UNDERGROUND: '地下', BOTH: '两界通用' })[layer] || '地表'
}
function undergroundItems (kind) {
  return (catalog.value[kind] || []).filter((item) => item.layer === 'UNDERGROUND')
}
function surfaceItems (kind) {
  return (catalog.value[kind] || []).filter((item) => item.layer !== 'UNDERGROUND')
}
const terrainBrushItems = computed(() => catalog.value.terrains.filter((t) => inLayer(t)))
const landformBrushItems = computed(() => catalog.value.landforms.filter((l) => inLayer(l)))
const resourceBrushItems = computed(() => catalog.value.resources.filter((r) => inLayer(r)))
const landmarkBrushItems = computed(() => catalog.value.landmarks.filter((l) => inLayer(l)))
const catalogTerrainOptions = computed(() => catalog.value.terrains.filter((t) => {
  const layer = catalogForm.value.layer || 'SURFACE'
  return layer === 'BOTH' || t.layer === layer
}))

const selectedInfo = computed(() => {
  revision.value
  if (!selected.value || !total) return null
  const col = selected.value[0]
  const row = selected.value[1]
  const i = row * cols + col
  const tcode = terrainBySlot[terrain[i]]?.code || ''
  const lcode = landform[i] >= 0 ? landformBySlot[landform[i]]?.code : null
  const resources = []
  catalog.value.resources.forEach((r, k) => {
    if (rmask[i] & (1 << k)) resources.push(r)
  })
  const landmarkCode = landmarkCodes[i] || ''
  return {
    col, row, q: col - (row - (row & 1)) / 2,
    terrain: tcode, landform: lcode, resources, note: notes[i] || '',
    landmark: landmarkCode, riverEdges: riverEdges[i] || 0,
    portalLandmark: catalog.value.landmarks.find((l) => l.code === landmarkCode && l.portal) || null,
    provinceId: provinceOf[i] || 0, settlementId: settlementOf[i] || 0,
    allowedLandforms: allowedFor(catalog.value, 'landforms', tcode).filter((l) => inLayer(l)),
    allowedResources: allowedFor(catalog.value, 'resources', tcode).filter((r) => inLayer(r)),
    allowedLandmarks: allowedFor(catalog.value, 'landmarks', tcode).filter((l) => inLayer(l))
  }
})

const stats = computed(() => {
  statsRevision.value
  const counts = {}
  const layers = catalog.value.terrains.filter(inLayer)
  layers.forEach((t) => { counts[t.code] = 0 })
  for (let i = 0; i < total; i++) {
    const code = terrainBySlot[terrain[i]]?.code
    if (code) counts[code] = (counts[code] || 0) + 1
  }
  return layers.map((t) => ({ code: t.code, label: t.label, color: t.color, count: counts[t.code] || 0 }))
    .sort((a, b) => b.count - a.count).slice(0, 8)
})
const landformCount = computed(() => {
  statsRevision.value
  let n = 0
  for (let i = 0; i < total; i++) if (landform[i] >= 0) n++
  return n
})
const resourceCount = computed(() => {
  statsRevision.value
  let n = 0
  for (let i = 0; i < total; i++) for (let k = 0; k < catalog.value.resources.length; k++) if (rmask[i] & (1 << k)) n++
  return n
})
const landmarkCount = computed(() => {
  statsRevision.value
  return landmarkCells.length
})
const portalCount = computed(() => {
  statsRevision.value
  const portals = new Set(catalog.value.landmarks.filter((l) => l.portal).map((l) => l.code))
  return landmarkCells.filter((i) => portals.has(landmarkCodes[i])).length
})
const catalogEditorTitle = computed(() => ({
  terrain: catalogEditing.value ? '编辑地形' : '新增地形',
  landform: catalogEditing.value ? '编辑地貌' : '新增地貌',
  resource: catalogEditing.value ? '编辑资源' : '新增资源',
  landmark: catalogEditing.value ? '编辑地标' : '新增地标'
}[catalogKind.value] || '目录项'))
const catalogDeleteTitle = computed(() => ({
  terrain: '删除地形', landform: '删除地貌', resource: '删除资源', landmark: '删除地标'
}[catalogKind.value] || '删除目录项'))

const provinceStatusText = computed(() => ({
  idle: '就绪', pending: '缓冲中', saving: '正在提交…', saved: '已保存', error: '提交失败'
}[provinceSaveStatus.value] || '就绪'))

const settlementStatusText = computed(() => ({
  idle: '就绪', pending: '缓冲中', saving: '正在提交…', saved: '已保存', error: '提交失败'
}[settlementSaveStatus.value] || '就绪'))

const provinceView = computed(() => {
  const p = provinces.value.find((item) => item.id === selectedProvinceId.value)
  return p ? { ...p, ...provinceEdits.value } : null
})

const settlementView = computed(() => {
  const s = settlements.value.find((item) => item.id === selectedSettlementId.value)
  return s ? { ...s, ...settlementEdits.value } : null
})

/** 兼容旧接口：优先用服务端拆分字段，缺失时按地形目录回算 */
const provinceLandOcean = computed(() => {
  const s = provinceStats.value
  if (!s) return '—'
  let ocean = s.oceanTiles
  if (ocean == null) {
    ocean = Object.entries(s.terrain || {}).reduce((n, [code, count]) =>
      n + (OCEAN_TERRAINS.has(code) ? count : 0), 0)
  }
  return `${(s.tileCount || 0) - ocean} / ${ocean}`
})

const provinceComposition = computed(() => {
  const [land, ocean] = String(provinceLandOcean.value).split(' / ').map(Number)
  if (land > 0 && ocean > 0) return '陆海混合'
  return ocean > 0 ? '海域行省' : (land > 0 ? '内陆行省' : '—')
})

const terrainSummary = computed(() => {
  const s = provinceStats.value
  if (!s) return '—'
  return Object.entries(s.terrain || {}).sort((a, b) => b[1] - a[1]).slice(0, 5)
    .map(([code, n]) => `${labelOf(catalog.value, 'terrains', code)} ${n}`).join('、') || '—'
})

const resourceSummary = computed(() => {
  const s = provinceStats.value
  if (!s) return '—'
  return Object.entries(s.resources || {}).sort((a, b) => b[1] - a[1]).slice(0, 6)
    .map(([code, n]) => `${labelOf(catalog.value, 'resources', code)} ${n}`).join('、') || '—'
})

const settlementTerrainSummary = computed(() => {
  const s = settlementStats.value
  if (!s) return '—'
  return Object.entries(s.terrain || {}).sort((a, b) => b[1] - a[1]).slice(0, 5)
    .map(([code, n]) => `${labelOf(catalog.value, 'terrains', code)} ${n}`).join('、') || '—'
})

const settlementResourceSummary = computed(() => {
  const s = settlementStats.value
  if (!s) return '—'
  return Object.entries(s.resources || {}).sort((a, b) => b[1] - a[1]).slice(0, 6)
    .map(([code, n]) => `${labelOf(catalog.value, 'resources', code)} ${n}`).join('、') || '—'
})

const statusText = computed(() => {
  const prefix = {
    idle: '就绪', pending: '缓冲中', saving: '正在批量提交…', saved: '已批量保存', error: '上次提交失败'
  }[saveStatus.value] || '就绪'
  return `${prefix} · 待提交 ${dirtyCount.value} 个地块 · 行省 ${provinceStatusText.value}（${provinceDirtyCount.value} 格）` +
    ` · 定居点 ${settlementStatusText.value}（${settlementDirtyCount.value} 格）`
})

const worldNameAuto = createAutoSaver({
  label: '世界名称',
  read: () => (activeWorldId ? nameDraft.value : null),
  validate: (value) => {
    if (!value || !value.trim()) return '世界名称不能为空'
    if (value.trim().length > 80) return '世界名称不能超过 80 个字符'
    return true
  },
  build: (value) => ({ name: value.trim() }),
  // 用当前已加载的世界 ID，避免改名提交与下拉切换同时发生时改错世界
  save: (payload) => updateWorld(activeWorldId ?? currentWorldId.value, payload),
  onSaved: (saved) => {
    const index = worlds.value.findIndex((w) => w.id === saved.id)
    if (index >= 0) worlds.value.splice(index, 1, saved)
    if (saved.id === activeWorldId) nameDraft.value = saved.name
  }
})
const worldNameStatusText = computed(() => AUTOSAVE_STATUS_TEXT[worldNameAuto.status.value] || '')

const provinceAuto = createAutoSaver({
  label: '行省',
  read: () => {
    if (!activeWorldId || !selectedProvinceId.value || !Object.keys(provincePatch.value).length) return null
    return provincePatch.value
  },
  validate: (patch) => {
    if ('name' in patch && !String(patch.name || '').trim()) return '行省名称不能为空'
    if ('color' in patch && !/^#[0-9a-fA-F]{6}$/.test(patch.color || '')) return '颜色格式不正确'
    return true
  },
  build: (patch) => patch,
  save: (patch) => updateProvince(activeWorldId, selectedProvinceId.value, patch),
  onSaved: (saved) => {
    const index = provinces.value.findIndex((p) => p.id === saved.id)
    if (index >= 0) provinces.value.splice(index, 1, saved)
    provinceEdits.value = {}
    provincePatch.value = {}
    buildProvinceColorMap()
    redrawAll()
  }
})

const provinceCreator = createAutoCreator({
  label: '行省',
  create: () => createProvince(activeWorldId, { name: '新行省 ' + String(Date.now()).slice(-5) }),
  onCreated: async (created) => {
    await loadProvinces(created.id)
    mode.value = 'province'
    provinceBrush.value = 'ADD'
    await loadProvinceStats()
  }
})

const settlementAuto = createAutoSaver({
  label: '定居点',
  read: () => {
    if (!activeWorldId || !selectedSettlementId.value || !Object.keys(settlementPatch.value).length) return null
    return settlementPatch.value
  },
  validate: (patch) => {
    if ('name' in patch && !String(patch.name || '').trim()) return '定居点名称不能为空'
    if ('color' in patch && !/^#[0-9a-fA-F]{6}$/.test(patch.color || '')) return '颜色格式不正确'
    return true
  },
  build: (patch) => patch,
  save: (patch) => updateSettlement(activeWorldId, selectedSettlementId.value, patch),
  onSaved: (saved) => {
    const index = settlements.value.findIndex((s) => s.id === saved.id)
    if (index >= 0) settlements.value.splice(index, 1, saved)
    settlementEdits.value = {}
    settlementPatch.value = {}
    buildSettlementColorMap()
    render()
  }
})

const settlementCreator = createAutoCreator({
  label: '定居点',
  create: () => createSettlement(activeWorldId, {
    name: '新定居点 ' + String(Date.now()).slice(-5), type: 'VILLAGE'
  }),
  onCreated: async (created) => {
    await loadSettlements(created.id)
    mode.value = 'settlement'
    settlementBrush.value = 'ADD'
    await loadSettlementStats()
  }
})

function patchSettlementFields (patch) {
  settlementPatch.value = { ...settlementPatch.value, ...patch }
  settlementEdits.value = { ...settlementEdits.value, ...patch }
  settlementAuto.commit()
}

function patchSettlement (field, value) {
  patchSettlementFields({ [field]: value })
}

/** 输入时只回显，不提交；失焦时由 patchSettlement 统一提交。 */
function onSettlementInput (field, value) {
  settlementEdits.value = { ...settlementEdits.value, [field]: value }
}

function patchProvinceFields (patch) {
  provincePatch.value = { ...provincePatch.value, ...patch }
  provinceEdits.value = { ...provinceEdits.value, ...patch }
  provinceAuto.commit()
}

function patchProvince (field, value) {
  patchProvinceFields({ [field]: value })
}

/** 输入过程中只更新本地回显、不提交；失焦时由 patchProvince 统一提交。
 *  el-input 用 :model-value 单向绑定时，必须同步回显值，否则组件重渲染会把输入弹回。 */
function onProvinceInput (field, value) {
  provinceEdits.value = { ...provinceEdits.value, [field]: value }
}

function indexCatalog () {
  terrainIndex = {}
  landformIndex = {}
  resourceIndex = {}
  terrainBySlot = {}
  landformBySlot = {}
  resourceBySlot = {}
  catalog.value.terrains.forEach((t, i) => {
    const slot = Number.isInteger(t.slot) ? t.slot : i
    terrainIndex[t.code] = slot
    terrainBySlot[slot] = t
  })
  catalog.value.landforms.forEach((l, i) => {
    const slot = Number.isInteger(l.slot) ? l.slot : i
    landformIndex[l.code] = slot
    landformBySlot[slot] = l
  })
  catalog.value.resources.forEach((r, i) => {
    const slot = Number.isInteger(r.slot) ? r.slot : i
    resourceIndex[r.code] = slot
    resourceBySlot[slot] = r
  })
}

/** 内置地貌的默认符号；自定义地貌可在目录管理里填写 symbol 覆盖 */
const BUILTIN_GLYPHS = {
  FOREST: '林', RAINFOREST: '森', GRASSLAND: '草', WOODLAND: '木', STONE_FOREST: '石',
  SNOWCAP: '雪', GLACIER: '冰', CRATER: '坑', LAVA_FIELD: '熔', ASH_FIELD: '灰',
  REED: '苇', RAPIDS: '湍', REEF: '礁', ATOLL: '环', WETLAND: '沼'
}
function catalogGlyph (item) {
  return item?.symbol || BUILTIN_GLYPHS[item?.code] || '形'
}

/** 目录列表里的图标用与地图相同的绘制函数生成，保证预览即所见 */
/** 目录列表中的预览图：与地图符号解耦，改为按条目代码绘制等距立体模型。 */
function paintCatalogIcon (canvas, item, kind) {
  paintCatalogModel(canvas, item, kind, 48)
}

function allowedLabels (item) {
  return (item.allowedTerrains || []).map((c) => labelOf(catalog.value, 'terrains', c)).join('/')
}

function chooseMode (value) {
  if (mode.value === 'province' && value !== 'province') {
    flushProvinces()
    provinceAuto.reset()
    provinceEdits.value = {}
    provincePatch.value = {}
  }
  if (mode.value === 'settlement' && value !== 'settlement') {
    flushSettlements()
    settlementAuto.reset()
    settlementEdits.value = {}
    settlementPatch.value = {}
  }
  mode.value = value
  if (!isPaintMode.value && value !== 'province' && value !== 'settlement') brush.value = null
}

function chooseBrush (value, code) {
  mode.value = value
  brush.value = code
  brushRadius.value = 1
}

async function loadCatalog () {
  const data = await getWorldCatalog()
  clearTerrainModelSprites()
  catalog.value = {
    terrains: data.terrains || [], landforms: data.landforms || [],
    resources: data.resources || [], landmarks: data.landmarks || []
  }
  indexCatalog()
}

function openCatalogEditor (kind, item = null, layer = null) {
  catalogKind.value = kind
  catalogEditing.value = !!item
  const defaultLayer = layer || (kind === 'terrain' ? activeLayer.value : 'SURFACE')
  catalogForm.value = item
    ? {
        code: item.code,
        label: item.label,
        color: item.color || '#8f9ba8',
        allowedTerrains: [...(item.allowedTerrains || [])],
        description: item.description || '',
        symbol: item.symbol || '',
        showOnMap: item.showOnMap !== false,
        layer: item.layer || defaultLayer,
        portal: !!item.portal
      }
    : { code: '', label: '', color: '#8f9ba8', allowedTerrains: [], description: '', symbol: '', showOnMap: true, layer: defaultLayer, portal: false }
  catalogEditorOpen.value = true
}

async function saveCatalogItem () {
  const form = catalogForm.value
  if (!form.code.trim() || !form.label.trim()) {
    ElMessage.warning('请填写代码与显示名称')
    return
  }
  if (catalogKind.value !== 'terrain' && !form.allowedTerrains.length) {
    ElMessage.warning('请至少选择一种允许地形')
    return
  }
  catalogSaving.value = true
  try {
    const payload = {
      code: form.code.trim(),
      label: form.label.trim(),
      color: form.color,
      allowedTerrains: catalogKind.value === 'terrain' ? [] : form.allowedTerrains,
      description: form.description || '',
      symbol: catalogKind.value === 'terrain' ? '' : (form.symbol || '').trim(),
      showOnMap: catalogKind.value === 'terrain' ? true : !!form.showOnMap,
      layer: form.layer || 'SURFACE',
      portal: catalogKind.value === 'landmark' && !!form.portal
    }
    if (catalogEditing.value) {
      await updateCatalogItem(catalogKind.value, form.code, payload)
    } else {
      await createCatalogItem(catalogKind.value, payload)
    }
    catalogEditorOpen.value = false
    await loadCatalog()
    await selectWorld()
    statsRevision.value++
    redrawAll()
    ElMessage.success('目录已保存')
  } catch (e) {
    ElMessage.error('保存失败：' + (e.message || e))
  } finally {
    catalogSaving.value = false
  }
}

function askDeleteCatalog (kind, item) {
  catalogKind.value = kind
  catalogDeleteTarget.value = item
  catalogDeleteReplacement.value = ''
  catalogDeleteOpen.value = true
}

async function confirmDeleteCatalog () {
  const target = catalogDeleteTarget.value
  if (!target) return
  catalogDeleting.value = true
  try {
    const result = await deleteCatalogItem(catalogKind.value, target.code, catalogDeleteReplacement.value.trim())
    catalogDeleteOpen.value = false
    if (brush.value === target.code) brush.value = null
    catalogDeleteTarget.value = null
    catalogEditorOpen.value = false
    await loadCatalog()
    await selectWorld()
    statsRevision.value++
    redrawAll()
    const extra = result?.cleanedTiles ? `，清理 ${result.cleanedTiles} 格` : ''
    ElMessage.success('目录项已删除' + extra)
  } catch (e) {
    ElMessage.error('删除失败：' + (e.message || e))
  } finally {
    catalogDeleting.value = false
  }
}

function clearWorldState () {
  clearTimeout(saveTimer)
  clearTimeout(provinceSaveTimer)
  clearTimeout(settlementSaveTimer)
  dirty.clear()
  provinceDirty.clear()
  settlementDirty.clear()
  dirtyCount.value = 0
  provinceDirtyCount.value = 0
  settlementDirtyCount.value = 0
  saveStatus.value = 'idle'
  provinceSaveStatus.value = 'idle'
  settlementSaveStatus.value = 'idle'
  provinces.value = []
  selectedProvinceId.value = null
  provinceStats.value = null
  provinceEdits.value = {}
  provincePatch.value = {}
  provinceAuto.reset()
  settlements.value = []
  selectedSettlementId.value = null
  settlementStats.value = null
  settlementEdits.value = {}
  settlementPatch.value = {}
  settlementAuto.reset()
  activeWorldId = null
  cols = 0
  rows = 0
  total = 0
  terrain = new Uint8Array(0)
  landform = new Int16Array(0)
  rmask = new Uint32Array(0)
  landmarkCodes = []
  landmarkCells = []
  riverEdges = new Uint8Array(0)
  provinceOf = new Uint32Array(0)
  provinceColor = new Map()
  provinceFirst = new Map()
  provinceCells = new Map()
  settlementOf = new Uint32Array(0)
  settlementColor = new Map()
  settlementType = new Map()
  settlementCenter = new Map()
  settlementCellCount = new Map()
  settlementCellsOf = new Map()
  notes = []
  selected.value = null
  hover.value = null
  hoverText.value = '—'
  tooltipText.value = ''
  nameDraft.value = ''
  worldNameAuto.reset()
  offscreen = null
  size = [0, 0]
  render()
  statsRevision.value++
  revision.value++
}

async function loadWorlds (preferredId, options = {}) {
  const ensureWorld = options.ensureWorld !== false
  worlds.value = await listWorlds()
  if (!worlds.value.length && ensureWorld) {
    const created = await createWorld({ name: '新世界', cols: 60, rows: 30, seed: 'new-world-1' })
    worlds.value = await listWorlds()
    currentWorldId.value = created.id
  } else if (preferredId && worlds.value.some((w) => w.id === preferredId)) {
    currentWorldId.value = preferredId
  } else {
    const gaia = worlds.value.find((w) => w.name === '盖亚世界')
    currentWorldId.value = gaia ? gaia.id : (worlds.value[0]?.id ?? null)
  }
  if (!currentWorldId.value) {
    clearWorldState()
    return
  }
  await selectWorld()
}

async function selectWorld () {
  const world = currentWorld.value
  if (!world) return
  await worldNameAuto.commit()
  await flushNow()
  activeWorldId = world.id
  clearTimeout(saveTimer)
  dirty.clear()
  dirtyCount.value = 0
  saveStatus.value = 'idle'
  nameDraft.value = world.name
  worldNameAuto.reset()
  cols = world.cols
  rows = world.rows
  total = cols * rows
  genCols.value = cols
  genRows.value = rows
  genSeed.value = world.seed || ''
  const tiles = await getWorldTiles(world.id)
  terrain = new Uint8Array(total)
  landform = new Int16Array(total)
  rmask = new Uint32Array(total)
  landmarkCodes = new Array(total).fill('')
  landmarkCells = []
  riverEdges = new Uint8Array(total)
  provinceOf = new Uint32Array(total)
  settlementOf = new Uint32Array(total)
  notes = new Array(total).fill('')
  tiles.forEach((tile) => {
    const i = tile.row * cols + tile.col
    if (i < 0 || i >= total) return
    provinceOf[i] = tile.provinceId || 0
    settlementOf[i] = tile.settlementId || 0
    riverEdges[i] = tile.riverEdges || 0
    if (tile.landmark) {
      landmarkCodes[i] = tile.landmark
      landmarkCells.push(i)
    }
    terrain[i] = terrainIndex[tile.terrain] ?? 0
    landform[i] = tile.landform ? (landformIndex[tile.landform] ?? -1) : -1
    let mask = 0
    try {
      JSON.parse(tile.resources || '[]').forEach((code) => {
        if (resourceIndex[code] !== undefined) mask |= (1 << resourceIndex[code])
      })
    } catch (e) { /* 忽略历史脏数据 */ }
    rmask[i] = mask
    notes[i] = tile.note || ''
  })
  selected.value = null
  hover.value = null
  provinceEdits.value = {}
  provincePatch.value = {}
  provinceAuto.reset()
  settlementEdits.value = {}
  settlementPatch.value = {}
  settlementAuto.reset()
  await loadProvinces()
  await loadProvinceStats()
  await loadSettlements()
  await loadSettlementStats()
  size = worldSize(cols, rows, RADIUS)
  offscreen = document.createElement('canvas')
  offscreen.width = Math.ceil(size[0]) + 2
  offscreen.height = Math.ceil(size[1]) + 2
  octx = offscreen.getContext('2d')
  redrawAll()
  fit()
  statsRevision.value++
  revision.value++
}

const worldCreator = createAutoCreator({
  label: '世界地图',
  create: () => createWorld({ name: '新世界', cols: 60, rows: 30, seed: 'new-world-' + Date.now() }),
  onCreated: async (created) => {
    await loadWorlds(created.id)
  }
})

function randomizeSeed () {
  const bytes = new Uint32Array(2)
  if (window.crypto && window.crypto.getRandomValues) window.crypto.getRandomValues(bytes)
  else {
    bytes[0] = Math.floor(Math.random() * 0xffffffff)
    bytes[1] = Math.floor(Math.random() * 0xffffffff)
  }
  genSeed.value = 'seed-' + bytes[0].toString(36) + bytes[1].toString(36)
}

function openGenerateDialog () {
  const world = currentWorld.value
  if (!world) return
  genCols.value = world.cols
  genRows.value = world.rows
  genSeed.value = world.seed || ''
  genDialogOpen.value = true
}

async function onGenerate () {
  const world = currentWorld.value
  if (!world || generating.value) return
  generating.value = true
  try {
    await generateWorld(world.id, {
      cols: genCols.value,
      rows: genRows.value,
      seed: genSeed.value || 'gaia-2026',
      autoProvinces: autoProvinces.value,
      autoSettlements: autoSettlements.value
    })
    worlds.value = await listWorlds()
    await selectWorld()
    genDialogOpen.value = false
    const extra = [autoProvinces.value && '行省已自动划分', autoSettlements.value && '定居点已自动生成']
      .filter(Boolean).join('，')
    ElMessage.success('世界已按种子重新生成' + (extra ? '（' + extra + '）' : ''))
  } catch (e) {
    ElMessage.error('生成失败：' + e.message)
  } finally {
    generating.value = false
  }
}

/**
 * 3D 风格：每格贴一张按地形代码缓存的等距模型图，再叠加行省/定居点着色、河流、
 * 地貌符号与资源标记；仍写入同一张离屏画布，因此平移、缩放与局部重绘逻辑不变。
 */
function drawTile3D (c, col, row) {
  const i = row * cols + col
  const p = hexCenter(col, row, RADIUS)
  const item = terrainBySlot[terrain[i]] || {
    code: 'UNKNOWN', color: '#c2b79c', layer: activeLayer.value
  }
  const sprite = getTerrainModelSprite(item, 32, { shadow: false })
  if (sprite) {
    const w = RADIUS * 2.35
    const h = w * 0.92
    c.drawImage(sprite, p[0] - w / 2, p[1] - h * 0.55, w, h)
  }
  const tint = (color, alpha) => {
    c.fillStyle = hexToRgba(color, alpha)
    const pts = hexCorners(p[0], p[1], RADIUS * 0.76)
    c.beginPath()
    c.moveTo(pts[0][0], pts[0][1])
    for (let k = 1; k < pts.length; k++) c.lineTo(pts[k][0], pts[k][1])
    c.closePath()
    c.fill()
  }
  if (showProvinces.value) {
    const pid = provinceOf[i] || 0
    if (provinceColor.has(pid)) tint(provinceColor.get(pid), 0.2)
  }
  if (showSettlements.value) {
    const sid = settlementOf[i] || 0
    if (settlementColor.has(sid)) tint(settlementColor.get(sid), 0.28)
  }
  if (showRivers.value && riverEdges[i]) {
    const pts = hexCorners(p[0], p[1], RADIUS * 0.86)
    c.save()
    c.lineCap = 'round'
    for (let k = 0; k < 6; k++) {
      if (!(riverEdges[i] & (1 << k))) continue
      const a = pts[k]
      const b = pts[(k + 1) % 6]
      c.beginPath()
      c.moveTo(a[0], a[1])
      c.lineTo(b[0], b[1])
      c.lineWidth = 2.6
      c.strokeStyle = isUnderground.value ? 'rgba(95,168,205,0.32)' : 'rgba(23,72,108,0.34)'
      c.stroke()
      c.lineWidth = 1.3
      c.strokeStyle = isUnderground.value ? '#79cfe8' : '#4b9fd4'
      c.stroke()
    }
    c.restore()
  }
  if (showLandforms.value) {
    const lf = landform[i] >= 0 ? landformBySlot[landform[i]] : null
    if (lf && lf.showOnMap !== false) {
      c.save()
      const ly = p[1] - 1.2
      c.translate(p[0], ly)
      c.scale(0.72, 0.72)
      c.translate(-p[0], -ly)
      drawLandform(c, p[0], ly, lf)
      c.restore()
    }
  }
  if (showResources.value) {
    let drawn = 0
    for (let k = 0; k < 31 && drawn < 3; k++) {
      const r = resourceBySlot[k]
      if (!r || r.showOnMap === false || !(rmask[i] & (1 << k))) continue
      const rx = p[0] + (drawn - 1) * 3.4
      const ry = p[1] + RADIUS * 0.34
      c.beginPath()
      c.arc(rx, ry, r.symbol ? 2.2 : 1.6, 0, Math.PI * 2)
      c.fillStyle = r.color
      c.fill()
      c.strokeStyle = '#fffaf0'
      c.lineWidth = 0.6
      c.stroke()
      if (r.symbol) {
        c.font = 'bold 4.5px sans-serif'
        c.textAlign = 'center'
        c.textBaseline = 'middle'
        c.fillStyle = '#fffdf6'
        c.fillText(r.symbol.slice(0, 1), rx, ry + 0.2)
      }
      drawn++
    }
  }
}

function drawTile (c, col, row) {
  if (renderStyle.value === '3d') return drawTile3D(c, col, row)
  const i = row * cols + col
  const p = hexCenter(col, row, RADIUS)
  const pts = hexCorners(p[0], p[1], RADIUS)
  c.beginPath()
  c.moveTo(pts[0][0], pts[0][1])
  for (let k = 1; k < pts.length; k++) c.lineTo(pts[k][0], pts[k][1])
  c.closePath()
  c.fillStyle = terrainBySlot[terrain[i]]?.color || '#cccccc'
  c.fill()
  if (showProvinces.value) {
    const pid = provinceOf[i] || 0
    if (provinceColor.has(pid)) {
      c.fillStyle = hexToRgba(provinceColor.get(pid), 0.25)
      c.fill()
    }
  }
  if (showSettlements.value) {
    const sid = settlementOf[i] || 0
    if (settlementColor.has(sid)) {
      c.fillStyle = hexToRgba(settlementColor.get(sid), 0.34)
      c.fill()
    }
  }
  c.strokeStyle = isUnderground.value ? 'rgba(18,16,24,0.85)' : 'rgba(255,255,255,0.72)'
  c.lineWidth = 0.7
  c.stroke()
  if (showRivers.value && riverEdges[i]) {
    c.save()
    c.lineCap = 'round'
    for (let k = 0; k < 6; k++) {
      if (!(riverEdges[i] & (1 << k))) continue
      const a = pts[k]
      const b = pts[(k + 1) % 6]
      c.beginPath()
      c.moveTo(a[0], a[1])
      c.lineTo(b[0], b[1])
      c.lineWidth = 3.3
      c.strokeStyle = isUnderground.value ? 'rgba(95,168,205,0.30)' : 'rgba(23,72,108,0.32)'
      c.stroke()
      c.lineWidth = 1.6
      c.strokeStyle = isUnderground.value ? '#79cfe8' : '#4b9fd4'
      c.stroke()
    }
    c.restore()
  }
  if (showLandforms.value) {
    const item = landform[i] >= 0 ? landformBySlot[landform[i]] : null
    if (item && item.showOnMap !== false) drawLandform(c, p[0], p[1], item)
  }
  if (showResources.value) {
    let drawn = 0
    for (let k = 0; k < 31 && drawn < 3; k++) {
      const item = resourceBySlot[k]
      if (!item || item.showOnMap === false || !(rmask[i] & (1 << k))) continue
      const rx = p[0] + (drawn - 1) * 4.1
      const ry = p[1] + RADIUS * 0.53
      c.beginPath()
      c.arc(rx, ry, item.symbol ? 2.6 : 1.8, 0, Math.PI * 2)
      c.fillStyle = item.color
      c.fill()
      c.strokeStyle = '#fffaf0'
      c.lineWidth = 0.6
      c.stroke()
      if (item.symbol) {
        c.font = 'bold 5px sans-serif'
        c.textAlign = 'center'
        c.textBaseline = 'middle'
        c.fillStyle = '#fffdf6'
        c.fillText(item.symbol.slice(0, 1), rx, ry + 0.2)
      }
      drawn++
    }
  }
}

function hexToRgba (hex, alpha) {
  const h = String(hex || '').replace('#', '')
  if (h.length !== 6) return `rgba(143,111,176,${alpha})`
  return `rgba(${parseInt(h.slice(0, 2), 16)},${parseInt(h.slice(2, 4), 16)},${parseInt(h.slice(4, 6), 16)},${alpha})`
}

/** 圆角矩形路径，用于地图标签底框 */
function roundedRectPath (c, x, y, w, h, r) {
  const rr = Math.max(0, Math.min(r, w / 2, h / 2))
  c.beginPath()
  c.moveTo(x + rr, y)
  c.lineTo(x + w - rr, y)
  c.quadraticCurveTo(x + w, y, x + w, y + rr)
  c.lineTo(x + w, y + h - rr)
  c.quadraticCurveTo(x + w, y + h, x + w - rr, y + h)
  c.lineTo(x + rr, y + h)
  c.quadraticCurveTo(x, y + h, x, y + h - rr)
  c.lineTo(x, y + rr)
  c.quadraticCurveTo(x, y, x + rr, y)
  c.closePath()
}

/**
 * 统一行省边境线：深色描边打底 + 金色内衬，只在归属不同的边上绘制。
 * 采用「当前归属 ID 较小的一侧绘制」去重，避免相邻两格各画一次导致同色叠加变粗。
 * 与海洋/未划分（pid=0）相邻的边也会绘制，形成海岸省界。
 */
function drawProvinceEdges (c, col, row, pid, dedup) {
  const p = hexCenter(col, row, RADIUS)
  const pts = hexCorners(p[0], p[1], RADIUS)
  neighborsOf(col, row).forEach((n, k) => {
    const nc = n[0], nr = n[1]
    const ni = (nc >= 0 && nc < cols && nr >= 0 && nr < rows) ? nr * cols + nc : -1
    const other = ni >= 0 ? (provinceOf[ni] || 0) : 0
    if (other === pid) return
    // 全图重绘时去重：海洋/未归属侧不画，行省之间只在 ID 较小的一侧画
    // 局部重绘时不去重，避免负责绘制的邻格不在重绘范围内导致漏线（不透明描边重复无副作用）
    if (dedup && (pid === 0 || (other > 0 && pid > other))) return
    const a = pts[k]
    const b = pts[(k + 1) % 6]
    c.beginPath()
    c.moveTo(a[0], a[1])
    c.lineTo(b[0], b[1])
    c.strokeStyle = '#2a2017'
    c.lineWidth = 2.6
    c.stroke()
    c.strokeStyle = '#d8b45c'
    c.lineWidth = 0.9
    c.stroke()
  })
}

/** 在指定矩形范围内叠加行省边境线层 */
function drawBorderLayer (c, minC, maxC, minR, maxR, dedup) {
  if (!showBorders.value) return
  for (let row = Math.max(0, minR); row <= Math.min(rows - 1, maxR); row++) {
    for (let col = Math.max(0, minC); col <= Math.min(cols - 1, maxC); col++) {
      const pid = provinceOf[row * cols + col] || 0
      if (pid && provinceColor.has(pid)) drawProvinceEdges(c, col, row, pid, dedup)
    }
  }
}

/**
 * 多格定居点边界线：深色描边打底 + 定居点自身颜色内衬，只画归属不同的边。
 * 仅对成员格数 > 1 的定居点绘制，避免单格聚落出现一圈多余描边；
 * 颜色与行省边境线（深 + 金）区分，便于辨认聚落范围。
 */
function drawSettlementEdges (c, col, row, sid, dedup) {
  const p = hexCenter(col, row, RADIUS)
  const pts = hexCorners(p[0], p[1], RADIUS)
  const color = settlementColor.get(sid) || '#a8875c'
  neighborsOf(col, row).forEach((n, k) => {
    const nc = n[0], nr = n[1]
    const ni = (nc >= 0 && nc < cols && nr >= 0 && nr < rows) ? nr * cols + nc : -1
    const other = ni >= 0 ? (settlementOf[ni] || 0) : 0
    if (other === sid) return
    // 相邻两侧都是多格定居点时只在 ID 较小一侧画一次；单格/无归属侧不参与去重，保证边界不漏线
    const otherMulti = other > 0 && (settlementCellCount.get(other) || 0) > 1
    if (dedup && otherMulti && sid > other) return
    const a = pts[k]
    const b = pts[(k + 1) % 6]
    c.beginPath()
    c.moveTo(a[0], a[1])
    c.lineTo(b[0], b[1])
    c.strokeStyle = 'rgba(20,16,12,0.92)'
    c.lineWidth = 2.4
    c.stroke()
    c.strokeStyle = color
    c.lineWidth = 1.1
    c.stroke()
  })
}

/** 在指定矩形范围内叠加多格定居点边界线层 */
function drawSettlementBorderLayer (c, minC, maxC, minR, maxR, dedup) {
  if (!showSettlementBorders.value) return
  for (let row = Math.max(0, minR); row <= Math.min(rows - 1, maxR); row++) {
    for (let col = Math.max(0, minC); col <= Math.min(cols - 1, maxC); col++) {
      const sid = settlementOf[row * cols + col] || 0
      if (sid && (settlementCellCount.get(sid) || 0) > 1 && settlementColor.has(sid)) {
        drawSettlementEdges(c, col, row, sid, dedup)
      }
    }
  }
}

function buildProvinceColorMap () {
  provinceColor = new Map()
  provinces.value.forEach((p) => provinceColor.set(p.id, p.color))
}

/** 计算每个行省成员的几何中心（平均行列）作为标签落点，并保存全部成员格用于避让候选 */
function rebuildProvinceCells () {
  provinceFirst = new Map()
  provinceCells = new Map()
  const sums = new Map()
  for (let i = 0; i < total; i++) {
    const pid = provinceOf[i]
    if (!pid) continue
    const col = i % cols
    const row = Math.floor(i / cols)
    const s = sums.get(pid) || [0, 0, 0]
    s[0] += col
    s[1] += row
    s[2] += 1
    sums.set(pid, s)
    const cells = provinceCells.get(pid) || []
    cells.push([col, row])
    provinceCells.set(pid, cells)
  }
  sums.forEach((s, pid) => provinceFirst.set(pid, [Math.round(s[0] / s[2]), Math.round(s[1] / s[2])]))
}

/** 矩形碰撞检测（带间距），用于标签避让 */
function boxesOverlap (a, b, gap = 2) {
  return !(a.x + a.w + gap < b.x || b.x + b.w + gap < a.x ||
           a.y + a.h + gap < b.y || b.y + b.h + gap < a.y)
}

/** 判断候选标签框是否与已占用区域冲突 */
function boxIsFree (box, occupied) {
  for (let i = 0; i < occupied.length; i++) {
    if (boxesOverlap(box, occupied[i])) return false
  }
  return true
}

/**
 * 为行省挑选标签落点：优先几何中心；若与已放置的定居点/行省标签冲突，
 * 则改用省内「离定居点最远」的成员格，逐点尝试直到找到空位。
 */
function pickProvinceLabelCell (pid) {
  const center = provinceFirst.get(pid)
  const cells = provinceCells.get(pid) || []
  const candidates = []
  if (center) candidates.push(center)
  if (settlementCenter.size) {
    // 均匀抽样候选格（最多 ~20 个），避免每帧对全部上万个格做距离计算
    const stride = Math.max(1, Math.floor(cells.length / 20))
    const sampled = []
    for (let k = 0; k < cells.length; k += stride) sampled.push(cells[k])
    const scored = sampled.map((cell) => {
      let minD = Infinity
      settlementCenter.forEach((sc) => {
        const d = (cell[0] - sc[0]) ** 2 + (cell[1] - sc[1]) ** 2
        if (d < minD) minD = d
      })
      return { cell, minD }
    })
    scored.sort((a, b) => b.minD - a.minD)
    for (const s of scored) {
      if (center && s.cell[0] === center[0] && s.cell[1] === center[1]) continue
      candidates.push(s.cell)
      if (candidates.length >= 14) break
    }
  } else if (cells.length) {
    // 没有定居点时，至少提供中心之外的若干候选，避免行省之间互相压盖
    for (const cell of cells) {
      if (center && cell[0] === center[0] && cell[1] === center[1]) continue
      candidates.push(cell)
      if (candidates.length >= 14) break
    }
  }
  return candidates
}

/**
 * 行省名称样式：深色半透明锦旗 + 金色描边 + 金色宋体字，字号略大，
 * 表示「行政区域」；与定居点的浅色羊皮纸标牌形成明显区分。
 */
function drawProvinceLabels (c, occupied) {
  if (!provinces.value.length) return
  const fs = 12 / view.zoom
  const padX = 5 / view.zoom
  const padY = 2.6 / view.zoom
  c.save()
  c.font = `700 ${fs}px "Songti SC", "SimSun", serif`
  c.textAlign = 'center'
  c.textBaseline = 'middle'
  provinces.value.forEach((p) => {
    const candidates = pickProvinceLabelCell(p.id)
    if (!candidates.length) return
    const label = p.name
    const tw = c.measureText(label).width
    const bw = tw + padX * 2
    const bh = fs + padY * 2
    let chosen = null
    let box = null
    for (const cell of candidates) {
      const center = hexCenter(cell[0], cell[1], RADIUS)
      const b = { x: center[0] - tw / 2 - padX, y: center[1] - fs / 2 - padY, w: bw, h: bh }
      if (boxIsFree(b, occupied)) {
        chosen = center
        box = b
        break
      }
    }
    // 所有候选都被占用时，宁可暂不显示行省名，也不压盖定居点名称
    if (!chosen) return
    occupied.push(box)
    roundedRectPath(c, box.x, box.y, box.w, box.h, 3 / view.zoom)
    c.fillStyle = 'rgba(26,20,14,0.74)'
    c.fill()
    c.strokeStyle = 'rgba(216,180,90,0.85)'
    c.lineWidth = 1 / view.zoom
    c.stroke()
    c.fillStyle = '#e8c877'
    c.fillText(label, chosen[0], chosen[1])
  })
  c.restore()
}

function buildSettlementColorMap () {
  settlementColor = new Map()
  settlementType = new Map()
  settlements.value.forEach((s) => {
    settlementColor.set(s.id, s.color)
    settlementType.set(s.id, s.type)
  })
}

/** 每个定居点成员的几何中心（平均行列）作为符号落点，并统计成员格数 */
function rebuildSettlementCells () {
  settlementCenter = new Map()
  settlementCellCount = new Map()
  settlementCellsOf = new Map()
  const sums = new Map()
  for (let i = 0; i < total; i++) {
    const sid = settlementOf[i]
    if (!sid) continue
    const s = sums.get(sid) || [0, 0, 0]
    s[0] += i % cols
    s[1] += Math.floor(i / cols)
    s[2] += 1
    sums.set(sid, s)
    let cells = settlementCellsOf.get(sid)
    if (!cells) { cells = []; settlementCellsOf.set(sid, cells) }
    cells.push(i)
  }
  sums.forEach((s, sid) => {
    settlementCenter.set(sid, [Math.round(s[0] / s[2]), Math.round(s[1] / s[2])])
    settlementCellCount.set(sid, s[2])
  })
}

/**
 * 选中定居点高亮：在 render 阶段叠加，不改离屏缓存。
 * 对整个定居点范围做淡金填充 + 外轮廓发光描边（只画与外邻接的边，避免内部网格线）。
 */
function drawSelectedSettlementHighlight (c) {
  const sid = selectedSettlementId.value
  if (!sid) return
  const cells = settlementCellsOf.get(sid)
  if (!cells || !cells.length) return
  const R = RADIUS * 0.97
  c.save()
  // 区域淡填充
  c.fillStyle = 'rgba(232,200,119,0.20)'
  cells.forEach((i) => {
    const col = i % cols
    const row = Math.floor(i / cols)
    const p = hexCenter(col, row, RADIUS)
    const pts = hexCorners(p[0], p[1], R)
    c.beginPath()
    c.moveTo(pts[0][0], pts[0][1])
    for (let k = 1; k < pts.length; k++) c.lineTo(pts[k][0], pts[k][1])
    c.closePath()
    c.fill()
  })
  // 外轮廓发光描边：仅绘制与非本定居点相邻的边
  c.beginPath()
  cells.forEach((i) => {
    const col = i % cols
    const row = Math.floor(i / cols)
    const p = hexCenter(col, row, RADIUS)
    const pts = hexCorners(p[0], p[1], R)
    neighborsOf(col, row).forEach((n, k) => {
      const nc = n[0]
      const nr = n[1]
      const ni = (nc >= 0 && nc < cols && nr >= 0 && nr < rows) ? nr * cols + nc : -1
      const other = ni >= 0 ? (settlementOf[ni] || 0) : 0
      if (other === sid) return
      const a = pts[k]
      const b = pts[(k + 1) % 6]
      c.moveTo(a[0], a[1])
      c.lineTo(b[0], b[1])
    })
  })
  c.shadowColor = 'rgba(232,200,119,0.95)'
  c.shadowBlur = 10
  c.strokeStyle = '#ffd76a'
  c.lineWidth = 2.4 / view.zoom
  c.stroke()
  c.shadowBlur = 0
  c.restore()
}

/** 按规模绘制定居点符号：村庄圆点 / 乡镇方块 / 城市菱形 / 城市群簇点；并登记标签占位 */
function drawSettlementMarks (c, occupied) {
  if (!showSettlementLabels.value || !settlements.value.length) return
  c.save()
  c.textAlign = 'center'
  c.textBaseline = 'middle'
  settlements.value.forEach((s) => {
    const cell = settlementCenter.get(s.id)
    if (!cell) return
    const p = hexCenter(cell[0], cell[1], RADIUS)
    const meta = settlementMeta(settlementType.get(s.id) || s.type)
    const r = meta.mark / view.zoom
    const color = settlementColor.get(s.id) || meta.color
    const isSelected = s.id === selectedSettlementId.value
    if (isSelected) {
      // 选中符号光晕环，强化定位
      c.beginPath()
      c.arc(p[0], p[1], r * 1.7, 0, Math.PI * 2)
      c.strokeStyle = 'rgba(232,200,119,0.85)'
      c.lineWidth = 2 / view.zoom
      c.stroke()
      c.save()
      c.shadowColor = 'rgba(232,200,119,0.9)'
      c.shadowBlur = 8
      c.beginPath()
      c.arc(p[0], p[1], r * 1.7, 0, Math.PI * 2)
      c.stroke()
      c.restore()
    }
    drawSettlementIcon(c, p[0], p[1], r, meta.rank, color)
    // 定居点标签：浅色羊皮纸底 + 左侧规模色条 + 深色字，与行省的深色锦旗区分
    const fs = 11 / view.zoom
    c.font = `700 ${fs}px system-ui, sans-serif`
    const text = `${meta.label}·${s.name}`
    const tw = c.measureText(text).width
    const stripe = 3 / view.zoom
    const padX = 4 / view.zoom + stripe
    const padY = 2.6 / view.zoom
    const bw = tw + padX * 2
    const bh = fs + padY * 2
    // 候选纵向落点：先符号下方，再上方，再更远的下/上方，避开已放置的标签
    const base = p[1] + r + 6 / view.zoom
    const above = p[1] - r - 6 / view.zoom - bh
    const step = bh + 2 / view.zoom
    const candidates = [base, above, base + step, above - step, base + step * 2, above - step * 2]
    const symbolBox = { x: p[0] - r - 1 / view.zoom, y: p[1] - r - 1 / view.zoom, w: r * 2 + 2 / view.zoom, h: r * 2 + 2 / view.zoom }
    let labelBox = null
    let ly = base
    for (const cand of candidates) {
      const b = { x: p[0] - tw / 2 - padX, y: cand - fs / 2 - padY, w: bw, h: bh }
      if (boxIsFree(b, occupied)) { labelBox = b; ly = cand; break }
    }
    if (!labelBox) {
      labelBox = { x: p[0] - tw / 2 - padX, y: base - fs / 2 - padY, w: bw, h: bh }
      ly = base
    }
    const bx = labelBox.x
    const by = labelBox.y
    occupied.push(symbolBox)
    occupied.push(labelBox)
    roundedRectPath(c, bx, by, bw, bh, 3 / view.zoom)
    c.fillStyle = isSelected ? 'rgba(255,248,224,0.98)' : 'rgba(248,240,220,0.94)'
    c.fill()
    c.strokeStyle = isSelected ? '#d8a13a' : 'rgba(20,16,12,0.55)'
    c.lineWidth = (isSelected ? 2 : 0.8) / view.zoom
    c.stroke()
    c.save()
    roundedRectPath(c, bx, by, bw, bh, 3 / view.zoom)
    c.clip()
    c.fillStyle = color
    c.fillRect(bx, by, stripe, bh)
    c.restore()
    c.fillStyle = '#3b3124'
    c.fillText(text, p[0] + stripe / 2, ly)
  })
  c.restore()
}

function drawLandform (c, x, y, item) {
  const lf = item?.code
  if (item?.symbol) {
    c.save()
    c.font = 'bold 7px "Noto Serif SC", serif'
    c.textAlign = 'center'
    c.textBaseline = 'middle'
    c.lineWidth = 2
    c.strokeStyle = 'rgba(255,250,235,0.85)'
    c.strokeText(item.symbol.slice(0, 2), x, y)
    c.fillStyle = '#3b3124'
    c.fillText(item.symbol.slice(0, 2), x, y)
    c.restore()
    return
  }
  c.lineWidth = 1.4
  if (lf === 'FOREST') {
    c.fillStyle = '#3f6b3b'
    ;[[-3, -1], [2, -2], [-1, 3]].forEach((d) => {
      c.beginPath()
      c.moveTo(x + d[0], y + d[1] - 3)
      c.lineTo(x + d[0] - 2.4, y + d[1] + 2)
      c.lineTo(x + d[0] + 2.4, y + d[1] + 2)
      c.closePath()
      c.fill()
    })
  } else if (lf === 'RAINFOREST') {
    c.fillStyle = '#2f6135'
    ;[[-4, -2], [0, -3], [4, -1], [-2, 3], [3, 3]].forEach((d) => {
      c.beginPath(); c.arc(x + d[0], y + d[1], 2.1, 0, Math.PI * 2); c.fill()
    })
  } else if (lf === 'GRASSLAND') {
    c.strokeStyle = '#7f9a4e'
    ;[-3, 1, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d, y - 2); c.lineTo(x + d - 1, y + 3); c.stroke() })
  } else if (lf === 'WOODLAND') {
    c.fillStyle = '#5b7f45'
    ;[[-3, 0], [3, 1]].forEach((d) => { c.beginPath(); c.arc(x + d[0], y + d[1], 2.1, 0, Math.PI * 2); c.fill() })
  } else if (lf === 'STONE_FOREST') {
    c.strokeStyle = '#72685d'; c.lineWidth = 2
    ;[-4, 0, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d, y + 3); c.lineTo(x + d + 1, y - 4); c.stroke() })
  } else if (lf === 'SNOWCAP') {
    c.fillStyle = '#f6f8f8'
    c.beginPath()
    c.moveTo(x - RADIUS * 0.7, y - RADIUS * 0.2)
    c.lineTo(x, y - RADIUS * 0.8)
    c.lineTo(x + RADIUS * 0.7, y - RADIUS * 0.2)
    c.lineTo(x, y + RADIUS * 0.1)
    c.closePath(); c.fill()
  } else if (lf === 'GLACIER') {
    c.strokeStyle = '#c5dfe8'; c.lineWidth = 2
    ;[-4, 0, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d - 2, y + 3); c.lineTo(x + d + 2, y - 3); c.stroke() })
  } else if (lf === 'CRATER') {
    c.strokeStyle = '#5c3b33'; c.lineWidth = 2
    c.beginPath(); c.ellipse(x, y, 4.2, 3.1, 0, 0, Math.PI * 2); c.stroke()
    c.fillStyle = '#d7793f'; c.beginPath(); c.ellipse(x, y, 1.5, 1, 0, 0, Math.PI * 2); c.fill()
  } else if (lf === 'LAVA_FIELD') {
    c.fillStyle = '#e17a36'
    ;[[-3, -1], [2, 2], [1, -3]].forEach((d) => { c.beginPath(); c.arc(x + d[0], y + d[1], 1.6, 0, Math.PI * 2); c.fill() })
  } else if (lf === 'ASH_FIELD') {
    c.fillStyle = '#6e6763'
    ;[[-3, 0], [1, -2], [4, 2]].forEach((d) => c.fillRect(x + d[0], y + d[1], 1.5, 1.5))
  } else if (lf === 'REED') {
    c.strokeStyle = '#6d8a48'
    ;[-3, 0, 3].forEach((d) => { c.beginPath(); c.moveTo(x + d, y + 3); c.lineTo(x + d + 1, y - 3); c.stroke() })
  } else if (lf === 'RAPIDS') {
    c.strokeStyle = '#eef6fa'
    c.beginPath(); c.moveTo(x - 4, y - 1); c.lineTo(x - 1, y + 1); c.lineTo(x + 2, y - 1); c.lineTo(x + 4, y + 1); c.stroke()
  } else if (lf === 'REEF') {
    c.strokeStyle = '#4ea5b3'; c.lineWidth = 2
    c.beginPath(); c.arc(x, y, 4.4, 3.5, 5.9); c.stroke()
  } else if (lf === 'ATOLL') {
    c.strokeStyle = '#e9dfb4'; c.lineWidth = 2
    c.beginPath(); c.ellipse(x, y, 5, 4, 0, 0, Math.PI * 2); c.stroke()
    c.fillStyle = '#79c2ce'; c.beginPath(); c.ellipse(x, y, 2, 1.5, 0, 0, Math.PI * 2); c.fill()
  } else if (lf === 'WETLAND') {
    c.fillStyle = '#7fa08c'
    ;[[-4, 1], [2, -2], [4, 3]].forEach((d) => {
      c.beginPath(); c.ellipse(x + d[0], y + d[1], 2, 1.5, 0, 0, Math.PI * 2); c.fill()
    })
  } else {
    // 自定义地貌未填符号时的通用标记
    c.fillStyle = '#4a4036'
    c.beginPath()
    c.moveTo(x, y - 3.6)
    c.lineTo(x + 3.2, y)
    c.lineTo(x, y + 3.6)
    c.lineTo(x - 3.2, y)
    c.closePath()
    c.fill()
  }
}

/** 地标徽章：符号 + 名称，通道地标额外绘制虚线光环；名称参与标签避让 */
function drawLandmarkMarks (c, occupied) {
  if (!showLandmarks.value) return
  const zoom = view.zoom
  const r = 5.4 / zoom
  const fs = 7.5 / zoom
  c.save()
  c.textAlign = 'center'
  c.textBaseline = 'middle'
  for (const i of landmarkCells) {
    const item = catalog.value.landmarks.find((l) => l.code === landmarkCodes[i])
    if (!item || item.showOnMap === false) continue
    const p = hexCenter(i % cols, Math.floor(i / cols), RADIUS)
    const color = item.color || '#d8b45c'
    c.beginPath()
    c.arc(p[0], p[1], r + 2 / zoom, 0, Math.PI * 2)
    c.fillStyle = hexToRgba(color, isUnderground.value ? 0.28 : 0.16)
    c.fill()
    c.beginPath()
    c.arc(p[0], p[1], r, 0, Math.PI * 2)
    c.fillStyle = isUnderground.value ? '#1c1826' : '#fbf3df'
    c.fill()
    c.strokeStyle = color
    c.lineWidth = 1.6 / zoom
    c.stroke()
    if (item.portal) {
      c.beginPath()
      c.arc(p[0], p[1], r + 2.8 / zoom, 0, Math.PI * 2)
      c.setLineDash([2 / zoom, 1.6 / zoom])
      c.strokeStyle = color
      c.lineWidth = 1.1 / zoom
      c.stroke()
      c.setLineDash([])
    }
    c.font = `700 ${fs}px "Songti SC", "SimSun", serif`
    c.fillStyle = color
    c.fillText(catalogGlyph(item).slice(0, 2), p[0], p[1] + 0.3 / zoom)
    if (zoom < 0.35) continue
    const tfs = 7 / zoom
    c.font = `600 ${tfs}px system-ui, sans-serif`
    const tw = c.measureText(item.label).width
    const ph = tfs + 3 / zoom
    const base = { x: p[0] - tw / 2 - 2 / zoom, y: p[1] + r + 2 / zoom, w: tw + 4 / zoom, h: ph }
    const box = boxIsFree(base, occupied) ? base
      : { x: base.x, y: p[1] - r - 2 / zoom - ph, w: base.w, h: ph }
    occupied.push(box)
    roundedRectPath(c, box.x, box.y, box.w, box.h, 2 / zoom)
    c.fillStyle = isUnderground.value ? 'rgba(24,20,32,0.9)' : 'rgba(250,242,222,0.92)'
    c.fill()
    c.strokeStyle = hexToRgba(color, 0.8)
    c.lineWidth = 0.7 / zoom
    c.stroke()
    c.fillStyle = isUnderground.value ? '#e6dcf5' : '#3b3124'
    c.fillText(item.label, box.x + box.w / 2, box.y + box.h / 2)
  }
  c.restore()
}

function setRenderStyle (style) {
  if (renderStyle.value === style) return
  renderStyle.value = style
  redrawAll()
}

function redrawAll () {
  if (!octx) return
  octx.fillStyle = mapBg.value
  octx.fillRect(0, 0, offscreen.width, offscreen.height)
  for (let row = 0; row < rows; row++) {
    for (let col = 0; col < cols; col++) drawTile(octx, col, row)
  }
  drawBorderLayer(octx, 0, cols - 1, 0, rows - 1, true)
  drawSettlementBorderLayer(octx, 0, cols - 1, 0, rows - 1, true)
  render()
}

function repaint (cells) {
  if (!octx || !cells.length) return
  let minC = cols, maxC = 0, minR = rows, maxR = 0
  cells.forEach((cell) => {
    minC = Math.min(minC, cell[0]); maxC = Math.max(maxC, cell[0])
    minR = Math.min(minR, cell[1]); maxR = Math.max(maxR, cell[1])
  })
  const a = hexCenter(minC, minR, RADIUS)
  const b = hexCenter(maxC, maxR, RADIUS)
  const x0 = Math.max(0, a[0] - RADIUS * 2.5)
  const x1 = Math.min(offscreen.width, b[0] + RADIUS * 2.5)
  const y0 = Math.max(0, a[1] - RADIUS * 2.5)
  const y1 = Math.min(offscreen.height, b[1] + RADIUS * 2.5)
  octx.clearRect(x0, y0, x1 - x0, y1 - y0)
  octx.fillStyle = mapBg.value
  octx.fillRect(x0, y0, x1 - x0, y1 - y0)
  for (let row = Math.max(0, minR - 2); row <= Math.min(rows - 1, maxR + 2); row++) {
    for (let col = Math.max(0, minC - 2); col <= Math.min(cols - 1, maxC + 2); col++) {
      const p = hexCenter(col, row, RADIUS)
      if (p[0] + RADIUS < x0 || p[0] - RADIUS > x1 || p[1] + RADIUS < y0 || p[1] - RADIUS > y1) continue
      drawTile(octx, col, row)
    }
  }
  drawBorderLayer(octx, minC - 2, maxC + 2, minR - 2, maxR + 2, false)
  drawSettlementBorderLayer(octx, minC - 2, maxC + 2, minR - 2, maxR + 2, false)
  render()
}

function resize () {
  if (!canvasRef.value || !wrapRef.value) return
  const dpr = window.devicePixelRatio || 1
  canvasRef.value.width = Math.max(1, Math.round(wrapRef.value.clientWidth * dpr))
  canvasRef.value.height = Math.max(1, Math.round(wrapRef.value.clientHeight * dpr))
  render()
}

function render () {
  if (!ctx || !canvasRef.value) return
  const dpr = window.devicePixelRatio || 1
  const w = canvasRef.value.width / dpr
  const h = canvasRef.value.height / dpr
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  ctx.clearRect(0, 0, w, h)
  ctx.fillStyle = canvasBg.value
  ctx.fillRect(0, 0, w, h)
  ctx.setTransform(dpr * view.zoom, 0, 0, dpr * view.zoom, dpr * view.tx, dpr * view.ty)
  if (offscreen) ctx.drawImage(offscreen, 0, 0)
  // 选中定居点高亮：区域淡填充 + 发光外轮廓（叠在着色之上、符号之下）
  drawSelectedSettlementHighlight(ctx)
  // 标签避让：定居点优先占位（符号 + 名称），行省标签随后挑选不冲突的落点
  const occupied = []
  drawSettlementMarks(ctx, occupied)
  if (showProvinces.value && view.zoom >= 0.25) drawProvinceLabels(ctx, occupied)
  drawLandmarkMarks(ctx, occupied)
  const mark = (cell, color, width) => {
    if (!cell) return
    const p = hexCenter(cell[0], cell[1], RADIUS)
    ctx.beginPath()
    const pts = hexCorners(p[0], p[1], RADIUS)
    ctx.moveTo(pts[0][0], pts[0][1])
    for (let k = 1; k < pts.length; k++) ctx.lineTo(pts[k][0], pts[k][1])
    ctx.closePath()
    ctx.strokeStyle = color
    ctx.lineWidth = width / view.zoom
    ctx.stroke()
  }
  mark(selected.value, '#b08328', 2.4)
  mark(hover.value, '#2f6f79', 2)
  zoomText.value = Math.round(view.zoom * 100) + '%'
}

function fit () {
  if (!wrapRef.value || !size[0]) return
  const w = wrapRef.value.clientWidth
  const h = wrapRef.value.clientHeight
  view.zoom = Math.min((w - 24) / size[0], (h - 24) / size[1])
  view.tx = (w - size[0] * view.zoom) / 2
  view.ty = (h - size[1] * view.zoom) / 2
  render()
}

function zoomAt (sx, sy, factor) {
  const wx = (sx - view.tx) / view.zoom
  const wy = (sy - view.ty) / view.zoom
  view.zoom = Math.min(4, Math.max(0.12, view.zoom * factor))
  view.tx = sx - wx * view.zoom
  view.ty = sy - wy * view.zoom
  render()
}

function pointerWorld (e) {
  const rect = canvasRef.value.getBoundingClientRect()
  const sx = e.clientX - rect.left
  const sy = e.clientY - rect.top
  return { sx, sy, x: (sx - view.tx) / view.zoom, y: (sy - view.ty) / view.zoom }
}

function markDirty (i) {
  dirty.set(i, true)
  dirtyCount.value = dirty.size
  saveStatus.value = 'pending'
  clearTimeout(saveTimer)
  saveTimer = setTimeout(flush, 250)
}

function flush () {
  if (!dirty.size || !activeWorldId) return Promise.resolve()
  const worldId = activeWorldId
  const indices = Array.from(dirty.keys()).slice(0, 300)
  const payload = indices.map((i) => ({
    col: i % cols,
    row: Math.floor(i / cols),
    terrain: catalog.value.terrains[terrain[i]]?.code || 'DEEP_SEA',
    landform: landform[i] >= 0 ? (catalog.value.landforms[landform[i]]?.code || null) : null,
    resources: catalog.value.resources.filter((r, k) => rmask[i] & (1 << k)).map((r) => r.code),
    landmark: landmarkCodes[i] || null,
    riverEdges: riverEdges[i] || 0,
    note: notes[i] || ''
  }))
  indices.forEach((i) => dirty.delete(i))
  dirtyCount.value = dirty.size
  saveStatus.value = 'saving'
  saveQueue = saveQueue.then(async () => {
    try {
      await batchUpdateWorldTiles(worldId, payload)
      saveStatus.value = dirty.size ? 'pending' : 'saved'
      statsRevision.value++
      if (dirty.size) saveTimer = setTimeout(flush, 50)
    } catch (e) {
      indices.forEach((i) => dirty.set(i, true))
      dirtyCount.value = dirty.size
      saveStatus.value = 'error'
      ElMessage.error('地块批量保存失败：' + e.message)
    }
  })
  return saveQueue
}

async function flushNow () {
  clearTimeout(saveTimer)
  let guard = 0
  while (dirty.size && activeWorldId && guard++ < 100) {
    await flush()
    if (saveStatus.value === 'error') break
  }
  clearTimeout(saveTimer)
  await flushProvincesNow()
  await flushSettlementsNow()
}

async function loadProvinces (preferredId) {
  if (!activeWorldId) {
    provinces.value = []
    selectedProvinceId.value = null
    provinceStats.value = null
    provinceColor = new Map()
    provinceFirst = new Map()
    provinceCells = new Map()
    return
  }
  const list = await listProvinces(activeWorldId)
  provinces.value = list
  if (preferredId && list.some((p) => p.id === preferredId)) {
    selectedProvinceId.value = preferredId
  } else if (!list.some((p) => p.id === selectedProvinceId.value)) {
    selectedProvinceId.value = list[0]?.id ?? null
  }
  buildProvinceColorMap()
  rebuildProvinceCells()
  revision.value++
}

async function loadProvinceStats () {
  if (!activeWorldId || !selectedProvinceId.value) {
    provinceStats.value = null
    return
  }
  provinceStats.value = await getProvinceStats(activeWorldId, selectedProvinceId.value)
}

async function loadSettlements (preferredId) {
  if (!activeWorldId) {
    settlements.value = []
    selectedSettlementId.value = null
    settlementStats.value = null
    settlementColor = new Map()
    settlementType = new Map()
    settlementCenter = new Map()
    settlementCellCount = new Map()
    settlementCellsOf = new Map()
    return
  }
  const list = await listSettlements(activeWorldId)
  settlements.value = list
  if (preferredId && list.some((s) => s.id === preferredId)) {
    selectedSettlementId.value = preferredId
  } else if (!list.some((s) => s.id === selectedSettlementId.value)) {
    selectedSettlementId.value = list[0]?.id ?? null
  }
  buildSettlementColorMap()
  rebuildSettlementCells()
  revision.value++
}

async function loadSettlementStats () {
  if (!activeWorldId || !selectedSettlementId.value) {
    settlementStats.value = null
    return
  }
  settlementStats.value = await getSettlementStats(activeWorldId, selectedSettlementId.value)
}

/** 将视图平移到让指定定居点中心落在可视区中央（仅当中心在可视区外或靠近边缘时） */
function focusSettlement (sid) {
  const cell = settlementCenter.get(sid)
  if (!cell || !wrapRef.value) return
  const p = hexCenter(cell[0], cell[1], RADIUS)
  const w = wrapRef.value.clientWidth
  const h = wrapRef.value.clientHeight
  const sx = p[0] * view.zoom + view.tx
  const sy = p[1] * view.zoom + view.ty
  const marginX = w * 0.18
  const marginY = h * 0.18
  if (sx < marginX || sx > w - marginX || sy < marginY || sy > h - marginY) {
    view.tx = w / 2 - p[0] * view.zoom
    view.ty = h / 2 - p[1] * view.zoom
  }
}

async function chooseSettlement (s) {
  if (s.id === selectedSettlementId.value) return
  await flushSettlementsNow()
  selectedSettlementId.value = s.id
  settlementAuto.reset()
  settlementEdits.value = {}
  settlementPatch.value = {}
  await loadSettlementStats()
  if (centerOnSettlementSelect.value) focusSettlement(s.id)
  render()
}

async function chooseProvince (p) {
  if (p.id === selectedProvinceId.value) return
  await flushProvincesNow()
  selectedProvinceId.value = p.id
  provinceAuto.reset()
  provinceEdits.value = {}
  provincePatch.value = {}
  await loadProvinceStats()
  render()
}

function markProvinceDirty (i, pid, mode) {
  provinceDirty.set(i, { pid, mode })
  provinceDirtyCount.value = provinceDirty.size
  provinceSaveStatus.value = 'pending'
  clearTimeout(provinceSaveTimer)
  provinceSaveTimer = setTimeout(flushProvinces, 250)
}

function flushProvinces () {
  if (!provinceDirty.size || !activeWorldId) return Promise.resolve()
  const worldId = activeWorldId
  const groups = new Map()
  for (const [i, op] of provinceDirty.entries()) {
    const key = op.pid + '|' + op.mode
    if (!groups.has(key)) groups.set(key, { pid: op.pid, mode: op.mode, items: [] })
    groups.get(key).items.push({ index: i, col: i % cols, row: Math.floor(i / cols) })
  }
  provinceDirty.clear()
  provinceDirtyCount.value = 0
  provinceSaveStatus.value = 'saving'
  const tasks = []
  for (const g of groups.values()) {
    for (let k = 0; k < g.items.length; k += 300) {
      tasks.push({ pid: g.pid, mode: g.mode, items: g.items.slice(k, k + 300) })
    }
  }
  provinceSaveQueue = provinceSaveQueue.then(async () => {
    try {
      for (const task of tasks) {
        await updateProvinceTiles(worldId, task.pid,
          task.items.map((x) => ({ col: x.col, row: x.row })), task.mode)
      }
      provinceSaveStatus.value = 'saved'
      await loadProvinces()
      await loadProvinceStats()
      render()
    } catch (e) {
      tasks.forEach((task) => task.items.forEach((x) => {
        provinceDirty.set(x.index, { pid: task.pid, mode: task.mode })
      }))
      provinceDirtyCount.value = provinceDirty.size
      provinceSaveStatus.value = 'error'
      ElMessage.error('行省成员保存失败：' + e.message)
    }
  })
  return provinceSaveQueue
}

async function flushProvincesNow () {
  clearTimeout(provinceSaveTimer)
  let guard = 0
  while (provinceDirty.size && activeWorldId && guard++ < 100) {
    await flushProvinces()
    if (provinceSaveStatus.value === 'error') break
  }
  clearTimeout(provinceSaveTimer)
}

function markSettlementDirty (i, sid, mode) {
  settlementDirty.set(i, { sid, mode })
  settlementDirtyCount.value = settlementDirty.size
  settlementSaveStatus.value = 'pending'
  clearTimeout(settlementSaveTimer)
  settlementSaveTimer = setTimeout(flushSettlements, 250)
}

function flushSettlements () {
  if (!settlementDirty.size || !activeWorldId) return Promise.resolve()
  const worldId = activeWorldId
  const groups = new Map()
  for (const [i, op] of settlementDirty.entries()) {
    const key = op.sid + '|' + op.mode
    if (!groups.has(key)) groups.set(key, { sid: op.sid, mode: op.mode, items: [] })
    groups.get(key).items.push({ index: i, col: i % cols, row: Math.floor(i / cols) })
  }
  settlementDirty.clear()
  settlementDirtyCount.value = 0
  settlementSaveStatus.value = 'saving'
  const tasks = []
  for (const g of groups.values()) {
    for (let k = 0; k < g.items.length; k += 300) {
      tasks.push({ sid: g.sid, mode: g.mode, items: g.items.slice(k, k + 300) })
    }
  }
  settlementSaveQueue = settlementSaveQueue.then(async () => {
    try {
      for (const task of tasks) {
        await updateSettlementTiles(worldId, task.sid,
          task.items.map((x) => ({ col: x.col, row: x.row })), task.mode)
      }
      settlementSaveStatus.value = 'saved'
      await loadSettlements()
      await loadSettlementStats()
      render()
    } catch (e) {
      tasks.forEach((task) => task.items.forEach((x) => {
        settlementDirty.set(x.index, { sid: task.sid, mode: task.mode })
      }))
      settlementDirtyCount.value = settlementDirty.size
      settlementSaveStatus.value = 'error'
      ElMessage.error('定居点成员保存失败：' + e.message)
    }
  })
  return settlementSaveQueue
}

async function flushSettlementsNow () {
  clearTimeout(settlementSaveTimer)
  let guard = 0
  while (settlementDirty.size && activeWorldId && guard++ < 100) {
    await flushSettlements()
    if (settlementSaveStatus.value === 'error') break
  }
  clearTimeout(settlementSaveTimer)
}

function applySettlementBrush (cell) {
  if (!selectedSettlementId.value) {
    ElMessage.warning('请先选中或新建定居点')
    return
  }
  const cells = brushCells(cell, settlementRadius.value, cols, rows)
  let changed = 0
  cells.forEach((c) => {
    const i = c[1] * cols + c[0]
    if (settlementBrush.value === 'ADD') {
      if (settlementOf[i] === selectedSettlementId.value) return
      settlementOf[i] = selectedSettlementId.value
      markSettlementDirty(i, selectedSettlementId.value, 'ADD')
    } else {
      if (settlementOf[i] !== selectedSettlementId.value) return
      settlementOf[i] = 0
      markSettlementDirty(i, selectedSettlementId.value, 'REMOVE')
    }
    changed++
  })
  if (changed) rebuildSettlementCells()
  repaint(cells)
  selected.value = cell
  revision.value++
  if (!changed) hoverText.value = '所选地块归属未变化'
}

async function onTileSettlementChange (value) {
  if (!selected.value || !activeWorldId) return
  await flushSettlementsNow()
  const col = selected.value[0]
  const row = selected.value[1]
  const i = row * cols + col
  const old = settlementOf[i] || 0
  const target = Number(value) || 0
  if (old === target) return
  try {
    if (target) {
      await updateSettlementTiles(activeWorldId, target, [{ col, row }], 'ADD')
    } else if (old) {
      await updateSettlementTiles(activeWorldId, old, [{ col, row }], 'REMOVE')
    }
    settlementOf[i] = target
    rebuildSettlementCells()
    repaint([selected.value])
    revision.value++
    await loadSettlements()
    await loadSettlementStats()
  } catch (e) {
    ElMessage.error('定居点归属保存失败：' + e.message)
  }
}

async function onDeleteSettlement () {
  const s = settlementView.value
  if (!s || !activeWorldId || deletingSettlement.value) return
  try {
    await ElMessageBox.confirm(
      `确定删除定居点「${s.name}」吗？其 ${s.tileCount || 0} 个成员地块会变为未设置，地块本身保留。`,
      '删除定居点', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) { return }
  deletingSettlement.value = true
  try {
    await flushSettlementsNow()
    await deleteSettlement(activeWorldId, s.id)
    for (let i = 0; i < total; i++) if (settlementOf[i] === s.id) settlementOf[i] = 0
    settlementAuto.reset()
    settlementEdits.value = {}
    settlementPatch.value = {}
    settlementStats.value = null
    await loadSettlements()
    await loadSettlementStats()
    redrawAll()
    ElMessage.success('定居点已删除')
  } catch (e) {
    ElMessage.error('删除定居点失败：' + e.message)
  } finally {
    deletingSettlement.value = false
  }
}

function applyProvinceBrush (cell) {
  if (!selectedProvinceId.value) {
    ElMessage.warning('请先选中或新建行省')
    return
  }
  const cells = brushCells(cell, provinceRadius.value, cols, rows)
  let changed = 0
  cells.forEach((c) => {
    const i = c[1] * cols + c[0]
    if (provinceBrush.value === 'ADD') {
      if (provinceOf[i] === selectedProvinceId.value) return
      provinceOf[i] = selectedProvinceId.value
      markProvinceDirty(i, selectedProvinceId.value, 'ADD')
    } else {
      if (provinceOf[i] !== selectedProvinceId.value) return
      provinceOf[i] = 0
      markProvinceDirty(i, selectedProvinceId.value, 'REMOVE')
    }
    changed++
  })
  if (changed) rebuildProvinceCells()
  repaint(cells)
  selected.value = cell
  revision.value++
  if (!changed) hoverText.value = '所选地块归属未变化'
}

async function onTileProvinceChange (value) {
  if (!selected.value || !activeWorldId) return
  await flushProvincesNow()
  const col = selected.value[0]
  const row = selected.value[1]
  const i = row * cols + col
  const old = provinceOf[i] || 0
  const target = Number(value) || 0
  if (old === target) return
  try {
    if (target) {
      await updateProvinceTiles(activeWorldId, target, [{ col, row }], 'ADD')
    } else if (old) {
      await updateProvinceTiles(activeWorldId, old, [{ col, row }], 'REMOVE')
    }
    provinceOf[i] = target
    rebuildProvinceCells()
    repaint([selected.value])
    revision.value++
    await loadProvinces()
    await loadProvinceStats()
  } catch (e) {
    ElMessage.error('地块归属保存失败：' + e.message)
  }
}

async function onDeleteProvince () {
  const p = provinceView.value
  if (!p || !activeWorldId || deletingProvince.value) return
  try {
    await ElMessageBox.confirm(
      `确定删除行省「${p.name}」吗？其 ${p.tileCount || 0} 个成员地块会变为未划分，地块本身保留。`,
      '删除行省', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) { return }
  deletingProvince.value = true
  try {
    await flushProvincesNow()
    await deleteProvince(activeWorldId, p.id)
    for (let i = 0; i < total; i++) if (provinceOf[i] === p.id) provinceOf[i] = 0
    provinceAuto.reset()
    provinceEdits.value = {}
    provincePatch.value = {}
    provinceStats.value = null
    await loadProvinces()
    await loadProvinceStats()
    redrawAll()
    ElMessage.success('行省已删除')
  } catch (e) {
    ElMessage.error('删除行省失败：' + e.message)
  } finally {
    deletingProvince.value = false
  }
}

function onNameBlur () {
  if (!activeWorldId) return
  worldNameAuto.commit().then(() => {
    if (worldNameAuto.status.value === 'invalid') {
      const active = worlds.value.find((w) => w.id === activeWorldId)
      if (active) nameDraft.value = active.name
    }
  })
}

async function onDeleteWorld () {
  const world = currentWorld.value
  if (!world || deleting.value) return
  try {
    await ElMessageBox.confirm(
      `确定删除「${world.name}」及其 ${tileCount.value.toLocaleString()} 个地块吗？此操作不可撤销。`,
      '删除世界', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) { return }
  deleting.value = true
  try {
    await flushNow()
    await deleteWorld(world.id)
    currentWorldId.value = null
    await loadWorlds(null, { ensureWorld: false })
    ElMessage.success('世界已删除')
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
    await loadWorlds(world.id, { ensureWorld: false })
  } finally {
    deleting.value = false
  }
}

function applyBrush (cell) {
  if (mode.value === 'inspect') {
    selected.value = cell
    revision.value++
    render()
    return
  }
  if (mode.value === 'province') {
    applyProvinceBrush(cell)
    return
  }
  if (mode.value === 'settlement') {
    applySettlementBrush(cell)
    return
  }
  if (!brush.value && mode.value !== 'resource-remove') return
  // 地标每格至多一个，笔刷固定单格
  const cells = brushCells(cell, mode.value === 'landmark' ? 1 : brushRadius.value, cols, rows)
  let changed = 0
  let skipped = 0
  const allowedLf = mode.value === 'landform'
    ? allowedFor(catalog.value, 'landforms', catalog.value.terrains[terrain[cell[1] * cols + cell[0]]]?.code)
      .filter(inLayer).map((x) => x.code)
    : []
  const allowedRes = (mode.value === 'resource-add' || mode.value === 'resource-remove')
    ? allowedFor(catalog.value, 'resources', catalog.value.terrains[terrain[cell[1] * cols + cell[0]]]?.code)
      .filter(inLayer).map((x) => x.code)
    : []
  cells.forEach((c) => {
    const i = c[1] * cols + c[0]
    const tcode = catalog.value.terrains[terrain[i]]?.code
    if (mode.value === 'terrain') {
      if (!terrainBrushItems.value.some((t) => t.code === brush.value)) { skipped++; return }
      terrain[i] = terrainIndex[brush.value] ?? 0
      const lf = landform[i] >= 0 ? catalog.value.landforms[landform[i]]?.code : null
      if (lf && !allowedFor(catalog.value, 'landforms', brush.value).some((x) => x.code === lf)) landform[i] = -1
      catalog.value.resources.forEach((r, k) => {
        if ((rmask[i] & (1 << k)) && !allowedFor(catalog.value, 'resources', brush.value).some((x) => x.code === r.code)) {
          rmask[i] &= ~(1 << k)
        }
      })
      changed++
    } else if (mode.value === 'landform') {
      if (!allowedLf.includes(brush.value)) { skipped++; return }
      const target = landformIndex[brush.value]
      landform[i] = landform[i] === target ? -1 : target
      changed++
    } else if (mode.value === 'resource-add') {
      if (!allowedRes.includes(brush.value)) { skipped++; return }
      rmask[i] |= (1 << resourceIndex[brush.value])
      changed++
    } else if (mode.value === 'resource-remove') {
      rmask[i] &= ~(1 << resourceIndex[brush.value])
      changed++
    } else if (mode.value === 'landmark') {
      const lm = catalog.value.landmarks.find((l) => l.code === brush.value)
      const tcode = catalog.value.terrains[terrain[i]]?.code
      if (!lm || !inLayer(lm) || !(lm.allowedTerrains || []).includes(tcode)) { skipped++; return }
      landmarkCodes[i] = landmarkCodes[i] === brush.value ? '' : brush.value
      syncLandmarkCells()
      changed++
    }
    markDirty(i)
  })
  repaint(cells)
  selected.value = cell
  revision.value++
  if (skipped) hoverText.value = `跳过 ${skipped} 格（地形不匹配）`
}

function onTerrainChange (code) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  terrain[i] = terrainIndex[code]
  const lf = landform[i] >= 0 ? catalog.value.landforms[landform[i]]?.code : null
  if (lf && !allowedFor(catalog.value, 'landforms', code).some((x) => x.code === lf)) landform[i] = -1
  catalog.value.resources.forEach((r, k) => {
    if ((rmask[i] & (1 << k)) && !allowedFor(catalog.value, 'resources', code).some((x) => x.code === r.code)) rmask[i] &= ~(1 << k)
  })
  markDirty(i)
  repaint([selected.value])
  revision.value++
}

function onLandformChange (code) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  landform[i] = code ? (landformIndex[code] ?? -1) : -1
  markDirty(i)
  repaint([selected.value])
  revision.value++
}

function syncLandmarkCells () {
  landmarkCells = []
  for (let i = 0; i < total; i++) if (landmarkCodes[i]) landmarkCells.push(i)
  statsRevision.value++
}

async function onLandmarkChange (code) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  landmarkCodes[i] = code || ''
  syncLandmarkCells()
  markDirty(i)
  await flushNow()
  render()
  revision.value++
}

/** 切换地块某条边上的河流，并把对侧邻格的反向边同步为相同状态 */
async function toggleRiverEdge (k) {
  if (!selected.value || !RIVER_EDGES[k]) return
  const col = selected.value[0]
  const row = selected.value[1]
  const i = row * cols + col
  const bit = 1 << k
  const enabled = !(riverEdges[i] & bit)
  riverEdges[i] = enabled ? (riverEdges[i] | bit) : (riverEdges[i] & ~bit)
  markDirty(i)
  const cells = [selected.value]
  const neighbor = neighborsOf(col, row)[k]
  if (neighbor && neighbor[0] >= 0 && neighbor[0] < cols && neighbor[1] >= 0 && neighbor[1] < rows) {
    const j = neighbor[1] * cols + neighbor[0]
    const opposite = 1 << ((k + 3) % 6)
    riverEdges[j] = enabled ? (riverEdges[j] | opposite) : (riverEdges[j] & ~opposite)
    markDirty(j)
    cells.push(neighbor)
  }
  repaint(cells)
  revision.value++
  await flushNow()
}

/**
 * 切换地表 / 地下标签。顶层标签可直接往返（自动创建缺失的地下世界）；
 * fromTile=true 表示由通道地标触发，此时只允许从通道所在的地块穿越。
 */
async function switchLayer (target = null, fromTile = false) {
  const world = currentWorld.value
  if (!world || switchingLayer.value) return
  const currentLayer = isUnderground.value ? 'UNDERGROUND' : 'SURFACE'
  const wanted = target || (currentLayer === 'SURFACE' ? 'UNDERGROUND' : 'SURFACE')
  if (wanted === currentLayer) return
  let targetIndex = -1
  if (selected.value) targetIndex = selected.value[1] * cols + selected.value[0]
  if (fromTile) {
    if (targetIndex < 0) {
      ElMessage.warning('请先选中一个带「通道」标记的地标地块')
      return
    }
    const lm = catalog.value.landmarks.find((l) => l.code === landmarkCodes[targetIndex])
    if (!lm || !lm.portal) {
      ElMessage.warning('请先选中一个带「通道」标记的地标地块')
      return
    }
  }
  await flushNow()
  switchingLayer.value = true
  try {
    const surfaceId = currentLayer === 'SURFACE' ? world.id : world.surfaceWorldId
    let counterpartId = surfaceId
    if (wanted === 'UNDERGROUND') {
      let under = worlds.value.find((w) => w.surfaceWorldId === surfaceId)
      if (!under) {
        await ensureUndergroundWorld(surfaceId)
        worlds.value = await listWorlds()
        under = worlds.value.find((w) => w.surfaceWorldId === surfaceId)
        if (under) ElMessage.success('已为该地表世界创建对应的地下世界')
      }
      counterpartId = under?.id
    }
    if (!counterpartId) throw new Error('未找到对应的地下 / 地表世界')
    currentWorldId.value = counterpartId
    brush.value = null
    await selectWorld()
    const counterpart = currentWorld.value
    if (targetIndex >= 0 && counterpart && targetIndex < counterpart.cols * counterpart.rows) {
      selected.value = [targetIndex % counterpart.cols, Math.floor(targetIndex / counterpart.cols)]
      revision.value++
      render()
    }
    if (fromTile) ElMessage.success(wanted === 'UNDERGROUND' ? '已通过通道进入地下世界' : '已通过通道返回地表世界')
  } catch (e) {
    ElMessage.error('切换世界失败：' + (e.message || e))
  } finally {
    switchingLayer.value = false
  }
}

function addResource (code) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  rmask[i] |= (1 << resourceIndex[code])
  markDirty(i)
  repaint([selected.value])
  revision.value++
}

function removeResource (code) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  rmask[i] &= ~(1 << resourceIndex[code])
  markDirty(i)
  repaint([selected.value])
  revision.value++
}

function onNoteInput (value) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  notes[i] = value || ''
  revision.value++
}

function onNoteBlur (e) {
  if (!selected.value) return
  const i = selected.value[1] * cols + selected.value[0]
  // 失焦时以事件目标值为准兜底，确保最后一次输入被保存
  notes[i] = e.target.value ?? notes[i] ?? ''
  markDirty(i)
  revision.value++
}

function onPointerDown (e) {
  canvasRef.value.setPointerCapture(e.pointerId)
  const p = pointerWorld(e)
  if (e.button === 2 || spaceDown) {
    panning = true
    panStart = { x: p.sx, y: p.sy, tx: view.tx, ty: view.ty }
    return
  }
  if (e.button !== 0) return
  const cell = pickHex(p.x, p.y, RADIUS, cols, rows)
  if (cell) {
    painting = true
    applyBrush(cell)
  }
}

function onPointerMove (e) {
  const p = pointerWorld(e)
  if (panning) {
    view.tx = panStart.tx + p.sx - panStart.x
    view.ty = panStart.ty + p.sy - panStart.y
    render()
    return
  }
  const cell = pickHex(p.x, p.y, RADIUS, cols, rows)
  if (cell && (!hover.value || hover.value[0] !== cell[0] || hover.value[1] !== cell[1])) {
    hover.value = cell
    const i = cell[1] * cols + cell[0]
    const t = labelOf(catalog.value, 'terrains', catalog.value.terrains[terrain[i]]?.code)
    const lf = landform[i] >= 0 ? labelOf(catalog.value, 'landforms', catalog.value.landforms[landform[i]]?.code) : '无地貌'
    const rs = catalog.value.resources.filter((r, k) => rmask[i] & (1 << k)).map((r) => r.label).join('、') || '无'
    const pid = provinceOf[i] || 0
    const pname = pid ? (provinces.value.find((p) => p.id === pid)?.name || `行省#${pid}`) : '未划分'
    const sid = settlementOf[i] || 0
    const sname = sid ? (settlements.value.find((s) => s.id === sid)?.name || `定居点#${sid}`) : '无定居点'
    hoverText.value = `(${cell[0]}, ${cell[1]}) ${t} · ${lf} · ${rs} · ${pname} · ${sname}`
    tooltipText.value = hoverText.value
    tooltipStyle.value = {
      left: Math.min(p.sx + 14, (wrapRef.value?.clientWidth || 800) - 300) + 'px',
      top: Math.max(4, p.sy - 34) + 'px'
    }
    render()
  }
  if (painting && cell) applyBrush(cell)
}

function onPointerUp () {
  painting = false
  panning = false
  flush()
  flushProvinces()
  flushSettlements()
}

function onWheel (e) {
  e.preventDefault()
  const p = pointerWorld(e)
  zoomAt(p.sx, p.sy, e.deltaY < 0 ? 1.12 : 1 / 1.12)
}

function onKeyDown (e) { if (e.code === 'Space') spaceDown = true }
function onKeyUp (e) { if (e.code === 'Space') spaceDown = false }

onMounted(async () => {
  ctx = canvasRef.value.getContext('2d')
  const canvas = canvasRef.value
  canvas.addEventListener('pointerdown', onPointerDown)
  canvas.addEventListener('pointermove', onPointerMove)
  canvas.addEventListener('pointerup', onPointerUp)
  canvas.addEventListener('pointerleave', () => { tooltipText.value = ''; hover.value = null; render() })
  canvas.addEventListener('wheel', onWheel, { passive: false })
  document.addEventListener('keydown', onKeyDown)
  document.addEventListener('keyup', onKeyUp)
  observer = new ResizeObserver(resize)
  observer.observe(wrapRef.value)
  await loadCatalog()
  try { factions.value = await listFactions() } catch (e) { factions.value = [] }
  await loadWorlds()
})

onUnmounted(() => {
  clearTimeout(saveTimer)
  clearTimeout(provinceSaveTimer)
  clearTimeout(settlementSaveTimer)
  observer?.disconnect()
  document.removeEventListener('keydown', onKeyDown)
  document.removeEventListener('keyup', onKeyUp)
})
</script>

<style scoped>
.hex-page { height: 100%; display: flex; flex-direction: column; background: var(--bg); color: var(--text); }
.hex-toolbar { flex-shrink: 0; display: flex; flex-direction: column; padding: 5px 16px;
  background: var(--panel); border-bottom: 1px solid var(--border); font-size: 13px; }
.hex-toolbar-row { display: flex; align-items: center; gap: 10px; min-height: 34px; }
.hex-gen-row { border-top: 1px dashed var(--border); padding-top: 3px; }
.gen-dialog-body { color: var(--text); }
.gen-target { margin-bottom: 12px; }
.gen-size-row { display: flex; align-items: center; gap: 8px; }
.gen-size-row .el-input-number { width: 120px; }
.gen-options { display: flex; flex-wrap: wrap; gap: 16px; }
.gen-warning { margin-top: 10px; padding: 8px 10px; border-radius: 5px; background: var(--panel-2); line-height: 1.7; }
.hex-gen-label { color: var(--muted); font-size: 12px; white-space: nowrap; }
.hex-title { font-weight: 600; color: var(--gold); white-space: nowrap; }
.hex-world-select { width: 150px; }
.hex-layer-tabs { display: inline-flex; align-items: center; gap: 2px; padding: 2px; border: 1px solid var(--border);
  border-radius: 6px; background: var(--panel-2); flex-shrink: 0; }
.hex-layer-tab { border: 0; border-radius: 4px; padding: 3px 10px; background: transparent;
  color: var(--muted); font-size: 12px; white-space: nowrap; cursor: pointer; }
.hex-layer-tab:hover { color: var(--text); }
.hex-layer-tab.on { background: rgba(216,180,90,.18); color: var(--gold); font-weight: 600; }
.hex-layer-tab:disabled { cursor: wait; opacity: .6; }
.hex-style-tabs { display: inline-flex; align-items: center; gap: 2px; padding: 2px; border: 1px solid var(--border);
  border-radius: 6px; background: var(--panel-2); flex-shrink: 0; }
.hex-style-tab { border: 0; border-radius: 4px; padding: 3px 9px; background: transparent;
  color: var(--muted); font-size: 12px; font-weight: 600; white-space: nowrap; cursor: pointer; }
.hex-style-tab:hover { color: var(--text); }
.hex-style-tab.on { background: rgba(84,152,178,.2); color: #8ec6dc; }
.hex-name-input { width: 140px; }
.hex-seed-input { width: 220px; }
.hex-number { width: 72px; }
.hex-meta { color: var(--muted); font-size: 12px; white-space: nowrap; }
.hex-spacer { flex: 1; }
.hex-body { flex: 1; min-height: 0; display: grid; grid-template-columns: 236px minmax(0, 1fr) 260px; }
.hex-panel { min-width: 0; overflow: auto; padding: 12px; background: var(--panel); }
.hex-left { border-right: 1px solid var(--border); }
.hex-right { border-left: 1px solid var(--border); }
.hex-panel h3 { margin: 14px 0 8px; font-size: 12px; font-weight: 600; color: var(--gold); letter-spacing: 1px; }
.hex-panel h3:first-child { margin-top: 0; }
/* 右侧面板按区块拆成独立卡片，行省详情 / 地块详情 / 统计之间界限清晰 */
.hex-section { border: 1px solid var(--border); border-radius: 8px; padding: 10px 11px; margin-bottom: 14px;
  background: var(--panel-2); }
.hex-section:last-of-type { margin-bottom: 0; }
.hex-section h3 { margin: 0 0 10px; padding: 0 0 8px; border-bottom: 1px solid var(--border); }
.hex-section h3:first-child { margin-top: 0; }
.hex-subhead { margin: 14px 0 8px; padding-left: 8px; border-left: 2px solid var(--gold);
  font-size: 11px; font-weight: 600; color: var(--gold); letter-spacing: 1px; }
.hex-hint { font-size: 11px; color: var(--muted); line-height: 1.6; }
.hex-btn-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 5px; }
.hex-tool { display: flex; align-items: center; gap: 5px; min-width: 0; padding: 5px 6px; border: 1px solid var(--border);
  border-radius: 5px; background: var(--panel-2); color: var(--text); cursor: pointer; font-size: 11px; text-align: left; }
.hex-tool:hover { border-color: var(--gold); }
.hex-tool.on { border-color: var(--gold); background: rgba(216,180,90,.12); }
.hex-tool small { display: block; font-size: 9px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hex-swatch { width: 12px; height: 12px; border-radius: 3px; border: 1px solid rgba(255,255,255,.25); flex: 0 0 auto; }
.hex-dot { width: 9px; height: 9px; border-radius: 50%; border: 1px solid rgba(255,255,255,.25); flex: 0 0 auto; }
.hex-main { min-width: 0; display: flex; flex-direction: column; background: #ded3bd; }
.hex-canvas-bar { height: 36px; flex-shrink: 0; display: flex; align-items: center; gap: 8px; padding: 0 12px;
  background: var(--panel); border-bottom: 1px solid var(--border); font-size: 11px; color: var(--muted); }
.hex-canvas-bar button { border: 1px solid var(--border); background: var(--panel-2); color: var(--text);
  border-radius: 4px; padding: 2px 8px; cursor: pointer; }
.hex-canvas-bar b { color: var(--text); }
.hex-canvas-wrap { position: relative; flex: 1; min-height: 0; overflow: hidden; }
.hex-canvas-wrap canvas { display: block; width: 100%; height: 100%; }
.hex-empty { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  pointer-events: none; font-size: 13px; color: #6c6253; }
.hex-tooltip { position: absolute; pointer-events: none; padding: 5px 8px; border-radius: 5px; font-size: 11px;
  white-space: nowrap; background: rgba(22,26,46,.94); border: 1px solid var(--border); color: var(--text); }
.hex-status { height: 30px; flex-shrink: 0; display: flex; align-items: center; padding: 0 12px; font-size: 11px;
  color: var(--muted); background: var(--panel); border-top: 1px solid var(--border); }
.hex-tile-head { padding: 8px 10px; border-radius: 6px; background: var(--panel-2); font-size: 12px; line-height: 1.7; margin-bottom: 10px; }
.hex-field { margin-bottom: 10px; }
.hex-field label { display: block; font-size: 11px; color: var(--muted); margin-bottom: 4px; }
.hex-field :deep(.el-select) { width: 100%; }
.hex-chip-row { display: flex; flex-wrap: wrap; gap: 5px; }
.hex-chip { display: inline-flex; align-items: center; gap: 4px; padding: 3px 7px; border-radius: 11px;
  background: var(--panel-2); border: 1px solid var(--border); font-size: 11px; cursor: pointer; }
.hex-chip:hover { border-color: var(--gold); }
.hex-stat-line { display: flex; justify-content: space-between; gap: 8px; padding: 3px 0; font-size: 11px;
  border-bottom: 1px dashed var(--border); }
.hex-stat-line span { display: inline-flex; align-items: center; gap: 5px; }
.hex-footnote { margin-top: 12px; padding-top: 10px; border-top: 1px solid var(--border);
  font-size: 11px; color: var(--muted); line-height: 1.6; }
.hex-province-list, .hex-settlement-list { max-height: 220px; overflow: auto; display: flex; flex-direction: column; gap: 4px; margin-bottom: 8px; }
.hex-province-item, .hex-settlement-item { display: flex; align-items: center; gap: 6px; min-width: 0; padding: 5px 7px; cursor: pointer;
  border: 1px solid var(--border); border-radius: 5px; background: var(--panel-2); color: var(--text); font-size: 11px; text-align: left; }
.hex-province-item:hover, .hex-settlement-item:hover { border-color: var(--gold); }
.hex-province-item.on, .hex-settlement-item.on { border-color: var(--gold); background: rgba(216,180,90,.14); }
.hex-province-name, .hex-settlement-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hex-province-item small, .hex-settlement-item small { color: var(--muted); font-size: 10px; flex: 0 0 auto; }
.hex-settlement-item { flex-wrap: wrap; cursor: default; }
.hex-settlement-main { display: flex; align-items: center; gap: 6px; flex: 1 1 100%; min-width: 0; background: none; border: 0;
  padding: 0; color: inherit; font-size: inherit; text-align: left; cursor: pointer; }
.hex-settlement-goto { flex: 0 0 auto; margin-left: auto; padding: 0 !important; height: auto !important; font-size: 10px !important; }
.hex-rank { flex: 0 0 auto; width: 16px; height: 16px; border-radius: 4px; display: inline-flex; align-items: center;
  justify-content: center; color: #fff; font-size: 10px; font-weight: 600; border: 1px solid rgba(255,255,255,.3); }
.hex-type-option { display: flex; align-items: center; gap: 8px; }
.hex-wide-btn { width: 100%; margin: 6px 0; }
.hex-river-editor { display: flex; align-items: center; gap: 8px; }
.hex-river-svg { width: 76px; height: 72px; flex: 0 0 auto; }
.hex-river-svg polygon { fill: rgba(120,140,160,.14); stroke: var(--border); stroke-width: 2; }
.hex-river-svg line { stroke: rgba(140,150,160,.45); stroke-width: 6; cursor: pointer; transition: stroke .15s; }
.hex-river-svg line:hover { stroke: rgba(75,159,212,.75); }
.hex-river-svg line.on { stroke: #4b9fd4; }
.hex-river-svg text { fill: var(--muted); font-size: 9px; pointer-events: none; }
.hex-river-legend { display: flex; flex-direction: column; gap: 4px; font-size: 10px; color: var(--muted); line-height: 1.5; }
.hex-toggle { margin-top: 10px; }
.hex-select-mode { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin: 2px 0 10px; padding: 7px 10px; border: 1px solid var(--border); border-radius: 8px; background: rgba(13,15,28,.4); }
.hex-select-mode > span { font-size: 11px; color: var(--muted); white-space: nowrap; }
.hex-select-mode :deep(.el-switch__label) { font-size: 11px; }
.hex-autosave { min-height: 14px; margin-bottom: 6px; font-size: 10px; color: var(--muted); }
.hex-autosave.saved { color: #6aa472; }
.hex-autosave.error { color: #e06c6c; }
.hex-summary { margin-top: 6px; line-height: 1.5; }
.catalog-manager { color: var(--text); }
.catalog-toolbar { display: flex; align-items: center; gap: 12px; margin: 4px 0 10px; }
.catalog-list { display: flex; flex-direction: column; gap: 6px; max-height: calc(100vh - 220px); overflow: auto; padding-right: 4px; }
.catalog-row { display: flex; align-items: center; gap: 10px; padding: 8px 10px; border: 1px solid var(--border);
  border-radius: 6px; background: var(--panel-2); }
.catalog-preview { flex: 0 0 84px; display: flex; flex-direction: column; align-items: center; gap: 2px; }
.catalog-map-icon { width: 48px; height: 48px; }
.catalog-map-icon.off { opacity: .4; }
.catalog-preview small { font-size: 9px; color: var(--muted); white-space: nowrap; }
.catalog-main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; font-size: 12px; }
.catalog-main b { color: var(--text); }
.catalog-main small { color: var(--muted); font-size: 10px; }
.catalog-main span { color: var(--muted); font-size: 10px; line-height: 1.45; }
.catalog-mark { min-width: 20px; height: 20px; padding: 0 3px; border-radius: 4px; background: rgba(216,180,90,.18);
  border: 1px solid var(--gold); color: var(--gold); flex: 0 0 auto; display: inline-flex; align-items: center;
  justify-content: center; font-size: 10px; font-style: normal; }
.catalog-mark.off, .hex-dot.off { opacity: .35; }
.catalog-row .hex-dot { width: 18px; height: 18px; color: #fffdf6; font-size: 9px; display: inline-flex;
  align-items: center; justify-content: center; }
.catalog-display { flex: 0 0 auto; font-size: 10px; color: var(--muted); white-space: nowrap; }
.catalog-color-text { margin-left: 10px; font-size: 11px; color: var(--muted); }
.catalog-delete-body p { margin: 0 0 10px; font-size: 13px; color: var(--text); }
.hex-view-toggle { display: inline-flex; align-items: center; gap: 3px; white-space: nowrap; cursor: pointer; }
.hex-view-toggle input { accent-color: var(--gold); }
</style>
