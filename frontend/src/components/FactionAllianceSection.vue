<template>
  <div class="section-card faction-alliance-section" v-loading="loading">
    <div class="section-title">
      <span class="section-icon">✧</span> 联盟
      <small>该阵营加入的多阵营组织；原则加成已计入社会发展</small>
      <el-button link size="small" :loading="loading" @click="load">刷新</el-button>
      <el-button link type="primary" size="small" @click="goToAllianceModule">前往联盟模块</el-button>
    </div>

    <div v-if="!factionId" class="readonly-note">请先选择阵营后再查看联盟。</div>
    <template v-else>
      <div v-if="!loading && !alliances.length" class="alliance-empty">
        <div class="empty-mark">✧</div>
        <div>该阵营尚未加入任何联盟</div>
        <small>联盟由单个阵营发起、多个阵营共同加入；一个阵营不能加入重复目的的联盟。</small>
      </div>

      <div v-else class="alliance-grid">
        <article v-for="alliance in alliances" :key="alliance.id" class="alliance-card"
          :style="{ '--alliance-color': alliance.color || '#d8b45a' }">
          <header class="alliance-card-head">
            <span class="alliance-mark">✦</span>
            <div class="alliance-head-main">
              <h3>{{ alliance.name }}</h3>
              <p>{{ alliance.description || '暂无说明' }}</p>
            </div>
            <span class="alliance-level">Lv.{{ alliance.level }}</span>
          </header>

          <div class="alliance-purpose-row">
            <span v-for="purpose in alliance.purposes || []" :key="purpose.code" class="purpose-chip"
              :style="{ color: purposeColor(purpose.code), borderColor: purposeColor(purpose.code) }">
              <strong>{{ purpose.name }}</strong>
              <em v-for="effect in purposeEffects(alliance, purpose)" :key="effect.key">
                {{ effect.label }} {{ signed(effect.value) }}
              </em>
              <em v-if="!purposeEffects(alliance, purpose).length" class="alliance-muted">当前等级无加成</em>
            </span>
            <span v-if="!(alliance.purposes || []).length" class="alliance-muted">未设置目的</span>
          </div>

          <div class="alliance-cohesion">
            <div class="cohesion-line">
              <span>团结度</span>
              <div class="cohesion-track">
                <div class="cohesion-fill"
                  :style="{ width: Math.max(0, Math.min(100, alliance.cohesion || 0)) + '%' }"></div>
              </div>
              <strong>{{ alliance.cohesion ?? 0 }}/100</strong>
            </div>
            <div class="cohesion-detail">
              <span v-for="item in cohesionRows(alliance)" :key="item.code">
                {{ item.name }} {{ signed(item.value) }}
              </span>
            </div>
          </div>

          <div class="alliance-meta-grid">
            <div>
              <span class="meta-label">成员</span>
              <div class="meta-content">
                <span v-for="member in alliance.members || []" :key="member.factionId" class="member-chip"
                  :class="{ founder: member.founder }">
                  {{ member.factionName }}<small v-if="member.founder">发起</small>
                </span>
              </div>
            </div>
            <div>
              <span class="meta-label">联盟原则</span>
              <div v-if="(alliance.ideologySelections || []).length" class="meta-content">
                <span v-for="item in alliance.ideologySelections" :key="item.ideologyId" class="ideology-chip">
                  {{ item.ideologyName }} Lv.{{ item.level }}
                </span>
              </div>
              <div v-else class="alliance-muted">尚未设置</div>
            </div>
            <div v-if="(alliance.rules || []).length">
              <span class="meta-label">联盟规则</span>
              <div class="meta-content rule-list">
                <span v-for="rule in alliance.rules" :key="rule.id">· {{ rule.content }}</span>
              </div>
            </div>
          </div>
        </article>
      </div>

      <div class="alliance-total">
        <span>该阵营从联盟获得的社会理念加成</span>
        <span v-for="item in totalBonusRows" :key="item.key" class="bonus-chip"
          :style="{ color: item.color, borderColor: item.color }">
          {{ item.label }} +{{ item.value }}
        </span>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { listAlliances } from '../api/alliance'
import { navigate } from '../utils/moduleNav'
import { IDEOLOGIES } from '../utils/ideologies'

const props = defineProps({
  factionId: { type: [Number, String], default: null }
})

const emit = defineEmits(['count-change', 'bonus-change'])

const loading = ref(false)
const alliances = ref([])

function purposeColor(code) {
  const palette = ['#d8b45a', '#e5484d', '#22c55e', '#3b82f6', '#a78bfa', '#f97316']
  const text = String(code || '')
  let hash = 0
  for (const char of text) hash = (hash * 31 + char.charCodeAt(0)) >>> 0
  return palette[hash % palette.length]
}

function signed(value) {
  const num = Number(value) || 0
  return num > 0 ? `+${num}` : String(num)
}

function bonusFor(alliance, ideologyKey) {
  return Number(alliance.ideologyBonus?.[ideologyKey] || 0)
}

function purposeEffects(alliance, purpose) {
  const row = (purpose?.levelEffectRows || []).find((item) => Number(item.level) === Number(alliance.level))
  if (!row) return []
  return IDEOLOGIES
    .map((item) => ({ key: item.key, label: item.label, value: Number(row[item.key]) || 0 }))
    .filter((item) => item.value !== 0)
}

function cohesionRows(alliance) {
  const rows = []
  const details = alliance.cohesionDetails || {}
  for (const [code, value] of Object.entries(details)) {
    if (code === 'CUSTOM') continue
    const names = {
      CULTURE: '文化', FAITH: '信仰', RACE: '种族',
      IDEOLOGY: '理念', DIPLOMACY: '外交', SCALE: '规模'
    }
    rows.push({ code, name: names[code] || code, value })
  }
  return rows
}

const totalBonusRows = computed(() => IDEOLOGIES.map((item) => ({
  ...item,
  value: alliances.value.reduce((sum, alliance) => sum + bonusFor(alliance, item.key), 0)
})))

async function load() {
  if (!props.factionId) {
    alliances.value = []
    emit('count-change', 0)
    emit('bonus-change', null)
    return
  }
  loading.value = true
  try {
    const rows = await listAlliances()
    const id = Number(props.factionId)
    alliances.value = (rows || []).filter((alliance) =>
      (alliance.memberFactionIds || []).some((memberId) => Number(memberId) === id))
    emit('count-change', alliances.value.length)
    const bonus = {}
    for (const item of IDEOLOGIES) {
      bonus[item.key] = totalBonusRows.value.find((row) => row.key === item.key)?.value || 0
    }
    emit('bonus-change', bonus)
  } finally {
    loading.value = false
  }
}

function goToAllianceModule() {
  navigate('alliance')
}

watch(() => props.factionId, () => load())
onMounted(() => load())

defineExpose({ reload: load })
</script>

<style scoped>
.faction-alliance-section {
  margin-bottom: 12px;
}

.faction-alliance-section .section-title {
  flex-wrap: wrap;
}

.faction-alliance-section .section-title :deep(.el-button) {
  margin-left: auto;
}

.faction-alliance-section .section-title :deep(.el-button + .el-button) {
  margin-left: 4px;
}

.alliance-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 32px 12px;
  color: var(--muted);
  font-size: 12px;
}

.alliance-empty .empty-mark {
  font-size: 28px;
  color: var(--gold);
  opacity: 0.7;
}

.alliance-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(360px, 1fr));
  gap: 12px;
}

.alliance-card {
  padding: 14px 16px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--alliance-color);
  border-radius: 10px;
  background: rgba(13, 15, 28, 0.55);
}

.alliance-card-head {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
}

.alliance-mark {
  color: var(--alliance-color);
  font-size: 18px;
  line-height: 1.2;
}

.alliance-head-main {
  flex: 1;
  min-width: 0;
}

.alliance-head-main h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
}

.alliance-head-main p {
  margin: 3px 0 0;
  font-size: 11px;
  line-height: 1.45;
  color: var(--muted);
}

.alliance-level {
  flex-shrink: 0;
  padding: 2px 8px;
  border: 1px solid var(--alliance-color);
  border-radius: 10px;
  color: var(--alliance-color);
  font-size: 10px;
}

.alliance-purpose-row,
.alliance-meta-grid .meta-content {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.purpose-chip,
.ideology-chip,
.member-chip,
.bonus-chip {
  padding: 2px 8px;
  border: 1px solid var(--border);
  border-radius: 10px;
  font-size: 10px;
  white-space: nowrap;
}

.purpose-chip {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px 6px;
  background: rgba(0, 0, 0, 0.2);
  white-space: normal;
}

.purpose-chip strong {
  font-weight: 700;
}

.purpose-chip em {
  font-style: normal;
  opacity: 0.82;
}

.member-chip.founder {
  border-color: var(--gold);
  color: var(--gold);
}

.member-chip small {
  margin-left: 4px;
  font-size: 9px;
}

.alliance-muted {
  color: var(--muted);
  font-size: 11px;
}

.alliance-cohesion {
  margin: 12px 0;
}

.cohesion-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--muted);
}

.cohesion-track {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  overflow: hidden;
  background: #0d1020;
}

.cohesion-fill {
  height: 100%;
  background: var(--alliance-color);
}

.cohesion-line strong {
  color: var(--text);
  font-variant-numeric: tabular-nums;
}

.cohesion-detail {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
  margin-top: 5px;
  font-size: 10px;
  color: var(--muted);
}

.alliance-meta-grid {
  display: grid;
  gap: 8px;
}

.meta-label {
  display: block;
  margin-bottom: 4px;
  color: var(--gold);
  font-size: 10px;
}

.rule-list {
  flex-direction: column;
  gap: 2px;
  color: var(--muted);
  font-size: 10px;
}

.alliance-total {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--border);
  color: var(--muted);
  font-size: 11px;
}
</style>
