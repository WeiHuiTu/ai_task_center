<template>
  <div class="task-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>任务大厅</span>
          <div class="header-actions">
            <el-button type="primary" @click="showCreateDialog = true">
              <el-icon><Plus /></el-icon> 发布任务
            </el-button>
            <el-button @click="fetchTasks" :loading="loading">
              <el-icon><Refresh /></el-icon> 刷新
            </el-button>
          </div>
        </div>
      </template>

      <el-table
        :data="tasks"
        stripe
        v-loading="loading"
      >
        <el-table-column prop="taskCode" label="任务编号" width="180" />
        <el-table-column prop="title" label="任务标题" min-width="200" />
        <el-table-column prop="executionMode" label="执行模式" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.executionMode" size="small" :type="getExecutionModeType(row.executionMode)">
              {{ getExecutionModeLabel(row.executionMode) }}
            </el-tag>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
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
        <el-table-column prop="totalChildCount" label="子任务" width="100">
          <template #default="{ row }">
            <span v-if="row.totalChildCount > 0">
              {{ row.completedChildCount || 0 }} / {{ row.totalChildCount }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="currentAssignee" label="执行人" width="120">
          <template #default="{ row }">
            {{ row.currentAssignee || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
            <el-button size="small" type="primary" @click="goSplit(row)">
              拆解
            </el-button>
            <el-button size="small" type="success" @click="goAssign(row)">
              分配
            </el-button>
            <el-button size="small" type="warning" @click="goReport(row)">
              上报
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页组件 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="taskStore.pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <!-- 发布任务对话框 -->
    <el-dialog v-model="showCreateDialog" title="发布任务" width="600px" :close-on-click-modal="false">
      <el-form :model="createForm" label-width="120px">
        <el-form-item label="任务标题" required>
          <el-input v-model="createForm.title" placeholder="请输入任务标题" />
        </el-form-item>

        <el-form-item label="任务描述">
          <el-input type="textarea" v-model="createForm.description"
            placeholder="请输入任务描述" :rows="4" />
        </el-form-item>

        <el-form-item label="计划开始时间">
          <el-date-picker
            v-model="createForm.plannedStartDate"
            type="datetime"
            placeholder="选择开始时间"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="计划结束时间">
          <el-date-picker
            v-model="createForm.plannedEndDate"
            type="datetime"
            placeholder="选择结束时间"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="submitCreate" :loading="submitting">
          发布任务
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useTaskStore } from '@/store/modules/task'
import { useUserStore } from '@/store/modules/user'
import { ElMessage } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'

const router = useRouter()
const taskStore = useTaskStore()
const userStore = useUserStore()

const loading = ref(false)
const tasks = computed(() => taskStore.tasks)
const pagination = computed(() => taskStore.pagination)
const showCreateDialog = ref(false)
const submitting = ref(false)

// 分页状态
const currentPage = ref(1)
const pageSize = ref(10)

const createForm = ref({
  title: '',
  description: '',
  plannedStartDate: null,
  plannedEndDate: null
})

const getStatusType = (status) => {
  const statusMap = {
    'DRAFT': 'info',
    'PENDING': 'warning',
    'IN_PROGRESS': 'primary',
    'READY': 'success',
    'COMPLETED': 'success',
    'FAILED': 'danger',
    'CANCELLED': 'info'
  }
  return statusMap[status] || ''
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

const fetchTasks = async () => {
  loading.value = true
  try {
    await taskStore.fetchRootTasks(currentPage.value, pageSize.value)
  } catch (error) {
    console.error('获取任务列表失败:', error)
    ElMessage.error('获取任务列表失败')
  } finally {
    loading.value = false
  }
}

// 处理页码变化
const handlePageChange = (page) => {
  currentPage.value = page
  fetchTasks()
}

// 处理每页大小变化
const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1 // 重置到第一页
  fetchTasks()
}

const viewDetail = (task) => {
  console.log('查看任务详情:', task)
  console.log('任务ID:', task.taskId)
  if (!task.taskId) {
    ElMessage.error('任务ID不存在，无法查看详情')
    return
  }
  router.push(`/tasks/${task.taskId}`)
}

const goSplit = (task) => {
  router.push(`/tasks/${task.taskId}/split`)
}

const goAssign = (task) => {
  router.push(`/tasks/${task.taskId}/assign`)
}

const goReport = (task) => {
  router.push(`/tasks/${task.taskId}/report`)
}

const submitCreate = async () => {
  if (!createForm.value.title.trim()) {
    ElMessage.error('请输入任务标题')
    return
  }

  submitting.value = true
  try {
    await taskStore.createTask({
      ...createForm.value,
      createdBy: userStore.currentUser?.userId
    })
    ElMessage.success('任务发布成功')
    showCreateDialog.value = false
    // 重置表单
    createForm.value = {
      title: '',
      description: '',
      plannedStartDate: null,
      plannedEndDate: null
    }
    // 刷新任务列表
    fetchTasks()
  } catch (error) {
    ElMessage.error('任务发布失败: ' + error.message)
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  fetchTasks()
})
</script>

<style scoped>
.task-list {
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

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* 表格单元格文本溢出省略 */
:deep(.el-table .cell) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.el-table__cell) {
  overflow: hidden;
}
</style>
