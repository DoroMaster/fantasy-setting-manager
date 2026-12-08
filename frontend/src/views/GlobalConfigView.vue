<template>
  <div class="app-shell config-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">✦</span>
        <div>
          <h1>奇幻设定管理器</h1>
          <p>FANTASY CODEX · 全局配置</p>
        </div>
      </div>
      <div class="topbar-meta">跨模块规则参数 · 变更需二次确认</div>
    </header>

    <main class="config-workspace">
      <aside class="config-sidebar">
        <div class="panel-head"><h2>配置分组</h2></div>
        <div class="category-list">
          <div
            v-for="group in groups"
            :key="group.code"
            class="category-item"
            :class="{ active: category === group.code }"
            @click="category = group.code"
          >
            <span>{{ group.name }}</span>
            <b>{{ group.count }}</b>
          </div>
        </div>
      </aside>

      <section class="config-editor">
        <div class="config-editor-head">
          <div>
            <h2>全局配置</h2>
            <p>仅收录跨模块、影响计算结果的业务规则；枚举与目录数据仍留在各自模块</p>
          </div>
          <div class="config-head-actions">
            <el-input v-model="search" size="small" placeholder="搜索名称或配置键" clearable style="width: 220px" />
            <el-button size="small" :loading="loading" @click="load">刷新</el-button>
          </div>
        </div>

        <div class="mode-banner" :class="ideologyEnabled ? 'on' : 'off'">
          <span class="mode-dot"></span>
          <div>
            <strong>社会理念：{{ ideologyEnabled ? '开启（五维模式）' : '关闭（直录发展度模式）' }}</strong>
            <p>{{ ideologyEnabled
              ? '社会发展度 = 五项有效理念合计；个人理念、理念影响与理念限制均生效。'
              : '阵营社会发展度改为直接录入；个人理念、理念影响与理念限制一并停用，历史数据保留。' }}</p>
          </div>
        </div>

        <div class="config-list" v-loading="loading">
          <div
            v-for="row in filtered"
            :key="row.code"
            class="config-card"
            :class="{ selected: selected?.code === row.code, muted: !applicable(row) }"
            @click="openEditor(row)"
          >
            <div class="config-title">
              <span class="config-name">{{ row.name }}</span>
              <span class="risk-badge" :class="row.riskLevel?.toLowerCase()">{{ riskLabel(row.riskLevel) }}</span>
              <span v-if="!applicable(row)" class="mode-badge">当前模式不适用</span>
            </div>
            <div class="config-code">{{ row.code }} · {{ typeLabel(row.valueType) }}</div>
            <div class="config-desc">{{ row.description }}</div>
            <div class="config-value">
              <span>当前值</span><code>{{ displayValue(row) }}</code>
              <span class="config-default">默认 {{ row.defaultJson }}</span>
            </div>
          </div>
          <el-empty v-if="!filtered.length && !loading" description="没有匹配的配置" />
        </div>
      </section>
    </main>

    <el-drawer v-model="drawer" size="460px" :with-header="false">
      <div v-if="selected" class="drawer-body">
        <div class="drawer-head">
          <div>
            <h3>编辑 · {{ selected.name }}</h3>
            <p>{{ selected.code }}</p>
          </div>
          <el-button link @click="drawer = false">关闭</el-button>
        </div>

        <div class="drawer-note">{{ selected.description }}</div>

        <div v-if="selected.valueType === 'BOOLEAN'" class="boolean-field">
          <el-switch v-model="draftBoolean" active-text="开启" inactive-text="关闭" />
        </div>
        <div v-else>
          <div class="field-label">配置值（JSON）</div>
          <el-input v-model="draftText" type="textarea" :rows="7" />
        </div>

        <div class="field-label">变更原因（可选）</div>
        <el-input v-model="reason" placeholder="例如：调整时代晋升节奏" />

        <div class="impact-box">
          <div class="field-label">旧值 → 新值</div>
          <div class="impact-value"><code>{{ selected.valueJson }}</code><span>→</span><code>{{ draftJson }}</code></div>
          <div class="field-label">影响模块</div>
          <div class="impact-modules">{{ selected.impactModules || '—' }}</div>
          <div v-if="!applicable(selected)" class="impact-warning">当前模式不适用，修改后不会生效。</div>
        </div>

        <div class="drawer-actions">
          <el-button @click="resetSelected">恢复默认</el-button>
          <el-button @click="drawer = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="saveSelected">保存并生效</el-button>
        </div>

        <div class="history-section">
          <div class="field-label">变更记录</div>
          <div v-for="item in history" :key="item.id" class="history-row">
            <span>{{ item.changedAt }}</span>
            <code>{{ item.oldValue }} → {{ item.newValue }}</code>
            <span>{{ item.reason || '—' }}</span>
          </div>
          <el-empty v-if="!history.length" description="暂无变更记录" :image-size="48" />
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listGlobalConfigs, updateGlobalConfig, resetGlobalConfig, getGlobalConfigHistory
} from '../api/globalConfig'
import { globalConfigMap, ideologyEnabled, refreshGlobalConfigs } from '../utils/globalConfig'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const category = ref('ALL')
const search = ref('')
const drawer = ref(false)
const selected = ref(null)
const draftBoolean = ref(true)
const draftText = ref('')
const reason = ref('')
const history = ref([])

const groups = computed(() => {
  const map = new Map()
  map.set('ALL', { code: 'ALL', name: '全部配置', count: rows.value.length })
  const labels = {
    MODE: '模式开关', GROWTH: '时代与成长', SOCIAL: '社会发展',
    ALLIANCE: '联盟', DIPLOMACY: '外交', FAITH: '信仰与派系', CHARACTER: '角色与内容'
  }
  for (const row of rows.value) {
    const code = row.category || 'OTHER'
    if (!map.has(code)) map.set(code, { code, name: labels[code] || code, count: 0 })
    map.get(code).count++
  }
  return [...map.values()]
})

const filtered = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return rows.value.filter((row) => {
    if (category.value !== 'ALL' && row.category !== category.value) return false
    if (!keyword) return true
    return (row.name + row.code + (row.description || '')).toLowerCase().includes(keyword)
  })
})

const draftJson = computed(() => {
  if (!selected.value) return ''
  return selected.value.valueType === 'BOOLEAN' ? String(draftBoolean.value) : draftText.value
})

function applicable (row) {
  if (row.mode === 'IDEOLOGY_ON') return ideologyEnabled.value
  if (row.mode === 'IDEOLOGY_OFF') return !ideologyEnabled.value
  return true
}

function displayValue (row) {
  return row.valueJson
}

function typeLabel (type) {
  return ({ BOOLEAN: '布尔', NUMBER: '数值', ARRAY: '数组', OBJECT: '对象', MAP: '映射' })[type] || type
}

function riskLabel (risk) {
  return ({ HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' })[risk] || risk
}

async function load () {
  loading.value = true
  try {
    const [list] = await Promise.all([listGlobalConfigs(), refreshGlobalConfigs()])
    rows.value = list || []
  } catch (error) {
    ElMessage.error(`配置加载失败：${error.message || error}`)
  } finally {
    loading.value = false
  }
}

async function openEditor (row) {
  selected.value = row
  draftBoolean.value = row.valueJson === 'true'
  draftText.value = row.valueJson
  reason.value = ''
  drawer.value = true
  try {
    history.value = await getGlobalConfigHistory(row.code) || []
  } catch (error) {
    history.value = []
  }
}

function parseDraft () {
  if (selected.value.valueType === 'BOOLEAN') return draftBoolean.value
  try {
    return JSON.parse(draftText.value)
  } catch (error) {
    throw new Error('配置值不是合法 JSON')
  }
}

async function saveSelected () {
  if (!selected.value) return
  let value
  try {
    value = parseDraft()
  } catch (error) {
    ElMessage.error(error.message)
    return
  }
  if (selected.value.code === 'ideology.enabled' && value !== (selected.value.valueJson === 'true')) {
    try {
      await ElMessageBox.confirm(
        value
          ? '开启后社会发展度恢复为五项理念合计，直录数值将保留但不再生效。'
          : '关闭后社会发展度改为直录数值，个人理念及相关限制停用；各阵营当前计算值会快照回填。该操作会影响时代与科技解锁。',
        '确认切换社会理念模式', { type: 'warning', confirmButtonText: '确认切换', cancelButtonText: '取消' }
      )
    } catch (e) { return }
  }
  saving.value = true
  try {
    const saved = await updateGlobalConfig(selected.value.code, value, reason.value)
    const index = rows.value.findIndex((row) => row.code === saved.code)
    if (index >= 0) rows.value.splice(index, 1, saved)
    await refreshGlobalConfigs()
    history.value = await getGlobalConfigHistory(saved.code) || []
    ElMessage.success('配置已保存并生效')
  } catch (error) {
    ElMessage.error(`保存失败：${error.message || error}`)
  } finally {
    saving.value = false
  }
}

async function resetSelected () {
  if (!selected.value) return
  try {
    await ElMessageBox.confirm('恢复为该配置项的出厂默认值？', '恢复默认', { type: 'warning' })
  } catch (e) { return }
  try {
    const saved = await resetGlobalConfig(selected.value.code)
    const index = rows.value.findIndex((row) => row.code === saved.code)
    if (index >= 0) rows.value.splice(index, 1, saved)
    draftBoolean.value = saved.valueJson === 'true'
    draftText.value = saved.valueJson
    await refreshGlobalConfigs()
    history.value = await getGlobalConfigHistory(saved.code) || []
    ElMessage.success('已恢复默认')
  } catch (error) {
    ElMessage.error(`恢复失败：${error.message || error}`)
  }
}

onMounted(load)
</script>

<style scoped>
/* 本项目实际使用的调色板来自 styles/main.css；这里做局部映射，避免引用不存在的变量。 */
.config-shell,
.drawer-body {
  --card: var(--panel);
  --background: var(--panel-2);
  --foreground: var(--text);
  --muted-foreground: var(--muted);
  --border-radius-lg: 14px;
  --border-radius-md: 10px;
  --status-info: var(--accent);
  --status-info-surface: rgba(59, 130, 246, 0.14);
  --status-warning: var(--gold);
  --status-warning-surface: rgba(216, 180, 90, 0.14);
  --status-danger: #e5484d;
  --status-danger-surface: rgba(229, 72, 77, 0.14);
}

.config-shell {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.config-workspace {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 218px minmax(0, 1fr);
  gap: 16px;
  padding: 16px 22px;
  align-items: stretch;
}

.config-sidebar,
.config-editor {
  min-width: 0;
  min-height: 0;
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: var(--border-radius-lg);
  padding: 16px;
  overflow-y: auto;
}

.config-sidebar .panel-head {
  padding: 0 0 12px;
  border-bottom: 1px solid var(--border);
}

.panel-head h2,
.config-editor-head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--foreground);
}

.config-editor-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 14px;
}

.config-editor-head p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--muted-foreground);
}

.config-head-actions {
  display: flex;
  flex: none;
  gap: 8px;
}

.category-list {
  display: grid;
  gap: 4px;
  margin-top: 12px;
}

.category-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 10px;
  border: 1px solid transparent;
  border-radius: var(--border-radius-md);
  font-size: 13px;
  cursor: pointer;
  color: var(--foreground);
  background: var(--background);
  transition: 0.15s;
}

.category-item:hover {
  border-color: var(--border);
}

.category-item.active {
  border-color: rgba(59, 130, 246, 0.45);
  background: var(--status-info-surface);
  color: var(--status-info);
}

.category-item b {
  font-weight: 500;
}

.mode-banner {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 12px 14px;
  border: 1px solid rgba(59, 130, 246, 0.3);
  border-radius: var(--border-radius-md);
  background: var(--status-info-surface);
  margin-bottom: 14px;
}

.mode-banner.off {
  border-color: rgba(216, 180, 90, 0.3);
  background: var(--status-warning-surface);
}

.mode-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--status-info);
  margin-top: 6px;
  flex: none;
}

.mode-banner.off .mode-dot {
  background: var(--status-warning);
}

.mode-banner strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--foreground);
}

.mode-banner p {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.5;
  color: var(--muted-foreground);
}

.config-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 10px;
  align-content: start;
}

.config-card {
  border: 1px solid var(--border);
  border-radius: var(--border-radius-md);
  padding: 12px 14px;
  cursor: pointer;
  background: var(--background);
  transition: 0.15s;
}

.config-card:hover {
  border-color: var(--status-info);
  transform: translateY(-1px);
}

.config-card.selected {
  border-color: var(--status-info);
  background: var(--status-info-surface);
}

.config-card.muted {
  opacity: 0.72;
}

.config-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.config-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--foreground);
}

.risk-badge,
.mode-badge {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 999px;
  white-space: nowrap;
}

.risk-badge.medium {
  background: var(--status-warning-surface);
  color: var(--status-warning);
}

.risk-badge.high {
  background: var(--status-danger-surface);
  color: var(--status-danger);
}

.risk-badge.low,
.mode-badge {
  background: rgba(143, 151, 181, 0.16);
  color: var(--muted-foreground);
}

.config-code,
.config-desc,
.config-value {
  font-size: 12px;
  color: var(--muted-foreground);
  margin-top: 6px;
}

.config-code {
  font-family: Consolas, Monaco, monospace;
}

.config-desc {
  line-height: 1.55;
  min-height: 37px;
}

.config-value {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
  padding-top: 8px;
  border-top: 1px dashed var(--border);
}

.config-value code {
  color: var(--foreground);
  word-break: break-all;
}

.config-default {
  margin-left: auto;
  color: var(--muted);
}

.drawer-body {
  padding: 6px 4px;
  color: var(--foreground);
}

.drawer-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.drawer-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--foreground);
}

.drawer-head p {
  margin: 4px 0 0;
  font-size: 12px;
  font-family: Consolas, Monaco, monospace;
  color: var(--muted-foreground);
}

.drawer-note {
  font-size: 12px;
  color: var(--muted-foreground);
  line-height: 1.6;
  margin: 14px 0;
}

.boolean-field {
  padding: 12px;
  background: var(--background);
  border: 1px solid var(--border);
  border-radius: var(--border-radius-md);
}

.field-label {
  font-size: 12px;
  color: var(--muted-foreground);
  margin: 14px 0 6px;
}

.impact-box {
  margin-top: 16px;
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: var(--border-radius-md);
  background: var(--background);
}

.impact-value {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--muted-foreground);
}

.impact-value code {
  color: var(--foreground);
  word-break: break-all;
}

.impact-modules {
  font-size: 12px;
  color: var(--foreground);
}

.impact-warning {
  margin-top: 10px;
  font-size: 12px;
  color: var(--status-warning);
}

.drawer-actions {
  display: flex;
  gap: 8px;
  margin: 18px 0;
  flex-wrap: wrap;
}

.history-section {
  border-top: 1px solid var(--border);
  padding-top: 12px;
}

.history-row {
  display: grid;
  grid-template-columns: 140px minmax(0, 1fr);
  gap: 2px 8px;
  font-size: 11px;
  color: var(--muted-foreground);
  padding: 6px 0;
  border-bottom: 1px solid var(--border);
}

.history-row code {
  color: var(--foreground);
  word-break: break-all;
}

.history-row span:last-child {
  grid-column: 2;
}

@media (max-width: 1100px) {
  .config-workspace {
    grid-template-columns: 180px minmax(0, 1fr);
    padding: 14px;
  }
  .config-list {
    grid-template-columns: 1fr;
  }
  .config-editor-head {
    flex-direction: column;
  }
}
</style>
