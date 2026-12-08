/** 战争与合约共享口径（与后端 WarServiceImpl / WarEvent 同构）。 */

export const WAR_EVENT_TYPES = [
  { value: 'CAUSE', label: '起因', icon: '◈' },
  { value: 'BATTLE', label: '重大战役', icon: '⚔' },
  { value: 'JOIN', label: '阵营加入', icon: '⊕' },
  { value: 'EXIT', label: '阵营退出', icon: '⊖' },
  { value: 'END', label: '战争结束', icon: '■' },
  { value: 'OTHER', label: '其他事件', icon: '·' }
]

export const PARTY_TYPES = [
  { value: 'FACTION', label: '阵营' },
  { value: 'ALLIANCE', label: '联盟' }
]

export function eventTypeLabel(type) {
  return WAR_EVENT_TYPES.find((t) => t.value === type)?.label || '其他事件'
}

export function eventTypeIcon(type) {
  return WAR_EVENT_TYPES.find((t) => t.value === type)?.icon || '·'
}

export function partyTypeLabel(type) {
  return PARTY_TYPES.find((t) => t.value === type)?.label || '阵营'
}

/** 格式化关联历法的年月日为可读文本 */
export function formatCalendarDate(prefix, year, month, day) {
  if (year == null) return ''
  const y = Number(year) <= 0 ? `前${1 - Number(year)}` : String(year)
  let text = `${prefix || ''}${y}年`
  if (month != null && Number(month) > 0) text += `${month}月`
  if (day != null && Number(day) > 0) text += `${day}日`
  return text
}

/** 绝对年份可读文本（负数=公元前） */
export function absoluteYearLabel(year) {
  const y = Number(year)
  return y <= 0 ? `前${1 - y}` : String(y)
}
