<template>
  <div class="app-shell development-shell">
    <header class="topbar">
      <div class="brand">
        <span class="brand-sigil">⌘</span>
        <div>
          <h1>社会发展</h1>
          <p>FANTASY CODEX · 社会发展志</p>
        </div>
      </div>
      <div class="topbar-meta">政体 · 科技树 · 价值观 · 文化 · 信仰 · 单位与装备 · 建筑 · 改动自动保存</div>
    </header>

    <div class="development-tabs">
      <button :class="['development-tab-btn', { active: activeTab === 'polity' }]" @click="activeTab = 'polity'">
        政体
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'tech' }]" @click="activeTab = 'tech'">
        科技树
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'value' }]" @click="activeTab = 'value'">
        价值观
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'culture' }]" @click="activeTab = 'culture'">
        文化
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'faith' }]" @click="activeTab = 'faith'">
        信仰
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'unit' }]" @click="activeTab = 'unit'">
        单位与装备
      </button>
      <button :class="['development-tab-btn', { active: activeTab === 'building' }]" @click="activeTab = 'building'">
        建筑
      </button>
    </div>

    <main class="development-body">
      <PolityView v-if="activeTab === 'polity'" embedded />
      <TechTreeView v-else-if="activeTab === 'tech'" embedded />
      <ValueView v-else-if="activeTab === 'value'" embedded />
      <CultureView v-else-if="activeTab === 'culture'" embedded />
      <FaithView v-else-if="activeTab === 'faith'" embedded />
      <UnitView v-else-if="activeTab === 'unit'" embedded />
      <BuildingView v-else embedded />
    </main>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import PolityView from './PolityView.vue'
import TechTreeView from './TechTreeView.vue'
import ValueView from './ValueView.vue'
import CultureView from './CultureView.vue'
import FaithView from './FaithView.vue'
import UnitView from './UnitView.vue'
import BuildingView from './BuildingView.vue'
import { navigationPayload } from '../utils/moduleNav'

const tabs = ['polity', 'tech', 'value', 'culture', 'faith', 'unit', 'building']
const requestedTab = navigationPayload.value?.tab
const activeTab = ref(tabs.includes(requestedTab) ? requestedTab : 'polity')

// 跨模块跳转只切换标签，载荷仍由目标页面自行消费（例如文化 → 单位与装备的子标签）
watch(navigationPayload, (payload) => {
  if (tabs.includes(payload?.tab)) activeTab.value = payload.tab
})
</script>

<style scoped>
.development-tabs {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 28px;
  border-bottom: 1px solid var(--border);
  background: rgba(22, 26, 46, 0.6);
}

.development-tab-btn {
  background: transparent;
  border: 1px solid transparent;
  color: var(--muted);
  padding: 6px 18px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: 0.15s;
}

.development-tab-btn:hover {
  color: var(--text);
}

.development-tab-btn.active {
  color: var(--gold);
  border-color: rgba(216, 180, 90, 0.4);
  background: rgba(216, 180, 90, 0.08);
}

.development-body {
  flex: 1;
  min-height: 0;
  display: flex;
}

.development-body > * {
  flex: 1;
  min-width: 0;
}
</style>
