import request from './request'

// 单位标签全局库：供训练操典、单位图纸与单位多选引用
export const listUnitTags = () => request.get('/unit-tags')
export const getUnitTag = (id) => request.get(`/unit-tags/${id}`)
export const createUnitTag = (data) => request.post('/unit-tags', data)
export const updateUnitTag = (id, data) => request.put(`/unit-tags/${id}`, data)
export const deleteUnitTag = (id) => request.delete(`/unit-tags/${id}`)
