import request from './request'

export const listCultures = () => request.get('/cultures')
export const getCulture = (id) => request.get(`/cultures/${id}`)
export const createCulture = (parentId) =>
  request.post('/cultures', null, { params: parentId != null ? { parentId } : {} })
export const updateCulture = (id, data) => request.put(`/cultures/${id}`, data)
export const deleteCulture = (id) => request.delete(`/cultures/${id}`)
export const listCultureAxes = () => request.get('/cultures/axes')
export const setCultureValue = (id, axisId, optionId) =>
  request.put(`/cultures/${id}/values`, { axisId, optionId })
/** 重写文化引用的习俗（传习俗库条目 ID 列表） */
export const saveCultureCustoms = (id, customIds) => request.put(`/cultures/${id}/customs`, customIds)
/** 十种精神特质选项 */
export const listEthoses = () => request.get('/cultures/ethoses')
/** 设置文化精神特质；code 为空表示清除 */
export const saveCultureEthos = (id, code) => request.put(`/cultures/${id}/ethos`, { ethos: code })
export const saveCultureReferences = (id, references) => request.put(`/cultures/${id}/references`, references)

/** 文化解锁的操典与图纸 */
export const getCultureUnlockContent = (id) => request.get(`/cultures/${id}/unlock-content`)
/** 亚文化从主文化复制操典与图纸 */
export const copyCultureUnlockContent = (id) => request.post(`/cultures/${id}/unlock-content/copy`)

/** 全局习俗库 */
export const listCustoms = () => request.get('/cultures/customs')
export const createCustom = (data) => request.post('/cultures/customs', data)
export const updateCustom = (id, data) => request.put(`/cultures/customs/${id}`, data)
export const deleteCustom = (id) => request.delete(`/cultures/customs/${id}`)
