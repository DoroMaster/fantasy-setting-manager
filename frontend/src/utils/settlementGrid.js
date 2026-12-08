/**
 * 定居点地图的六边形几何工具（尖顶 + odd-r 偏移坐标，与世界地图同口径）。
 * 每个世界地块展开为 subdivision×subdivision 个本地六边形子格（默认 6×6），
 * 本地子格坐标 (col,row) 即 odd-r 六边形坐标，与世界地理坐标相互独立。
 */
import { SQRT3, hexCenter, hexCorners, worldSize, pickHex } from './worldMapGeometry'

/** 六边形子格中心（odd-r） */
export function cellCenter (col, row, radius) {
  return hexCenter(col, row, radius)
}

/** 六边形六个角 */
export function cellCorners (cx, cy, radius) {
  return hexCorners(cx, cy, radius)
}

/** 把六边形路径加入上下文（不 beginPath） */
export function traceCell (c, cx, cy, radius) {
  const pts = hexCorners(cx, cy, radius)
  c.moveTo(pts[0][0], pts[0][1])
  for (let i = 1; i < pts.length; i++) c.lineTo(pts[i][0], pts[i][1])
  c.closePath()
}

/** 整个六边形网格的像素尺寸 */
export function gridSize (cols, rows, radius) {
  return worldSize(cols, rows, radius)
}

/** 像素坐标 -> 六边形子格 (col,row)；越界返回 null */
export function pickCell (x, y, radius, cols, rows) {
  return pickHex(x, y, radius, cols, rows)
}

export { SQRT3 }
