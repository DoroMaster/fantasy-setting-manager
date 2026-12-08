<script setup>
/**
 * 定居点分级图标（列表 / 下拉框用），图形与地图上的 drawSettlementIcon 一致：
 * 村庄小屋 / 乡镇烟囱屋舍 / 城市城堡 / 城市群群塔。
 */
const props = defineProps({
  type: { type: String, default: 'VILLAGE' },
  color: { type: String, default: '#a8875c' },
  size: { type: [Number, String], default: 16 }
})

const RANK = { VILLAGE: 1, TOWN: 2, CITY: 3, CITY_CLUSTER: 4 }
</script>

<template>
  <svg class="settlement-icon" :width="size" :height="size" viewBox="0 0 24 24" aria-hidden="true">
    <g :fill="color" stroke="#fffaf0" stroke-width="0.9" stroke-linejoin="round">
      <!-- 村庄：坡顶小屋 -->
      <template v-if="RANK[props.type] === 1">
        <polygon points="3,11 12,3 21,11" />
        <rect x="5" y="11" width="14" height="9" />
        <rect x="10.5" y="16" width="3" height="4" fill="rgba(26,20,14,0.78)" stroke="none" />
      </template>
      <!-- 乡镇：带烟囱屋舍 -->
      <template v-else-if="RANK[props.type] === 2">
        <polygon points="3,12 12,4 21,12" />
        <rect x="4.5" y="12" width="15" height="8" />
        <rect x="17" y="4" width="3" height="6" />
        <rect x="6.5" y="14.5" width="3" height="3" fill="rgba(26,20,14,0.78)" stroke="none" />
        <rect x="14.5" y="14.5" width="3" height="3" fill="rgba(26,20,14,0.78)" stroke="none" />
      </template>
      <!-- 城市：城门城堡 -->
      <template v-else-if="RANK[props.type] === 3">
        <rect x="4" y="9" width="16" height="11" />
        <rect x="4" y="6" width="3.6" height="3" />
        <rect x="10.2" y="6" width="3.6" height="3" />
        <rect x="16.4" y="6" width="3.6" height="3" />
        <path d="M10 20 v-4 a2 2 0 0 1 4 0 v4 z" fill="rgba(26,20,14,0.78)" stroke="none" />
      </template>
      <!-- 城市群：三塔 -->
      <template v-else>
        <rect x="3.5" y="17" width="17" height="3.5" />
        <rect x="4" y="11" width="5" height="6" />
        <rect x="4" y="9" width="1.8" height="2" />
        <rect x="7.2" y="9" width="1.8" height="2" />
        <rect x="9.7" y="5" width="5" height="12" />
        <rect x="9.7" y="3" width="1.8" height="2" />
        <rect x="12.9" y="3" width="1.8" height="2" />
        <rect x="15.4" y="8" width="5" height="9" />
        <rect x="15.4" y="6" width="1.8" height="2" />
        <rect x="18.6" y="6" width="1.8" height="2" />
      </template>
    </g>
  </svg>
</template>

<style scoped>
.settlement-icon { display: inline-block; vertical-align: -3px; flex: 0 0 auto; }
</style>
