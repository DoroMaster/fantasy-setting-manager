/**
 * 定居点分级图标绘制工具。
 *
 * 四个规模使用不同图形，便于在世界地图上快速辨识：
 *   rank 1 村庄     —— 坡顶小屋
 *   rank 2 乡镇     —— 带烟囱的屋舍
 *   rank 3 城市     —— 带垛口的城堡与城门
 *   rank 4 城市群   —— 高低错落的三座塔楼
 *
 * 所有图标以 (x, y) 为中心、r 为半尺寸绘制；主体填充为定居点自身颜色，
 * 统一的浅色描边保证在任意地形底色上都清晰可辨。
 */

function poly (c, pts, fill, stroke, lineWidth) {
  c.beginPath()
  c.moveTo(pts[0][0], pts[0][1])
  for (let i = 1; i < pts.length; i++) c.lineTo(pts[i][0], pts[i][1])
  c.closePath()
  if (fill) { c.fillStyle = fill; c.fill() }
  if (stroke) { c.strokeStyle = stroke; c.lineWidth = lineWidth; c.stroke() }
}

function box (c, x, y, w, h, fill, stroke, lineWidth) {
  if (w <= 0 || h <= 0) return
  c.fillStyle = fill
  c.fillRect(x, y, w, h)
  if (stroke) { c.strokeStyle = stroke; c.lineWidth = lineWidth; c.strokeRect(x, y, w, h) }
}

/**
 * @param {CanvasRenderingContext2D} c 画布上下文
 * @param {number} x 图标中心 X
 * @param {number} y 图标中心 Y
 * @param {number} r 图标半尺寸（屏幕像素，已做缩放补偿）
 * @param {number} rank 规模等级 1~4
 * @param {string} color 定居点颜色
 */
export function drawSettlementIcon (c, x, y, r, rank, color) {
  const outline = '#fffaf0'
  const dark = 'rgba(26,20,14,0.78)'
  const lw = Math.max(0.8, r * 0.2)
  const X = (v) => x + v * r
  const Y = (v) => y + v * r

  c.save()
  c.lineJoin = 'round'

  if (rank === 1) {
    // 村庄：坡顶小屋（大面积色块保证小尺寸下仍是清晰的「房子」轮廓）
    poly(c, [[X(-1), Y(0)], [X(0), Y(-0.95)], [X(1), Y(0)]], color, outline, lw)
    box(c, X(-0.72), Y(0), 1.44 * r, 0.88 * r, color, outline, lw)
    box(c, X(-0.14), Y(0.32), 0.28 * r, 0.56 * r, dark, null)
  } else if (rank === 2) {
    // 乡镇：屋舍 + 高出屋顶的烟囱（小窗缩到最小，避免深色块喧宾夺主）
    poly(c, [[X(-1), Y(0.04)], [X(0), Y(-0.78)], [X(1), Y(0.04)]], color, outline, lw)
    box(c, X(-0.76), Y(0.04), 1.52 * r, 0.84 * r, color, outline, lw)
    box(c, X(0.34), Y(-1.02), 0.3 * r, 0.66 * r, color, outline, lw)
    box(c, X(-0.54), Y(0.28), 0.2 * r, 0.2 * r, dark, null)
    box(c, X(0.16), Y(0.28), 0.2 * r, 0.2 * r, dark, null)
  } else if (rank === 3) {
    // 城市：城门城堡（宽墙体 + 三个垛口 + 收窄的拱门）
    box(c, X(-0.9), Y(-0.06), 1.8 * r, 0.94 * r, color, outline, lw)
    for (const k of [-0.9, -0.45, 0, 0.45]) {
      box(c, X(k), Y(-0.52), 0.34 * r, 0.46 * r, color, outline, lw)
    }
    c.fillStyle = dark
    c.fillRect(X(-0.14), Y(0.2), 0.28 * r, 0.68 * r)
    c.beginPath()
    c.arc(X(0), Y(0.2), 0.14 * r, Math.PI, 0)
    c.fill()
  } else {
    // 城市群：三座高低不同的塔楼 + 底部连接城墙（塔身加宽以便小尺寸辨识）
    const towers = [
      [-1, -0.36, 0.64, 0.86],
      [-0.32, -1, 0.64, 1.5],
      [0.36, -0.62, 0.64, 1.12]
    ]
    towers.forEach(([tx, ty, tw, th]) => {
      box(c, X(tx), Y(ty), tw * r, th * r, color, outline, lw)
      box(c, X(tx), Y(ty - 0.15), tw * 0.4 * r, 0.15 * r, color, outline, lw)
      box(c, X(tx + tw * 0.6), Y(ty - 0.15), tw * 0.4 * r, 0.15 * r, color, outline, lw)
    })
    box(c, X(-1.04), Y(0.5), 2.08 * r, 0.36 * r, color, outline, lw)
  }

  c.restore()
}
