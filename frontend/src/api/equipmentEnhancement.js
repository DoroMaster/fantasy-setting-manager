import request from './request'

// 装备强化全局库：主要强化每件装备最多一项，次要强化可多选
export const listEquipmentEnhancements = () => request.get('/equipment-enhancements')
export const getEquipmentEnhancement = (id) => request.get(`/equipment-enhancements/${id}`)
export const createEquipmentEnhancement = (data) => request.post('/equipment-enhancements', data)
export const updateEquipmentEnhancement = (id, data) => request.put(`/equipment-enhancements/${id}`, data)
export const deleteEquipmentEnhancement = (id) => request.delete(`/equipment-enhancements/${id}`)
