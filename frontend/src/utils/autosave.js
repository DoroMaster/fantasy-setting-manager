import { ref } from 'vue'
import { ElMessage } from 'element-plus'

/**
 * 统一自动保存器。
 *
 * 交互约定（四个编辑页共用）：
 * - 新建：点击「新建」立即调用创建接口落库，拿到真实 ID 后才打开编辑器，后续与已有实体完全一致。
 * - 文本框 / 文本域：失焦即保存（@blur）。
 * - 选择型控件（下拉、开关、滑块、数字框、DAG 节点、档位按钮）：选中后立即保存（@change / @click）。
 * - 校验不通过时不提交，保留草稿并提示，等用户改到合法后再次触发即自动提交。
 * - 同一内容不重复提交；提交串行执行，避免失焦与选中事件并发覆盖。
 *
 * config:
 * - read(): 当前编辑对象，每次触发时实时读取。
 * - save(payload): 返回 Promise 的提交函数。
 * - validate(value): 返回 true 表示可提交；返回字符串表示提示文案并拦截提交。
 * - build(value): 可选，构造提交 payload；默认深拷贝 read() 结果。
 * - onSaved(saved, payload): 可选，保存成功后用服务端结果刷新本地状态。
 * - restore(snapshot): 可选，提交失败时回滚到触发前的编辑状态。
 * - label: 提示中使用的名称，默认「内容」。
 */
export function createAutoSaver(config) {
  const saving = ref(false)
  const status = ref('idle') // idle | saving | saved | invalid | error
  let queue = Promise.resolve()
  let lastPayload = null

  function clone(value) {
    return JSON.parse(JSON.stringify(value ?? null))
  }

  function commit() {
    const current = config.read()
    if (!current) return Promise.resolve()

    if (config.validate) {
      const check = config.validate(current)
      if (check !== true) {
        status.value = 'invalid'
        ElMessage.warning(typeof check === 'string' ? check : `${config.label || '内容'}尚未满足保存条件`)
        return Promise.resolve()
      }
    }

    const payload = config.build ? config.build(clone(current)) : clone(current)
    const key = JSON.stringify(payload)
    if (key === lastPayload) return Promise.resolve()

    const before = clone(current)
    saving.value = true
    status.value = 'saving'
    queue = queue.then(async () => {
      try {
        const saved = await config.save(payload)
        lastPayload = key
        status.value = 'saved'
        if (config.onSaved) config.onSaved(saved, payload)
      } catch (e) {
        status.value = 'error'
        if (config.restore) config.restore(before)
        ElMessage.error(`${config.label || '内容'}自动保存失败：${e.message || e}`)
      } finally {
        saving.value = false
      }
    })
    return queue
  }

  function reset() {
    lastPayload = null
    status.value = 'idle'
  }

  return { saving, status, commit, reset }
}

/**
 * 统一创建器：与 createAutoSaver 成对使用。
 * 新建实体不再停留在本地草稿，而是先创建一条带合法默认值的记录并拿到 ID，
 * 之后所有编辑都由自动保存器接管。
 *
 * config:
 * - label: 提示中使用的名称，默认「内容」。
 * - create(): 返回 Promise，解析为后端新建的实体（必须包含 id）。
 * - onCreated(created): 可选，创建成功后刷新列表并选中该实体。
 */
export function createAutoCreator(config) {
  const creating = ref(false)

  async function create() {
    if (creating.value) return null
    creating.value = true
    try {
      const created = await config.create()
      if (config.onCreated) await config.onCreated(created)
      ElMessage.success(`${config.label || '内容'}已创建（ID #${created?.id}），修改后自动保存`)
      return created
    } catch (e) {
      ElMessage.error(`${config.label || '内容'}创建失败：${e.message || e}`)
      return null
    } finally {
      creating.value = false
    }
  }

  return { creating, create }
}

/** 供模板展示的自动保存状态文案 */
export const AUTOSAVE_STATUS_TEXT = {
  idle: '',
  saving: '正在自动保存…',
  saved: '已自动保存',
  invalid: '尚未满足保存条件',
  error: '上次保存失败'
}
