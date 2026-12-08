<template>
  <div class="ppa-wrap">
    <div class="ppa-head">
      <span>可视化调整</span>
      <div class="ppa-tools">
        <el-button size="small" link @click="resetOffset">重置偏移</el-button>
        <el-button size="small" link @click="resetStretch">重置拉伸</el-button>
        <span class="ppa-tip">拖拽移动 · 角点等比 · 四边拉伸</span>
      </div>
    </div>
    <div class="ppa-main">
      <div class="ppa-canvas-col">
        <div
          ref="stageEl"
          class="ppa-stage"
          :style="{
            aspectRatio: (template?.canvasWidth || 512) + ' / ' + (template?.canvasHeight || 512),
            maxWidth: ((template?.canvasWidth || 512) / (template?.canvasHeight || 512) * 460) + 'px'
          }"
          @pointerdown="onPointerDown"
          @pointermove="onPointerMove"
          @pointerup="onPointerUp"
          @pointercancel="onPointerUp"
          @wheel.prevent="onWheel"
        >
          <canvas ref="canvasEl" class="ppa-canvas" />

          <div
            v-if="targetPart"
            class="ppa-target-box"
            :style="targetBoxStyle"
          >
            <div class="ppa-resize-handle" title="拖拽等比缩放" @pointerdown.stop.prevent="onResizeStart"></div>
            <div class="ppa-stretch-handle ppa-stretch-n" title="上下拉伸" @pointerdown.stop.prevent="onStretchStart($event, 'n')"></div>
            <div class="ppa-stretch-handle ppa-stretch-s" title="上下拉伸" @pointerdown.stop.prevent="onStretchStart($event, 's')"></div>
            <div class="ppa-stretch-handle ppa-stretch-w" title="左右拉伸" @pointerdown.stop.prevent="onStretchStart($event, 'w')"></div>
            <div class="ppa-stretch-handle ppa-stretch-e" title="左右拉伸" @pointerdown.stop.prevent="onStretchStart($event, 'e')"></div>
          </div>

          <div
            v-if="template"
            class="ppa-anchor"
            :style="anchorStyle"
            :title="`模板锚点 (${template.anchorX}, ${template.anchorY})`"
          ></div>
        </div>
        <div class="ppa-readout">
          <span>偏移 X <b>{{ part.offsetX ?? 0 }}</b></span>
          <span>偏移 Y <b>{{ part.offsetY ?? 0 }}</b></span>
          <span>缩放 <b>{{ part.scale ?? 1 }}</b></span>
          <span>横拉 <b>×{{ part.scaleX ?? 1 }}</b></span>
          <span>纵拉 <b>×{{ part.scaleY ?? 1 }}</b></span>
        </div>
      </div>

      <aside class="ppa-assist">
        <div class="ppa-assist-head">
          <span>辅助部件</span>
          <el-button size="small" link :disabled="!assistIds.length" @click="assistIds = []">清空</el-button>
        </div>
        <el-checkbox-group v-model="assistIds" class="ppa-assist-list">
          <el-checkbox v-for="p in assistCandidates" :key="p.id" :value="p.id" class="ppa-assist-item">
            <img :src="p.imageUrl" :alt="p.name" />
            <span>{{ p.name }}</span>
          </el-checkbox>
        </el-checkbox-group>
        <div v-if="!assistCandidates.length" class="ppa-assist-empty">模板内暂无其他部件</div>
        <div class="ppa-assist-tip">勾选后叠加到画布作参考，仅用于对齐调整，不会保存到此部件。</div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'

const props = defineProps({
  template: { type: Object, default: null },
  parts: { type: Array, default: () => [] },
  part: { type: Object, required: true }
})
const emit = defineEmits(['update:part'])

const assistIds = ref([])
const assistCandidates = computed(() => props.parts.filter((p) => String(p.id) !== String(props.part?.id)))

const stageEl = ref(null)
const canvasEl = ref(null)
const imageCache = new Map()
const imageTick = ref(0)
const dragging = ref(false)
const resizing = ref(false)
const stretching = ref(false)
let dragStart = null
let resizeStart = null
let stretchStart = null

function loadImage (url) {
  if (imageCache.has(url)) return imageCache.get(url)
  const entry = { img: new Image(), ready: false }
  entry.img.onload = () => { entry.ready = true; imageTick.value++; draw() }
  entry.img.src = url
  imageCache.set(url, entry)
  return entry
}

function scalesOf (p) {
  const base = Number(p?.scale ?? 1) || 1
  return {
    base,
    sx: base * (Number(p?.scaleX ?? 1) || 1),
    sy: base * (Number(p?.scaleY ?? 1) || 1)
  }
}

function drawPart (c, p) {
  if (!p?.imageUrl) return null
  const entry = loadImage(p.imageUrl)
  if (!entry.ready) return null
  const t = props.template || {}
  const { sx, sy } = scalesOf(p)
  const ax = Number(p.anchorX ?? 0)
  const ay = Number(p.anchorY ?? 0)
  const ox = Number(p.offsetX ?? 0)
  const oy = Number(p.offsetY ?? 0)
  const dx = (t.anchorX ?? 0) - ax * sx + ox
  const dy = (t.anchorY ?? 0) - ay * sy + oy
  const w = entry.img.naturalWidth * sx
  const h = entry.img.naturalHeight * sy
  c.drawImage(entry.img, dx, dy, w, h)
  return { dx, dy, w, h }
}

function draw () {
  const el = canvasEl.value
  if (!el || !props.template) return
  const width = props.template.canvasWidth || 512
  const height = props.template.canvasHeight || 512
  if (el.width !== width) el.width = width
  if (el.height !== height) el.height = height
  const c = el.getContext('2d')
  c.clearRect(0, 0, width, height)
  if (props.template.backgroundColor) {
    c.fillStyle = props.template.backgroundColor
    c.fillRect(0, 0, width, height)
  }
  // 默认只画当前部件；勾选的辅助部件按 Z 层排序垫在下方，当前部件始终在最上层便于编辑
  const current = props.part
  const assists = props.parts.filter((p) =>
    assistIds.value.some((id) => String(id) === String(p.id)) && String(p.id) !== String(current?.id))
  assists.sort((a, b) => (a.zIndex ?? 0) - (b.zIndex ?? 0)
    || (a.sortOrder ?? 0) - (b.sortOrder ?? 0)
    || (a.partType === 'BODY' ? 0 : 1) - (b.partType === 'BODY' ? 0 : 1))
  for (const p of [...assists, current].filter(Boolean)) drawPart(c, p)
}

const targetPart = computed(() => {
  imageTick.value // 图片加载完成后触发重算
  if (!props.part?.imageUrl) return null
  const entry = imageCache.get(props.part.imageUrl)
  if (!entry?.ready) return null
  const { sx, sy } = scalesOf(props.part)
  return {
    dx: (props.template?.anchorX ?? 0) - Number(props.part.anchorX ?? 0) * sx + Number(props.part.offsetX ?? 0),
    dy: (props.template?.anchorY ?? 0) - Number(props.part.anchorY ?? 0) * sy + Number(props.part.offsetY ?? 0),
    w: entry.img.naturalWidth * sx,
    h: entry.img.naturalHeight * sy
  }
})

const targetBoxStyle = computed(() => {
  const t = props.template
  const p = targetPart.value
  if (!t || !p) return {}
  return {
    left: (p.dx / t.canvasWidth * 100) + '%',
    top: (p.dy / t.canvasHeight * 100) + '%',
    width: (p.w / t.canvasWidth * 100) + '%',
    height: (p.h / t.canvasHeight * 100) + '%'
  }
})

const anchorStyle = computed(() => {
  const t = props.template
  if (!t) return {}
  return {
    left: (t.anchorX / t.canvasWidth * 100) + '%',
    top: (t.anchorY / t.canvasHeight * 100) + '%'
  }
})

function displayScales () {
  const el = stageEl.value
  const t = props.template
  if (!el || !t) return { kx: 1, ky: 1 }
  return {
    kx: el.clientWidth / (t.canvasWidth || 512),
    ky: el.clientHeight / (t.canvasHeight || 512)
  }
}

function patchPart (patch) {
  emit('update:part', { ...props.part, ...patch })
}

function onPointerDown (e) {
  if (!props.part?.imageUrl) return
  dragging.value = true
  dragStart = { x: e.clientX, y: e.clientY, ox: Number(props.part.offsetX ?? 0), oy: Number(props.part.offsetY ?? 0) }
  stageEl.value.setPointerCapture?.(e.pointerId)
}

function pointerInCanvas (e) {
  const rect = stageEl.value.getBoundingClientRect()
  const { kx, ky } = displayScales()
  return { x: (e.clientX - rect.left) / (kx || 1), y: (e.clientY - rect.top) / (ky || 1) }
}

function onResizeStart (e) {
  if (!props.part?.imageUrl || !targetPart.value) return
  const p = pointerInCanvas(e)
  const ax = (props.template?.anchorX ?? 0) + Number(props.part.offsetX ?? 0)
  const ay = (props.template?.anchorY ?? 0) + Number(props.part.offsetY ?? 0)
  resizeStart = {
    scale: Number(props.part.scale ?? 1),
    ax, ay,
    dist: Math.max(1, Math.hypot(p.x - ax, p.y - ay))
  }
  resizing.value = true
  stageEl.value.setPointerCapture?.(e.pointerId)
}

function onStretchStart (e, dir) {
  const box = targetPart.value
  const entry = props.part?.imageUrl ? imageCache.get(props.part.imageUrl) : null
  if (!box || !entry?.ready) return
  stretchStart = {
    dir,
    dx: box.dx, dy: box.dy, right: box.dx + box.w, bottom: box.dy + box.h,
    imgW: entry.img.naturalWidth, imgH: entry.img.naturalHeight,
    ax: Number(props.part.anchorX ?? 0), ay: Number(props.part.anchorY ?? 0),
    tx: props.template?.anchorX ?? 0, ty: props.template?.anchorY ?? 0,
    base: scalesOf(props.part).base
  }
  stretching.value = true
  stageEl.value.setPointerCapture?.(e.pointerId)
}

function clampRatio (v) {
  return Math.min(10, Math.max(0.05, Math.round(v * 100) / 100))
}

function onPointerMove (e) {
  if (stretching.value && stretchStart) {
    const s = stretchStart
    const p = pointerInCanvas(e)
    if (s.dir === 'e' || s.dir === 'w') {
      const abs = s.dir === 'e' ? (p.x - s.dx) / s.imgW : (s.right - p.x) / s.imgW
      const sx = clampRatio(abs)
      const ox = (s.dir === 'e' ? s.dx : p.x) - s.tx + s.ax * sx
      patchPart({ scaleX: clampRatio(sx / s.base), offsetX: Math.round(ox) })
    } else {
      const abs = s.dir === 's' ? (p.y - s.dy) / s.imgH : (s.bottom - p.y) / s.imgH
      const sy = clampRatio(abs)
      const oy = (s.dir === 's' ? s.dy : p.y) - s.ty + s.ay * sy
      patchPart({ scaleY: clampRatio(sy / s.base), offsetY: Math.round(oy) })
    }
    return
  }
  if (resizing.value && resizeStart) {
    const p = pointerInCanvas(e)
    const dist = Math.hypot(p.x - resizeStart.ax, p.y - resizeStart.ay)
    const next = Math.min(5, Math.max(0.1, Math.round(resizeStart.scale * dist / resizeStart.dist * 100) / 100))
    patchPart({ scale: next })
    return
  }
  if (!dragging.value || !dragStart) return
  const { kx, ky } = displayScales()
  patchPart({
    offsetX: Math.round(dragStart.ox + (e.clientX - dragStart.x) / (kx || 1)),
    offsetY: Math.round(dragStart.oy + (e.clientY - dragStart.y) / (ky || 1))
  })
}

function onPointerUp () {
  dragging.value = false
  dragStart = null
  resizing.value = false
  resizeStart = null
  stretching.value = false
  stretchStart = null
}

function onWheel (e) {
  if (!props.part?.imageUrl) return
  const step = e.deltaY > 0 ? -0.02 : 0.02
  const next = Math.min(5, Math.max(0.1, Math.round((Number(props.part.scale ?? 1) + step) * 100) / 100))
  patchPart({ scale: next })
}

function resetOffset () {
  patchPart({ offsetX: 0, offsetY: 0 })
}

function resetStretch () {
  patchPart({ scaleX: 1, scaleY: 1 })
}

watch(
  [() => props.template, () => props.parts, () => props.part, assistIds],
  draw,
  { deep: true }
)
onMounted(draw)
</script>

<style scoped>
.ppa-wrap { border: 1px solid var(--border); border-radius: 10px; padding: 10px; background: var(--muted); }
.ppa-main { display: flex; gap: 10px; align-items: flex-start; }
.ppa-canvas-col { flex: 1; min-width: 0; }
.ppa-assist { width: 154px; flex: none; border: 1px solid var(--border); border-radius: 8px; padding: 8px; background: var(--card); }
.ppa-assist-head { display: flex; align-items: center; justify-content: space-between; font-size: 12px; font-weight: 600; margin-bottom: 6px; }
.ppa-assist-list { display: flex; flex-direction: column; gap: 4px; max-height: 392px; overflow: auto; }
.ppa-assist-item :deep(.el-checkbox__label) { display: flex; align-items: center; gap: 6px; padding-left: 4px; font-size: 11px; }
.ppa-assist-item img { width: 28px; height: 28px; object-fit: contain; }
.ppa-assist-empty, .ppa-assist-tip { font-size: 11px; color: var(--muted-foreground); line-height: 1.5; }
.ppa-assist-tip { margin-top: 8px; }
.ppa-head { display: flex; align-items: center; justify-content: space-between; font-size: 12px; font-weight: 600; margin-bottom: 8px; }
.ppa-tools { display: flex; align-items: center; gap: 8px; }
.ppa-tip { color: var(--muted-foreground); font-size: 11px; font-weight: 400; }
.ppa-stage { position: relative; width: 100%; max-height: 460px; margin: 0 auto; border: 1px solid var(--border); border-radius: 8px; background: var(--card); overflow: hidden; cursor: grab; touch-action: none; }
.ppa-stage:active { cursor: grabbing; }
.ppa-canvas { display: block; width: 100%; height: 100%; }
.ppa-target-box { position: absolute; border: 2px dashed var(--gold, #d8b45a); pointer-events: none; }
.ppa-resize-handle { position: absolute; right: -8px; bottom: -8px; width: 16px; height: 16px; border: 2px solid var(--gold, #d8b45a); border-radius: 50%; background: var(--card); box-shadow: 0 1px 4px rgba(0,0,0,.45); cursor: nwse-resize; pointer-events: auto; touch-action: none; }
.ppa-stretch-handle { position: absolute; width: 14px; height: 14px; border: 2px solid var(--gold, #d8b45a); border-radius: 4px; background: var(--card); box-shadow: 0 1px 4px rgba(0,0,0,.45); pointer-events: auto; touch-action: none; }
.ppa-stretch-n { top: -8px; left: 50%; transform: translateX(-50%); cursor: ns-resize; }
.ppa-stretch-s { bottom: -8px; left: 50%; transform: translateX(-50%); cursor: ns-resize; }
.ppa-stretch-w { left: -8px; top: 50%; transform: translateY(-50%); cursor: ew-resize; }
.ppa-stretch-e { right: -8px; top: 50%; transform: translateY(-50%); cursor: ew-resize; }
.ppa-anchor { position: absolute; width: 10px; height: 10px; margin: -5px 0 0 -5px; border: 1px solid #fff; border-radius: 50%; box-shadow: 0 0 0 1px #000; pointer-events: none; }
.ppa-empty { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; color: var(--muted-foreground); font-size: 12px; pointer-events: none; }
.ppa-readout { display: flex; flex-wrap: wrap; gap: 4px 14px; margin-top: 8px; font-size: 11px; color: var(--muted-foreground); }
.ppa-readout b { color: var(--foreground); font-variant-numeric: tabular-nums; }
</style>
