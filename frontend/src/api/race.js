import request from './request'

// ==================== 种族 ====================
export const listRaces = () => request.get('/race')
export const getRace = (id) => request.get(`/race/${id}`)
export const createRace = (data) => request.post('/race', data)
export const updateRace = (id, data) => request.put(`/race/${id}`, data)
export const deleteRace = (id) => request.delete(`/race/${id}`)

// ==================== 种族特性 ====================
export const listRaceTraits = () => request.get('/race/traits')
export const getRaceTrait = (id) => request.get(`/race/traits/${id}`)
export const createRaceTrait = (data) => request.post('/race/traits', data)
export const updateRaceTrait = (id, data) => request.put(`/race/traits/${id}`, data)
export const deleteRaceTrait = (id) => request.delete(`/race/traits/${id}`)
