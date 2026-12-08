import request from './request'

// 装备类型树：父节点为装备类型，子节点为装备类别
export const listEquipmentTypes = () => request.get('/equipment-types')
export const listEquipmentTypeTree = () => request.get('/equipment-types/tree')
export const getEquipmentType = (id) => request.get(`/equipment-types/${id}`)
export const createEquipmentType = (data) => request.post('/equipment-types', data)
export const updateEquipmentType = (id, data) => request.put(`/equipment-types/${id}`, data)
export const deleteEquipmentType = (id) => request.delete(`/equipment-types/${id}`)
