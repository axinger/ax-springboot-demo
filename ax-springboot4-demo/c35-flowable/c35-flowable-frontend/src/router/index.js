import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'

const routes = [
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '工作台', icon: 'HomeFilled' },
      },
    ],
  },
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: 'process/design',
        name: 'ProcessDesign',
        component: () => import('@/views/ProcessDesign.vue'),
        meta: { title: '流程设计', icon: 'Edit' },
      },
      {
        path: 'process/list',
        name: 'ProcessList',
        component: () => import('@/views/ProcessList.vue'),
        meta: { title: '流程定义', icon: 'Document' },
      },
      {
        path: 'process/start',
        name: 'StartProcess',
        component: () => import('@/views/StartProcess.vue'),
        meta: { title: '发起流程', icon: 'Plus' },
      },
      {
        path: 'process/my',
        name: 'MyProcess',
        component: () => import('@/views/MyProcess.vue'),
        meta: { title: '我的流程', icon: 'List' },
      },
    ],
  },
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: 'task/todo',
        name: 'TodoTask',
        component: () => import('@/views/TodoTask.vue'),
        meta: { title: '待办任务', icon: 'Bell' },
      },
      {
        path: 'task/done',
        name: 'DoneTask',
        component: () => import('@/views/DoneTask.vue'),
        meta: { title: '已办任务', icon: 'CircleCheck' },
      },
    ],
  },
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: 'task/detail/:taskId',
        name: 'TaskDetail',
        component: () => import('@/views/TaskDetail.vue'),
        meta: { title: '任务详情', icon: 'View', hidden: true },
      },
      {
        path: 'process/detail/:processInstanceId',
        name: 'ProcessDetail',
        component: () => import('@/views/ProcessDetail.vue'),
        meta: { title: '流程详情', icon: 'View', hidden: true },
      },
    ],
  },
  {
    path: '/',
    component: Layout,
    children: [
      {
        path: 'monitor',
        name: 'Monitor',
        component: () => import('@/views/Monitor.vue'),
        meta: { title: '流程监控', icon: 'Monitor' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
