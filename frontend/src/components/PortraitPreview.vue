<template>
  <div class="pp-wrap" :style="{ maxWidth: previewWidth + 'px' }">
    <canvas
      ref="canvasEl"
      class="pp-canvas"
      :class="{ 'pp-adjustable': adjustable, 'pp-dragging': !!draggingId }"
      :style="{ height: height + 'px' }"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
    />
    <div v-if="!hasSelection" class="pp-placeholder">选择部件后在此预览</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'

const props = defineProps({
  template: { type: Object, default: null },
  parts: { type: Array, default: () => [] },
  headPartId: { type: [Number, String], default: null },
  bodyPartId: { type: [Number, String], default: null },
  backgroundPartId: { type: [Number, String], default: null },
  accessoryPartIds: { type: Array, default: () => [] },
  universalParts: { type: Array, default: () => [] },
  /** 角色级配件位置覆盖：配件ID -> {offsetX, offsetY}（相对库默认值） */
  accessoryOffsets: { type: Object, default: () => ({}) },
  /** 当前允许在画布上拖动的配件 */
  adjustable: { type: Boolean, default: false },
  activeAccessoryId: { type: [Number, String], default: null },
  height: { type: Number, default: 340 }
})
const emit = defineEmits(['accessory-activate', 'accessory-offset-change'])

const canvasEl = ref(null)
const imageCache = new Map()
const dragOffsets = ref(cloneOffsets(props.accessoryOffsets))
const dragState = ref(null)
const draggingId = ref(null)

const previewWidth = computed(() => {
  const w = props.template?.canvasWidth || 512
  const h = props.template?.canvasHeight || 512
  return Math.round(props.height * w / h)
})
const hasSelection = computed(() => !!(props.headPartId || props.bodyPartId
  || props.backgroundPartId || (props.accessoryPartIds || []).length))
const accessoryIds = computed(() => (props.accessoryPartIds || []).map(String))
const accessoryParts = computed(() => (props.universalParts || [])
  .filter((p) => accessoryIds.value.includes(String(p.id))))

function cloneOffsets (source) {
  const result = {}
  Object.entries(source || {}).forEach(([key, value]) => {
    if (!value) return
    result[String(key)] = {
      offsetX: Number(value.offsetX ?? 0),
      offsetY: Number(value.offsetY ?? 0)
    }
  })
  return result
}

function clamp (value) {
  return Math.max(-4096, Math.min(4096, value))
}

function effectiveOffset (partId) {
  const key = String(partId)
  const value = dragOffsets.value[key] || props.accessoryOffsets?.[key]
  return {
    offsetX: Number(value?.offsetX ?? 0),
    offsetY: Number(value?.offsetY ?? 0)
  }
}

function loadImage (url) {
  if (imageCache.has(url)) return imageCache.get(url)
  const entry = { img: new Image(), ready: false }
  entry.img.onload = () => { entry.ready = true; draw() }
  entry.img.src = url
  imageCache.set(url, entry)
  return entry
}

function drawPart (c, part, t, anchorX, anchorY, overrideOffset = null) {
  if (!part?.imageUrl) return
  const entry = loadImage(part.imageUrl)
  if (!entry.ready) return
  const scale = Number(part.scale ?? 1) || 1
  const sx = scale * (Number(part.scaleX ?? 1) || 1)
  const sy = scale * (Number(part.scaleY ?? 1) || 1)
  const ax = Number(part.anchorX ?? 0)
  const ay = Number(part.anchorY ?? 0)
  const ox = Number(part.offsetX ?? 0) + Number(overrideOffset?.offsetX ?? 0)
  const oy = Number(part.offsetY ?? 0) + Number(overrideOffset?.offsetY ?? 0)
  const w = entry.img.naturalWidth * sx
  const h = entry.img.naturalHeight * sy
  c.drawImage(entry.img, anchorX - ax * sx + ox, anchorY - ay * sy + oy, w, h)
}

function drawBackground (c, part, width, canvasHeight) {
  if (!part?.imageUrl) return
  const entry = loadImage(part.imageUrl)
  if (!entry.ready) return
  const scale = Number(part.scale ?? 1) || 1
  const sx = scale * (Number(part.scaleX ?? 1) || 1)
  const sy = scale * (Number(part.scaleY ?? 1) || 1)
  // 背景以画布中心为基准铺放，可用偏移/缩放微调
  const w = width * sx
  const h = canvasHeight * sy
  c.drawImage(entry.img,
    (width - w) / 2 + Number(part.offsetX ?? 0),
    (canvasHeight - h) / 2 + Number(part.offsetY ?? 0), w, h)
}

function templateAnchor (t, width, canvasHeight) {
  return {
    x: t.anchorX ?? width / 2,
    y: t.anchorY ?? Math.round(canvasHeight * 0.43)
  }
}

function partRect (part, t, anchor) {
  if (!part?.imageUrl) return null
  const entry = loadImage(part.imageUrl)
  if (!entry.ready) return null
  const scale = Number(part.scale ?? 1) || 1
  const sx = scale * (Number(part.scaleX ?? 1) || 1)
  const sy = scale * (Number(part.scaleY ?? 1) || 1)
  const offset = effectiveOffset(part.id)
  return {
    x: anchor.x - Number(part.anchorX ?? 0) * sx + Number(part.offsetX ?? 0) + offset.offsetX,
    y: anchor.y - Number(part.anchorY ?? 0) * sy + Number(part.offsetY ?? 0) + offset.offsetY,
    w: entry.img.naturalWidth * sx,
    h: entry.img.naturalHeight * sy
  }
}

function draw () {
  const el = canvasEl.value
  if (!el) return
  const t = props.template || {}
  const width = t.canvasWidth || 512
  const canvasHeight = t.canvasHeight || 512
  if (el.width !== width) el.width = width
  if (el.height !== canvasHeight) el.height = canvasHeight
  const c = el.getContext('2d')
  c.clearRect(0, 0, width, canvasHeight)
  if (t.backgroundColor) {
    c.fillStyle = t.backgroundColor
    c.fillRect(0, 0, width, canvasHeight)
  }

  const body = props.parts.find((p) => String(p.id) === String(props.bodyPartId))
  const head = props.parts.find((p) => String(p.id) === String(props.headPartId))
  const background = props.universalParts.find((p) => String(p.id) === String(props.backgroundPartId))

  const anchor = templateAnchor(t, width, canvasHeight)

  // Z 层统一排序：数值越小越先绘制（越靠底层），其余按 sortOrder / id
  const layers = []
  if (background) layers.push({ part: background, kind: 'bg' })
  if (body) layers.push({ part: body, kind: 'normal' })
  for (const p of accessoryParts.value) layers.push({ part: p, kind: 'normal' })
  if (head) layers.push({ part: head, kind: 'normal' })
  layers.sort((a, b) => (a.part.zIndex ?? 0) - (b.part.zIndex ?? 0)
    || (a.part.sortOrder ?? 0) - (b.part.sortOrder ?? 0)
    || (a.part.id || 0) - (b.part.id || 0))

  for (const layer of layers) {
    if (layer.kind === 'bg') drawBackground(c, layer.part, width, canvasHeight)
    else drawPart(c, layer.part, t, anchor.x, anchor.y,
      layer.part.library === 'ACCESSORY' ? effectiveOffset(layer.part.id) : null)
  }

  // 当前可拖动配件用金色虚线框标出
  const active = accessoryParts.value.find((p) => String(p.id) === String(props.activeAccessoryId))
  if (active) {
    const rect = partRect(active, t, anchor)
    if (rect) {
      c.save()
      c.strokeStyle = '#d8b45a'
      c.lineWidth = 2
      c.setLineDash([6, 4])
      c.strokeRect(rect.x - 3, rect.y - 3, rect.w + 6, rect.h + 6)
      c.setLineDash([])
      c.fillStyle = '#d8b45a'
      c.beginPath()
      c.arc(rect.x + rect.w - 6, rect.y + 6, 4, 0, Math.PI * 2)
      c.fill()
      c.restore()
    }
  }
}

function canvasPoint (event) {
  const el = canvasEl.value
  if (!el) return null
  const rect = el.getBoundingClientRect()
  if (!rect.width || !rect.height) return null
  return {
    x: (event.clientX - rect.left) * el.width / rect.width,
    y: (event.clientY - rect.top) * el.height / rect.height
  }
}

function findAccessoryAt (point) {
  const t = props.template || {}
  const width = t.canvasWidth || 512
  const canvasHeight = t.canvasHeight || 512
  const anchor = templateAnchor(t, width, canvasHeight)
  const candidates = [...accessoryParts.value].sort((a, b) =>
    (b.zIndex ?? 0) - (a.zIndex ?? 0) || (b.sortOrder ?? 0) - (a.sortOrder ?? 0))
  for (const part of candidates) {
    const rect = partRect(part, t, anchor)
    if (!rect) continue
    if (point.x >= rect.x && point.x <= rect.x + rect.w
      && point.y >= rect.y && point.y <= rect.y + rect.h) return part
  }
  return null
}

function onPointerDown (event) {
  if (!props.adjustable) return
  const point = canvasPoint(event)
  if (!point) return
  const part = findAccessoryAt(point)
  if (!part) return
  const id = String(part.id)
  emit('accessory-activate', part.id)
  const base = effectiveOffset(id)
  dragOffsets.value = { ...dragOffsets.value, [id]: { ...base } }
  dragState.value = { id, startX: point.x, startY: point.y, base: { ...base } }
  draggingId.value = id
  canvasEl.value?.setPointerCapture?.(event.pointerId)
  event.preventDefault()
  draw()
}

function onPointerMove (event) {
  if (!dragState.value) return
  const point = canvasPoint(event)
  if (!point) return
  const state = dragState.value
  const offsetX = clamp(Math.round(state.base.offsetX + point.x - state.startX))
  const offsetY = clamp(Math.round(state.base.offsetY + point.y - state.startY))
  dragOffsets.value = {
    ...dragOffsets.value,
    [state.id]: { offsetX, offsetY }
  }
  emit('accessory-offset-change', { id: state.id, offsetX, offsetY })
  draw()
}

function onPointerUp (event) {
  if (!dragState.value) return
  try { canvasEl.value?.releasePointerCapture?.(event.pointerId) } catch (e) { /* 忽略 */ }
  dragState.value = null
  draggingId.value = null
}

watch(
  () => [props.template, props.parts, props.universalParts, props.headPartId,
    props.bodyPartId, props.backgroundPartId, props.accessoryPartIds,
    props.accessoryOffsets, props.activeAccessoryId, props.adjustable],
  draw,
  { deep: true }
)
watch(() => props.accessoryOffsets, (value) => {
  dragOffsets.value = cloneOffsets(value)
}, { deep: true })
onMounted(draw)
</script>

<style scoped>
.pp-wrap { position: relative; width: 100%; margin: 0 auto; }
.pp-canvas { display: block; width: 100%; border: 1px solid var(--border); border-radius: 12px; background: var(--muted); }
.pp-canvas.pp-adjustable { cursor: grab; touch-action: none; }
.pp-canvas.pp-dragging { cursor: grabbing; }
.pp-placeholder {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  flex-direction: column; gap: 6px; pointer-events: none; color: var(--muted-foreground); font-size: 13px;
  text-align: center; padding: 0 24px;
}
</style>
