import request from './request'

// 科技树标签卡
export const listTechTrees = () => request.get('/tech/trees')
export const getTechTree = (id) => request.get(`/tech/trees/${id}`)
export const createTechTree = (data) => request.post('/tech/trees', data)
export const updateTechTree = (id, data) => request.put(`/tech/trees/${id}`, data)
export const deleteTechTree = (id, targetTreeId) => request.delete(`/tech/trees/${id}`, { params: { targetTreeId } })

// 科技节点
export const listTechNodes = (treeId) => request.get('/tech/nodes', { params: treeId == null ? {} : { treeId } })
export const getTechNode = (id) => request.get(`/tech/nodes/${id}`)
export const createTechNode = (data) => request.post('/tech/nodes', data)
export const updateTechNode = (id, data) => request.put(`/tech/nodes/${id}`, data)
export const deleteTechNode = (id) => request.delete(`/tech/nodes/${id}`)
