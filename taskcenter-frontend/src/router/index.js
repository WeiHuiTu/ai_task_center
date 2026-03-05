import { createRouter, createWebHistory } from 'vue-router'
import TaskList from '@/views/TaskList.vue'
import TaskDetail from '@/views/TaskDetail.vue'
import TaskSplit from '@/views/TaskSplit.vue'
import TaskAssign from '@/views/TaskAssign.vue'
import ProgressReport from '@/views/ProgressReport.vue'
import TaskCreate from '@/views/TaskCreate.vue'
import UserList from '@/views/UserList.vue'
import TaskTreeSummary from '@/views/TaskTreeSummary.vue'

const routes = [
  {
    path: '/',
    redirect: '/tasks'
  },
  {
    path: '/tasks',
    name: 'TaskList',
    component: TaskList
  },
  {
    path: '/tasks/create',
    name: 'TaskCreate',
    component: TaskCreate
  },
  {
    path: '/tasks/:id',
    name: 'TaskDetail',
    component: TaskDetail
  },
  {
    path: '/tasks/:id/split',
    name: 'TaskSplit',
    component: TaskSplit
  },
  {
    path: '/tasks/:id/assign',
    name: 'TaskAssign',
    component: TaskAssign
  },
  {
    path: '/tasks/:id/report',
    name: 'ProgressReport',
    component: ProgressReport
  },
  {
    path: '/tasks/:id/tree-summary',
    name: 'TaskTreeSummary',
    component: TaskTreeSummary
  },
  {
    path: '/users',
    name: 'UserList',
    component: UserList
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
