import request from './request'

// 战争
export const listWars = () => request.get('/war/wars')
export const getWar = (id) => request.get(`/war/wars/${id}`)
export const createWar = (data) => request.post('/war/wars', data)
export const updateWar = (id, data) => request.put(`/war/wars/${id}`, data)
export const deleteWar = (id) => request.delete(`/war/wars/${id}`)

// 合约
export const listTreaties = () => request.get('/war/treaties')
export const getTreaty = (id) => request.get(`/war/treaties/${id}`)
export const createTreaty = (data) => request.post('/war/treaties', data)
export const updateTreaty = (id, data) => request.put(`/war/treaties/${id}`, data)
export const deleteTreaty = (id) => request.delete(`/war/treaties/${id}`)

// 时间轴
export const getGlobalWarTimeline = () => request.get('/war/timeline/global')
export const getWarTimeline = (partyType, partyId) =>
  request.get('/war/timeline', { params: { partyType, partyId } })

// 联盟成员加入时间
export const updateMemberJoinDate = (allianceId, factionId, data) =>
  request.put(`/war/alliances/${allianceId}/members/${factionId}/join-date`, data)
