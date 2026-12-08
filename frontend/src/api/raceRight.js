import request from './request'

// ==================== 种族权利管理（政体编辑页） ====================
export const listRaceRights = () => request.get('/race/rights')
export const getRaceRight = (id) => request.get(`/race/rights/${id}`)
export const createRaceRight = (data) => request.post('/race/rights', data)
export const updateRaceRight = (id, data) => request.put(`/race/rights/${id}`, data)
export const deleteRaceRight = (id) => request.delete(`/race/rights/${id}`)

export const createRaceRightOption = (rightId, data) => request.post(`/race/rights/${rightId}/options`, data)
export const updateRaceRightOption = (rightId, optionId, data) =>
  request.put(`/race/rights/${rightId}/options/${optionId}`, data)
export const deleteRaceRightOption = (rightId, optionId) =>
  request.delete(`/race/rights/${rightId}/options/${optionId}`)
