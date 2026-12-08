<template>
  <div class="map-module">
    <nav class="map-subnav" aria-label="地图子模块">
      <button
        v-for="item in subModules"
        :key="item.key"
        :class="['map-subnav-item', { active: activeSub === item.key }]"
        :aria-current="activeSub === item.key ? 'page' : undefined"
        @click="activeSub = item.key"
      >
        <span>{{ item.label }}</span>
        <span v-if="item.comingSoon" class="map-subnav-badge">待实现</span>
      </button>
      <span class="map-subnav-spacer" />
      <span class="map-subnav-hint">{{ activeLabel }}</span>
    </nav>

    <section class="map-subview">
      <WorldMapView v-if="activeSub === 'world'" @open-settlement-map="onOpenSettlementMap" />
      <SettlementMapView v-else :target="settlementTarget" @target-consumed="settlementTarget = null" />
    </section>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import WorldMapView from './WorldMapView.vue'
import SettlementMapView from './SettlementMapView.vue'

const subModules = [
  { key: 'world', label: '世界地图' },
  { key: 'settlement', label: '定居点地图' }
]

const activeSub = ref('world')
const settlementTarget = ref(null)

function onOpenSettlementMap (target) {
  settlementTarget.value = { ...target }
  activeSub.value = 'settlement'
}

const activeLabel = computed(() => activeSub.value === 'world'
  ? '六边形世界设计器'
  : '定居点建筑布置')
</script>

<style scoped>
.map-module {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.map-subnav {
  height: 40px;
  flex: 0 0 40px;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 0 16px;
  background: rgba(11, 13, 24, .92);
  border-bottom: 1px solid var(--border);
}

.map-subnav-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 14px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: var(--muted);
  font-size: 13px;
  cursor: pointer;
  transition: .15s;
}

.map-subnav-item:hover {
  color: var(--text);
  background: rgba(216, 180, 90, .06);
}

.map-subnav-item.active {
  color: var(--gold);
  border-color: rgba(216, 180, 90, .4);
  background: rgba(216, 180, 90, .1);
}

.map-subnav-badge {
  padding: 1px 6px;
  border: 1px solid var(--border);
  border-radius: 10px;
  font-size: 11px;
  color: var(--muted);
}

.map-subnav-spacer {
  flex: 1;
}

.map-subnav-hint {
  font-size: 12px;
  color: var(--muted);
}

.map-subview {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.map-placeholder {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--muted);
  background: var(--bg);
}

.map-placeholder-mark {
  font-size: 36px;
  color: var(--gold);
  opacity: .7;
}

.map-placeholder h2 {
  margin: 0;
  font-size: 20px;
  color: var(--text);
}

.map-placeholder p {
  margin: 0 0 8px;
  font-size: 13px;
}
</style>
