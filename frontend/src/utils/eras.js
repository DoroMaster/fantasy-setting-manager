/**
 * 时代体系工具：部落 → 城邦 → 帝国 → 工业 → 界域。
 * 与后端 Era.java 保持一致；目录由后端 /api/eras 下发，此处提供兜底常量与通用计算。
 */

import { globalConfigMap } from './globalConfig'

export const ERAS = [
  { code: 'TRIBE', name: '部落', range: '0~20', threshold: 0, index: 0, description: '氏族聚居、以石木器与口传经验为根基的起点时代' },
  { code: 'CITY_STATE', name: '城邦', range: '21~40', threshold: 21, index: 1, description: '城郭林立、制度与分工初成，社会理念开始积累' },
  { code: 'EMPIRE', name: '帝国', range: '41~60', threshold: 41, index: 2, description: '疆域合并、集权与常备力量成形，理念沉淀深厚' },
  { code: 'INDUSTRIAL', name: '工业', range: '61~80', threshold: 61, index: 3, description: '机械与规模化生产普及，理性与秩序成为主轴' },
  { code: 'REALM', name: '界域', range: '81以上', threshold: 81, index: 4, description: '跨越旧世界边界，理念运用臻于化境的终局时代' }
]

export const ERA_CODES = ERAS.map((e) => e.code)

export function eraIndexOf(code) {
  const idx = ERAS.findIndex((e) => e.code === code)
  return idx < 0 ? 0 : idx
}

export function eraName(code) {
  return (ERAS.find((e) => e.code === code) || ERAS[0]).name
}

function thresholds () {
  const configured = globalConfigMap.value['era.thresholds']
  return Array.isArray(configured) && configured.length === ERAS.length
    ? configured.map(Number) : ERAS.map((e) => e.threshold)
}

export function eraThreshold(code) {
  const i = eraIndexOf(code)
  const list = thresholds()
  return i < list.length ? list[i] : ERAS[0].threshold
}

/** 社会发展度区间，如「21~40」 */
export function eraRange(code) {
  const i = eraIndexOf(code)
  const list = thresholds()
  if (i >= list.length) return ERAS[0].range
  return i === list.length - 1 ? `${list[i]}以上` : `${list[i]}~${list[i + 1] - 1}`
}

/** 由社会发展度推导时代代号：0~20 部落、21~40 城邦、41~60 帝国、61~80 工业、81 以上界域 */
export function eraOf(socialDevelopment) {
  const value = Number(socialDevelopment) || 0
  const list = thresholds()
  let code = ERAS[0].code
  ERAS.forEach((e, i) => {
    if (i < list.length && value >= list[i]) code = e.code
  })
  return code
}

/** 时代配色（用于标签、徽标） */
export const ERA_COLORS = {
  TRIBE: '#a8895c',
  CITY_STATE: '#6fa8c7',
  EMPIRE: '#b6685c',
  INDUSTRIAL: '#9b7fc0',
  REALM: '#59b39a'
}

export function eraColor(code) {
  return ERA_COLORS[code] || ERA_COLORS.TRIBE
}
