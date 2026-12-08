import request from './request'

// 信仰（基础设定与经典；教义与价值观由派系持有）
export const listFaiths = () => request.get('/faiths')
export const getFaith = (id) => request.get(`/faiths/${id}`)
export const createFaith = () => request.post('/faiths')
export const updateFaith = (id, data) => request.put(`/faiths/${id}`, data)
export const deleteFaith = (id) => request.delete(`/faiths/${id}`)

// 派系（从属于信仰，拥有认可经典、派系组织与价值观）
export const listFaithSects = () => request.get('/faith-sects')
export const listSectsByFaith = (faithId) => request.get(`/faith-sects/by-faith/${faithId}`)
export const getFaithSect = (id) => request.get(`/faith-sects/${id}`)
export const createFaithSect = (faithId, sourceSectId) =>
  request.post(`/faith-sects/faiths/${faithId}`, null, { params: sourceSectId ? { sourceSectId } : {} })
export const updateFaithSect = (id, data) => request.put(`/faith-sects/${id}`, data)
export const deleteFaithSect = (id) => request.delete(`/faith-sects/${id}`)
export const setFaithSectOrthodox = (id, orthodox) => request.put(`/faith-sects/${id}/orthodox`, { orthodox })
export const saveFaithSectOrganizations = (id, organizationIds) => request.put(`/faith-sects/${id}/doctrines`, organizationIds)
export const saveFaithSectTraits = (id, virtueTraitIds, viceTraitIds) =>
  request.put(`/faith-sects/${id}/traits`, { virtueTraitIds, viceTraitIds })
export const saveFaithSectClassics = (id, classicIds) => request.put(`/faith-sects/${id}/classics`, classicIds)
export const resetFaithSectClassics = (id) => request.post(`/faith-sects/${id}/classics/reset`)
export const listFaithSectAxes = (id) => request.get(`/faith-sects/${id}/axes`)
export const setFaithSectValue = (id, axisId, optionId) =>
  request.put(`/faith-sects/${id}/values`, { axisId, optionId })

// 派系关系：分歧度（信仰 / 经典 / 价值观加权）与外交态度
export const listSectRelations = (id) => request.get(`/faith-sects/${id}/relations`)
export const saveSectRelation = (id, data) => request.put(`/faith-sects/${id}/relations`, data)
export const deleteSectRelation = (id, targetSectId) => request.delete(`/faith-sects/${id}/relations/${targetSectId}`)
export const recalculateSectRelations = () => request.post('/faith-sects/relations/recalculate')

// 派系组织分组：大类 → 分组（如婚姻制度）→ 选项
export const listOrganizationGroups = () => request.get('/faiths/doctrine-groups')
export const createOrganizationGroup = (data) => request.post('/faiths/doctrine-groups', data)
export const updateOrganizationGroup = (id, data) => request.put(`/faiths/doctrine-groups/${id}`, data)
export const deleteOrganizationGroup = (id) => request.delete(`/faiths/doctrine-groups/${id}`)
export const moveOrganizationGroup = (id, direction) =>
  request.put(`/faiths/doctrine-groups/${id}/move`, null, { params: { direction } })

// 全局派系组织选项库（沿用历史 /faiths/doctrines 路径以保证旧数据兼容）
export const listOrganizations = () => request.get('/faiths/doctrines')
export const createOrganization = (data) => request.post('/faiths/doctrines', data)
export const updateOrganization = (id, data) => request.put(`/faiths/doctrines/${id}`, data)
export const deleteOrganization = (id) => request.delete(`/faiths/doctrines/${id}`)
export const moveOrganization = (id, direction) => request.put(`/faiths/doctrines/${id}/move`, null, { params: { direction } })

// 全局信仰经典库
export const listClassics = () => request.get('/faiths/classics')
export const createClassic = (data) => request.post('/faiths/classics', data)
export const updateClassic = (id, data) => request.put(`/faiths/classics/${id}`, data)
export const deleteClassic = (id) => request.delete(`/faiths/classics/${id}`)

// 信仰引用的经典（经典库 ID 列表）
export const listFaithClassics = (id) => request.get(`/faiths/${id}/classics`)
export const saveFaithClassics = (id, classicIds) => request.put(`/faiths/${id}/classics`, classicIds)

// 全局信仰理念库
export const listIdeals = () => request.get('/faiths/ideals')
export const createIdeal = (data) => request.post('/faiths/ideals', data)
export const updateIdeal = (id, data) => request.put(`/faiths/ideals/${id}`, data)
export const deleteIdeal = (id) => request.delete(`/faiths/ideals/${id}`)

// 经典包含的理念（理念库 ID 列表）
export const listClassicIdeals = (id) => request.get(`/faiths/classics/${id}/ideals`)
export const saveClassicIdeals = (id, idealIds) => request.put(`/faiths/classics/${id}/ideals`, idealIds)
