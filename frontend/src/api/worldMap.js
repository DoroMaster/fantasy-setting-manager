import request from './request'

// 世界地图对外接口；底层六边形网格属于实现细节，不在对外命名中体现
const BASE = '/world-map'

// 目录与兼容矩阵
export const getWorldCatalog = () => request.get(`${BASE}/catalog`)
export const createCatalogItem = (kind, data) => request.post(`${BASE}/catalog/${kind}`, data)
export const updateCatalogItem = (kind, code, data) => request.put(`${BASE}/catalog/${kind}/${code}`, data)
export const deleteCatalogItem = (kind, code, replacement) =>
  request.delete(`${BASE}/catalog/${kind}/${code}`, { params: replacement ? { replacement } : {} })

// 世界
export const listWorlds = () => request.get(`${BASE}/worlds`)
export const getWorld = (id) => request.get(`${BASE}/worlds/${id}`)
export const createWorld = (data) => request.post(`${BASE}/worlds`, data)
export const updateWorld = (id, data) => request.put(`${BASE}/worlds/${id}`, data)
export const deleteWorld = (id) => request.delete(`${BASE}/worlds/${id}`)
export const ensureUndergroundWorld = (id) => request.post(`${BASE}/worlds/${id}/underworld`)

// 地块
export const getWorldTiles = (worldId, params = {}) => request.get(`${BASE}/worlds/${worldId}/tiles`, { params })
export const batchUpdateWorldTiles = (worldId, tiles) => request.put(`${BASE}/worlds/${worldId}/tiles/batch`, { tiles })
export const generateWorld = (worldId, data) => request.post(`${BASE}/worlds/${worldId}/generate`, data)
export const getWorldStats = (worldId) => request.get(`${BASE}/worlds/${worldId}/stats`)

// 行省
export const listProvinces = (worldId) => request.get(`${BASE}/worlds/${worldId}/provinces`)
export const createProvince = (worldId, data) => request.post(`${BASE}/worlds/${worldId}/provinces`, data)
export const getProvince = (worldId, provinceId) => request.get(`${BASE}/worlds/${worldId}/provinces/${provinceId}`)
export const updateProvince = (worldId, provinceId, data) => request.put(`${BASE}/worlds/${worldId}/provinces/${provinceId}`, data)
export const deleteProvince = (worldId, provinceId) => request.delete(`${BASE}/worlds/${worldId}/provinces/${provinceId}`)
export const updateProvinceTiles = (worldId, provinceId, tiles, mode) =>
  request.put(`${BASE}/worlds/${worldId}/provinces/${provinceId}/tiles`, { tiles, mode })
export const getProvinceStats = (worldId, provinceId) => request.get(`${BASE}/worlds/${worldId}/provinces/${provinceId}/stats`)

// 定居点
export const listSettlements = (worldId) => request.get(`${BASE}/worlds/${worldId}/settlements`)
export const createSettlement = (worldId, data) => request.post(`${BASE}/worlds/${worldId}/settlements`, data)
export const getSettlement = (worldId, settlementId) => request.get(`${BASE}/worlds/${worldId}/settlements/${settlementId}`)
export const updateSettlement = (worldId, settlementId, data) => request.put(`${BASE}/worlds/${worldId}/settlements/${settlementId}`, data)
export const deleteSettlement = (worldId, settlementId) => request.delete(`${BASE}/worlds/${worldId}/settlements/${settlementId}`)
export const updateSettlementTiles = (worldId, settlementId, tiles, mode) =>
  request.put(`${BASE}/worlds/${worldId}/settlements/${settlementId}/tiles`, { tiles, mode })
export const getSettlementStats = (worldId, settlementId) => request.get(`${BASE}/worlds/${worldId}/settlements/${settlementId}/stats`)
