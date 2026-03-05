<template>
  <div class="task-split">
    <el-page-header @back="goBack" content="拆解任务" />

    <el-alert
      title="选择拆解模式"
      type="warning"
      :closable="false"
      style="margin-bottom: 15px"
    >
      <template #default>
        <p>• <strong>添加兄弟任务</strong>：为当前任务添加同级任务（在同一层级）</p>
        <p>• <strong>拆分子任务</strong>：递归拆解，支持多层嵌套子任务</p>
      </template>
    </el-alert>

    <el-card class="split-card" v-loading="loading">
      <el-form :model="form" label-width="120px">
        <el-form-item label="父任务">
          <el-input :value="parentTask?.title" disabled />
        </el-form-item>

        <el-form-item label="拆解模式">
          <el-radio-group v-model="splitMode" :disabled="isRootTask">
            <el-radio label="sibling" :disabled="isRootTask">添加兄弟任务</el-radio>
            <el-radio label="hierarchical">拆分子任务</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 根任务提示 -->
        <el-alert
          v-if="isRootTask"
          title="根任务限制"
          type="warning"
          :closable="false"
          style="margin-bottom: 15px"
        >
          <template #default>
            <p>当前任务为根任务（顶级任务），只能创建子任务，不能创建兄弟任务。</p>
          </template>
        </el-alert>

        <!-- 兄弟任务模式 -->
        <div v-if="splitMode === 'sibling' && !isRootTask">
          <el-alert
            title="添加兄弟任务说明"
            type="info"
            :closable="false"
            style="margin-bottom: 15px"
          >
            <template #default>
              <div v-if="parentTask">
                <p>当前任务已有 <strong>{{ parentTask.totalChildCount || 0 }}</strong> 个兄弟任务</p>
                <p v-if="parentTask.totalChildCount > 0">
                  本次将添加第 <strong>{{ parentTask.totalChildCount + 1 }}</strong> 个兄弟任务
                </p>
                <p v-else>将创建第一批兄弟任务</p>
              </div>
            </template>
          </el-alert>
        </div>

        <!-- 层级任务模式 -->
        <div v-if="splitMode === 'hierarchical'">
          <el-alert
            title="拆分子任务说明"
            type="success"
            :closable="false"
            style="margin-bottom: 15px"
          >
            <template #default>
              <p>递归拆解任务，可以创建多层嵌套的子任务</p>
              <p>每个子任务可以继续向下拆解（最多3层）</p>
              <p v-if="parentTask?.level >= 3">
                <el-tag type="danger">当前已达到最大层级（3层），无法继续拆分子任务</el-tag>
              </p>
            </template>
          </el-alert>
        </div>

        <el-divider>{{ splitMode === 'sibling' ? '兄弟任务' : '子任务' }}列表</el-divider>

        <div v-for="(subTask, index) in form.subTasks" :key="index" class="subtask-item">
          <el-card>
            <template #header>
              <span>{{ splitMode === 'sibling' ? '兄弟任务' : '子任务' }} {{ index + 1 }}</span>
              <el-button type="danger" size="small" text @click="removeSubTask(index)">
                删除
              </el-button>
            </template>
            <el-form-item :label="`${splitMode === 'sibling' ? '兄弟任务' : '子任务'}${index + 1}标题`">
              <el-input v-model="subTask.title" placeholder="请输入任务标题" />
            </el-form-item>
            <el-form-item label="关系">
              <el-input v-model="subTask.relationship"
                placeholder="例如：UI设计、后端API、前端开发等" />
            </el-form-item>
            <el-form-item :label="任务描述">
              <el-input type="textarea" v-model="subTask.description"
                placeholder="请输入任务描述" :rows="2" />
            </el-form-item>
          </el-card>
        </div>

        <el-button type="primary" @click="addSubTask" class="add-btn">
          <el-icon><Plus /></el-icon> 添加{{ splitMode === 'sibling' ? '兄弟任务' : '子任务' }}
        </el-button>

        <el-divider />

        <el-form-item v-if="splitMode === 'sibling'">
          <label>执行模式</label>
          <el-radio-group v-model="form.executionMode" style="margin-top: 10px">
            <el-radio label="PARALLEL">并行（同时执行）</el-radio>
            <el-radio label="SERIAL">串行（按顺序执行）</el-radio>
          </el-radio-group>
          <div style="margin-top: 5px; color: #909399; font-size: 12px;">
            {{ parentTask?.totalChildCount > 0 ? '保留原有执行模式' : '首次选择执行模式' }}
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitSplit" :loading="submitting">
            {{ splitMode === 'sibling' ? '添加兄弟任务' : '确认拆解' }}
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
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
const parentTask = ref(null)

const splitMode = ref('sibling') // 拆解模式：sibling-兄弟任务, hierarchical-子任务

// 判断是否为根任务
const isRootTask = computed(() => {
  return parentTask.value?.parentId === null || parentTask.value?.parentId === undefined
})

// 监听父任务加载，如果是根任务则自动切换到子任务模式
watch(() => parentTask.value, (newTask) => {
  if (newTask && isRootTask.value && splitMode.value === 'sibling') {
    splitMode.value = 'hierarchical'
    ElMessage.info('根任务只能创建子任务')
  }
}, { immediate: true })

const form = ref({
  parentTaskId: route.params.id,
  executionMode: 'PARALLEL',
  operatorId: userStore.currentUser?.userId,
  operatorName: userStore.currentUser?.username,
  subTasks: [
    { title: '', relationship: '子任务', description: '' }
  ]
})

const addSubTask = () => {
  const relationship = splitMode.value === 'sibling' ? '兄弟任务' : '子任务'
  form.value.subTasks.push({ title: '', relationship, description: '' })
}

const removeSubTask = (index) => {
  if (form.value.subTasks.length > 1) {
    form.value.subTasks.splice(index, 1)
  } else {
    ElMessage.warning('至少保留一个子任务')
  }
}

const submitSplit = async () => {
  // 验证表单
  const valid = form.value.subTasks.every(st => st.title.trim())
  if (!valid) {
    ElMessage.error('请填写所有子任务标题')
    return
  }

  // 层级任务模式：检查是否超过最大层级
  if (splitMode.value === 'hierarchical' && parentTask.value) {
    const currentLevel = parentTask.value.level || 1
    if (currentLevel >= 3) {
      ElMessage.error('当前任务已达到最大层级（3层），无法继续拆分子任务')
      return
    }
  }

  submitting.value = true
  try {
    // 更新子任务的关系描述
    const relationship = splitMode.value === 'sibling' ? '兄弟任务' : '子任务'
    const updatedSubTasks = form.value.subTasks.map(st => ({
      ...st,
      relationship: st.relationship || relationship
    }))

    // 构建提交数据
    const submitData = {
      ...form.value,
      subTasks: updatedSubTasks,
      splitMode: splitMode.value // 传递拆解模式给后端
    }

    await taskStore.splitTask(submitData)

    const modeText = splitMode.value === 'sibling' ? '兄弟任务' : '子任务'
    ElMessage.success(`${modeText}添加成功`)
    goBack()
  } catch (error) {
    ElMessage.error('任务拆解失败: ' + error.message)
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
    parentTask.value = await taskStore.fetchTaskDetail(route.params.id)

    // 根据拆解模式初始化子任务的默认关系
    const defaultRelationship = splitMode.value === 'sibling' ? '兄弟任务' : '子任务'
    if (form.value.subTasks.length > 0) {
      form.value.subTasks[0].relationship = defaultRelationship
    }
  } catch (error) {
    ElMessage.error('获取任务信息失败')
    goBack()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.task-split {
  max-width: 800px;
  margin: 0 auto;
}

.split-card {
  margin-top: 20px;
}

.subtask-item {
  margin-bottom: 15px;
}

.add-btn {
  width: 100%;
  margin-bottom: 20px;
}
</style>
