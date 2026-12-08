<template>
  <div class="graph-controls">
    <el-tooltip content="放大画布（也可鼠标滚轮向上滚动）" placement="top">
      <button type="button" class="gc-btn" :disabled="maxZoomReached" title="放大" @click="zoomIn">
        <el-icon><Plus /></el-icon>
        <span>放大</span>
      </button>
    </el-tooltip>
    <el-tooltip content="缩小画布（也可鼠标滚轮向下滚动）" placement="top">
      <button type="button" class="gc-btn" :disabled="minZoomReached" title="缩小" @click="zoomOut">
        <el-icon><Minus /></el-icon>
        <span>缩小</span>
      </button>
    </el-tooltip>
    <el-tooltip content="自动缩放并居中，显示全部节点" placement="top">
      <button type="button" class="gc-btn" title="适应画布" @click="fitView">
        <el-icon><FullScreen /></el-icon>
        <span>适应</span>
      </button>
    </el-tooltip>
    <el-tooltip :content="isInteractive ? '锁定后不可拖动节点与画布' : '解锁后恢复拖动节点与画布'" placement="top">
      <button type="button" class="gc-btn" :class="{ locked: !isInteractive }" :title="isInteractive ? '锁定交互' : '解锁交互'" @click="toggleInteractive">
        <el-icon><Lock v-if="isInteractive" /><Unlock v-else /></el-icon>
        <span>{{ isInteractive ? '锁定' : '解锁' }}</span>
      </button>
    </el-tooltip>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useVueFlow } from '@vue-flow/core'
import { Plus, Minus, FullScreen, Lock, Unlock } from '@element-plus/icons-vue'

const { zoomIn, zoomOut, fitView, setInteractive, nodesDraggable, nodesConnectable, elementsSelectable, viewport, minZoom, maxZoom } = useVueFlow()

const isInteractive = computed(() => nodesDraggable.value || nodesConnectable.value || elementsSelectable.value)
const minZoomReached = computed(() => viewport.value.zoom <= minZoom.value)
const maxZoomReached = computed(() => viewport.value.zoom >= maxZoom.value)

function toggleInteractive() {
  setInteractive(!isInteractive.value)
}
</script>

<style scoped>
.graph-controls {
  position: absolute;
  left: 12px;
  bottom: 12px;
  display: flex;
  gap: 4px;
  padding: 4px;
  background: rgba(29, 34, 57, 0.92);
  border: 1px solid var(--border);
  border-radius: 8px;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.3);
  z-index: 5;
}

.gc-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: 52px;
  height: 28px;
  padding: 0 8px;
  border: none;
  border-radius: 5px;
  background: transparent;
  color: #e8eaf5;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.15s;
}

.gc-btn:hover:not(:disabled) {
  background: #2a3150;
}

.gc-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.gc-btn.locked {
  color: var(--gold, #d8b45a);
}
</style>
