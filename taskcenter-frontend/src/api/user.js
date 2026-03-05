import axios from 'axios'

const API_BASE = '/api'

export const userApi = {
  // 创建用户
  create(username, password, role) {
    return axios.post(`${API_BASE}/users/create`, null, {
      params: { username, password, role }
    })
  },

  // 查询所有用户
  getAll() {
    return axios.get(`${API_BASE}/users/all`)
  },

  // 根据ID查询
  getById(id) {
    return axios.get(`${API_BASE}/users/get`, {
      params: { id }
    })
  },

  // 根据用户ID查询
  getByUserId(userId) {
    return axios.get(`${API_BASE}/users/by-user-id`, {
      params: { userId }
    })
  },

  // 根据角色查询
  getByRole(role) {
    return axios.get(`${API_BASE}/users/by-role`, {
      params: { role }
    })
  },

  // 切换角色
  switchRole(userId) {
    return axios.post(`${API_BASE}/users/switch-role`, null, {
      params: { userId }
    })
  },

  // 获取组织架构图数据
  getOrganizationChart() {
    return axios.get(`${API_BASE}/users/chart/organization`)
  }
}
