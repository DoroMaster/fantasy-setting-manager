/**
 * 建筑模块口径：与后端 BuildingConditionType 同构。
 * 多条件为「且」关系，全部满足才对阵营解锁。
 */
export const BUILDING_CONDITION_TYPES = [
  { value: 'ERA', label: '阵营时代', desc: '阵营社会发展度达到指定时代' },
  { value: 'TECH', label: '科技', desc: '阵营已研发该科技节点' },
  { value: 'ORGANIZATION_FORM', label: '组织形态', desc: '阵营已采用该组织形态' },
  { value: 'POWER_SYSTEM', label: '权力制度', desc: '阵营已采用该权力制度' },
  { value: 'COUNCIL_SYSTEM', label: '议政制度', desc: '阵营已采用该议政制度' },
  { value: 'CULTURE', label: '文化', desc: '阵营将该文化设为官方或认可' },
  { value: 'FAITH', label: '信仰', desc: '阵营将该信仰设为国教或认可' }
]

/** 需要通过节点选择器挑选的条件类型（ERA 直接用时代下拉） */
export const BUILDING_NODE_TYPES = BUILDING_CONDITION_TYPES.filter((t) => t.value !== 'ERA')

export function buildingConditionTypeName(type) {
  return BUILDING_CONDITION_TYPES.find((t) => t.value === type)?.label || type || '未设置'
}

/** 条件展示文本，nodeName / eraName 由后端回填 */
export function buildingConditionText(condition) {
  if (!condition) return ''
  if (condition.type === 'ERA') return `阵营时代 ≥ ${condition.nodeName || condition.eraCode || ''}`
  return `${buildingConditionTypeName(condition.type)} · ${condition.nodeName || '#' + condition.nodeId}`
}

export const BUILDING_CATEGORIES = ['行政', '军事', '生产', '文化', '宗教', '奇观']
