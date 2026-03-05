<template>
  <div class="task-detail-page">
    <el-page-header @back="goBack" :content="`任务详情 - ${rootTask?.title}`" />

    <div class="content-container">
      <!-- 左侧：任务详情面板 -->
      <div class="left-panel">
        <el-card class="detail-card" v-loading="loading">
          <template #header>
            <div class="card-header">
              <span>{{ selectedTask ? '子任务详情' : '根任务详情' }}</span>
              <el-button
                v-if="selectedTask"
                size="small"
                @click="backToRoot"
              >
                返回根任务
              </el-button>
            </div>
          </template>

          <el-descriptions :column="1" border v-if="displayTask">
            <el-descriptions-item label="任务编号">{{ displayTask.taskCode }}</el-descriptions-item>
            <el-descriptions-item label="任务标题">{{ displayTask.title }}</el-descriptions-item>
            <el-descriptions-item label="与父任务关系">{{ displayTask.relationship || '-' }}</el-descriptions-item>
            <el-descriptions-item label="任务描述" :span="1">{{ displayTask.description || '-' }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="getStatusType(displayTask.status)">
                {{ displayTask.status?.description || displayTask.status }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="执行模式">
              {{ displayTask.executionMode?.description || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="进度">
              <el-progress :percentage="displayTask.progressPercentage || 0" />
            </el-descriptions-item>
            <el-descriptions-item label="子任务完成情况">
              {{ displayTask.completedChildCount || 0 }} / {{ displayTask.totalChildCount || 0 }}
            </el-descriptions-item>
            <el-descriptions-item label="当前执行人">{{ displayTask.currentAssignee || '-' }}</el-descriptions-item>
            <el-descriptions-item label="创建人">{{ displayTask.createdBy || '-' }}</el-descriptions-item>
            <el-descriptions-item label="计划开始时间">
              {{ formatDate(displayTask.plannedStartDate) }}
            </el-descriptions-item>
            <el-descriptions-item label="计划结束时间">
              {{ formatDate(displayTask.plannedEndDate) }}
            </el-descriptions-item>
          </el-descriptions>

          <div class="action-buttons">
            <el-button @click="goSplit(displayTask)" type="primary" v-if="canSplitTask(displayTask)">
              拆解任务
            </el-button>
            <el-button @click="goAssign(displayTask)" type="success">
              分配任务
            </el-button>
            <el-button @click="goReport(displayTask)" type="warning">
              上报进度
            </el-button>
          </div>
        </el-card>
      </div>

      <!-- 右侧：任务树图 -->
      <div class="right-panel">
        <el-card class="chart-card" v-loading="treeLoading">
          <template #header>
            <div class="card-header">
              <span>任务树结构图</span>
              <el-button size="small" @click="loadTaskTree" :loading="treeLoading">
                <el-icon><Refresh /></el-icon> 刷新
              </el-button>
            </div>
          </template>
          <TaskTreeChart
            :graph-data="treeData"
            @node-click="handleNodeClick"
          />
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useTaskStore } from '@/store/modules/task'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import TaskTreeChart from '@/components/TaskTreeChartG6.vue'

const route = useRoute()
const router = useRouter()
const taskStore = useTaskStore()

const loading = ref(false)
const treeLoading = ref(false)
const rootTask = computed(() => taskStore.currentTask)
const treeData = ref(null)
const selectedTask = ref(null)

// 当前显示的任务（根任务或选中的子任务）
const displayTask = computed(() => {
  return selectedTask.value || rootTask.value
})

// 判断任务是否可以拆解（只要未完成就可以拆解）
const canSplitTask = (task) => {
  if (!task) return false
  const status = task.status?.name || task.status
  // COMPLETED、CANCELLED、FAILED状态不能拆解
  return !['COMPLETED', 'CANCELLED', 'FAILED'].includes(status)
}

const getStatusType = (status) => {
  if (!status) return 'info'
  const statusName = status?.name || status
  const statusMap = {
    'DRAFT': 'info',
    'READY': 'success',
    'IN_PROGRESS': 'primary',
    'COMPLETED': 'success',
    'FAILED': 'danger',
    'CANCELLED': 'info'
  }
  return statusMap[statusName] || 'info'
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const fetchDetail = async () => {
  loading.value = true
  try {
    console.log('获取任务详情, ID:', route.params.id)
    await taskStore.fetchTaskDetail(route.params.id)
    selectedTask.value = null
    // 加载任务树
    await loadTaskTree()
  } catch (error) {
    console.error('获取任务详情失败:', error)
    ElMessage.error('获取任务详情失败')
  } finally {
    loading.value = false
  }
}

const loadTaskTree = async () => {
  treeLoading.value = true
  try {
    const graphData = await taskStore.fetchTaskTree(route.params.id)
    console.log('API返回的任务图数据:', graphData)

    if (graphData && graphData.nodes && graphData.links) {
      // 直接使用图数据格式，不需要转换
      treeData.value = graphData
      console.log('任务图数据:', treeData.value)
    } else {
      treeData.value = null
    }
  } catch (error) {
    console.error('获取任务图失败:', error)
    ElMessage.error('获取任务图失败')
  } finally {
    treeLoading.value = false
  }
}

const handleNodeClick = (nodeData) => {
  console.log('节点点击事件 - 接收数据:', nodeData)

  // nodeData 现在直接包含完整的后端节点数据
  if (nodeData) {
    // 从 links 中查找该任务与父任务的关系
    const relationship = getTaskRelationship(nodeData.taskId)

    // 添加 relationship 到节点数据
    selectedTask.value = {
      ...nodeData,
      relationship: relationship
    }
    console.log('已选择任务:', nodeData.title, '关系:', relationship)
  }
}

// 从图数据中获取任务与父任务的关系
const getTaskRelationship = (taskId) => {
  if (!treeData.value?.links) return null

  const link = treeData.value.links.find(l => l.target === taskId)
  return link?.relationship || null
}

const backToRoot = () => {
  selectedTask.value = null
}

const goBack = () => {
  router.back()
}

const goSplit = (task) => {
  const taskId = task?.taskId || task?.taskCode
  if (!taskId) {
    ElMessage.error('任务ID不存在')
    return
  }
  router.push(`/tasks/${taskId}/split`)
}

const goAssign = (task) => {
  const taskId = task?.taskId || task?.taskCode
  if (!taskId) {
    ElMessage.error('任务ID不存在')
    return
  }
  router.push(`/tasks/${taskId}/assign`)
}

const goReport = (task) => {
  const taskId = task?.taskId || task?.taskCode
  if (!taskId) {
    ElMessage.error('任务ID不存在')
    return
  }
  router.push(`/tasks/${taskId}/report`)
}

onMounted(() => {
  fetchDetail()
})

// 监听路由参数变化
watch(() => route.params.id, (newId, oldId) => {
  if (newId && newId !== oldId) {
    console.log('路由参数变化，重新加载数据:', oldId, '->', newId)
    fetchDetail()
  }
})
</script>

<style scoped>
.task-detail-page {
  width: 100%;
  height: calc(100vh - 120px);
  padding: 20px;
}

.content-container {
  display: flex;
  gap: 20px;
  height: 100%;
}

.left-panel {
  flex: 0 0 400px;
  display: flex;
  flex-direction: column;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.detail-card,
.chart-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.detail-card :deep(.el-card__body),
.chart-card :deep(.el-card__body) {
  flex: 1;
  overflow-y: auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.action-buttons {
  margin-top: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.action-buttons .el-button {
  width: 100%;
}
</style>
