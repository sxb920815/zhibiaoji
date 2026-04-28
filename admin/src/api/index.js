import request from './request'

// === 认证 ===
export function login(data) {
  return request.post('/admin/login', data)
}

// === 用户管理 ===
export function getUsers() {
  return request.get('/admin/users')
}

export function getActivity() {
  return request.get('/admin/activity')
}

// === 系统配置 ===
export function getConfigs(type) {
  return request.get('/admin/configs', { params: { type } })
}

export function getConfig(id) {
  return request.get(`/admin/configs/${id}`)
}

export function createConfig(data) {
  return request.post('/admin/configs', data)
}

export function updateConfig(id, data) {
  return request.put(`/admin/configs/${id}`, data)
}

export function deleteConfig(id) {
  return request.delete(`/admin/configs/${id}`)
}

export function enableConfig(id) {
  return request.put(`/admin/configs/${id}/enable`)
}
