import { ERAS, eraName, eraColor, eraIndexOf } from './eras'

// 单位类型
export const UNIT_TYPES = [
  { value: 'DRILL', label: '操典单位', desc: '由训练操典结合种族与装备派生' },
  { value: 'CRAFTED', label: '制造单位', desc: '由制造图纸消耗资源并配备装备产出' },
  { value: 'NATIVE', label: '原生单位', desc: '保持原始形态，拥有各自特有能力' }
]

export function unitTypeName(code) {
  return UNIT_TYPES.find((t) => t.value === code)?.label || code || '未知'
}

// 单位位阶：核心 → 精英 → 冠军 → 传奇 → 神话
export const UNIT_RANKS = [
  { value: 'CORE', label: '核心', desc: '阵营最基础、数量最多的常规单位', color: '#94a3b8' },
  { value: 'ELITE', label: '精英', desc: '经过选拔与专门训练、承担关键任务的精锐单位', color: '#22c55e' },
  { value: 'CHAMPION', label: '冠军', desc: '在战绩或技艺上脱颖而出、能够主导局部战局的强者单位', color: '#3b82f6' },
  { value: 'LEGENDARY', label: '传奇', desc: '事迹广为流传、足以改变阵营命运的传奇单位', color: '#a855f7' },
  { value: 'MYTHIC', label: '神话', desc: '接近传说本身、拥有超凡地位与象征意义的神话单位', color: '#f59e0b' }
]

export function unitRankMeta(code) {
  return UNIT_RANKS.find((r) => r.value === code) || UNIT_RANKS[0]
}

export function unitRankName(code) {
  return unitRankMeta(code).label
}

/** 位阶排序序号：核心 → 精英 → 冠军 → 传奇 → 神话；未知值排末尾 */
export function unitRankIndex(code) {
  const index = UNIT_RANKS.findIndex((r) => r.value === code)
  return index < 0 ? UNIT_RANKS.length : index
}

export function unitRankStyle(code) {
  const color = unitRankMeta(code).color
  return { color, borderColor: color, backgroundColor: color + '1a' }
}

// 图纸类型
export const BLUEPRINT_TYPES = [
  { value: 'EQUIPMENT', label: '装备图纸', desc: '按图纸与资源制造装备，记入阵营装备库' },
  { value: 'UNIT', label: '单位图纸', desc: '按图纸框架、资源与装备制造单位' }
]

export function blueprintTypeName(code) {
  return BLUEPRINT_TYPES.find((t) => t.value === code)?.label || code || '未知'
}

// 装备强化类型：主要强化每件装备最多一项，次要强化可多选
export const ENHANCEMENT_TYPES = [
  { value: 'PRIMARY', label: '主要强化', desc: '每件装备最多选择一项' },
  { value: 'SECONDARY', label: '次要强化', desc: '每件装备可叠加多项' }
]

export function enhancementTypeName(code) {
  return ENHANCEMENT_TYPES.find((t) => t.value === code)?.label || code || '未知'
}

/** 装备强化适用的装备类别（JSON 字符串数组） */
export function enhancementAllowedCategories(enhancement) {
  return parseStringArray(enhancement?.allowedCategories)
}

/** 强化是否可作用于指定装备类别 */
export function isEnhancementApplicable(enhancement, category) {
  if (!category) return false
  return enhancementAllowedCategories(enhancement).includes(category)
}

// 装备类别 / 品质 / 槽位（允许自定义）
export const EQUIPMENT_CATEGORIES = ['武器', '护甲', '道具', '消耗品', '坐骑', '其他']
export const EQUIPMENT_QUALITIES = ['普通', '精良', '稀有', '史诗', '传奇']
export const EQUIPMENT_SLOTS = ['主手', '副手', '身体', '头部', '足部', '饰品', '无']

// 时代选项（沿用全局时代目录）
export const ERA_OPTIONS = ERAS.map((e) => ({
  value: e.code,
  label: e.name,
  color: eraColor(e.code),
  range: e.range,
  description: e.description
}))
export { eraName, eraColor }

// 操典 / 图纸的解锁需求：单个科技节点、政体节点或文化
export const UNLOCK_TYPES = [
  { value: 'TECH', label: '科技', desc: '研发该科技节点后解锁' },
  { value: 'ORGANIZATION_FORM', label: '组织形态', desc: '阵营采用该组织形态后解锁' },
  { value: 'POWER_SYSTEM', label: '权力制度', desc: '阵营采用该权力制度后解锁' },
  { value: 'COUNCIL_SYSTEM', label: '议政制度', desc: '阵营采用该议政制度后解锁' },
  { value: 'CULTURE', label: '文化', desc: '阵营将该文化设为官方或认可后解锁' }
]

export function unlockTypeName(code) {
  return UNLOCK_TYPES.find((t) => t.value === code)?.label || code || '无限制'
}

/** 表单用组合值：类型:节点ID */
export function unlockKey(type, nodeId) {
  return type && nodeId != null ? `${type}:${nodeId}` : ''
}

/** 反向拆解表单组合值 */
export function parseUnlockKey(value) {
  if (!value || typeof value !== 'string') return { unlockType: null, unlockNodeId: null }
  const [type, rawId] = value.split(':')
  const nodeId = Number(rawId)
  if (!UNLOCK_TYPES.some((t) => t.value === type) || !Number.isFinite(nodeId)) {
    return { unlockType: null, unlockNodeId: null }
  }
  return { unlockType: type, unlockNodeId: nodeId }
}

/** 解析 JSON 字符串数组，失败返回空数组 */
export function parseStringArray(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

/** 解析类别多选字段：JSON 数组或历史单值文本 */
export function parseCategoryArray(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  const parsed = parseStringArray(value)
  return parsed.length ? parsed : [value]
}

/** 装备类别下拉选项：按装备类型树第二级分组，历史类别保留为旧值组 */
export function equipmentCategoryGroups(tree, legacyNames = []) {
  const groups = (tree || [])
    .filter((n) => n.nodeType === 'TYPE')
    .map((type) => ({
      label: type.name,
      options: (type.children || [])
        .filter((c) => c.nodeType === 'CATEGORY')
        .map((c) => ({ value: c.name, label: c.name, description: c.description }))
    }))
    .filter((g) => g.options.length)
  const known = new Set(groups.flatMap((g) => g.options.map((o) => o.value)))
  const legacy = [...new Set((legacyNames || []).filter(Boolean))]
    .filter((name) => !known.has(name))
    .map((name) => ({ value: name, label: name, description: '历史值，不在装备类别库中' }))
  if (legacy.length) groups.unshift({ label: '历史值', options: legacy })
  return groups
}

/** 解析「装备类型 -> 类别名数组」映射，可带历史字段兜底 */
export function parseCategoryMap(value, fallback = {}) {
  const map = { ...(fallback || {}) }
  if (!value) return map
  let parsed = value
  if (typeof value === 'string') {
    try { parsed = JSON.parse(value) } catch { return map }
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return map
  Object.entries(parsed).forEach(([type, list]) => {
    if (Array.isArray(list)) {
      map[type] = list.filter((v) => typeof v === 'string' && v)
    } else if (typeof list === 'string' && list) {
      map[type] = [list]
    }
  })
  return map
}

/** 按所选装备类型汇总「类型 -> 类别」映射，得到来源可用的装备类别 */
function allowedCategoriesFrom(slotsValue, categoryMapValue, fallback = {}) {
  const slots = parseStringArray(slotsValue)
  const map = parseCategoryMap(categoryMapValue, fallback)
  Object.keys(map).forEach((name) => { if (slots.length && !slots.includes(name)) delete map[name] })
  return [...new Set(Object.values(map).flat().filter(Boolean))]
}

/** 操典可用装备类别：按所选装备类型汇总映射，兼容历史武器/护甲字段 */
export function drillAllowedCategories(drill) {
  if (!drill) return []
  return allowedCategoriesFrom(drill.equipSlots, drill.equipCategoryMap, {
    武器: parseCategoryArray(drill.weaponType),
    护甲: parseCategoryArray(drill.armorType)
  })
}

/** 制造图纸可用装备类别：按单位图纸的可配置装备类型汇总映射 */
export function blueprintAllowedCategories(blueprint) {
  if (!blueprint) return []
  return allowedCategoriesFrom(blueprint.equipSlots, blueprint.equipCategoryMap)
}

/**
 * 按来源（操典 / 图纸）的可配置装备类型，把阵营装备库分组。
 * 每个类型下只列该类型「使用X类别」命中的装备；无来源时归入「全部装备」。
 * @returns {{type:string, categories:string[], equipments:Array}[]}
 */
export function equipmentGroupsBySource(source, equipments = []) {
  const all = equipments || []
  if (!source) {
    return [{ type: '全部装备', categories: [], equipments: all.map((eq) => ({ ...eq, invalidCategory: false })) }]
  }
  // 历史武器/护甲字段仅在未配置映射时作为兜底，空值不生成空分组
  const legacy = {}
  const weapon = parseCategoryArray(source.weaponType)
  if (weapon.length) legacy['武器'] = weapon
  const armor = parseCategoryArray(source.armorType)
  if (armor.length) legacy['护甲'] = armor

  const slots = parseStringArray(source.equipSlots)
  const map = parseCategoryMap(source.equipCategoryMap, legacy)
  const names = slots.length ? slots : Object.keys(map)
  return names.map((type) => {
    const categories = (Array.isArray(map[type]) ? map[type] : []).filter(Boolean)
    const allowed = new Set(categories)
    return {
      type,
      categories,
      equipments: all.filter((eq) => allowed.has(eq.category)).map((eq) => ({ ...eq, invalidCategory: false }))
    }
  })
}

/** 解析 ID 数组（字符串或数字混合），统一为数字 */
export function parseIdArray(value) {
  return parseStringArray(value).map(Number).filter((n) => Number.isFinite(n))
}

/** 解析图纸资源清单：[{code,name,amount}] */
export function parseResources(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

/** 资源清单的人类可读摘要 */
export function resourceSummary(value) {
  const rows = parseResources(value)
  if (!rows.length) return '无资源消耗'
  return rows.map((r) => `${r.name || r.code} ×${r.amount}`).join('、')
}

/** 单位模板需求说明：时代 + 科技 + 种族 */
export function unitRequirement(unit, techNames = {}, raceNames = {}) {
  if (!unit) return '无需求'
  const parts = []
  if (unit.era) parts.push(`时代 ≥ ${eraName(unit.era)}`)
  const techs = parseIdArray(unit.reqTechIds)
  if (techs.length) {
    parts.push(`科技(全部)：${techs.map((id) => techNames[id] || `#${id}`).join('、')}`)
  }
  const races = parseIdArray(unit.reqRaceIds)
  if (races.length) {
    parts.push(`种族：${races.map((id) => raceNames[id] || `#${id}`).join('/')}`)
  }
  return parts.length ? parts.join(' · ') : '无需求'
}

/**
 * 判断阵营是否满足单位模板的加入需求。
 * @returns {{ available: boolean, reasons: string[] }}
 */
export function unitAvailability(unit, factionEra, techIds = [], raceIds = [], techNames = {}) {
  const reasons = []
  if (eraIndexOf(factionEra) < eraIndexOf(unit?.era)) {
    reasons.push(`时代不足：需 ${eraName(unit.era)}`)
  }
  const ownedTechs = new Set(techIds.map(Number))
  const missingTechs = parseIdArray(unit?.reqTechIds).filter((id) => !ownedTechs.has(id))
  if (missingTechs.length) {
    reasons.push(`未研发科技：${missingTechs.map((id) => techNames[id] || '#' + id).join('、')}`)
  }
  const ownedRaces = new Set(raceIds.map(Number))
  const reqRaces = parseIdArray(unit?.reqRaceIds)
  if (reqRaces.length && !reqRaces.some((id) => ownedRaces.has(id))) {
    reasons.push('阵营未拥有需求种族')
  }
  return { available: reasons.length === 0, reasons }
}

export { eraIndexOf }
