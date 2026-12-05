import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'AdminLogin',
    component: () => import('@/views/login/index.vue'),
    meta: { public: true, title: '管理员登录' },
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/dashboard.vue'),
        meta: { title: '工作台' },
      },
      {
        path: 'audit',
        name: 'AdminAudit',
        component: () => import('@/views/audit.vue'),
        meta: { title: '物品审核' },
      },
      {
        path: 'records',
        name: 'AdminRecords',
        component: () => import('@/views/records.vue'),
        meta: { title: '借用记录' },
      },
      {
        path: 'statistics',
        name: 'AdminStatistics',
        component: () => import('@/views/statistics.vue'),
        meta: { title: '统计看板' },
      },
      {
        path: 'items',
        name: 'AdminItems',
        component: () => import('@/views/items.vue'),
        meta: { title: '所有物品' },
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: () => import('@/views/users.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'logs',
        name: 'AdminLogs',
        component: () => import('@/views/logs.vue'),
        meta: { title: '操作日志' },
      },
      {
        path: 'categories',
        name: 'AdminCategories',
        component: () => import('@/views/categories.vue'),
        meta: { title: '分类管理' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard',
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  document.title = to.meta.title ? `${to.meta.title} · GoodsLoop Admin` : 'GoodsLoop Admin'
  const userStore = useUserStore()

  if (to.meta.public) {
    if (userStore.token && to.path === '/login') {
      return { path: '/dashboard' }
    }
    return true
  }

  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!userStore.profile) {
    try {
      await userStore.fetchMe()
    } catch {
      // 登录态已失效，无需再向服务端发起注销请求
      await userStore.logout(false)
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (userStore.profile?.role !== 'ADMIN') {
    ElMessage.error('该账号无管理端权限')
    await userStore.logout(false)
    return { path: '/login' }
  }

  return true
})

export default router
