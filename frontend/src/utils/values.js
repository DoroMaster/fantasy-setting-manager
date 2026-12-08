/**
 * 价值观共享计算：尺度生成、合计为 0 校验、阵营贡献统计。
 * 与后端 ValueAxisServiceImpl / FactionServiceImpl 的规则保持一致。
 */
import { IDEOLOGIES } from './ideologies'

export const VALUE_KEYS = IDEOLOGIES.map((item) => item.key)

export const SCALE_CODES = ['EXTREME_A', 'MODERATE_A', 'NEUTRAL', 'MODERATE_B', 'EXTREME_B']

export const CATEGORY_LABELS = {
  COMMON: '通用',
  CULTURE: '文化特有',
  FAITH: '信仰特有',
  ALLIANCE_PURPOSE: '联盟目的特有'
}

/** 五档尺度的语义：用于编辑页与阵营页统一展示「这一档意味着什么」 */
export const SCALE_LEVELS = {
  EXTREME_A: { label: '极端', hint: '最强倾向 · 幅度最大', strength: 2 },
  MODERATE_A: { label: '一般', hint: '温和倾向 · 保留余地', strength: 1 },
  NEUTRAL: { label: '中立', hint: '不偏向任一端 · 无增减', strength: 0 },
  MODERATE_B: { label: '一般', hint: '温和倾向 · 保留余地', strength: 1 },
  EXTREME_B: { label: '极端', hint: '最强倾向 · 幅度最大', strength: 2 }
}

export function scaleLevel(code) {
  return SCALE_LEVELS[code] || { label: '尺度', hint: '', strength: 0 }
}

/**
 * 10 套通用轴的五档四字成语，顺序与 SCALE_CODES 一致：
 * 极端A / 一般A / 中立 / 一般B / 极端B。每项为 [名称, 释义]。
 */
export const SCALE_IDIOMS = {
  OFFENSE_DEFENSE: [
    ['穷兵黩武', '穷尽兵力、滥用武力'],
    ['先发制人', '抢先出手掌握主动'],
    ['按兵不动', '克制待机、不偏不倚'],
    ['以逸待劳', '养精蓄锐、后发制人'],
    ['固若金汤', '城防坚固、难以攻破']
  ],
  SPIRITUAL_SECULAR: [
    ['超凡入圣', '超越凡俗、追求神圣'],
    ['清心寡欲', '心境清净、减少俗欲'],
    ['不即不离', '与两端保持等距'],
    ['入乡随俗', '融入现实社会的习俗'],
    ['追名逐利', '一心追逐世俗名利']
  ],
  RESTRAINT_FREEDOM: [
    ['严刑峻法', '以严苛法令约束众人'],
    ['循规蹈矩', '遵循既有规矩行事'],
    ['不偏不倚', '持守中间、毫无偏私'],
    ['无拘无束', '不受束缚、自在行动'],
    ['放浪形骸', '放任自我、突破所有拘束']
  ],
  TEACHING_INSPIRATION: [
    ['薪火相传', '代代传授知识与信念'],
    ['循循善诱', '循序渐进地引导学习'],
    ['兼容并包', '教学与灵感并重'],
    ['妙手偶得', '灵感偶然化为巧思'],
    ['天马行空', '想象奔放、灵感无边']
  ],
  QUALITY_QUANTITY: [
    ['精益求精', '已经很好仍求更好'],
    ['百里挑一', '从众多中精选少数'],
    ['恰如其分', '质量与数量各得其所'],
    ['多多益善', '数量越多越好'],
    ['滥竽充数', '以次充好、只求凑数']
  ],
  INDIVIDUAL_COLLECTIVE: [
    ['唯我独尊', '以个人意志为最高'],
    ['特立独行', '坚持个人独特操守'],
    ['一视同仁', '个人与集体同等看待'],
    ['同舟共济', '众人同心共渡难关'],
    ['舍己为公', '牺牲小我成全集体']
  ],
  MORAL_LAW: [
    ['仁至义尽', '仁爱与道义发挥到极致'],
    ['以德服人', '依靠德行使人信服'],
    ['恩威并施', '教化与惩戒并用'],
    ['令行禁止', '法纪严明、令出必行'],
    ['铁面无私', '执法刚正、不徇私情']
  ],
  MONISTIC_PLURALISTIC: [
    ['万法归一', '万物归向同一根本'],
    ['一以贯之', '以单一原则贯穿始终'],
    ['求同存异', '统一与多样彼此调和'],
    ['百花齐放', '多种思潮竞相发展'],
    ['百家争鸣', '各种主张充分争鸣']
  ],
  INNOVATION_TRADITION: [
    ['革故鼎新', '破除旧制、建立新规'],
    ['推陈出新', '在旧有基础上生长新意'],
    ['继往开来', '承接传统又开辟未来'],
    ['述而不作', '只传承旧说、不另创作'],
    ['墨守成规', '拘泥旧规、拒绝变化']
  ],
  AMITY_BELLIGERENCE: [
    ['以德报怨', '以善意回报敌意'],
    ['与人为善', '待人友善、乐于相助'],
    ['不卑不亢', '既不谄媚也不傲慢'],
    ['好勇斗狠', '逞强争斗、易于冲突'],
    ['大动干戈', '大规模诉诸武力']
  ]
}

/** 文化特有轴等未内置的轴，按五档强度使用通用成语 */
export const GENERIC_SCALE_IDIOMS = [
  ['一意孤行', '固执己见、不顾其他'],
  ['厚此薄彼', '对一端有所偏重'],
  ['不偏不倚', '持守中间、毫无偏私'],
  ['随波逐流', '顺应另一端的变化'],
  ['剑走偏锋', '彻底倒向另一端']
]

export function scaleIdiom(axis, code) {
  const index = Math.max(0, SCALE_CODES.indexOf(code))
  const list = SCALE_IDIOMS[axis?.code] || GENERIC_SCALE_IDIOMS
  const [name, gloss] = list[index] || GENERIC_SCALE_IDIOMS[index]
  return { name, gloss }
}

export function scaleName(axis, code) {
  return scaleIdiom(axis, code).name
}

/** 生成尺度说明：只描述成语释义与该轴上的倾向方向，不涉及理念数值 */
export function scaleDescription(axis, code) {
  const level = scaleLevel(code)
  const { name, gloss } = scaleIdiom(axis, code)
  const left = axis?.leftName || '左端'
  const right = axis?.rightName || '右端'
  const axisName = axis?.name || '该轴'
  if (code === 'NEUTRAL') {
    return `「${name}」${gloss}；在「${axisName}」上不偏向${left}或${right}任一端。`
  }
  const side = SCALE_CODES.indexOf(code) <= 1 ? left : right
  const degree = level.strength === 2 ? '极端' : '温和'
  return `「${name}」${gloss}；在「${axisName}」上${degree}偏向${side}一端。`
}

export function emptyVector() {
  const vector = {}
  for (const key of VALUE_KEYS) vector[key] = 0
  return vector
}

export function vectorFrom(option) {
  const vector = {}
  for (const key of VALUE_KEYS) vector[key] = Number(option?.[key]) || 0
  return vector
}

export function vectorSum(vector) {
  return VALUE_KEYS.reduce((sum, key) => sum + (Number(vector?.[key]) || 0), 0)
}

/** 把最后一个分量调整为使五项合计为 0 */
export function balanceVector(vector) {
  const result = vectorFrom(vector)
  const sum = vectorSum(result)
  if (sum !== 0) result[VALUE_KEYS[VALUE_KEYS.length - 1]] -= sum
  return result
}

/**
 * 由左端极端向量生成对称的五档尺度：
 * 极端A = V，一般A = V/2（最后一维配平），中立 = 0，另一侧取相反数。
 */
export function buildSymmetricOptions(axis, vector) {
  const extreme = balanceVector(vector)
  const moderate = {}
  VALUE_KEYS.forEach((key, index) => {
    moderate[key] = index === VALUE_KEYS.length - 1
      ? 0
      : Math.round(Number(extreme[key]) / 2)
  })
  const balancedModerate = balanceVector(moderate)

  return SCALE_CODES.map((code, index) => {
    let values
    if (index === 0) values = extreme
    else if (index === 1) values = balancedModerate
    else if (index === 2) values = emptyVector()
    else if (index === 3) values = negate(balancedModerate)
    else values = negate(extreme)
    return {
      code,
      name: scaleName(axis, code),
      description: scaleDescription(axis, code),
      sortOrder: index + 1,
      ...values
    }
  })
}

function negate(vector) {
  const result = {}
  for (const key of VALUE_KEYS) result[key] = -(Number(vector[key]) || 0)
  return result
}

/** 统计阵营所选尺度的五项理念增减；理论上五项合计恒为 0 */
export function valueContribution(axes, selectedIds) {
  const result = emptyVector()
  const ids = new Set((selectedIds || []).map(Number))
  for (const axis of axes || []) {
    for (const option of axis.options || []) {
      if (!ids.has(Number(option.id))) continue
      for (const key of VALUE_KEYS) result[key] += Number(option[key]) || 0
    }
  }
  return result
}

/** 已选择的尺度，按轴顺序排列 */
export function selectedValues(axes, selectedIds) {
  const ids = new Set((selectedIds || []).map(Number))
  const result = []
  for (const axis of axes || []) {
    const option = (axis.options || []).find((item) => ids.has(Number(item.id)))
    if (option) result.push({ axis, option })
  }
  return result
}

/** 每个轴是否已选择、是否需要选择 */
export function valueProgress(axes, selectedIds) {
  const ids = new Set((selectedIds || []).map(Number))
  const selected = (axes || []).filter((axis) =>
    (axis.options || []).some((option) => ids.has(Number(option.id))))
  return { done: selected.length, total: (axes || []).length }
}
