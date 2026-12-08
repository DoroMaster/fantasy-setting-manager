/** 尖顶六边形 + odd-r 偏移坐标的几何工具 */

export const SQRT3 = Math.sqrt(3)

export function hexCenter (col, row, radius) {
  return [SQRT3 * radius * (col + 0.5 * (row & 1)), 1.5 * radius * row]
}

export function hexCorners (cx, cy, radius) {
  const points = []
  for (let i = 0; i < 6; i++) {
    const angle = (-90 + 60 * i) * Math.PI / 180
    points.push([cx + radius * Math.cos(angle), cy + radius * Math.sin(angle)])
  }
  return points
}

export function worldSize (cols, rows, radius) {
  return [SQRT3 * radius * (cols + 0.5), 1.5 * radius * (rows - 1) + 2 * radius]
}

/** 像素坐标 -> 地块 (col,row)；超出网格返回 null */
export function pickHex (x, y, radius, cols, rows) {
  const q = (SQRT3 / 3 * x - y / 3) / radius
  const r = (2 / 3 * y) / radius
  let cx = q
  let cz = r
  let cy = -cx - cz
  let rx = Math.round(cx)
  let ry = Math.round(cy)
  let rz = Math.round(cz)
  const dx = Math.abs(rx - cx)
  const dy = Math.abs(ry - cy)
  const dz = Math.abs(rz - cz)
  if (dx > dy && dx > dz) rx = -ry - rz
  else if (dy > dz) ry = -rx - rz
  else rz = -rx - ry
  const row = rz
  const col = rx + (row - (row & 1)) / 2
  return col >= 0 && col < cols && row >= 0 && row < rows ? [col, row] : null
}

export function axialOf (cell) {
  return [cell[0] - (cell[1] - (cell[1] & 1)) / 2, cell[1]]
}

export function hexDistance (a, b) {
  const p = axialOf(a)
  const q = axialOf(b)
  const dq = p[0] - q[0]
  const dr = p[1] - q[1]
  return (Math.abs(dq) + Math.abs(dr) + Math.abs(dq + dr)) / 2
}

/**
 * odd-r 偏移坐标的 6 个邻格，顺序与六边形边索引一致：
 * 0 右上、1 右、2 右下、3 左下、4 左、5 左上。越界坐标也会返回，由调用方过滤。
 */
export function neighborsOf (col, row) {
  return (row & 1)
    ? [[col + 1, row - 1], [col + 1, row], [col + 1, row + 1], [col, row + 1], [col - 1, row], [col, row - 1]]
    : [[col, row - 1], [col + 1, row], [col, row + 1], [col - 1, row + 1], [col - 1, row], [col - 1, row - 1]]
}

/** 笔刷覆盖的地块；radius 1 表示单格 */
export function brushCells (cell, radius, cols, rows) {
  const cells = []
  for (let row = Math.max(0, cell[1] - radius - 1); row <= Math.min(rows - 1, cell[1] + radius + 1); row++) {
    for (let col = Math.max(0, cell[0] - radius * 2 - 1); col <= Math.min(cols - 1, cell[0] + radius * 2 + 1); col++) {
      if (hexDistance([col, row], cell) <= radius - 1) cells.push([col, row])
    }
  }
  return cells
}

/** catalog 中某种类型允许用于该地形的条目 */
export function allowedFor (catalog, kind, terrainCode) {
  const list = catalog?.[kind] || []
  return list.filter((item) => (item.allowedTerrains || []).includes(terrainCode))
}

export function labelOf (catalog, kind, code) {
  const item = (catalog?.[kind] || []).find((x) => x.code === code)
  return item ? item.label : code
}
