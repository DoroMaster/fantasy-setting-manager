/**
 * 历法换算共享逻辑（与后端 CalendarServiceImpl 同构）。
 *
 * 统一绝对时间轴：正整数为公元后，负数为公元前。
 * epochOffset 表示某历法第 1 年落在绝对轴上的位置，因此：
 *   - 历法年份 -> 绝对年份：absolute = epochOffset + (year - 1)
 *   - 绝对年份 -> 历法年份：year = absolute - epochOffset + 1
 */

/** 五种历法类型（与后端 VALID_TYPES 同构） */
export const CALENDAR_TYPES = [
  { value: 'SOLAR', label: '太阳历', hint: '以太阳回归年为准' },
  { value: 'LUNAR', label: '月亮历', hint: '以月相盈亏周期为准' },
  { value: 'LUNISOLAR', label: '日月合历', hint: '兼顾太阳年与月相' },
  { value: 'STELLAR', label: '星历', hint: '以恒星运行周期为准' },
  { value: 'STELLUNAR', label: '星月合历', hint: '兼采星象与月相' }
]

export function calendarTypeLabel(type) {
  return CALENDAR_TYPES.find((t) => t.value === type)?.label || '太阳历'
}

/** 年份别称模式（与后端 CalendarAliases.VALID_MODES 同构） */
export const YEAR_ALIAS_MODES = [
  { value: 'NONE', label: '不使用', hint: '只显示数字年份' },
  { value: 'SEXAGENARY', label: '六十甲子', hint: '天干×地支，60 年一轮' },
  { value: 'EARTHLY_BRANCH', label: '十二地支', hint: '子丑寅卯…，12 年一轮' },
  { value: 'CUSTOM', label: '自定义循环', hint: '按自填的别称列表循环' }
]

export function yearAliasModeLabel(mode) {
  return YEAR_ALIAS_MODES.find((t) => t.value === mode)?.label || '不使用'
}

/** 六十甲子：天干 10 × 地支 12，60 年一轮 */
export function sexagenaryAliases() {
  const stems = ['甲', '乙', '丙', '丁', '戊', '己', '庚', '辛', '壬', '癸']
  const branches = ['子', '丑', '寅', '卯', '辰', '巳', '午', '未', '申', '酉', '戌', '亥']
  return Array.from({ length: 60 }, (_, i) => stems[i % 10] + branches[i % 12])
}

/** 十二地支 */
export function earthlyBranchAliases() {
  return ['子', '丑', '寅', '卯', '辰', '巳', '午', '未', '申', '酉', '戌', '亥']
}

/** 按模式生成预设循环；NONE / CUSTOM 返回空数组 */
export function presetYearAliases(mode) {
  if (mode === 'SEXAGENARY') return sexagenaryAliases()
  if (mode === 'EARTHLY_BRANCH') return earthlyBranchAliases()
  return []
}

/** 安全解析别称 JSON 数组，非法内容返回空数组 */
export function parseAliases(json) {
  if (!json) return []
  try {
    const value = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(value) ? value.filter((v) => typeof v === 'string') : []
  } catch {
    return []
  }
}

/** 月份别称：超出数组长度回退为「第 N 月」 */
export function monthAliasOf(calendar, month) {
  const m = Number(month)
  if (!Number.isFinite(m) || m < 1) return ''
  const aliases = parseAliases(calendar?.monthAliases)
  if (m <= aliases.length && aliases[m - 1]) return aliases[m - 1]
  return `第 ${m} 月`
}

/** 年份别称：预设模式用内置循环，CUSTOM 读 yearAliases；负数年份同样循环 */
export function yearAliasOf(calendar, year) {
  const y = Number(year)
  if (!Number.isFinite(y)) return ''
  const mode = calendar?.yearAliasMode || 'NONE'
  const aliases = mode === 'CUSTOM'
    ? parseAliases(calendar?.yearAliases)
    : presetYearAliases(mode)
  if (!aliases.length) return ''
  const index = ((y - 1) % aliases.length + aliases.length) % aliases.length
  return aliases[index] || ''
}

export function absoluteOf(calendar, year) {
  const offset = Number(calendar?.epochOffset) || 0
  return offset + Number(year) - 1
}

export function yearOf(calendar, absoluteYear) {
  const offset = Number(calendar?.epochOffset) || 0
  return Number(absoluteYear) - offset + 1
}

/** 带纪元名称的可读年份，如「精灵纪元 1201 年」「公元 前3 年」 */
export function formatYear(calendar, year) {
  const epoch = calendar?.epochName || '元年'
  const y = Number(year)
  const text = y <= 0 ? `前 ${1 - y}` : String(y)
  return `${epoch} ${text} 年`
}

/** 用于轴刻度的简洁年份：公元前显示为 -N */
export function absoluteLabel(year) {
  const y = Number(year)
  return y <= 0 ? `前${1 - y}` : String(y)
}
