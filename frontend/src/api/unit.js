import request from './request'

// ==================== 训练操典 ====================
export const listDrills = () => request.get('/drills')
export const getDrill = (id) => request.get(`/drills/${id}`)
export const createDrill = (data) => request.post('/drills', data)
export const updateDrill = (id, data) => request.put(`/drills/${id}`, data)
export const deleteDrill = (id) => request.delete(`/drills/${id}`)

// ==================== 制造图纸 ====================
export const listBlueprints = (type) => request.get('/blueprints', { params: type ? { type } : {} })
export const getBlueprint = (id) => request.get(`/blueprints/${id}`)
export const createBlueprint = (data) => request.post('/blueprints', data)
export const updateBlueprint = (id, data) => request.put(`/blueprints/${id}`, data)
export const deleteBlueprint = (id) => request.delete(`/blueprints/${id}`)
// 当前阵营已满足时代与解锁需求的图纸 ID
export const listAvailableBlueprintIds = (factionId, type) => request.get(`/factions/${factionId}/available-blueprints`, { params: { type } })
// 当前阵营已满足科技 / 文化解锁需求的装备强化 ID
export const listAvailableEnhancementIds = (factionId, category) => request.get(`/factions/${factionId}/available-enhancements`, { params: { category } })

// ==================== 独立单位模板（单位列表中的非阵营条目） ====================
export const listUnits = () => request.get('/units')
export const getUnit = (id) => request.get(`/units/${id}`)
export const createUnit = (data) => request.post('/units', data)
export const updateUnit = (id, data) => request.put(`/units/${id}`, data)
export const deleteUnit = (id) => request.delete(`/units/${id}`)
export const importFactionUnit = (id, unitId) => request.post(`/factions/${id}/units/import`, { unitId })

// 按解锁需求节点反查可解锁的操典与图纸
export const listUnlockReferences = () => request.get('/unlock-references')

// ==================== 阵营资源库存 ====================
export const getFactionResources = (id) => request.get(`/factions/${id}/resources`)
export const saveFactionResources = (id, resources) => request.put(`/factions/${id}/resources`, { resources })

// ==================== 阵营装备库 ====================
export const getFactionEquipments = (id) => request.get(`/factions/${id}/equipments`)
export const updateFactionEquipment = (id, equipmentId, data) => request.put(`/factions/${id}/equipments/${equipmentId}`, data)
export const deleteFactionEquipment = (id, equipmentId) => request.delete(`/factions/${id}/equipments/${equipmentId}`)
export const craftFactionEquipment = (id, data) => request.post(`/factions/${id}/equipments/craft`, data)

// ==================== 阵营单位库 ====================
export const getFactionUnits = (id) => request.get(`/factions/${id}/units`)
export const createFactionUnit = (id, data) => request.post(`/factions/${id}/units`, data)
export const updateFactionUnit = (id, unitId, data) => request.put(`/factions/${id}/units/${unitId}`, data)
export const deleteFactionUnit = (id, unitId) => request.delete(`/factions/${id}/units/${unitId}`)
export const deriveFactionUnit = (id, data) => request.post(`/factions/${id}/units/derive`, data)
export const craftFactionUnit = (id, data) => request.post(`/factions/${id}/units/craft`, data)
