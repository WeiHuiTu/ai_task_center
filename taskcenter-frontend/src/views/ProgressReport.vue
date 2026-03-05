<template>
  <div class="progress-report">
    <el-page-header @back="goBack" content="上报进度" />

    <el-card class="report-card" v-loading="loading">
      <el-form :model="form" label-width="120px">
        <el-form-item label="任务">
          <el-input :value="task?.title" disabled />
        </el-form-item>

        <el-form-item label="当前进度">
          <el-progress :percentage="task?.progressPercentage || 0" />
        </el-form-item>

        <el-form-item label="新进度" required>
          <el-slider v-model="form.progressPercentage" :marks="progressMarks" :step="5" />
          <div class="progress-value">{{ form.progressPercentage }}%</div>
        </el-form-item>

        <el-form-item label="任务状态" required>
          <el-radio-group v-model="form.status">
            <el-radio label="IN_PROGRESS">进行中</el-radio>
            <el-radio label="COMPLETED" v-if="form.progressPercentage === 100">已完成</el-radio>
            <el-radio label="FAILED">已失败</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="工作描述">
          <el-input type="textarea" v-model="form.workDescription"
            placeholder="描述当前完成的工作内容" :rows="4" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitReport" :loading="submitting">
            提交报告
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 历史记录 -->
    <el-card class="history-card">
      <template #header>
        <span>进度历史记录</span>
      </template>
      <el-timeline>
        <el-timeline-item
          v-for="(record, index) in progressHistory"
          :key="index"
          :timestamp="formatDate(record.recordedAt)"
        >
          <div>
            <strong>{{ record.reporterName }}</strong>
            <el-tag size="small" style="margin-left: 10px">
              {{ record.progressPercentage }}%
            </el-tag>
          </div>
          <div>{{ record.workDescription || '-' }}</div>
          <div>
            <el-tag size="small" :type="getStatusType(record.status)">
              {{ record.status?.description }}
            </el-tag>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useTaskStore } from '@/store/modules/task'
import { useUserStore } from '@/store/modules/user'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const taskStore = useTaskStore()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const task = ref(null)
const progressHistory = ref([])

const progressMarks = {
  0: '0%',
  25: '25%',
  50: '50%',
  75: '75%',
  100: '100%'
}

const form = ref({
  taskId: route.params.id,
  reporterId: userStore.currentUser?.userId,
  progressPercentage: 0,
  workDescription: '',
  status: 'IN_PROGRESS'
})

const getStatusType = (status) => {
  const statusMap = {
    'IN_PROGRESS': 'primary',
    'COMPLETED': 'success',
    'FAILED': 'danger'
  }
  return statusMap[status] || ''
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

const submitReport = async () => {
  submitting.value = true
  try {
    await taskStore.reportProgress(form.value)
    ElMessage.success('进度上报成功')
    goBack()
  } catch (error) {
    ElMessage.error('进度上报失败: ' + error.message)
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  router.back()
}

onMounted(async () => {
  loading.value = true
  try {
    task.value = await taskStore.fetchTaskDetail(route.params.id)
    form.value.progressPercentage = task.value.progressPercentage || 0
    form.value.status = task.value.status
    progressHistory.value = task.value.progressHistory || []
  } catch (error) {
    ElMessage.error('获取任务信息失败')
    goBack()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.progress-report {
  max-width: 800px;
  margin: 0 auto;
}

.report-card {
  margin-top: 20px;
}

.progress-value {
  text-align: center;
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  margin-top: 10px;
}

.history-card {
  margin-top: 20px;
}
</style>
