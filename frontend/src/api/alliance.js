import request from './request'

// ==================== 阵营联盟 ====================
export const getAllianceBootstrap = () => request.get('/alliances/bootstrap')
export const listAlliances = () => request.get('/alliances')
export const getAlliance = (id) => request.get(`/alliances/${id}`)
export const createAlliance = (data) => request.post('/alliances', data)
export const updateAlliance = (id, data) => request.put(`/alliances/${id}`, data)
export const deleteAlliance = (id) => request.delete(`/alliances/${id}`)
export const recalculateAlliances = () => request.post('/alliances/recalculate')

export const addAllianceMember = (id, factionId) =>
  request.post(`/alliances/${id}/members`, { factionId })
export const removeAllianceMember = (id, factionId) =>
  request.delete(`/alliances/${id}/members/${factionId}`)

// ==================== 联盟目的库 ====================
export const listAlliancePurposes = () => request.get('/alliances/purposes')
export const createAlliancePurpose = (data) => request.post('/alliances/purposes', data)
export const updateAlliancePurpose = (id, data) => request.put(`/alliances/purposes/${id}`, data)
export const deleteAlliancePurpose = (id) => request.delete(`/alliances/purposes/${id}`)
export const saveAlliancePurposeModifiers = (id, modifiers) =>
  request.put(`/alliances/purposes/${id}/modifiers`, modifiers)
export const saveAlliancePurposeLevelEffects = (id, effects) =>
  request.put(`/alliances/purposes/${id}/level-effects`, effects)

// ==================== 团结度管理 ====================
export const saveAllianceCohesionItemRule = (id, data) =>
  request.put(`/alliances/cohesion-items/${id}/rule`, data)

// ==================== 联盟原则（历史接口路径沿用 ideologies） ====================
export const listAllianceIdeologies = () => request.get('/alliances/ideologies')
export const createAllianceIdeology = (data) => request.post('/alliances/ideologies', data)
export const updateAllianceIdeology = (id, data) => request.put(`/alliances/ideologies/${id}`, data)
export const deleteAllianceIdeology = (id) => request.delete(`/alliances/ideologies/${id}`)
export const saveAllianceIdeologySelections = (id, selections) =>
  request.post(`/alliances/${id}/ideologies`, selections)

// ==================== 联盟价值观 ====================
export const listAllianceValueAxes = (id) => request.get(`/alliances/${id}/value-axes`)
export const saveAllianceValues = (id, selections) => request.post(`/alliances/${id}/values`, selections)

// ==================== 自定义团结度条目 ====================
export const createAllianceFactor = (id, data) => request.post(`/alliances/${id}/factors`, data)
export const updateAllianceFactor = (id, factorId, data) =>
  request.put(`/alliances/${id}/factors/${factorId}`, data)
export const deleteAllianceFactor = (id, factorId) =>
  request.delete(`/alliances/${id}/factors/${factorId}`)

// ==================== 联盟规则 ====================
export const createAllianceRule = (id, data) => request.post(`/alliances/${id}/rules`, data)
export const updateAllianceRule = (id, ruleId, data) =>
  request.put(`/alliances/${id}/rules/${ruleId}`, data)
export const deleteAllianceRule = (id, ruleId) =>
  request.delete(`/alliances/${id}/rules/${ruleId}`)
