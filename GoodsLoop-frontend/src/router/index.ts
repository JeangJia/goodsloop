import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/items',
    children: [
      {
        path: 'items',
        name: 'Items',
        component: () => import('@/views/items/index.vue'),
        meta: { title: '物品广场' },
      },
      {
        path: 'items/:id',
        name: 'ItemDetail',
        component: () => import('@/views/items/detail.vue'),
        meta: { title: '物品详情' },
      },
      {
        path: 'mine',
        name: 'Mine',
        component: () => import('@/views/mine/index.vue'),
        meta: { title: '我的共享' },
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人信息' },
      },
      {
        path: 'favorites',
        name: 'Favorites',
        component: () => import('@/views/favorites/index.vue'),
        meta: { title: '我的收藏' },
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/notifications/index.vue'),
        meta: { title: '消息通知' },
      },
      {
        path: 'user/:id',
        name: 'UserProfile',
        component: () => import('@/views/user/index.vue'),
        meta: { title: '用户主页' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/items',
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  document.title = to.meta.title ? `${to.meta.title} · GoodsLoop` : 'GoodsLoop 校园共享'
  const userStore = useUserStore()

  if (to.meta.public) {
    if (userStore.token && to.path === '/login') {
      return { path: '/items' }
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

  const roles = to.meta.roles
  if (roles && roles.length > 0 && !roles.includes(userStore.profile!.role)) {
    ElMessage.warning('无权限访问该页面')
    return { path: '/items' }
  }

  return true
})

export default router
