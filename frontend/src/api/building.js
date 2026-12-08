import request from './request'

/** 建筑全局库（含解锁条件） */
export const listBuildings = () => request.get('/buildings')
export const getBuilding = (id) => request.get(`/buildings/${id}`)
export const createBuilding = (data) => request.post('/buildings', data)
export const updateBuilding = (id, data) => request.put(`/buildings/${id}`, data)
export const deleteBuilding = (id) => request.delete(`/buildings/${id}`)

/** 某阵营对各建筑的解锁结果 */
export const listBuildingUnlockStatus = (factionId) =>
  request.get('/buildings/unlocked', { params: { factionId } })
