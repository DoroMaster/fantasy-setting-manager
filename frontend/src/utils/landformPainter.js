/**
 * 六边形格子上的地貌符号绘制。
 * 与世界地图 drawLandform 同构，radius 作为独立参数传入，便于定居点地图复用。
 */
export function drawLandform (c, x, y, item, radius = 13) {
  const lf = item?.code
  if (item?.symbol) {
    c.save()
    c.font = 'bold 7px "Noto Serif SC", serif'
    c.textAlign = 'center'
    c.textBaseline = 'middle'
    c.lineWidth = 2
    c.strokeStyle = 'rgba(255,250,235,0.85)'
    c.strokeText(item.symbol.slice(0, 2), x, y)
    c.fillStyle = '#3b3124'
    c.fillText(item.symbol.slice(0, 2), x, y)
    c.restore()
    return
  }
  c.lineWidth = 1.4
  if (lf === 'FOREST') {
    c.fillStyle = '#3f6b3b'
    ;[[-3, -1], [2, -2], [-1, 3]].forEach((d) => {
      c.beginPath()
      c.moveTo(x + d[0], y + d[1] - 3)
      c.lineTo(x + d[0] - 2.4, y + d[1] + 2)
      c.lineTo(x + d[0] + 2.4, y + d[1] + 2)
      c.closePath()
      c.fill()
    })
  } else if (lf === 'RAINFOREST') {
    c.fillStyle = '#2f6135'
    ;[[-4, -2], [0, -3], [4, -1], [-2, 3], [3, 3]].forEach((d) => {
      c.beginPath(); c.arc(x + d[0], y + d[1], 2.1, 0, Math.PI * 2); c.fill()
    })
  } else if (lf === 'GRASSLAND') {
    c.strokeStyle = '#7f9a4e'
    ;[-3, 1, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d, y - 2); c.lineTo(x + d - 1, y + 3); c.stroke() })
  } else if (lf === 'WOODLAND') {
    c.fillStyle = '#5b7f45'
    ;[[-3, 0], [3, 1]].forEach((d) => { c.beginPath(); c.arc(x + d[0], y + d[1], 2.1, 0, Math.PI * 2); c.fill() })
  } else if (lf === 'STONE_FOREST') {
    c.strokeStyle = '#72685d'; c.lineWidth = 2
    ;[-4, 0, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d, y + 3); c.lineTo(x + d + 1, y - 4); c.stroke() })
  } else if (lf === 'SNOWCAP') {
    c.fillStyle = '#f6f8f8'
    c.beginPath()
    c.moveTo(x - radius * 0.7, y - radius * 0.2)
    c.lineTo(x, y - radius * 0.8)
    c.lineTo(x + radius * 0.7, y - radius * 0.2)
    c.lineTo(x, y + radius * 0.1)
    c.closePath(); c.fill()
  } else if (lf === 'GLACIER') {
    c.strokeStyle = '#c5dfe8'; c.lineWidth = 2
    ;[-4, 0, 4].forEach((d) => { c.beginPath(); c.moveTo(x + d - 2, y + 3); c.lineTo(x + d + 2, y - 3); c.stroke() })
  } else if (lf === 'CRATER') {
    c.strokeStyle = '#5c3b33'; c.lineWidth = 2
    c.beginPath(); c.ellipse(x, y, 4.2, 3.1, 0, 0, Math.PI * 2); c.stroke()
    c.fillStyle = '#d7793f'; c.beginPath(); c.ellipse(x, y, 1.5, 1, 0, 0, Math.PI * 2); c.fill()
  } else if (lf === 'LAVA_FIELD') {
    c.fillStyle = '#e17a36'
    ;[[-3, -1], [2, 2], [1, -3]].forEach((d) => { c.beginPath(); c.arc(x + d[0], y + d[1], 1.6, 0, Math.PI * 2); c.fill() })
  } else if (lf === 'ASH_FIELD') {
    c.fillStyle = '#6e6763'
    ;[[-3, 0], [1, -2], [4, 2]].forEach((d) => c.fillRect(x + d[0], y + d[1], 1.5, 1.5))
  } else if (lf === 'REED') {
    c.strokeStyle = '#6d8a48'
    ;[-3, 0, 3].forEach((d) => { c.beginPath(); c.moveTo(x + d, y + 3); c.lineTo(x + d + 1, y - 3); c.stroke() })
  } else if (lf === 'RAPIDS') {
    c.strokeStyle = '#eef6fa'
    c.beginPath(); c.moveTo(x - 4, y - 1); c.lineTo(x - 1, y + 1); c.lineTo(x + 2, y - 1); c.lineTo(x + 4, y + 1); c.stroke()
  } else if (lf === 'REEF') {
    c.strokeStyle = '#4ea5b3'; c.lineWidth = 2
    c.beginPath(); c.arc(x, y, 4.4, 3.5, 5.9); c.stroke()
  } else if (lf === 'ATOLL') {
    c.strokeStyle = '#e9dfb4'; c.lineWidth = 2
    c.beginPath(); c.ellipse(x, y, 5, 4, 0, 0, Math.PI * 2); c.stroke()
    c.fillStyle = '#79c2ce'; c.beginPath(); c.ellipse(x, y, 2, 1.5, 0, 0, Math.PI * 2); c.fill()
  } else if (lf === 'WETLAND') {
    c.fillStyle = '#7fa08c'
    ;[[-4, 1], [2, -2], [4, 3]].forEach((d) => {
      c.beginPath(); c.ellipse(x + d[0], y + d[1], 2, 1.5, 0, 0, Math.PI * 2); c.fill()
    })
  } else {
    c.fillStyle = '#4a4036'
    c.beginPath()
    c.moveTo(x, y - 3.6)
    c.lineTo(x + 3.2, y)
    c.lineTo(x, y + 3.6)
    c.lineTo(x - 3.2, y)
    c.closePath()
    c.fill()
  }
}
