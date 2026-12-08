import request from './request'

/** 定居点地图：每个定居点一张六边形地图，可在格子上放置建筑 */
const BASE = '/settlement-map'

export const listSettlementMaps = (worldId) => request.get(`${BASE}/maps`, { params: { worldId } })
export const ensureSettlementMap = (worldId, settlementId) =>
  request.post(`${BASE}/worlds/${worldId}/settlements/${settlementId}/ensure`)
export const getSettlementMap = (mapId) => request.get(`${BASE}/maps/${mapId}`)
export const resyncSettlementMap = (mapId) => request.post(`${BASE}/maps/${mapId}/resync`)

export const listSettlementCells = (mapId) => request.get(`${BASE}/maps/${mapId}/cells`)
export const updateSettlementCells = (mapId, payload) => request.put(`${BASE}/maps/${mapId}/cells`, payload)

export const listSettlementBuildings = (mapId) => request.get(`${BASE}/maps/${mapId}/buildings`)
export const createSettlementBuilding = (mapId, payload) => request.post(`${BASE}/maps/${mapId}/buildings`, payload)
export const updateSettlementBuilding = (mapId, instanceId, payload) =>
  request.put(`${BASE}/maps/${mapId}/buildings/${instanceId}`, payload)
export const deleteSettlementBuilding = (mapId, instanceId) =>
  request.delete(`${BASE}/maps/${mapId}/buildings/${instanceId}`)

export const getSettlementMapStats = (mapId) => request.get(`${BASE}/maps/${mapId}/stats`)

// 区划（参照世界地图行省）
export const listSettlementDistricts = (mapId) => request.get(`${BASE}/maps/${mapId}/districts`)
export const createSettlementDistrict = (mapId, data) => request.post(`${BASE}/maps/${mapId}/districts`, data)
export const updateSettlementDistrict = (mapId, districtId, data) =>
  request.put(`${BASE}/maps/${mapId}/districts/${districtId}`, data)
export const deleteSettlementDistrict = (mapId, districtId) =>
  request.delete(`${BASE}/maps/${mapId}/districts/${districtId}`)
