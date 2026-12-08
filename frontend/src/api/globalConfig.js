import request from './request'

const BASE = '/global-configs'

export const listGlobalConfigs = () => request.get(BASE)
export const getEffectiveConfigs = () => request.get(`${BASE}/effective`)
export const getGlobalConfig = (code) => request.get(`${BASE}/${code}`)
export const updateGlobalConfig = (code, value, reason) => request.put(`${BASE}/${code}`, { value, reason })
export const resetGlobalConfig = (code) => request.post(`${BASE}/${code}/reset`)
export const getGlobalConfigHistory = (code) => request.get(`${BASE}/history`, { params: { code } })
