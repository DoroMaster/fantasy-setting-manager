import request from './request'

// 单位技能全局库：供训练操典、单位图纸、全局单位与阵营单位多选引用
export const listUnitSkills = () => request.get('/unit-skills')
export const getUnitSkill = (id) => request.get(`/unit-skills/${id}`)
export const createUnitSkill = (data) => request.post('/unit-skills', data)
export const updateUnitSkill = (id, data) => request.put(`/unit-skills/${id}`, data)
export const deleteUnitSkill = (id) => request.delete(`/unit-skills/${id}`)
