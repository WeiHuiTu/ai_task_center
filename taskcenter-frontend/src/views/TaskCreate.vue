<template>
  <div class="task-create">
    <el-page-header @back="goBack" content="发布任务" />

    <el-card class="create-card">
      <el-form :model="form" label-width="120px">
        <el-form-item label="任务标题" required>
          <el-input v-model="form.title" placeholder="请输入任务标题" />
        </el-form-item>

        <el-form-item label="任务描述">
          <el-input type="textarea" v-model="form.description"
            placeholder="请输入任务描述" :rows="4" />
        </el-form-item>

        <el-form-item label="计划开始时间">
          <el-date-picker
            v-model="form.plannedStartDate"
            type="datetime"
            placeholder="选择开始时间"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="计划结束时间">
          <el-date-picker
            v-model="form.plannedEndDate"
            type="datetime"
            placeholder="选择结束时间"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitCreate" :loading="submitting">
            发布任务
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTaskStore } from '@/store/modules/task'
import { useUserStore } from '@/store/modules/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const taskStore = useTaskStore()
const userStore = useUserStore()

const submitting = ref(false)

const form = ref({
  title: '',
  description: '',
  createdBy: userStore.currentUser?.userId,
  plannedStartDate: null,
  plannedEndDate: null
})

const submitCreate = async () => {
  if (!form.value.title.trim()) {
    ElMessage.error('请输入任务标题')
    return
  }

  submitting.value = true
  try {
    await taskStore.createTask(form.value)
    ElMessage.success('任务创建成功')
    goBack()
  } catch (error) {
    ElMessage.error('任务创建失败: ' + error.message)
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  router.back()
}
</script>

<style scoped>
.task-create {
  max-width: 600px;
  margin: 0 auto;
}

.create-card {
  margin-top: 20px;
}
</style>
