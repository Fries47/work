import request from '@/utils/request'

export const pageOrders = (params) => request.get('/orders', { params })
export const myOrders = (params) => request.get('/orders/mine', { params })
export const getOrder = (id) => request.get(`/orders/${id}`)
export const createOrder = (data) => request.post('/orders', data)
export const updateOrder = (id, data) => request.put(`/orders/${id}`, data)
export const deleteOrder = (id) => request.delete(`/orders/${id}`)
export const assignOrder = (id, assigneeId) => request.put(`/orders/${id}/assign`, { assigneeId })
export const completeOrder = (id) => request.put(`/orders/${id}/complete`)
export const rejectOrder = (id, rejectReason) =>
  request.put(`/orders/${id}/reject`, { rejectReason })
