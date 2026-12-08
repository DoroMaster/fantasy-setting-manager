/**
 * 科技树共享计算：产出叠加、拓扑重放与选择限制判断。
 * 与后端 FactionServiceImpl 的校验逻辑保持一致。
 */
import { IDEOLOGIES } from './ideologies'

export const TECH_KEYS = IDEOLOGIES.map((item) => item.key)

const capitalize = (key) => key.charAt(0).toUpperCase() + key.slice(1)
export const minKey = (key) => 'min' + capitalize(key)

export function parsePreIds(json) {
  if (!json) return []
  try {
    const value = typeof json === 'string' ? JSON.parse(json) : json
    return Array.isArray(value) ? value.map(Number) : []
  } catch {
    return []
  }
}

/** 从阵营对象中提取五项基础理念 */
export function baseValues(faction) {
  const base = {}
  for (const key of TECH_KEYS) base[key] = Number(faction?.[key]) || 0
  return base
}

/** 检查某一步选择是否满足该科技的限制，返回中文说明或 null */
export function constraintFailure(node, effective) {
  for (const item of IDEOLOGIES) {
    const value = Number(effective[item.key]) || 0
    const min = node[minKey(item.key)]
    if (min != null && value < Number(min)) {
      return `${item.label}至少需要 ${min} 点（当前 ${value}）`
    }
  }
  return null
}

/**
 * 按拓扑序重放所选科技，得到有效理念与加成。
 * 返回 { effective, bonus, order, error }。
 */
export function simulateTechs(nodes, ids, base) {
  const map = new Map(nodes.map((n) => [Number(n.id), n]))
  const selected = new Set((ids || []).map(Number))
  const starting = baseValues(base)
  const effective = { ...starting }
  const visited = new Set()
  const visiting = new Set()
  const order = []
  let error = null

  function visit(id) {
    if (error || visited.has(id)) return
    if (visiting.has(id)) {
      error = '科技树存在循环依赖'
      return
    }
    const node = map.get(id)
    if (!node) {
      error = `科技不存在: ${id}`
      return
    }
    visiting.add(id)
    for (const preId of parsePreIds(node.preIds)) {
      if (!selected.has(preId)) {
        const pre = map.get(preId)
        error = `「${node.name}」需要前置科技：${pre ? pre.name : preId}`
        return
      }
      visit(preId)
      if (error) return
    }
    visiting.delete(id)

    const failure = constraintFailure(node, effective)
    if (failure) {
      error = `「${node.name}」${failure}`
      return
    }
    for (const key of TECH_KEYS) effective[key] += Number(node[key]) || 0
    visited.add(id)
    order.push(id)
  }

  for (const id of selected) {
    visit(id)
    if (error) break
  }

  const bonus = {}
  for (const key of TECH_KEYS) bonus[key] = effective[key] - starting[key]
  return { effective, bonus, order, error }
}

/** 判断未选中的科技当前是否可选；返回锁定原因或 null
 *  eraOf / eraName 由调用方注入，避免本工具依赖时代模块（保持纯计算）。 */
export function techAvailability(node, selectedIds, effective, nodes, eraHelpers) {
  const selected = new Set((selectedIds || []).map(Number))
  for (const preId of parsePreIds(node.preIds)) {
    if (!selected.has(preId)) {
      const pre = nodes.find((n) => Number(n.id) === Number(preId))
      return `需要前置科技：${pre ? pre.name : preId}`
    }
  }
  // 时代限制：当前时代由五项有效理念合计（社会发展度）推导
  if (eraHelpers) {
    const eraCode = node.era || 'TRIBE'
    const currentEra = eraHelpers.eraOf(
      TECH_KEYS.reduce((s, key) => s + (Number(effective[key]) || 0), 0)
    )
    if (eraHelpers.eraIndexOf(eraCode) > eraHelpers.eraIndexOf(currentEra)) {
      return `属于${eraHelpers.eraName(eraCode)}时代，当前为${eraHelpers.eraName(currentEra)}时代，尚不可研发`
    }
  }
  return constraintFailure(node, effective)
}

/** 取消某科技时，级联移除所有依赖它的后代 */
export function descendantsOf(nodes, id) {
  const target = Number(id)
  const result = new Set()
  let changed = true
  while (changed) {
    changed = false
    for (const node of nodes) {
      if (result.has(Number(node.id))) continue
      if (parsePreIds(node.preIds).some((pid) => pid === target || result.has(pid))) {
        result.add(Number(node.id))
        changed = true
      }
    }
  }
  return Array.from(result)
}

/** 统计一个科技节点上填写了多少项限制 */
export function limitCount(node) {
  let count = 0
  for (const key of TECH_KEYS) {
    if (node[minKey(key)] != null) count++
  }
  return count
}
