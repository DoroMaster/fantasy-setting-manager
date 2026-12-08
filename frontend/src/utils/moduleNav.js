import { computed, ref } from 'vue'

/** 全局当前模块（各页面通过它互相跳转，无需引入路由库） */
export const activeModule = ref('faction')

/** 一次性跳转载荷：目标页面读取后立即清空 */
export const navigationPayload = ref(null)

/** 从其他模块跳转到指定页面，并可携带选中项等参数 */
export function navigate(module, payload = null) {
  navigationPayload.value = payload ? { ...payload } : null
  activeModule.value = module
}

/** 目标页面读取后调用，防止重复消费 */
export function consumeNavigationPayload() {
  const payload = navigationPayload.value
  navigationPayload.value = null
  return payload
}

/**
 * App.vue 使用的双向 current：
 * 顶部导航直接赋值时会清空待消费载荷；navigate() 直接改 activeModule 不会清空。
 */
export const currentModule = computed({
  get: () => activeModule.value,
  set: (module) => {
    if (module !== activeModule.value) navigationPayload.value = null
    activeModule.value = module
  }
})
