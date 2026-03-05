import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api/user'

export const useUserStore = defineStore('user', () => {
  const currentUser = ref(null)
  const allUsers = ref([])

  // 当前用户角色
  const currentRole = computed(() => currentUser.value?.role || null)

  // 是否是老板
  const isBoss = computed(() => currentRole.value === 'Boss')

  // 是否是经理
  const isManager = computed(() => currentRole.value === 'Manager')

  // 是否是工人
  const isWorker = computed(() => currentRole.value === 'Worker')

  // 获取所有用户
  const fetchAllUsers = async () => {
    try {
      const { data } = await userApi.getAll()
      if (data.code === 200) {
        allUsers.value = data.data
        // 如果没有当前用户，默认选择第一个
        if (!currentUser.value && allUsers.value.length > 0) {
          currentUser.value = allUsers.value[0]
        }
      }
    } catch (error) {
      console.error('获取用户列表失败:', error)
    }
  }

  // 切换用户
  const switchUser = async (userId) => {
    try {
      const { data } = await userApi.switchRole(userId)
      if (data.code === 200) {
        currentUser.value = data.data
      }
    } catch (error) {
      console.error('切换用户失败:', error)
    }
  }

  return {
    currentUser,
    allUsers,
    currentRole,
    isBoss,
    isManager,
    isWorker,
    fetchAllUsers,
    switchUser
  }
})
