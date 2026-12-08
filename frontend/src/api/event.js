import request from './request'

// 通用事件
export const listEvents = () => request.get('/events')
export const getEvent = (id) => request.get(`/events/${id}`)
export const createEvent = (data) => request.post('/events', data)
export const updateEvent = (id, data) => request.put(`/events/${id}`, data)
export const deleteEvent = (id) => request.delete(`/events/${id}`)
