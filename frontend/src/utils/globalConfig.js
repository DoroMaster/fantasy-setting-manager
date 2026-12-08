import { computed, ref } from 'vue'
import { getEffectiveConfigs, listGlobalConfigs } from '../api/globalConfig'

/** 全局配置的响应式缓存：App 启动时加载，配置保存后刷新。 */
export const globalConfigList = ref([])
export const globalConfigMap = ref({})
export const globalConfigLoaded = ref(false)

export const ideologyEnabled = computed(() => {
  const value = globalConfigMap.value['ideology.enabled']
  return value !== false
})

export async function refreshGlobalConfigs () {
  const [list, effective] = await Promise.all([listGlobalConfigs(), getEffectiveConfigs()])
  globalConfigList.value = list || []
  globalConfigMap.value = effective || {}
  globalConfigLoaded.value = true
}

export function configOf (code) {
  return globalConfigList.value.find((item) => item.code === code) || null
}
