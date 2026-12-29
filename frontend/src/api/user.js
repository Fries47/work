import request from '@/utils/request'

export const pageUsers = (params) => request.get('/users', { params })
export const getUser = (id) => request.get(`/users/${id}`)
export const createUser = (data) => request.post('/users', data)
export const updateUser = (id, data) => request.put(`/users/${id}`, data)
export const deleteUser = (id) => request.delete(`/users/${id}`)
export const toggleUserStatus = (id) => request.put(`/users/${id}/status`)
export const assignRoles = (id, roleIds) => request.put(`/users/${id}/roles`, { roleIds })
