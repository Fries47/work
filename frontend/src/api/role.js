import request from '@/utils/request'

export const pageRoles = (params) => request.get('/roles', { params })
export const roleOptions = () => request.get('/roles/options')
export const getRole = (id) => request.get(`/roles/${id}`)
export const createRole = (data) => request.post('/roles', data)
export const updateRole = (id, data) => request.put(`/roles/${id}`, data)
export const deleteRole = (id) => request.delete(`/roles/${id}`)
export const assignPermissions = (id, permissionIds) =>
  request.put(`/roles/${id}/permissions`, { permissionIds })
export const listPermissions = () => request.get('/permissions')
