import axios from 'axios'

const API_BASE = '/api'

export const taskApi = {
  // 创建任务
  create(data) {
    return axios.post(`${API_BASE}/tasks/create`, data)
  },

  // 拆解任务
  split(data) {
    return axios.post(`${API_BASE}/tasks/split`, data)
  },

  // 分配任务
  assign(data) {
    return axios.post(`${API_BASE}/tasks/assign`, data)
  },

  // 上报进度
  reportProgress(data) {
    return axios.post(`${API_BASE}/tasks/progress`, data)
  },

  // 交接任务
  transfer(data) {
    return axios.post(`${API_BASE}/tasks/transfer`, data)
  },

  // 查询任务详情
  getById(taskId) {
    return axios.get(`${API_BASE}/tasks/get`, {
      params: { taskId }
    })
  },

  // 查询任务树
  getTree(taskId) {
    return axios.get(`${API_BASE}/tasks/tree`, {
      params: { taskId }
    })
  },

  // 获取任务图（节点-链接格式）
  getGraph(taskId) {
    return axios.get(`${API_BASE}/tasks/graph`, {
      params: { taskId }
    })
  },

  // 获取任务树形结构
  getTreeStructure(taskId) {
    return axios.get(`${API_BASE}/tasks/tree-structure`, {
      params: { taskId }
    })
  },

  // 获取任务树概要
  getTreeSummary(taskId) {
    return axios.get(`${API_BASE}/tasks/tree-summary`, {
      params: { taskId }
    })
  },

  // 查询根任务列表（分页）
  getRootTasks(params = {}) {
    const { current = 1, size = 10 } = params
    return axios.get(`${API_BASE}/tasks/root`, {
      params: { current, size }
    })
  },

  // 根据角色查询任务
  getByRole(userId) {
    return axios.get(`${API_BASE}/tasks/by-role`, {
      params: { userId }
    })
  },

  // 取消任务
  cancel(taskId, operatorId, reason) {
    return axios.post(`${API_BASE}/tasks/cancel`, null, {
      params: { taskId, operatorId, reason }
    })
  }
}
