import request from './request'

export const listValueAxes = () => request.get('/value/axes')
export const listAvailableValueAxes = (factionId) => request.get('/value/axes/available', { params: { factionId } })
export const getValueAxis = (id) => request.get(`/value/axes/${id}`)
export const createValueAxis = (data) => request.post('/value/axes', data)
export const updateValueAxis = (id, data) => request.put(`/value/axes/${id}`, data)
export const deleteValueAxis = (id) => request.delete(`/value/axes/${id}`)
export const updateValueOption = (axisId, optionId, data) =>
  request.put(`/value/axes/${axisId}/options/${optionId}`, data)
export const setFactionValues = (id, optionIds) => request.put(`/factions/${id}/values`, { optionIds })
