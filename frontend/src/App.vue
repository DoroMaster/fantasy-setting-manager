<template>
  <div class="root-shell">
    <header class="global-nav">
      <div class="nav-title">✦ 奇幻设定管理器</div>
      <div class="nav-links">
        <button :class="['nav-btn', { active: current === 'faction' }]" @click="current = 'faction'">
          阵营管理
        </button>
        <button :class="['nav-btn', { active: current === 'race' }]" @click="current = 'race'">
          种族
        </button>
        <button :class="['nav-btn', { active: current === 'development' }]" @click="current = 'development'">
          社会发展
        </button>
        <button :class="['nav-btn', { active: current === 'alliance' }]" @click="current = 'alliance'">
          阵营联盟
        </button>
        <button :class="['nav-btn', { active: current === 'calendar' }]" @click="current = 'calendar'">
          历法
        </button>
        <button :class="['nav-btn', { active: current === 'war' }]" @click="current = 'war'">
          事件
        </button>
        <button :class="['nav-btn', { active: current === 'character' }]" @click="current = 'character'">
          角色
        </button>
        <button :class="['nav-btn', { active: current === 'world' }]" @click="current = 'world'">
          地图
        </button>
        <button :class="['nav-btn', { active: current === 'config' }]" @click="current = 'config'">
          全局配置
        </button>
      </div>
      <div class="nav-spacer" />
    </header>
    <main class="global-view">
      <FactionView v-if="current === 'faction'" />
      <RaceView v-else-if="current === 'race'" />
      <SocialDevelopmentView v-else-if="current === 'development'" />
      <AllianceView v-else-if="current === 'alliance'" />
      <CalendarView v-else-if="current === 'calendar'" />
      <WarView v-else-if="current === 'war'" />
      <CharacterView v-else-if="current === 'character'" />
      <GlobalConfigView v-else-if="current === 'config'" />
      <MapView v-else />
    </main>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { currentModule } from './utils/moduleNav'
import { refreshGlobalConfigs } from './utils/globalConfig'
import FactionView from './views/FactionView.vue'
import SocialDevelopmentView from './views/SocialDevelopmentView.vue'
import AllianceView from './views/AllianceView.vue'
import CalendarView from './views/CalendarView.vue'
import WarView from './views/WarView.vue'
import RaceView from './views/RaceView.vue'
import CharacterView from './views/CharacterView.vue'
import MapView from './views/MapView.vue'
import GlobalConfigView from './views/GlobalConfigView.vue'

const current = currentModule

onMounted(() => {
  refreshGlobalConfigs().catch(() => {})
})
</script>
