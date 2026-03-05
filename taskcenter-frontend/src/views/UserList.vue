<template>
  <div class="user-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>组织结构</span>
          <div class="header-actions">
            <el-button type="primary" @click="fetchData" :loading="loading">
              <el-icon><Refresh /></el-icon> 刷新
            </el-button>
          </div>
        </div>
      </template>

      <!-- 组织架构图 -->
      <div v-loading="loading">
        <OrganizationChart :chart-data="chartData" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import OrganizationChart from '@/components/OrganizationChartG6.vue'

const loading = ref(false)
const chartData = ref({
  nodes: [],
  links: []
})

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await userApi.getOrganizationChart()
    if (data.code === 200) {
      chartData.value = data.data
    }
  } catch (error) {
    console.error('获取组织架构数据失败:', error)
    ElMessage.error('获取组织架构数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.user-list {
  max-width: 1400px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}
</style>
