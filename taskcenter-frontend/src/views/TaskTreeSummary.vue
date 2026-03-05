<template>
  <div class="task-tree-summary">
    <el-page-header @back="goBack" content="任务树概要" />

    <el-card class="summary-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>任务树概要</span>
          <el-button size="small" @click="loadSummary" :loading="loading">
            <el-icon><Refresh /></el-icon> 刷新
          </el-button>
        </div>
      </template>

      <!-- 整体统计 -->
      <div class="overall-stats" v-if="summary">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-statistic title="总任务数" :value="summary.totalTasks">
              <template #suffix>个</template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic title="整体进度" :value="summary.overallProgress">
              <template #suffix>%</template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic title="完成状态">
              <template #default>
                <el-tag :type="summary.allCompleted ? 'success' : 'warning'" size="large">
                  {{ summary.allCompleted ? '全部完成' : '进行中' }}
                </el-tag>
              </template>
            </el-statistic>
          </el-col>
          <el-col :span="6">
            <el-statistic title="根任务状态">
              <template #default>
                <el-tag :type="getStatusType(summary.rootTask?.status)" size="large">
                  {{ summary.rootTask?.status?.description || summary.rootTask?.status }}
                </el-tag>
              </template>
            </el-statistic>
          </el-col>
        </el-row>
      </div>

      <!-- 状态统计 -->
      <div class="status-stats" v-if="summary && summary.statusStats">
        <h3>状态分布</h3>
        <el-row :gutter="20">
          <el-col :span="4" v-for="(count, status) in summary.statusStats" :key="status">
            <el-card shadow="hover" class="stat-card">
              <el-statistic :title="getStatusLabel(status)" :value="count">
                <template #suffix>个</template>
              </el-statistic>
            </el-card>
          </el-col>
        </el-row>
      </div>

      <!-- 任务树结构 -->
      <div class="tree-structure" v-if="summary && summary.rootTask">
        <h3>任务树结构</h3>
        <el-table
          :data="[summary.rootTask]"
          row-key="id"
          :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
          :expand-row-keys="expandedKeys"
          stripe
          default-expand-all
        >
          <el-table-column prop="taskCode" label="任务编号" width="150" />
          <el-table-column prop="title" label="任务标题" min-width="200" />
          <el-table-column prop="status" label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="getStatusType(row.status)" size="small">
                {{ row.status?.description || row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="progressPercentage" label="进度" width="150">
            <template #default="{ row }">
              <el-progress :percentage="row.progressPercentage || 0" :stroke-width="8" />
            </template>
          </el-table-column>
          <el-table-column prop="currentAssignee" label="执行人" width="120">
            <template #default="{ row }">
              {{ row.currentAssignee || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="executionMode" label="执行模式" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.executionMode" size="small" :type="getExecutionModeType(row.executionMode)">
                {{ getExecutionModeLabel(row.executionMode) }}
              </el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="子任务" width="100">
            <template #default="{ row }">
              {{ row.completedChildCount || 0 }} / {{ row.totalChildCount || 0 }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { taskApi } from '@/api/task'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const summary = ref(null)
const expandedKeys = ref([])

const getStatusType = (status) => {
  if (typeof status === 'object' && status?.name) {
    status = status.name
  }
  const statusMap = {
    'DRAFT': 'info',
    'READY': 'warning',
    'PENDING': 'warning',
    'IN_PROGRESS': 'primary',
    'COMPLETED': 'success',
    'FAILED': 'danger',
    'CANCELLED': 'info'
  }
  return statusMap[status] || ''
}

const getStatusLabel = (status) => {
  if (typeof status === 'object' && status?.description) {
    return status.description
  }
  const statusMap = {
    'DRAFT': '草稿',
    'READY': '就绪',
    'PENDING': '待处理',
    'IN_PROGRESS': '进行中',
    'COMPLETED': '已完成',
    'FAILED': '失败',
    'CANCELLED': '已取消'
  }
  return statusMap[status] || status
}

const getLevelType = (level) => {
  const levelMap = {
    1: 'danger',
    2: 'warning',
    3: 'info'
  }
  return levelMap[level] || ''
}

const getExecutionModeLabel = (mode) => {
  if (typeof mode === 'object' && mode?.description) {
    return mode.description
  }
  const modeMap = {
    'PARALLEL': '并行',
    'SERIAL': '串行'
  }
  return modeMap[mode] || mode || '-'
}

const getExecutionModeType = (mode) => {
  if (typeof mode === 'object') {
    mode = mode?.name || mode
  }
  const modeMap = {
    'PARALLEL': 'primary',
    'SERIAL': 'warning'
  }
  return modeMap[mode] || ''
}

const getProgressColor = (rate) => {
  if (rate >= 1) return '#67c23a'
  if (rate >= 0.5) return '#409eff'
  if (rate >= 0.3) return '#e6a23c'
  return '#f56c6c'
}

const loadSummary = async () => {
  loading.value = true
  try {
    const response = await taskApi.getTreeSummary(route.params.id)
    summary.value = response.data.data

    // 默认展开根节点
    if (summary.value.rootTask) {
      expandedKeys.value = [summary.value.rootTask.taskId]
    }
  } catch (error) {
    console.error('获取任务树概要失败:', error)
    ElMessage.error('获取任务树概要失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  loadSummary()
})
</script>

<style scoped>
.task-tree-summary {
  max-width: 1400px;
  margin: 0 auto;
}

.summary-card {
  margin-top: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.overall-stats {
  margin-bottom: 30px;
}

.status-stats,
.tree-structure {
  margin-top: 30px;
}

.status-stats h3,
.tree-structure h3 {
  margin-bottom: 15px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
}

.stat-card {
  text-align: center;
}

:deep(.el-statistic__head) {
  margin-bottom: 10px;
}

:deep(.el-table .cell) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
