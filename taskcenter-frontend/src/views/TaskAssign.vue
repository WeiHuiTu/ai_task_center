<template>
  <div class="task-assign">
    <el-page-header @back="goBack" content="分配任务" />

    <el-card class="assign-card" v-loading="loading">
      <el-form :model="form" label-width="120px">
        <el-form-item label="任务">
          <el-input :value="task?.title" disabled />
        </el-form-item>

        <el-form-item label="执行模式">
          <el-tag :type="task?.executionMode === 'PARALLEL' ? 'success' : 'warning'">
            {{ task?.executionMode?.description }}
          </el-tag>
        </el-form-item>

        <el-form-item label="选择工人" required>
          <el-select v-model="form.workerId" placeholder="请选择工人" style="width: 100%">
            <el-option
              v-for="worker in workers"
              :key="worker.userId"
              :label="`${worker.username} (${worker.capabilities?.join(', ') || '无技能'})`"
              :value="worker.userId"
            />
          </el-select>
        </el-form-item>

        <el-alert
          v-if="task?.executionMode === 'SERIAL' && hasUncompletedSibling"
          title="注意"
          type="warning"
          description="串行模式下，前序任务必须完成后才能分配下一个任务"
          :closable="false"
          style="margin-bottom: 20px"
        />

        <el-form-item>
          <el-button type="primary" @click="submitAssign" :loading="submitting">
            确认分配
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useTaskStore } from '@/store/modules/task'
import { useUserStore } from '@/store/modules/user'
import { userApi } from '@/api/user'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const taskStore = useTaskStore()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const task = ref(null)
const workers = ref([])

const form = ref({
  taskId: route.params.id,
  workerId: '',
  agentId: userStore.currentUser?.userId,
  agentName: userStore.currentUser?.username
})

const hasUncompletedSibling = computed(() => {
  // TODO: 检查是否有未完成的前序任务
  return false
})

const submitAssign = async () => {
  if (!form.value.workerId) {
    ElMessage.error('请选择工人')
    return
  }

  submitting.value = true
  try {
    await taskStore.assignTask(form.value)
    ElMessage.success('任务分配成功')
    goBack()
  } catch (error) {
    ElMessage.error('任务分配失败: ' + error.message)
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
    // 获取工人列表
    const { data } = await userApi.getByRole('Worker')
    if (data.code === 200) {
      workers.value = data.data
    }
  } catch (error) {
    ElMessage.error('获取信息失败')
    goBack()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.task-assign {
  max-width: 600px;
  margin: 0 auto;
}

.assign-card {
  margin-top: 20px;
}
</style>
