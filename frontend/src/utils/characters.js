import { IDEOLOGIES } from './ideologies'
import { UNIT_RANKS, unitRankIndex } from './units'
import { globalConfigMap } from './globalConfig'

export const CHARACTER_RANKS = UNIT_RANKS
export const IDEOLOGY_KEYS = IDEOLOGIES.map((item) => item.key)
export const AMBITION_RENOWN_THRESHOLDS = [100, 250, 450, 700, 1000]
export const AMBITION_LEVELS = [
  { level: 0, name: '尚无声望', renown: 0 },
  { level: 1, name: '默默无闻', renown: 100 },
  { level: 2, name: '初露锋芒', renown: 250 },
  { level: 3, name: '声名渐起', renown: 450 },
  { level: 4, name: '名扬四海', renown: 700 },
  { level: 5, name: '无远弗届', renown: 1000 }
]
export const TRAIT_KINDS = [
  { value: 'GOOD', label: '良好', color: '#22c55e' },
  { value: 'NEUTRAL', label: '中性', color: '#94a3b8' },
  { value: 'BAD', label: '负面', color: '#ef4444' }
]

const EFFECT_FIELD = {
  destruction: 'effectDestruction',
  fusion: 'effectFusion',
  order: 'effectOrder',
  reason: 'effectReason',
  nature: 'effectNature'
}
const MIN_FIELD = {
  destruction: 'minDestruction',
  fusion: 'minFusion',
  order: 'minOrder',
  reason: 'minReason',
  nature: 'minNature'
}

export const capitalize = (value) => value ? value.charAt(0).toUpperCase() + value.slice(1) : value
export const minField = (key) => MIN_FIELD[key] || `min${capitalize(key)}`
export const effectField = (key) => EFFECT_FIELD[key] || `effect${capitalize(key)}`
export const n = (value) => Number.isFinite(Number(value)) ? Number(value) : 0

export function parseIds(value) {
  if (Array.isArray(value)) return value.map(Number).filter((id) => Number.isFinite(id) && id > 0)
  if (value == null || value === '') return []
  try {
    const parsed = JSON.parse(value)
    if (!Array.isArray(parsed)) return []
    return parsed.map(Number).filter((id) => Number.isFinite(id) && id > 0)
  } catch {
    return []
  }
}

export function writeIds(ids) {
  return JSON.stringify([...new Set((ids || []).map(Number).filter((id) => Number.isFinite(id) && id > 0))])
}

export function parseTextList(value) {
  if (Array.isArray(value)) return value.filter((v) => String(v || '').trim())
  if (value == null || value === '') return []
  const text = String(value).trim()
  if (text.startsWith('[')) {
    const ids = parseIds(text)
    if (ids.length) return ids.map(String)
    try {
      const parsed = JSON.parse(text)
      if (Array.isArray(parsed)) return parsed.map((v) => String(v).trim()).filter(Boolean)
    } catch { /* 继续按逗号切分 */ }
  }
  return text.split(/[,，、\n]/).map((v) => v.trim()).filter(Boolean)
}

/** 角色价值观选择：JSON 对象「价值观轴ID -> 档位ID」 */
export function parseValueSelections(value) {
  const result = {}
  if (!value || value === '{}') return result
  try {
    const parsed = typeof value === 'object' ? value : JSON.parse(value)
    Object.entries(parsed || {}).forEach(([axisId, optionId]) => {
      const axis = Number(axisId)
      const option = Number(optionId)
      if (Number.isFinite(axis) && Number.isFinite(option)) result[axis] = option
    })
  } catch { /* 忽略非法选择 */ }
  return result
}

/** 角色价值观选择序列化 */
export function writeValueSelections(selections) {
  const raw = {}
  Object.entries(selections || {}).forEach(([axisId, optionId]) => {
    const axis = Number(axisId)
    const option = Number(optionId)
    if (Number.isFinite(axis) && Number.isFinite(option)) raw[String(axis)] = option
  })
  return JSON.stringify(raw)
}

export function parseSkillLevels(value) {
  const result = {}
  if (!value || value === '{}') return result
  try {
    const parsed = typeof value === 'object' ? value : JSON.parse(value)
    Object.entries(parsed || {}).forEach(([id, level]) => {
      const num = Number(level)
      if (Number.isFinite(num) && num > 0) result[Number(id)] = num
    })
  } catch { /* 忽略非法加点 */ }
  return result
}

export function writeSkillLevels(levels) {
  const result = {}
  Object.entries(levels || {}).forEach(([id, level]) => {
    const num = Number(level)
    if (Number.isFinite(num) && num > 0) result[String(id)] = num
  })
  return JSON.stringify(result)
}

/** 技能前置等级需求：JSON 对象「前置节点ID -> 所需等级」，缺省为 1 */
export function parsePreLevelRequirements(value) {
  const result = {}
  if (!value || value === '{}') return result
  try {
    const parsed = typeof value === 'object' ? value : JSON.parse(value)
    Object.entries(parsed || {}).forEach(([preId, level]) => {
      const id = Number(preId)
      const num = Number(level)
      if (Number.isFinite(id) && id > 0 && Number.isFinite(num) && num > 0) result[id] = num
    })
  } catch { /* 忽略非法需求，按缺省 1 处理 */ }
  return result
}

export function writePreLevelRequirements(requirements) {
  const result = {}
  Object.entries(requirements || {}).forEach(([preId, level]) => {
    const id = Number(preId)
    const num = Number(level)
    if (Number.isFinite(id) && id > 0 && Number.isFinite(num) && num > 0) result[String(id)] = num
  })
  return JSON.stringify(result)
}

export function parseGoals(value) {
  if (!value) return []
  try {
    const parsed = JSON.parse(value)
    if (!Array.isArray(parsed)) return []
    return parsed.map((goal) => ({
      name: String(goal?.name || ''),
      description: String(goal?.description || ''),
      experience: Math.min(10000, Math.max(0, n(goal?.experience)))
    }))
  } catch {
    return []
  }
}

export function parseFinalGoal(value) {
  if (!value) return { name: '', description: '', experience: 0 }
  try {
    const parsed = typeof value === 'object' ? value : JSON.parse(value)
    return {
      name: String(parsed?.name || ''),
      description: String(parsed?.description || ''),
      experience: Math.min(10000, Math.max(0, n(parsed?.experience)))
    }
  } catch {
    return { name: '', description: '', experience: 0 }
  }
}

/** 角色目标进度：JSON 对象「ambitionId + small（索引 -> 进度）+ final（进度）」 */
export function parseGoalProgress(value) {
  if (!value) return {}
  if (typeof value === 'object') return value
  try {
    const parsed = JSON.parse(value)
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch {
    return {}
  }
}

export function writeGoalProgress(progress) {
  return JSON.stringify(progress || {})
}

export function emptyGoalEntry() {
  return { completed: false, count: 0, note: '' }
}

function normalizeGoalEntry(value) {
  const completed = value?.completed === true || Number(value?.completed) === 1
  let count = Math.max(0, Math.min(20, Math.floor(Number(value?.count) || 0)))
  if (completed && count === 0) count = 1
  if (!completed) count = 0
  let note = String(value?.note || '').trim().slice(0, 200)
  if (!completed) note = ''
  return { completed, count, note }
}

/** 按当前野心整理进度；切换野心后旧进度作废，避免目标错位。 */
export function normalizeGoalProgress(value, ambitionId, smallCount = 0) {
  const raw = parseGoalProgress(value)
  const targetId = Number(ambitionId)
  if (!ambitionId || !Number.isFinite(targetId)) return {}
  const sameAmbition = Number(raw.ambitionId) === targetId
  const smallSource = sameAmbition && raw.small && typeof raw.small === 'object' ? raw.small : {}
  const finalSource = sameAmbition && raw.final && typeof raw.final === 'object' ? raw.final : {}
  const small = {}
  for (let i = 0; i < smallCount; i += 1) {
    small[String(i)] = normalizeGoalEntry(smallSource[String(i)])
  }
  return { ambitionId: targetId, small, final: normalizeGoalEntry(finalSource) }
}

/** 声望经验 = 每个已完成目标的完成次数 × 野心库中该目标的 experience。 */
export function ambitionProgressSummary(progress, ambition) {
  const raw = parseGoalProgress(progress)
  const small = raw.small && typeof raw.small === 'object' ? raw.small : {}
  const goals = parseGoals(ambition?.smallGoals)
  const finalGoal = parseFinalGoal(ambition?.finalGoal)
  let smallCount = 0
  let renown = 0
  Object.entries(small).forEach(([key, entry]) => {
    const completed = entry?.completed === true || Number(entry?.completed) === 1
    if (!completed) return
    const count = Math.max(0, Number(entry?.count) || 0)
    smallCount += count
    const index = Number(key)
    if (Number.isInteger(index) && index >= 0 && index < goals.length) {
      renown += count * goals[index].experience
    }
  })
  const finalCompleted = raw.final?.completed === true || Number(raw.final?.completed) === 1
  if (finalCompleted) renown += Math.max(0, Number(raw.final?.count) || 0) * finalGoal.experience
  return { smallCount, finalCompleted, renown }
}

export function ambitionLevelFromProgress(progress, ambition) {
  return ambitionLevelOf(ambitionProgressSummary(progress, ambition).renown)
}

export function ambitionNextRenown(level) {
  const current = Number(level) || 0
  const configured = globalConfigMap.value['ambition.renown_thresholds']
  const thresholds = Array.isArray(configured) && configured.length
    ? configured.map(Number) : AMBITION_RENOWN_THRESHOLDS
  return thresholds[current] ?? null
}

export function emptyLevelEffect() {
  return IDEOLOGY_KEYS.reduce((acc, key) => ({ ...acc, [key]: 0 }), {})
}

export function defaultLevelEffects() {
  return Array.from({ length: 5 }, () => emptyLevelEffect())
}

export function parseLevelEffects(value) {
  let rows = []
  try {
    const parsed = value ? JSON.parse(value) : []
    if (Array.isArray(parsed)) rows = parsed
  } catch { rows = [] }
  return Array.from({ length: 5 }, (_, index) => {
    const row = rows[index] || {}
    const result = emptyLevelEffect()
    IDEOLOGY_KEYS.forEach((key) => { result[key] = n(row[key]) })
    return result
  })
}

export function canSelectLegend(rank) {
  return unitRankIndex(rank) >= unitRankIndex('LEGENDARY')
}

export function perkSlots(rank) {
  const configured = globalConfigMap.value['character.perk_slots_by_rank']
  const table = Array.isArray(configured) && configured.length === 5
    ? configured.map(Number) : [0, 1, 2, 3, 4]
  const index = unitRankIndex(rank)
  return index > 0 && index <= table.length ? table[index - 1] : 0
}

/** 按累计声望经验返回野心等级；不足 100 为 0 级。 */
export function ambitionLevelOf(renown) {
  const value = Math.max(0, Number(renown) || 0)
  const configured = globalConfigMap.value['ambition.renown_thresholds']
  const thresholds = Array.isArray(configured) && configured.length
    ? configured.map(Number) : AMBITION_RENOWN_THRESHOLDS
  let level = 0
  thresholds.forEach((threshold, index) => {
    if (value >= threshold) level = index + 1
  })
  return level
}

export function ambitionLevelName(level) {
  return AMBITION_LEVELS.find((item) => item.level === Number(level))?.name || AMBITION_LEVELS[0].name
}

export function meetsMinIdeology(values, row) {
  if (!row) return true
  return IDEOLOGY_KEYS.every((key) => {
    const min = row[minField(key)]
    return min == null || min === '' || n(values?.[key]) >= n(min)
  })
}

function addEffect(target, row, times = 1) {
  if (!row) return
  IDEOLOGY_KEYS.forEach((key) => {
    target[key] += n(row[effectField(key)]) * times
  })
}

function emptyIdeology() {
  return IDEOLOGY_KEYS.reduce((acc, key) => ({ ...acc, [key]: 0 }), {})
}

export const CHARACTER_IDEOLOGY_SOURCES = [
  { key: 'career', label: '职业技能', short: '职业' },
  { key: 'legend', label: '传奇技能', short: '传奇' },
  { key: 'value', label: '价值观', short: '价值' },
  { key: 'raceTrait', label: '种族特性', short: '种族' },
  { key: 'identity', label: '身份', short: '身份' },
  { key: 'trait', label: '特质', short: '特质' },
  { key: 'perk', label: '理念特技', short: '特技' },
  { key: 'ambition', label: '野心', short: '野心' }
]

/** 前端预览社会理念的分项来源：规则与后端 CharacterServiceImpl.computeIdeology 保持一致。 */
export function computeCharacterIdeologyBreakdown(form, libs = {}) {
  const sources = CHARACTER_IDEOLOGY_SOURCES.reduce((acc, source) => {
    acc[source.key] = emptyIdeology()
    return acc
  }, {})
  if (!form) return { sources, total: emptyIdeology() }

  const careerNodes = libs.careerNodes || []
  const legendNodes = libs.legendNodes || []
  const careerLevels = parseSkillLevels(form.careerSkills ?? form.careerSkillMap)
  const legendLevels = parseSkillLevels(form.legendSkills ?? form.legendSkillMap)

  Object.entries(careerLevels).forEach(([id, level]) => {
    const node = careerNodes.find((item) => Number(item.id) === Number(id))
    addEffect(sources.career, node, level)
  })
  Object.entries(legendLevels).forEach(([id, level]) => {
    const node = legendNodes.find((item) => Number(item.id) === Number(id))
    addEffect(sources.legend, node, level)
  })

  // 价值观：所选档位的五项理念增减（档位字段无 effect 前缀）
  const selections = parseValueSelections(form.valueSelections ?? form.valueSelectionMap)
  ;(libs.valueAxes || []).forEach((axis) => {
    const optionId = Number(selections[Number(axis.id)])
    if (!optionId) return
    const option = (axis.options || []).find((item) => Number(item.id) === optionId)
    if (!option) return
    IDEOLOGY_KEYS.forEach((key) => { sources.value[key] += n(option[key]) })
  })

  const race = (libs.races || []).find((item) => Number(item.id) === Number(form.raceId))
  ;(race?.traits || []).forEach((trait) => addEffect(sources.raceTrait, trait))

  const identityIds = parseIds(form.identityIds ?? form.identityIdList)
  identityIds.forEach((id) => addEffect(sources.identity, (libs.identities || []).find((item) => Number(item.id) === id)))
  const traitIds = parseIds(form.traitIds ?? form.traitIdList)
  traitIds.forEach((id) => addEffect(sources.trait, (libs.traits || []).find((item) => Number(item.id) === id)))
  const perkIds = parseIds(form.perkIds ?? form.perkIdList)
  perkIds.forEach((id) => addEffect(sources.perk, (libs.perks || []).find((item) => Number(item.id) === id)))

  if (form.ambitionId) {
    const ambition = (libs.ambitions || []).find((item) => Number(item.id) === Number(form.ambitionId))
    const level = ambitionLevelFromProgress(form.goalProgress, ambition)
    const effects = parseLevelEffects(ambition?.levelEffects)[level - 1]
    addEffect(sources.ambition, effects)
  }

  const total = emptyIdeology()
  IDEOLOGY_KEYS.forEach((key) => {
    total[key] = CHARACTER_IDEOLOGY_SOURCES.reduce((sum, source) => sum + sources[source.key][key], 0)
  })
  return { sources, total }
}

/** 前端预览社会理念：规则与后端 CharacterServiceImpl.computeIdeology 保持一致。 */
export function computeCharacterIdeology(form, libs = {}) {
  return computeCharacterIdeologyBreakdown(form, libs).total
}

/** 源限制（种族 / 职业 / 传奇）与理念下限，用于角色编辑页筛选可用项。 */
export function sourceRestrictionsMet(row, form, values) {
  if (!row) return true
  const races = parseIds(row.allowedRaceIds)
  if (races.length && !races.includes(Number(form.raceId))) return false
  const careers = parseIds(row.requiredCareerIds || row.allowedCareerIds)
  if (careers.length && !careers.includes(Number(form.careerId))) return false
  const legends = parseIds(row.requiredLegendIds)
  if (legends.length && (!form.legendId || !legends.includes(Number(form.legendId)))) return false
  return meetsMinIdeology(values, row)
}
