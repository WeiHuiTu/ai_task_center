import { defineStore } from 'pinia'
import { ref } from 'vue'
import { taskApi } from '@/api/task'

export const useTaskStore = defineStore('task', () => {
  const tasks = ref([])
  const currentTask = ref(null)
  const loading = ref(false)

  // 分页状态
  const pagination = ref({
    current: 1,
    size: 10,
    total: 0,
    pages: 0
  })

  // 获取任务列表
  const fetchTasks = async (userId) => {
    loading.value = true
    try {
      const { data } = await taskApi.getByRole(userId)
      if (data.code === 200) {
        tasks.value = data.data
      }
    } catch (error) {
      console.error('获取任务列表失败:', error)
    } finally {
      loading.value = false
    }
  }

  // 获取根任务列表（分页）
  const fetchRootTasks = async (page = 1, size = 10) => {
    loading.value = true
    try {
      const { data } = await taskApi.getRootTasks({ current: page, size })
      if (data.code === 200) {
        tasks.value = data.data.records
        pagination.value = {
          current: data.data.current,
          size: data.data.size,
          total: data.data.total,
          pages: data.data.pages
        }
      }
    } catch (error) {
      console.error('获取根任务列表失败:', error)
    } finally {
      loading.value = false
    }
  }

  // 获取任务详情
  const fetchTaskDetail = async (taskId) => {
    loading.value = true
    try {
      const { data } = await taskApi.getById(taskId)
      if (data.code === 200) {
        currentTask.value = data.data
        return data.data
      }
    } catch (error) {
      console.error('获取任务详情失败:', error)
    } finally {
      loading.value = false
    }
  }

  // 获取任务图（节点-链接格式）
  const fetchTaskTree = async (taskId) => {
    loading.value = true
    try {
      const { data } = await taskApi.getGraph(taskId)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('获取任务图失败:', error)
    } finally {
      loading.value = false
    }
  }

  // 创建任务
  const createTask = async (taskData) => {
    try {
      const { data } = await taskApi.create(taskData)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('创建任务失败:', error)
      throw error
    }
  }

  // 拆解任务
  const splitTask = async (splitData) => {
    try {
      const { data } = await taskApi.split(splitData)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('拆解任务失败:', error)
      throw error
    }
  }

  // 分配任务
  const assignTask = async (assignData) => {
    try {
      const { data } = await taskApi.assign(assignData)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('分配任务失败:', error)
      throw error
    }
  }

  // 上报进度
  const reportProgress = async (progressData) => {
    try {
      const { data } = await taskApi.reportProgress(progressData)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('上报进度失败:', error)
      throw error
    }
  }

  // 交接任务
  const transferTask = async (transferData) => {
    try {
      const { data } = await taskApi.transfer(transferData)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('交接任务失败:', error)
      throw error
    }
  }

  // 取消任务
  const cancelTask = async (taskId, operatorId, reason) => {
    try {
      const { data } = await taskApi.cancel(taskId, operatorId, reason)
      if (data.code === 200) {
        return data.data
      }
    } catch (error) {
      console.error('取消任务失败:', error)
      throw error
    }
  }

  return {
    tasks,
    currentTask,
    loading,
    pagination,
    fetchTasks,
    fetchRootTasks,
    fetchTaskDetail,
    fetchTaskTree,
    createTask,
    splitTask,
    assignTask,
    reportProgress,
    transferTask,
    cancelTask
  }
})
