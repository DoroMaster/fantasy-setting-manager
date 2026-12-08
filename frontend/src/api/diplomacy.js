import request from './request'

// ==================== 外交影响表基础库 ====================
export const getDiplomacyBootstrap = () => request.get('/diplomacy/bootstrap')

export const listDiplomacyStances = () => request.get('/diplomacy/stances')
export const createDiplomacyStance = (data) => request.post('/diplomacy/stances', data)
export const updateDiplomacyStance = (id, data) => request.put(`/diplomacy/stances/${id}`, data)
export const deleteDiplomacyStance = (id) => request.delete(`/diplomacy/stances/${id}`)

export const listDiplomacyAttitudes = () => request.get('/diplomacy/attitudes')
export const createDiplomacyAttitude = (data) => request.post('/diplomacy/attitudes', data)
export const updateDiplomacyAttitude = (id, data) => request.put(`/diplomacy/attitudes/${id}`, data)
export const deleteDiplomacyAttitude = (id) => request.delete(`/diplomacy/attitudes/${id}`)

export const listDiplomacyImpacts = () => request.get('/diplomacy/impacts')

export const getDiplomacyMatrix = (stanceId) => request.get('/diplomacy/matrix', { params: { stanceId } })
export const saveDiplomacyCell = (data) => request.put('/diplomacy/matrix/cell', data)
export const resetDiplomacyMatrix = (stanceId) => request.post(`/diplomacy/matrix/${stanceId}/reset`)

// ==================== 外交互动表 ====================
export const getDiplomacyActionMatrix = (stanceId) =>
  request.get('/diplomacy/action-matrix', { params: { stanceId } })
export const saveDiplomacyActionMatrixCell = (data) => request.put('/diplomacy/action-matrix/cell', data)
export const resetDiplomacyActionMatrix = (stanceId) => request.post(`/diplomacy/action-matrix/${stanceId}/reset`)

// ==================== 阵营外交关系 ====================
export const getFactionDiplomacyRelations = (factionId) =>
  request.get(`/factions/${factionId}/diplomacy/relations`)
export const createFactionDiplomacyRelation = (factionId, data) =>
  request.post(`/factions/${factionId}/diplomacy/relations`, data)
export const updateFactionDiplomacyRelation = (factionId, targetId, data) =>
  request.put(`/factions/${factionId}/diplomacy/relations/${targetId}`, data)
export const deleteFactionDiplomacyRelation = (factionId, targetId) =>
  request.delete(`/factions/${factionId}/diplomacy/relations/${targetId}`)
export const setFactionDiplomacyStance = (factionId, stanceId) =>
  request.put(`/factions/${factionId}/diplomacy/stance`, { stanceId })

// ==================== 外交互动 ====================
// 互动库已随 getDiplomacyBootstrap 的 actions 字段一并返回，此处仅提供独立查询入口。
export const listDiplomacyActions = () => request.get('/diplomacy/actions')
export const applyFactionDiplomacyAction = (factionId, targetId, data) =>
  request.post(`/factions/${factionId}/diplomacy/relations/${targetId}/actions`, data)
export const undoFactionDiplomacyAction = (factionId, targetId, recordId) =>
  request.delete(`/factions/${factionId}/diplomacy/relations/${targetId}/actions/${recordId}`)
