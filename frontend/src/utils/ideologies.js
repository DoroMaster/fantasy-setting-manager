/**
 * 社会理念配色法典（全系统统一）
 *
 * 毁灭 = 赤红 / 融合 = 墨黑 / 秩序 = 纯白 / 理性 = 湛蓝 / 自然 = 苍翠
 *
 * 由于界面为暗色主题，墨黑与纯白在深色背景上需要额外光晕来保证可读性：
 * - glow 用于 text-shadow 与 box-shadow，黑色配银白光晕，白色配暗影。
 */
/** 理念值区间：负数表示对该理念的逆向倾向 */
export const IDEOLOGY_MIN = -10
export const IDEOLOGY_MAX = 10

export const IDEOLOGIES = [
  {
    key: 'destruction',
    label: '毁灭',
    hint: '毁灭（赤红）：打破旧有、偏向冲突与变革；负值表示维护现状。',
    color: '#e5484d',
    glow: '0 0 0 transparent'
  },
  {
    key: 'fusion',
    label: '融合',
    hint: '融合（墨黑）：同化与包容、消弭彼此边界；负值表示强调区分。',
    color: '#000000',
    glow: '0 0 2px rgba(255,255,255,.95), 0 0 5px rgba(255,255,255,.45)'
  },
  {
    key: 'order',
    label: '秩序',
    hint: '秩序（纯白）：规范与稳定、尊重律令与传统；负值表示偏好自由。',
    color: '#ffffff',
    glow: '0 0 3px rgba(255,255,255,.35)'
  },
  {
    key: 'reason',
    label: '理性',
    hint: '理性（湛蓝）：逻辑与求知、重视证据与思辨；负值表示倚重灵感与信仰。',
    color: '#3b82f6',
    glow: '0 0 0 transparent'
  },
  {
    key: 'nature',
    label: '自然',
    hint: '自然（苍翠）：顺应本能与生长、尊重天性；负值表示推崇人工与改造。',
    color: '#22c55e',
    glow: '0 0 0 transparent'
  }
]

/** 取节点中数值最高的理念（用于节点卡片主导色）；全为非正数时不指定主导色 */
export function dominantIdeology(node) {
  let best = IDEOLOGIES[0]
  let max = Number(node[best.key]) || 0
  for (const item of IDEOLOGIES.slice(1)) {
    const value = Number(node[item.key]) || 0
    if (value > max) {
      max = value
      best = item
    }
  }
  if (max <= 0) {
    return { key: 'none', label: '无正向主导', color: '#8b93b5', glow: 'none', value: max }
  }
  return { ...best, value: max }
}

/** 节点卡片上的单个理念值样式：负数保留本色但降低透明度，零值置灰 */
export function ideologyValueStyle(item, value) {
  const num = Number(value) || 0
  if (num === 0) {
    return { color: '#5b6382', textShadow: 'none', opacity: 1 }
  }
  return {
    color: item.color,
    textShadow: num > 0 ? item.glow : 'none',
    opacity: num > 0 ? 1 : 0.75
  }
}
