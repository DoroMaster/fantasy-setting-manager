import request from './request'

// 历法管理
export const listCalendars = () => request.get('/calendars')
export const getCalendar = (id) => request.get(`/calendars/${id}`)
export const createCalendar = (data) => request.post('/calendars', data)
export const updateCalendar = (id, data) => request.put(`/calendars/${id}`, data)
export const deleteCalendar = (id) => request.delete(`/calendars/${id}`)

// 时间轴换算：给定绝对年份，返回各历法对应年份
export const convertAbsoluteYear = (absoluteYear) => request.get('/calendars/convert', { params: { absoluteYear } })
// 某历法年份换算为绝对年份
export const toAbsoluteYear = (calendarId, year) =>
  request.get('/calendars/absolute', { params: { calendarId, year } })
