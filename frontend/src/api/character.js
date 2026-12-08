import request from './request'

// 角色列表
export const listCharacters = () => request.get('/characters')
export const getCharacter = (id) => request.get(`/characters/${id}`)
export const createCharacter = (data) => request.post('/characters', data)
export const updateCharacter = (id, data) => request.put(`/characters/${id}`, data)
export const deleteCharacter = (id) => request.delete(`/characters/${id}`)

// 角色价值观：可用轴（通用 + 所属文化特有 + 所属信仰特有）与保存选择
export const listCharacterValueAxes = (id) => request.get(`/characters/${id}/value-axes`)
export const saveCharacterValues = (id, data) => request.put(`/characters/${id}/values`, data)

function libraryApi(path) {
  return {
    list: () => request.get(path),
    get: (id) => request.get(`${path}/${id}`),
    create: (data) => request.post(path, data),
    update: (id, data) => request.put(`${path}/${id}`, data),
    remove: (id) => request.delete(`${path}/${id}`)
  }
}

// 角色模块六类全局库
export const identityApi = libraryApi('/character-identities')
export const traitApi = libraryApi('/character-traits')
export const careerApi = libraryApi('/character-careers')
export const legendApi = libraryApi('/character-legends')
export const perkApi = libraryApi('/character-perks')
export const ambitionApi = libraryApi('/character-ambitions')

// 职业 / 传奇技能树节点
export const listCharacterSkillNodes = (ownerType, ownerId) => request.get('/character-skill-nodes', {
  params: { ownerType, ownerId }
})
export const getCharacterSkillNode = (id) => request.get(`/character-skill-nodes/${id}`)
export const createCharacterSkillNode = (data) => request.post('/character-skill-nodes', data)
export const updateCharacterSkillNode = (id, data) => request.put(`/character-skill-nodes/${id}`, data)
export const deleteCharacterSkillNode = (id) => request.delete(`/character-skill-nodes/${id}`)
