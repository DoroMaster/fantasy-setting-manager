import request from './request'

export const listFactions = () => request.get('/factions')
export const getFaction = (id) => request.get(`/factions/${id}`)
export const createFaction = (data) => request.post('/factions', data)
export const updateFaction = (id, data) => request.put(`/factions/${id}`, data)
export const deleteFaction = (id) => request.delete(`/factions/${id}`)
export const setFactionTechs = (id, techIds) => request.put(`/factions/${id}/techs`, { techIds })

// ==================== 阵营文化配置 ====================
export const getFactionCultures = (id) => request.get(`/factions/${id}/cultures`)
export const saveFactionCultures = (id, data) => request.put(`/factions/${id}/cultures`, data)

// ==================== 阵营信仰配置 ====================
export const getFactionFaiths = (id) => request.get(`/factions/${id}/faiths`)
export const saveFactionFaiths = (id, data) => request.put(`/factions/${id}/faiths`, data)

// ==================== 阵营种族配置 ====================
export const getFactionRaces = (id) => request.get(`/factions/${id}/races`)
export const saveFactionRaces = (id, data) => request.put(`/factions/${id}/races`, data)
export const saveFactionRaceRights = (id, data) => request.put(`/factions/${id}/race-rights`, data)
