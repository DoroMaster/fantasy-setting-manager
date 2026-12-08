import request from './request'

const BASE = '/portrait'

// 模板
export const listPortraitTemplates = () => request.get(`${BASE}/templates`)
export const getPortraitTemplate = (id) => request.get(`${BASE}/templates/${id}`)
export const createPortraitTemplate = (data) => request.post(`${BASE}/templates`, data)
export const updatePortraitTemplate = (id, data) => request.put(`${BASE}/templates/${id}`, data)
export const deletePortraitTemplate = (id) => request.delete(`${BASE}/templates/${id}`)

// 部件
export const listPortraitParts = (templateId) => request.get(`${BASE}/templates/${templateId}/parts`)
export const createPortraitPart = (templateId, data) => request.post(`${BASE}/templates/${templateId}/parts`, data)
export const updatePortraitPart = (id, data) => request.put(`${BASE}/parts/${id}`, data)
export const deletePortraitPart = (id) => request.delete(`${BASE}/parts/${id}`)

// 通用部件库（跨模板共享）
export const listUniversalParts = (library) => request.get(`${BASE}/universal`, {
  params: library ? { library } : {}
})
export const createUniversalPart = (data) => request.post(`${BASE}/universal`, data)
export const updateUniversalPart = (id, data) => request.put(`${BASE}/universal/${id}`, data)
export const deleteUniversalPart = (id) => request.delete(`${BASE}/universal/${id}`)

// 素材上传（PNG，返回 { filename, url, size }）
export const uploadPortraitImage = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post(`${BASE}/files`, form)
}

// 角色编辑页一次拉取模板 + 按性别过滤后的部件
export const resolvePortrait = (raceId, gender) => request.get(`${BASE}/resolve`, {
  params: { raceId, gender }
})

// 角色形象组合
export const getCharacterPortrait = (characterId) => request.get(`${BASE}/characters/${characterId}`)
export const saveCharacterPortrait = (characterId, data) => request.put(`${BASE}/characters/${characterId}`, data)
