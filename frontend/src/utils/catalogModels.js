/**
 * 目录条目的等距立体模型图标。
 *
 * 与地图上的平面符号不同，这里按条目代码绘制 miniature 地形模型：
 * 六边形基座带厚度与侧面明暗，地表/地表物/资源/地标使用各自的三维造型，
 * 并为自定义条目提供按颜色和代码回退的通用模型。
 * 所有绘制都发生在 100×100 的归一化坐标系中，便于在 48px 图标和大幅预览里共用。
 */

const DEG = Math.PI / 180
const TAU = Math.PI * 2

function hash (text) {
  let h = 2166136261
  const s = String(text || '')
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i)
    h = Math.imul(h, 16777619)
  }
  return h >>> 0
}

function parseColor (value) {
  const s = String(value || '').trim()
  let hex = s.startsWith('#') ? s.slice(1) : s
  if (hex.length === 3) hex = hex.split('').map((c) => c + c).join('')
  if (/^[0-9a-f]{6}$/i.test(hex)) {
    return [parseInt(hex.slice(0, 2), 16), parseInt(hex.slice(2, 4), 16), parseInt(hex.slice(4, 6), 16)]
  }
  const m = s.match(/rgba?\(([^)]+)\)/)
  if (m) {
    const n = m[1].split(',').map(Number)
    return [n[0] | 0, n[1] | 0, n[2] | 0]
  }
  const h = hash(s)
  return [80 + (h & 120), 80 + ((h >> 8) & 120), 80 + ((h >> 16) & 120)]
}

function shade (value, amount) {
  const [r, g, b] = parseColor(value)
  const f = amount < 0 ? 1 + amount : 1
  const add = amount > 0 ? 255 * amount : 0
  const ch = (v) => Math.max(0, Math.min(255, Math.round(v * f + add)))
  return `rgb(${ch(r)},${ch(g)},${ch(b)})`
}

function mix (a, b, t) {
  const x = parseColor(a)
  const y = parseColor(b)
  return `rgb(${x.map((v, i) => Math.round(v * (1 - t) + y[i] * t)).join(',')})`
}

function rgba (value, alpha) {
  const [r, g, b] = parseColor(value)
  return `rgba(${r},${g},${b},${alpha})`
}

function rng (seed) {
  let s = hash(seed) || 1
  return () => {
    s ^= s << 13
    s ^= s >>> 17
    s ^= s << 5
    return (s >>> 0) / 4294967296
  }
}

function poly (c, pts, fill, stroke, width = 0.7) {
  c.beginPath()
  c.moveTo(pts[0][0], pts[0][1])
  for (let i = 1; i < pts.length; i++) c.lineTo(pts[i][0], pts[i][1])
  c.closePath()
  if (fill) { c.fillStyle = fill; c.fill() }
  if (stroke) { c.strokeStyle = stroke; c.lineWidth = width; c.stroke() }
}

function hexPoints (cx, cy, r) {
  const pts = []
  for (let k = 0; k < 6; k++) {
    const a = (-90 + 60 * k) * DEG
    pts.push([cx + Math.cos(a) * r, cy + Math.sin(a) * r * 0.58])
  }
  return pts
}

function glow (c, x, y, r, color, alpha = 0.44) {
  const g = c.createRadialGradient(x, y, 0, x, y, r)
  g.addColorStop(0, rgba(color, alpha))
  g.addColorStop(1, rgba(color, 0))
  c.fillStyle = g
  c.beginPath()
  c.arc(x, y, r, 0, TAU)
  c.fill()
}

/** 六边形基座：侧面分三个明暗面，顶面做斜向渐变，形成立体模型感。 */
function drawBase (c, color, seed, shadow = true) {
  const pts = hexPoints(50, 55, 40)
  const depth = 10
  if (shadow) {
    // 落地阴影：目录预览用；地图逐格贴图时关闭，避免相邻模型阴影叠成暗带
    const sh = c.createRadialGradient(50, 84, 2, 50, 84, 36)
    sh.addColorStop(0, 'rgba(10,10,14,0.36)')
    sh.addColorStop(1, 'rgba(10,10,14,0)')
    c.fillStyle = sh
    c.beginPath()
    c.ellipse(50, 84, 36, 9, 0, 0, TAU)
    c.fill()
  }

  poly(c, [pts[1], pts[2], pts[3], pts[4], pts[5],
    [pts[5][0], pts[5][1] + depth], [pts[4][0], pts[4][1] + depth],
    [pts[3][0], pts[3][1] + depth], [pts[2][0], pts[2][1] + depth],
    [pts[1][0], pts[1][1] + depth]], shade(color, -0.4))

  const faces = [[1, 2, -0.26], [2, 3, -0.35], [3, 4, -0.45], [4, 5, -0.3]]
  faces.forEach(([a, b, d]) => {
    poly(c, [pts[a], pts[b], [pts[b][0], pts[b][1] + depth], [pts[a][0], pts[a][1] + depth]], shade(color, d))
  })

  const top = c.createLinearGradient(20, 24, 80, 78)
  top.addColorStop(0, shade(color, 0.26))
  top.addColorStop(0.55, shade(color, 0.03))
  top.addColorStop(1, shade(color, -0.16))
  poly(c, pts, top, 'rgba(255,255,255,0.46)', 0.9)

  // 细微地表颗粒，让模型不是一块纯色
  const r = rng('tex-' + seed)
  c.save()
  c.beginPath()
  c.moveTo(pts[0][0], pts[0][1])
  for (let i = 1; i < 6; i++) c.lineTo(pts[i][0], pts[i][1])
  c.closePath()
  c.clip()
  for (let i = 0; i < 30; i++) {
    const px = 50 + (r() - 0.5) * 66
    const py = 55 + (r() - 0.5) * 38
    c.fillStyle = r() > 0.5 ? 'rgba(255,255,255,0.12)' : 'rgba(0,0,0,0.08)'
    c.fillRect(px, py, 1.2 + r() * 1.6, 1.2)
  }
  c.restore()
}

function mound (c, x, y, w, h, color) {
  const g = c.createLinearGradient(x - w / 2, y - h, x + w / 2, y + h / 2)
  g.addColorStop(0, shade(color, 0.3))
  g.addColorStop(1, shade(color, -0.3))
  c.beginPath()
  c.ellipse(x, y, w / 2, h / 2, 0, Math.PI, TAU)
  c.fillStyle = g
  c.fill()
  c.beginPath()
  c.ellipse(x, y, w / 2, h / 2, 0, 0, Math.PI)
  c.fillStyle = shade(color, -0.18)
  c.fill()
  c.strokeStyle = rgba(shade(color, -0.5), 0.6)
  c.lineWidth = 0.6
  c.stroke()
}

function peak (c, x, y, w, h, color, snow = false) {
  poly(c, [[x - w / 2, y], [x, y - h], [x, y]], shade(color, 0.24))
  poly(c, [[x, y - h], [x + w / 2, y], [x, y]], shade(color, -0.3))
  if (snow) {
    const s = h * 0.36
    poly(c, [[x - w * s / h / 2, y - h + s], [x, y - h], [x + w * s / h / 2, y - h + s],
      [x + w * s / h * 0.22, y - h + s * 0.72], [x, y - h + s * 0.92],
      [x - w * s / h * 0.2, y - h + s * 0.7]], '#f3f6f8')
  }
  c.strokeStyle = rgba(shade(color, -0.55), 0.55)
  c.lineWidth = 0.6
  c.beginPath()
  c.moveTo(x - w / 2, y)
  c.lineTo(x, y - h)
  c.lineTo(x + w / 2, y)
  c.stroke()
}

function rock (c, x, y, w, h, color) {
  const pts = [[x - w / 2, y], [x - w * 0.34, y - h * 0.7], [x - w * 0.06, y - h],
    [x + w * 0.32, y - h * 0.64], [x + w / 2, y]]
  poly(c, pts, shade(color, 0.14))
  poly(c, [[x - w * 0.06, y - h], [x + w * 0.32, y - h * 0.64], [x + w / 2, y], [x, y]], shade(color, -0.28))
  c.strokeStyle = rgba(shade(color, -0.55), 0.6)
  c.lineWidth = 0.6
  c.stroke()
}

function crystal (c, x, y, w, h, color) {
  glow(c, x, y - h * 0.5, w * 1.1, color, 0.2)
  poly(c, [[x, y - h], [x + w / 2, y - h * 0.42], [x + w * 0.32, y], [x - w * 0.32, y],
    [x - w / 2, y - h * 0.42]], shade(color, 0.12))
  poly(c, [[x, y - h], [x + w / 2, y - h * 0.42], [x + w * 0.32, y], [x, y - h * 0.2]], shade(color, -0.3))
  poly(c, [[x, y - h], [x - w / 2, y - h * 0.42], [x - w * 0.32, y], [x, y - h * 0.2]], shade(color, 0.42))
  c.strokeStyle = rgba(shade(color, 0.75), 0.8)
  c.lineWidth = 0.5
  c.beginPath()
  c.moveTo(x, y - h)
  c.lineTo(x, y - h * 0.2)
  c.stroke()
}

function tree (c, x, y, w, h, color, broad = false) {
  c.fillStyle = '#6b4a32'
  c.fillRect(x - w * 0.07, y - h * 0.34, w * 0.14, h * 0.36)
  if (broad) {
    ;[[-0.22, -0.62, 0.58], [0.2, -0.68, 0.55], [0, -0.9, 0.6]].forEach(([dx, dy, s], i) => {
      c.beginPath()
      c.arc(x + dx * w, y + dy * h, w * s * 0.5, 0, TAU)
      c.fillStyle = shade(color, i === 2 ? 0.22 : i === 1 ? -0.18 : 0.04)
      c.fill()
    })
  } else {
    for (let k = 0; k < 3; k++) {
      const t = k / 3
      const yy = y - h * (0.28 + t * 0.28)
      const ww = w * (1 - t * 0.34)
      poly(c, [[x - ww / 2, yy], [x, yy - h * 0.46], [x + ww / 2, yy]], shade(color, 0.2 - t * 0.12))
    }
  }
}

function grass (c, x, y, w, color, r, count = 5) {
  c.strokeStyle = shade(color, -0.1)
  c.lineWidth = 1.1
  for (let i = 0; i < count; i++) {
    const px = x + (r() - 0.5) * w
    const py = y + (r() - 0.5) * 6
    const h = 3 + r() * 5
    c.beginPath()
    c.moveTo(px, py)
    c.quadraticCurveTo(px + (r() - 0.5) * 4, py - h * 0.7, px + (r() - 0.5) * 5, py - h)
    c.stroke()
  }
}

function reed (c, x, y, color, r, count = 6) {
  c.lineWidth = 1.2
  for (let i = 0; i < count; i++) {
    const px = x + (r() - 0.5) * 22
    const h = 9 + r() * 11
    c.strokeStyle = shade(color, r() * 0.3 - 0.1)
    c.beginPath()
    c.moveTo(px, y)
    c.lineTo(px + (r() - 0.5) * 3, y - h)
    c.stroke()
    c.fillStyle = shade('#8b6738', 0.1)
    c.fillRect(px - 0.9, y - h - 2, 1.8, 3.5)
  }
}

function water (c, x, y, rx, ry, color, waves = true) {
  const g = c.createLinearGradient(x - rx, y - ry, x + rx, y + ry)
  g.addColorStop(0, shade(color, 0.3))
  g.addColorStop(1, shade(color, -0.32))
  c.beginPath()
  c.ellipse(x, y, rx, ry, 0, 0, TAU)
  c.fillStyle = g
  c.fill()
  c.strokeStyle = 'rgba(255,255,255,0.45)'
  c.lineWidth = 0.9
  c.stroke()
  if (waves) {
    c.strokeStyle = 'rgba(255,255,255,0.55)'
    c.lineWidth = 0.8
    for (let i = 0; i < 3; i++) {
      c.beginPath()
      const yy = y - ry * 0.42 + i * ry * 0.4
      c.moveTo(x - rx * 0.55, yy)
      c.quadraticCurveTo(x - rx * 0.2, yy - 2.2, x + rx * 0.12, yy)
      c.quadraticCurveTo(x + rx * 0.4, yy + 2, x + rx * 0.6, yy - 0.5)
      c.stroke()
    }
  }
}

function lava (c, x, y, rx, ry, glowColor = '#ff6a26') {
  glow(c, x, y, rx * 1.8, glowColor, 0.34)
  water(c, x, y, rx, ry, '#c54a21', false)
  c.strokeStyle = '#ffd27a'
  c.lineWidth = 1.1
  for (let i = 0; i < 3; i++) {
    c.beginPath()
    const yy = y - ry * 0.45 + i * ry * 0.45
    c.moveTo(x - rx * 0.6, yy)
    c.quadraticCurveTo(x, yy + 2.5, x + rx * 0.58, yy - 1)
    c.stroke()
  }
}

function arch (c, x, y, w, h, color, inner) {
  glow(c, x, y - h * 0.42, w * 1.25, inner || color, 0.35)
  c.fillStyle = shade(color, -0.3)
  c.fillRect(x - w / 2, y - h * 0.75, w * 0.22, h * 0.75)
  c.fillRect(x + w * 0.28, y - h * 0.75, w * 0.22, h * 0.75)
  c.beginPath()
  c.arc(x, y - h * 0.75, w * 0.5, Math.PI, TAU)
  c.lineWidth = w * 0.22
  c.strokeStyle = shade(color, 0.1)
  c.stroke()
  c.beginPath()
  c.ellipse(x, y - h * 0.36, w * 0.29, h * 0.36, 0, 0, TAU)
  c.fillStyle = rgba(inner || color, 0.8)
  c.fill()
  c.beginPath()
  c.ellipse(x, y - h * 0.36, w * 0.15, h * 0.24, 0, 0, TAU)
  c.fillStyle = 'rgba(255,255,255,0.45)'
  c.fill()
}

function mushroom (c, x, y, w, h, color, glowing = false) {
  if (glowing) glow(c, x, y - h * 0.7, w * 1.3, color, 0.35)
  c.fillStyle = '#d6ccb4'
  c.fillRect(x - w * 0.11, y - h * 0.62, w * 0.22, h * 0.62)
  c.beginPath()
  c.ellipse(x, y - h * 0.62, w / 2, h * 0.34, 0, Math.PI, TAU)
  c.fillStyle = shade(color, 0.1)
  c.fill()
  c.beginPath()
  c.ellipse(x, y - h * 0.62, w / 2, h * 0.16, 0, 0, Math.PI)
  c.fillStyle = shade(color, -0.28)
  c.fill()
  c.fillStyle = 'rgba(255,255,255,0.65)'
  c.beginPath()
  c.arc(x - w * 0.17, y - h * 0.78, 1, 0, TAU)
  c.arc(x + w * 0.15, y - h * 0.7, 0.8, 0, TAU)
  c.fill()
}

function logs (c, x, y, w, color) {
  for (let i = 0; i < 3; i++) {
    const yy = y - i * 4.2
    c.fillStyle = shade(color, i % 2 ? -0.2 : 0.1)
    c.fillRect(x - w / 2, yy, w, 4)
    c.beginPath()
    c.ellipse(x - w / 2, yy + 2, 2, 2, 0, 0, TAU)
    c.fillStyle = shade('#c8a06a', 0.2)
    c.fill()
  }
}

function leaves (c, x, y, w, color, r, count = 6) {
  for (let i = 0; i < count; i++) {
    const px = x + (r() - 0.5) * w
    const py = y - r() * 8
    c.beginPath()
    c.ellipse(px, py, 3.2, 1.8, (r() - 0.5) * 1.2, 0, TAU)
    c.fillStyle = shade(color, (r() - 0.5) * 0.5)
    c.fill()
  }
}

function fish (c, x, y, color) {
  c.beginPath()
  c.ellipse(x, y - 5, 8, 4.4, -0.12, 0, TAU)
  c.fillStyle = shade(color, 0.12)
  c.fill()
  poly(c, [[x + 7, y - 5], [x + 13, y - 9], [x + 13, y - 1]], shade(color, -0.22))
  c.fillStyle = '#24323a'
  c.beginPath()
  c.arc(x - 4, y - 6, 0.9, 0, TAU)
  c.fill()
}

function castle (c, x, y, color) {
  c.fillStyle = shade(color, -0.12)
  c.fillRect(x - 17, y - 11, 34, 11)
  for (const dx of [-14, 9]) {
    c.fillStyle = shade(color, dx < 0 ? 0.14 : -0.22)
    c.fillRect(x + dx, y - 25, 8, 25)
    poly(c, [[x + dx - 1, y - 25], [x + dx + 4, y - 31], [x + dx + 9, y - 25]], shade(color, 0.24))
  }
  c.fillStyle = shade(color, 0.06)
  for (let i = 0; i < 4; i++) c.fillRect(x - 16 + i * 9, y - 14, 4, 3)
  c.fillStyle = '#2c2320'
  c.beginPath()
  c.arc(x, y - 6, 4, Math.PI, TAU)
  c.lineTo(x + 4, y)
  c.lineTo(x - 4, y)
  c.fill()
}

function dragonNest (c, x, y) {
  glow(c, x, y - 8, 22, '#ff5a24', 0.3)
  c.fillStyle = '#4a362d'
  c.beginPath()
  c.ellipse(x, y - 2, 18, 8, 0, 0, TAU)
  c.fill()
  c.strokeStyle = '#735342'
  c.lineWidth = 2
  for (let i = 0; i < 7; i++) {
    c.beginPath()
    const a = (i / 7) * TAU
    c.moveTo(x + Math.cos(a) * 14, y - 3 + Math.sin(a) * 5)
    c.lineTo(x + Math.cos(a) * 20, y - 8 + Math.sin(a) * 7)
    c.stroke()
  }
  poly(c, [[x - 7, y - 8], [x - 3, y - 15], [x, y - 8]], '#e8dcc2')
  poly(c, [[x + 7, y - 8], [x + 3, y - 15], [x, y - 8]], '#e8dcc2')
  c.fillStyle = '#fff1c9'
  c.beginPath()
  c.arc(x, y - 4, 2.6, 0, TAU)
  c.fill()
}

function worldTree (c, x, y) {
  glow(c, x, y - 20, 26, '#63d39a', 0.3)
  c.fillStyle = '#6b4a32'
  c.beginPath()
  c.moveTo(x - 4, y)
  c.quadraticCurveTo(x - 1, y - 18, x - 6, y - 26)
  c.lineTo(x + 6, y - 26)
  c.quadraticCurveTo(x + 2, y - 16, x + 5, y)
  c.fill()
  ;[[0, -32, 15, '#3f8a5c'], [-10, -25, 11, '#4d9c68'], [10, -26, 11, '#33794f'], [0, -42, 11, '#63b47a']]
    .forEach(([dx, dy, r, color]) => {
      c.beginPath()
      c.arc(x + dx, y + dy, r, 0, TAU)
      c.fillStyle = color
      c.fill()
    })
}

function altar (c, x, y, color) {
  glow(c, x, y - 8, 20, color, 0.28)
  c.fillStyle = shade(color, -0.36)
  c.fillRect(x - 15, y - 7, 30, 7)
  c.fillStyle = shade(color, 0.12)
  poly(c, [[x - 12, y - 13], [x + 12, y - 13], [x + 15, y - 7], [x - 15, y - 7]], shade(color, 0.1))
  c.strokeStyle = rgba(color, 0.9)
  c.lineWidth = 1.4
  c.beginPath()
  c.arc(x, y - 10, 5, 0, TAU)
  c.moveTo(x - 3, y - 10)
  c.lineTo(x + 3, y - 10)
  c.stroke()
}

/** 场景绘制：每个条目代码对应一组立体部件。 */
const SCENES = {
  // ── 地表地形 ────────────────────────────────────────────────
  COAST: (v) => {
    water(v.c, 62, 54, 24, 13, v.item.color || '#a4d3dd')
    poly(v.c, [[20, 56], [40, 44], [62, 52], [46, 68]], '#e7d7a8')
    grass(v.c, 32, 54, 12, '#9fae6e', v.rnd, 3)
  },
  DEEP_SEA: (v) => {
    water(v.c, 50, 55, 34, 19, v.item.color || '#7cabc4')
    v.c.fillStyle = 'rgba(20,52,78,0.26)'
    v.c.beginPath(); v.c.ellipse(50, 56, 20, 10, 0, 0, TAU); v.c.fill()
  },
  TRENCH: (v) => {
    water(v.c, 50, 55, 34, 19, v.item.color || '#4f6f91')
    poly(v.c, [[28, 44], [44, 50], [52, 66], [38, 62]], '#263b55')
    poly(v.c, [[44, 50], [74, 44], [64, 66], [52, 66]], '#1b2c42')
    v.c.strokeStyle = 'rgba(160,205,225,0.5)'; v.c.lineWidth = 1
    v.c.beginPath(); v.c.moveTo(28, 44); v.c.lineTo(44, 50); v.c.lineTo(52, 66); v.c.stroke()
  },
  MID_OCEAN_RIDGE: (v) => {
    water(v.c, 50, 55, 34, 19, v.item.color || '#8fbcae')
    peak(v.c, 36, 58, 20, 15, '#5f8e7d')
    peak(v.c, 58, 61, 22, 18, '#4d7f70')
    glow(v.c, 60, 46, 12, '#7fe0c0', 0.34)
  },
  LAKE: (v) => {
    grass(v.c, 50, 54, 60, '#8fab6e', v.rnd, 6)
    water(v.c, 52, 55, 23, 13, v.item.color || '#9fcddd')
  },
  RIVER: (v) => {
    grass(v.c, 50, 54, 60, '#9bb573', v.rnd, 5)
    v.c.strokeStyle = v.item.color || '#74adc9'
    v.c.lineWidth = 11
    v.c.lineCap = 'round'
    v.c.beginPath()
    v.c.moveTo(16, 38); v.c.bezierCurveTo(38, 48, 44, 62, 84, 66)
    v.c.stroke()
    v.c.strokeStyle = 'rgba(255,255,255,0.46)'; v.c.lineWidth = 1.4
    v.c.beginPath(); v.c.moveTo(22, 36); v.c.bezierCurveTo(42, 46, 48, 60, 79, 62); v.c.stroke()
    v.c.lineCap = 'butt'
  },
  PLAIN: (v) => {
    grass(v.c, 50, 55, 62, '#7d9c5b', v.rnd, 11)
    mound(v.c, 38, 60, 18, 7, '#a9bb77')
  },
  HILL: (v) => {
    mound(v.c, 34, 60, 30, 16, v.item.color || '#c7b988')
    mound(v.c, 58, 58, 34, 19, shade(v.item.color || '#c7b988', -0.08))
    grass(v.c, 48, 62, 30, '#7a9259', v.rnd, 4)
  },
  MOUNTAIN: (v) => {
    peak(v.c, 34, 62, 26, 26, '#8d7d6c')
    peak(v.c, 57, 65, 30, 34, v.item.color || '#ae9c85', true)
    peak(v.c, 74, 64, 20, 20, '#7d6e60', true)
  },
  VOLCANO: (v) => {
    peak(v.c, 50, 68, 48, 36, '#6c5850')
    lava(v.c, 50, 49, 9, 4)
    v.c.fillStyle = 'rgba(80,72,72,0.5)'
    for (let i = 0; i < 3; i++) {
      v.c.beginPath()
      v.c.arc(47 + i * 4, 27 - i * 5, 4 + i * 2, 0, TAU)
      v.c.fill()
    }
  },
  DESERT: (v) => {
    mound(v.c, 42, 62, 38, 15, '#e4cf93')
    mound(v.c, 68, 60, 28, 12, '#d7bd80')
    v.c.strokeStyle = 'rgba(150,120,72,0.45)'; v.c.lineWidth = 0.9
    for (let i = 0; i < 4; i++) {
      v.c.beginPath(); v.c.moveTo(30, 56 + i * 3); v.c.quadraticCurveTo(52, 52 + i * 3, 70, 57 + i * 3); v.c.stroke()
    }
  },
  SWAMP: (v) => {
    water(v.c, 50, 58, 28, 14, '#7d987e', false)
    reed(v.c, 35, 60, '#6f8b57', v.rnd, 7)
    reed(v.c, 66, 58, '#5f7b4c', v.rnd, 5)
  },
  ICE: (v) => {
    peak(v.c, 36, 60, 20, 15, '#b9d5df', true)
    peak(v.c, 62, 62, 24, 20, v.item.color || '#e7eef1', true)
    v.c.strokeStyle = 'rgba(86,142,170,0.6)'; v.c.lineWidth = 1
    v.c.beginPath(); v.c.moveTo(24, 68); v.c.lineTo(46, 64); v.c.lineTo(58, 70); v.c.lineTo(80, 66); v.c.stroke()
  },
  // ── 地下地形 ────────────────────────────────────────────────
  CAVERN: (v) => {
    arch(v.c, 50, 62, 36, 28, '#6b6277', '#191622')
    v.c.fillStyle = '#3c3547'
    for (let i = 0; i < 4; i++) {
      poly(v.c, [[26 + i * 14, 28], [31 + i * 14, 28], [28 + i * 14, 38 + (i % 2) * 3]], '#a79bb0')
    }
  },
  TUNNEL: (v) => {
    arch(v.c, 50, 62, 38, 28, v.item.color || '#6f6252', '#2b2118')
    v.c.strokeStyle = '#8a6640'; v.c.lineWidth = 3
    v.c.beginPath(); v.c.moveTo(28, 63); v.c.lineTo(28, 44); v.c.lineTo(72, 44); v.c.lineTo(72, 63); v.c.stroke()
  },
  CHASM: (v) => {
    poly(v.c, [[24, 48], [42, 52], [56, 68], [38, 66]], '#4c4356')
    poly(v.c, [[42, 52], [80, 42], [66, 68], [56, 68]], '#181521')
    glow(v.c, 58, 64, 14, '#8d63c8', 0.22)
  },
  MAGMA: (v) => {
    lava(v.c, 48, 57, 26, 14)
    lava(v.c, 70, 62, 10, 6)
    rock(v.c, 30, 62, 14, 10, '#4c3a34')
  },
  SUBTERRANEAN_LAKE: (v) => {
    water(v.c, 50, 57, 30, 15, v.item.color || '#3b7186')
    glow(v.c, 50, 56, 26, '#62b6d8', 0.2)
    rock(v.c, 28, 58, 14, 12, '#4a4350')
    rock(v.c, 74, 62, 16, 10, '#4a4350')
  },
  FUNGAL_GROVE: (v) => {
    mushroom(v.c, 38, 62, 16, 20, '#88b861', true)
    mushroom(v.c, 59, 60, 20, 25, v.item.color || '#6a7f52', true)
    mushroom(v.c, 72, 64, 12, 15, '#a6cf7e', true)
  },
  CRYSTAL_CAVE: (v) => {
    crystal(v.c, 36, 65, 13, 23, v.item.color || '#7a6ba0')
    crystal(v.c, 54, 62, 17, 32, '#b296e0')
    crystal(v.c, 71, 66, 11, 18, '#9b83c9')
  },
  MINE: (v) => {
    arch(v.c, 50, 64, 36, 26, v.item.color || '#8b7b5f', '#2a241d')
    v.c.strokeStyle = '#9a7449'; v.c.lineWidth = 3.4
    v.c.beginPath(); v.c.moveTo(29, 64); v.c.lineTo(29, 45); v.c.lineTo(71, 45); v.c.lineTo(71, 64); v.c.stroke()
    v.c.fillStyle = '#4b4b52'; v.c.fillRect(42, 60, 16, 7)
    v.c.fillStyle = '#737983'; v.c.fillRect(44, 58, 12, 3)
  },
  FROZEN_CAVE: (v) => {
    arch(v.c, 50, 63, 38, 27, v.item.color || '#a9bfc9', '#456981')
    crystal(v.c, 32, 64, 10, 18, '#c9e6f0')
    crystal(v.c, 70, 65, 12, 21, '#9ac7dc')
  },
  // ── 地貌 ────────────────────────────────────────────────────
  FOREST: (v) => {
    [[30, 62, 15, 22], [48, 58, 17, 26], [68, 63, 14, 20], [58, 68, 11, 16]].forEach(([x, y, w, h], i) =>
      tree(v.c, x, y, w, h, i % 2 ? '#2f6f45' : '#3e8853'))
  },
  RAINFOREST: (v) => {
    [[31, 62, 21, 24], [53, 57, 24, 29], [73, 64, 17, 21]].forEach(([x, y, w, h], i) =>
      tree(v.c, x, y, w, h, i === 1 ? '#236b42' : '#2e8548', true))
    grass(v.c, 50, 68, 45, '#4b8c4d', v.rnd, 6)
  },
  GRASSLAND: (v) => grass(v.c, 50, 56, 62, '#78a356', v.rnd, 15),
  WETLAND: (v) => {
    water(v.c, 50, 59, 28, 13, '#8aab8d', false)
    reed(v.c, 38, 60, '#7c9a61', v.rnd, 8)
    reed(v.c, 65, 61, '#688853', v.rnd, 5)
  },
  WOODLAND: (v) => {
    tree(v.c, 36, 62, 15, 21, '#4c8a58')
    tree(v.c, 65, 63, 13, 18, '#3f774e')
    grass(v.c, 50, 66, 45, '#87a568', v.rnd, 5)
  },
  STONE_FOREST: (v) => {
    rock(v.c, 34, 64, 12, 25, '#9d9a8c')
    rock(v.c, 50, 62, 14, 31, '#b0ab9b')
    rock(v.c, 67, 65, 11, 22, '#8f8c80')
  },
  SNOWCAP: (v) => peak(v.c, 50, 68, 46, 36, '#8c8075', true),
  GLACIER: (v) => {
    crystal(v.c, 38, 65, 16, 20, '#b7dce8')
    crystal(v.c, 58, 62, 20, 29, '#d5edf3')
    crystal(v.c, 74, 66, 12, 17, '#9cc6d6')
  },
  CRATER: (v) => {
    mound(v.c, 50, 62, 42, 20, '#8f7464')
    c0(v.c, 50, 59, 13, 7, '#3d2c27')
    glow(v.c, 50, 58, 14, '#d96b2e', 0.25)
  },
  LAVA_FIELD: (v) => {
    lava(v.c, 48, 58, 24, 12)
    rock(v.c, 30, 64, 14, 11, '#4d4140')
    rock(v.c, 72, 64, 16, 10, '#4d4140')
  },
  ASH_FIELD: (v) => {
    mound(v.c, 40, 62, 30, 13, '#8d8887')
    mound(v.c, 66, 63, 28, 12, '#757173')
    v.c.fillStyle = 'rgba(60,56,58,0.5)'
    for (let i = 0; i < 8; i++) v.c.fillRect(28 + v.rnd() * 44, 50 + v.rnd() * 18, 1.5, 1.5)
  },
  REED: (v) => reed(v.c, 50, 62, '#7d9a5d', v.rnd, 12),
  RAPIDS: (v) => {
    water(v.c, 50, 56, 32, 17, '#77a8c2', false)
    v.c.strokeStyle = 'rgba(255,255,255,0.82)'; v.c.lineWidth = 2
    for (let i = 0; i < 4; i++) {
      v.c.beginPath()
      v.c.moveTo(22 + i * 3, 48 + i * 4)
      v.c.quadraticCurveTo(38, 55 + i * 4, 52 + i * 2, 49 + i * 4)
      v.c.stroke()
    }
  },
  REEF: (v) => {
    water(v.c, 50, 57, 31, 16, '#8dc4c4', false)
    rock(v.c, 38, 60, 14, 12, '#a79b83')
    rock(v.c, 62, 61, 16, 14, '#978c76')
  },
  ATOLL: (v) => {
    water(v.c, 50, 56, 33, 18, '#8fc6cc', false)
    v.c.beginPath(); v.c.ellipse(50, 55, 18, 10, 0, 0, TAU)
    v.c.strokeStyle = '#e5d6a1'; v.c.lineWidth = 6; v.c.stroke()
    water(v.c, 50, 55, 11, 6, '#a5d6d6', false)
  },
  VORTEX: (v) => {
    water(v.c, 50, 56, 29, 16, v.item.color || '#7aa7bd', false)
    v.c.strokeStyle = 'rgba(245,252,255,0.78)'; v.c.lineWidth = 1.6
    for (let i = 0; i < 3; i++) {
      v.c.beginPath()
      v.c.arc(50, 56, 5 + i * 6, i * 1.4, i * 1.4 + 4.2)
      v.c.stroke()
    }
  },
  STALACTITE: (v) => {
    v.c.fillStyle = '#5b5364'
    v.c.fillRect(20, 30, 60, 7)
    for (let i = 0; i < 5; i++) {
      const x = 29 + i * 11
      poly(v.c, [[x - 4, 37], [x + 4, 37], [x, 37 + 12 + (i % 2) * 6]], shade('#a99db4', i % 2 ? -0.15 : 0.16))
    }
  },
  STALAGMITE: (v) => {
    for (let i = 0; i < 4; i++) poly(v.c, [[27 + i * 15 - 6, 66], [27 + i * 15 + 6, 66], [27 + i * 15, 43 - (i % 2) * 6]], '#a99db4')
  },
  LAVA_POOL: (v) => lava(v.c, 50, 58, 25, 14),
  MYCELIUM: (v) => {
    glow(v.c, 50, 58, 28, '#a6dd6b', 0.32)
    for (let i = 0; i < 7; i++) {
      const x = 28 + v.rnd() * 45
      const y = 48 + v.rnd() * 20
      v.c.fillStyle = 'rgba(180,230,130,0.7)'
      v.c.beginPath(); v.c.arc(x, y, 1.4 + v.rnd() * 2, 0, TAU); v.c.fill()
    }
    mushroom(v.c, 48, 63, 13, 17, '#9bd45f', true)
  },
  UNDERGROUND_RIVER: (v) => {
    v.c.strokeStyle = '#3e7f9c'; v.c.lineWidth = 13; v.c.lineCap = 'round'
    v.c.beginPath(); v.c.moveTo(16, 40); v.c.bezierCurveTo(40, 50, 46, 64, 84, 66); v.c.stroke()
    v.c.strokeStyle = 'rgba(190,235,250,0.6)'; v.c.lineWidth = 1.3
    v.c.beginPath(); v.c.moveTo(20, 38); v.c.bezierCurveTo(42, 48, 48, 62, 79, 63); v.c.stroke()
    v.c.lineCap = 'butt'
  },
  CRYSTAL_CLUSTER: (v) => {
    crystal(v.c, 34, 65, 12, 20, '#a486d8')
    crystal(v.c, 49, 62, 16, 30, '#c5a9ec')
    crystal(v.c, 67, 66, 12, 19, '#9473c8')
  },
  COLLAPSE: (v) => {
    rock(v.c, 32, 64, 19, 14, '#8e8277')
    rock(v.c, 50, 61, 24, 19, '#a29689')
    rock(v.c, 70, 65, 17, 12, '#7d736b')
  },
  // ── 资源 ────────────────────────────────────────────────────
  IRON_ORE: (v) => ore(v),
  DWARF_IRON: (v) => ore(v),
  COAL: (v) => ore(v, '#3d4149'),
  GOLD: (v) => {
    glow(v.c, 50, 58, 20, '#e8b438', 0.22)
    rock(v.c, 40, 63, 18, 14, '#c99022')
    rock(v.c, 62, 61, 16, 12, '#e0ae3d')
  },
  MITHRIL: (v) => crystal(v.c, 50, 62, 20, 30, v.item.color || '#6f9bd1'),
  ABYSS_CRYSTAL: (v) => crystal(v.c, 50, 62, 21, 32, v.item.color || '#b58ad8'),
  CRYSTAL: (v) => crystal(v.c, 50, 62, 20, 29, v.item.color || '#9b7fd4'),
  OBSIDIAN: (v) => {
    crystal(v.c, 42, 64, 14, 21, '#3c3340')
    crystal(v.c, 62, 63, 16, 25, '#514655')
  },
  SULFUR: (v) => {
    mound(v.c, 44, 62, 26, 13, v.item.color || '#c6a93b')
    mound(v.c, 66, 64, 18, 10, '#d8bf55')
  },
  TIMBER: (v) => logs(v.c, 50, 63, 34, v.item.color || '#4d7f3f'),
  MANDRAKE: (v) => {
    leaves(v.c, 50, 47, 24, '#a3559a', v.rnd, 7)
    poly(v.c, [[47, 50], [53, 50], [56, 66], [50, 61], [44, 66]], '#b98c6d')
  },
  HERBS: (v) => leaves(v.c, 50, 58, 42, v.item.color || '#5da25c', v.rnd, 12),
  HORSE: (v) => {
    poly(v.c, [[30, 64], [40, 48], [50, 44], [58, 50], [64, 64], [58, 64], [54, 55], [42, 56], [38, 64]], v.item.color || '#b07b4d')
    v.c.fillStyle = '#e2c39a'
    v.c.fillRect(51, 46, 2, 8)
  },
  FISH: (v) => fish(v.c, 50, 58, v.item.color || '#2f8faf'),
  SALT: (v) => {
    crystal(v.c, 40, 64, 12, 17, '#e6dfcf')
    crystal(v.c, 57, 62, 15, 22, '#f5f0e4')
  },
  CORAL: (v) => {
    v.c.strokeStyle = v.item.color || '#e2776d'; v.c.lineWidth = 4; v.c.lineCap = 'round'
    ;[[50, 64, 50, 42], [50, 55, 35, 44], [50, 53, 66, 42], [40, 60, 29, 52], [60, 59, 72, 50]].forEach(([x1, y1, x2, y2]) => {
      v.c.beginPath(); v.c.moveTo(x1, y1); v.c.lineTo(x2, y2); v.c.stroke()
    })
    v.c.lineCap = 'butt'
  },
  GLOW_MOSS: (v) => {
    glow(v.c, 50, 58, 28, '#9bd45f', 0.35)
    for (let i = 0; i < 9; i++) {
      v.c.beginPath()
      v.c.ellipse(30 + v.rnd() * 40, 44 + v.rnd() * 24, 3 + v.rnd() * 4, 2 + v.rnd() * 2, 0, 0, TAU)
      v.c.fillStyle = rgba(v.item.color || '#9bd45f', 0.7)
      v.c.fill()
    }
  },
  // ── 地标 ────────────────────────────────────────────────────
  RUINED_CASTLE: (v) => castle(v.c, 50, 66, v.item.color || '#8a6a4f'),
  DRAGON_LAIR: (v) => dragonNest(v.c, 50, 66),
  WORLD_TREE: (v) => worldTree(v.c, 50, 68),
  UNDERWORLD_GATE: (v) => arch(v.c, 50, 68, 38, 36, '#6d4fa3', v.item.color || '#9a71d8'),
  SURFACE_GATE: (v) => arch(v.c, 50, 68, 38, 36, '#a98835', v.item.color || '#e8c463'),
  ANCIENT_ALTAR: (v) => altar(v.c, 50, 66, v.item.color || '#c9b26a')
}

function c0 (c, x, y, rx, ry, color) {
  c.beginPath()
  c.ellipse(x, y, rx, ry, 0, 0, TAU)
  c.fillStyle = color
  c.fill()
}

function ore (v, fallback) {
  const color = v.item.color || fallback || '#6c7480'
  rock(v.c, 38, 64, 19, 14, color)
  rock(v.c, 60, 62, 16, 12, shade(color, 0.12))
  v.c.fillStyle = rgba(shade(color, 0.8), 0.9)
  for (let i = 0; i < 5; i++) {
    v.c.fillRect(33 + v.rnd() * 34, 48 + v.rnd() * 14, 1.8, 1.8)
  }
}

function fallbackScene (v) {
  const code = String(v.item.code || '').toUpperCase()
  const label = String(v.item.label || '')
  const text = code + label
  if (/TREE|FOREST|WOOD|GROVE/.test(text)) {
    tree(v.c, 40, 63, 16, 23, v.item.color || '#4b8a58')
    tree(v.c, 62, 64, 14, 19, shade(v.item.color || '#4b8a58', -0.16))
    return
  }
  if (/CRYSTAL|GEM|MITHRIL|SHARD/.test(text)) {
    crystal(v.c, 50, 63, 19, 29, v.item.color || '#9b7fd4')
    return
  }
  if (/GATE|DOOR|PORTAL|ARCH/.test(text)) {
    arch(v.c, 50, 65, 36, 30, v.item.color || '#8a6ab0')
    return
  }
  if (/LAKE|SEA|WATER|RIVER|OCEAN|POOL/.test(text)) {
    water(v.c, 50, 56, 30, 16, v.item.color || '#7aa7bd')
    return
  }
  if (/LAVA|FIRE|MAGMA|VOLCAN/.test(text)) {
    lava(v.c, 50, 58, 25, 13)
    return
  }
  if (/TOWER|CASTLE|RUIN|ALTAR|TEMPLE/.test(text)) {
    castle(v.c, 50, 65, v.item.color || '#8a6a4f')
    return
  }
  if (/MOUNTAIN|PEAK|HILL|ROCK|STONE/.test(text)) {
    peak(v.c, 50, 65, 40, 28, v.item.color || '#9c8f7d')
    return
  }
  ore(v)
}

function baseColor (item, kind) {
  const under = item?.layer === 'UNDERGROUND'
  if (kind === 'terrain') return item.color || (under ? '#575467' : '#c9bd92')
  if (kind === 'landform') return under ? '#645c70' : '#c3b386'
  if (kind === 'resource') return under ? '#5d5a67' : '#b6ad93'
  return under ? '#5b526a' : '#d5c39d'
}

/**
 * 在 canvas 上绘制目录条目的立体模型。
 * @param {HTMLCanvasElement} canvas 目标画布
 * @param {object} item 目录条目
 * @param {'terrain'|'landform'|'resource'|'landmark'} kind 类型
 * @param {number} size CSS 像素尺寸，默认 48
 */
export function paintCatalogModel (canvas, item, kind, size = 48, options = {}) {
  if (!canvas || !item) return
  const dpr = window.devicePixelRatio || 1
  canvas.width = Math.round(size * dpr)
  canvas.height = Math.round(size * dpr)
  canvas.style.width = size + 'px'
  canvas.style.height = size + 'px'
  const c = canvas.getContext('2d')
  if (!c) return
  c.setTransform(1, 0, 0, 1, 0, 0)
  c.clearRect(0, 0, canvas.width, canvas.height)
  c.setTransform(dpr * size / 100, 0, 0, dpr * size / 100, 0, 0)

  const color = baseColor(item, kind)
  const rnd = rng(item.code || item.label || kind)
  const v = { c, item, kind, rnd, color }
  drawBase(c, color, item.code || item.label || kind, options.shadow !== false)

  c.save()
  const zoom = kind === 'terrain' ? 1.12 : 1.28
  c.translate(50, 55)
  c.scale(zoom, zoom)
  c.translate(-50, -55)
  const scene = SCENES[item.code]
  if (scene) scene(v)
  else fallbackScene(v)
  c.restore()

  if (item.showOnMap === false) {
    c.fillStyle = 'rgba(18,20,26,0.42)'
    c.beginPath()
    c.arc(50, 50, 50, 0, TAU)
    c.fill()
  }
}

/** 地形模型精灵缓存：地图 3D 风格按格贴图时避免重复绘制上万个模型。 */
const terrainSpriteCache = new Map()

export function getTerrainModelSprite (item, size = 32, options = {}) {
  if (!item) return null
  const key = `${item.code || ''}|${item.color || ''}|${item.layer || ''}|${size}|${options.shadow === false ? 'flat' : 'shadow'}`
  let canvas = terrainSpriteCache.get(key)
  if (!canvas) {
    canvas = document.createElement('canvas')
    paintCatalogModel(canvas, item, 'terrain', size, options)
    terrainSpriteCache.set(key, canvas)
  }
  return canvas
}

export function clearTerrainModelSprites () {
  terrainSpriteCache.clear()
}
