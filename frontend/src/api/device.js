import request from '@/utils/request'

export const pageDevices = (params) => request.get('/devices', { params })
export const deviceOptions = () => request.get('/devices/options')
export const getDevice = (id) => request.get(`/devices/${id}`)
export const createDevice = (data) => request.post('/devices', data)
export const updateDevice = (id, data) => request.put(`/devices/${id}`, data)
export const deleteDevice = (id) => request.delete(`/devices/${id}`)
