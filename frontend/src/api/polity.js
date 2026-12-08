import request from './request'

export const POLITY_TYPES = {
  ORGANIZATION_FORM: { label: '组织形态', type: 'ORGANIZATION_FORM' },
  POWER_SYSTEM: { label: '权力制度', type: 'POWER_SYSTEM' },
  COUNCIL_SYSTEM: { label: '议政制度', type: 'COUNCIL_SYSTEM' }
}

export const listPolityNodes = (type) => request.get('/polity/nodes', { params: { type } })
export const getPolityNode = (id) => request.get(`/polity/nodes/${id}`)
export const createPolityNode = (data) => request.post('/polity/nodes', data)
export const updatePolityNode = (id, data) => request.put(`/polity/nodes/${id}`, data)
export const deletePolityNode = (id) => request.delete(`/polity/nodes/${id}`)
