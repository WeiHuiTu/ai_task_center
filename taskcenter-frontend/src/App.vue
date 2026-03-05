<template>
  <el-container class="app-container">
    <el-header class="app-header">
      <div class="header-content">
        <h1>AI研发团队</h1>
        <div class="user-info">
          <el-dropdown @command="handleUserSwitch" @visible-change="ensureUsersLoaded">
            <span class="user-name">
              <el-icon><User /></el-icon>
              {{ currentUser?.username || '未登录' }}
              <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-for="user in allUsers" :key="user.userId"
                  :command="user.userId">
                  {{ user.username }} ({{ getRoleName(user.role) }})
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>
    <el-container>
      <el-aside width="200px" class="app-aside">
        <el-menu :default-active="currentRoute" router class="side-menu">
          <el-menu-item index="/tasks">
            <el-icon><List /></el-icon>
            <span>任务大厅</span>
          </el-menu-item>
          <el-menu-item index="/users">
            <el-icon><User /></el-icon>
            <span>组织结构</span>
          </el-menu-item>
        </el-menu>
      </el-aside>
      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const currentRoute = computed(() => route.path)
const currentUser = computed(() => userStore.currentUser)
const allUsers = computed(() => userStore.allUsers)

const getRoleName = (role) => {
  if (typeof role === 'object' && role?.name) {
    return role.name
  }
  return role || '-'
}

const handleUserSwitch = (userId) => {
  userStore.switchUser(userId)
  router.push('/tasks')
}

// 懒加载：只在第一次需要时才获取用户列表
const ensureUsersLoaded = async () => {
  if (userStore.allUsers.length === 0) {
    await userStore.fetchAllUsers()
  }
}

// 暴露给模板使用
const getAllUsers = () => userStore.allUsers

onMounted(() => {
  // 应用启动时不再自动加载用户列表
  // 改为按需加载
})
</script>

<style scoped>
.app-container {
  height: 100vh;
}

.app-header {
  background-color: #409eff;
  color: white;
  display: flex;
  align-items: center;
}

.header-content {
  width: 100%;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-content h1 {
  margin: 0;
  font-size: 20px;
}

.user-info {
  display: flex;
  align-items: center;
}

.user-name {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 5px;
}

.app-aside {
  background-color: #f5f5f5;
  border-right: 1px solid #e6e6e6;
}

.side-menu {
  border-right: none;
}

.app-main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
