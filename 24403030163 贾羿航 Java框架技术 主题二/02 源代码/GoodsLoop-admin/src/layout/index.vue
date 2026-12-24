<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  Box,
  Checked,
  DataLine,
  Document,
  Grid,
  Connection,
  Management,
  Menu,
  Monitor,
  Odometer,
  SwitchButton,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { confirmAction } from '@/utils/dialog'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const drawerVisible = ref(false)
const isMobile = ref(window.innerWidth <= 1024)
let mobileQuery: MediaQueryList | null = null

function syncMobile(event?: MediaQueryListEvent) {
  isMobile.value = event ? event.matches : Boolean(mobileQuery?.matches)
}

onMounted(() => {
  mobileQuery = window.matchMedia('(max-width: 1024px)')
  syncMobile()
  mobileQuery.addEventListener('change', syncMobile)
})

onBeforeUnmount(() => {
  mobileQuery?.removeEventListener('change', syncMobile)
})

const allMenuItems = [
  { path: '/dashboard', label: '工作台', icon: Odometer, hint: '待办消息与快捷入口' },
  { path: '/audit', label: '物品审核', icon: Checked, hint: '审核学生提交的闲置' },
  { path: '/records', label: '借用记录', icon: Tickets, hint: '借用与异常流水' },
  { path: '/handover', label: '交接工作台', icon: Connection, hint: '交接员与交接记录' },
  { path: '/statistics', label: '统计看板', icon: DataLine, hint: '流转数据洞察' },
  { path: '/items', label: '所有物品', icon: Box, hint: '全平台物品管理' },
  { path: '/categories', label: '分类管理', icon: Grid, hint: '物品分类维护' },
  { path: '/users', label: '用户管理', icon: User, hint: '账号与状态' },
  { path: '/logs', label: '操作日志', icon: Document, hint: '管理员操作追溯' },
]

const HANDOVER_PATHS = ['/audit', '/handover', '/statistics']
const menuItems = computed(() =>
  userStore.isHandover ? allMenuItems.filter((item) => HANDOVER_PATHS.includes(item.path)) : allMenuItems,
)

const currentTitle = computed(() => (route.meta.title as string) || '管理控制台')
const initial = computed(() => userStore.displayName.slice(0, 1).toUpperCase())

function go(path: string) {
  drawerVisible.value = false
  router.push(path)
}

async function handleCommand(command: string) {
  if (command === 'logout') {
    const confirmed = await confirmAction('确定退出管理端吗？', '退出登录', {
      confirmButtonText: '退出',
    })
    if (!confirmed) {
      return
    }
    await userStore.logout()
    router.push('/login')
    return
  }
  if (command === 'user') {
    window.open('http://localhost:5173', '_blank')
  }
}
</script>

<template>
  <div class="admin-shell">
    <el-splitter class="admin-splitter" layout="horizontal">
      <el-splitter-panel v-if="!isMobile" size="236px" min="200px" max="360px">
        <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">
          <el-icon :size="20"><Management /></el-icon>
        </span>
        <span class="brand-copy">
          <strong>GoodsLoop</strong>
          <small>{{ userStore.isHandover ? 'HANDOVER CONSOLE' : 'ADMIN CONSOLE' }}</small>
        </span>
      </div>

      <nav class="menu">
        <span class="menu-label">工作台</span>
        <button
          v-for="item in menuItems"
          :key="item.path"
          type="button"
          class="menu-item"
          :class="{ active: route.path === item.path }"
          @click="go(item.path)"
        >
          <el-icon :size="17"><component :is="item.icon" /></el-icon>
          <span class="menu-text">
            <strong>{{ item.label }}</strong>
            <small>{{ item.hint }}</small>
          </span>
        </button>
      </nav>

      <div class="sidebar-foot">
        <a class="user-link" href="http://localhost:5173" target="_blank" rel="noopener">
          <el-icon><Monitor /></el-icon>
          前往用户端
        </a>
        <span class="version">v1.0 · 校园闲置循环</span>
      </div>
        </aside>
      </el-splitter-panel>

      <el-splitter-panel>
        <div class="main">
      <header class="topbar">
        <button class="mobile-menu" type="button" @click="drawerVisible = true">
          <el-icon :size="20"><Menu /></el-icon>
        </button>
        <div class="crumb">
          <span>{{ userStore.isHandover ? '交接工作台' : '管理控制台' }}</span>
          <i>/</i>
          <strong>{{ currentTitle }}</strong>
        </div>

        <div class="top-actions">
          <el-tag :type="userStore.isHandover ? 'primary' : 'success'" effect="light" round>
            {{ userStore.isHandover ? '交接员在线' : '管理员在线' }}
          </el-tag>
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="admin-chip" type="button">
              <el-avatar :size="30" class="avatar">{{ initial }}</el-avatar>
              <span>{{ userStore.displayName }}</span>
              <el-icon class="chevron"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="user">
                  <el-icon><Monitor /></el-icon>用户端首页
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>

      <footer class="footer">GoodsLoop Admin · 让闲置在校园里持续循环</footer>
        </div>
      </el-splitter-panel>
    </el-splitter>

    <el-drawer v-model="drawerVisible" direction="ltr" size="248px" :with-header="false" class="mobile-drawer">
      <div class="drawer-brand">
        <span class="brand-mark">
          <el-icon :size="18"><Management /></el-icon>
        </span>
        <strong>GoodsLoop</strong>
      </div>
      <button
        v-for="item in menuItems"
        :key="item.path"
        type="button"
        class="drawer-item"
        :class="{ active: route.path === item.path }"
        @click="go(item.path)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        {{ item.label }}
      </button>
    </el-drawer>
  </div>
</template>

<style scoped>
.admin-shell {
  height: 100vh;
  overflow: hidden;
  background:
    radial-gradient(800px 420px at 100% 0%, #eaf6f1 0%, transparent 55%),
    var(--gl-bg);
}

.admin-splitter {
  height: 100%;
  border: 0;
}

.sidebar {
  position: relative;
  width: 100%;
  height: 100%;
  overflow-y: auto;
  padding: 24px 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 22px;
  color: rgba(255, 255, 255, 0.72);
  background:
    radial-gradient(420px 300px at 30% 0%, rgba(18, 185, 129, 0.28), transparent 60%),
    linear-gradient(180deg, #06281e 0%, #0a3a2c 55%, #0b4433 100%);
  z-index: 30;
}

.sidebar::after {
  content: '';
  position: absolute;
  inset: auto -60px -80px -60px;
  height: 220px;
  background: radial-gradient(circle at 50% 100%, rgba(18, 185, 129, 0.2), transparent 70%);
  pointer-events: none;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 6px;
  position: relative;
  z-index: 2;
}

.brand-mark {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  color: #06281e;
  background: linear-gradient(135deg, #7ef0c4, #12b981);
  box-shadow: 0 10px 20px rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
}

.brand-copy {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-copy strong {
  color: #fff;
  font-size: 16px;
  letter-spacing: -0.02em;
}

.brand-copy small {
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgba(255, 255, 255, 0.45);
}

.menu {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  position: relative;
  z-index: 2;
}

.menu-label {
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgba(255, 255, 255, 0.35);
  padding: 0 10px 8px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: none;
  border-radius: 12px;
  background: transparent;
  color: rgba(255, 255, 255, 0.68);
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease;
}

.menu-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

.menu-item.active {
  background: linear-gradient(90deg, rgba(18, 185, 129, 0.26), rgba(18, 185, 129, 0.06));
  color: #fff;
  box-shadow: inset 2px 0 0 #35e0a6;
}

.menu-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.menu-text strong {
  font-size: 13px;
  font-weight: 600;
}

.menu-text small {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.34);
}

.menu-item.active .menu-text small {
  color: rgba(255, 255, 255, 0.55);
}

.sidebar-foot {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 10px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  position: relative;
  z-index: 2;
}

.user-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 12px;
  transition: color 0.2s ease;
}

.user-link:hover {
  color: #7ef0c4;
}

.version {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.28);
  letter-spacing: 0.06em;
}

.main {
  height: 100vh;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 28px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(16px);
  border-bottom: 1px solid var(--gl-border);
}

.mobile-menu {
  display: none;
  border: none;
  background: #f1f7f4;
  color: var(--gl-text);
  width: 36px;
  height: 36px;
  border-radius: 10px;
  cursor: pointer;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--gl-muted);
  flex: 1;
}

.crumb i {
  font-style: normal;
  color: #d2ddd8;
}

.crumb strong {
  color: var(--gl-text);
  font-weight: 600;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.admin-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid var(--gl-border);
  background: #fff;
  border-radius: 999px;
  padding: 4px 10px 4px 5px;
  font-size: 13px;
  cursor: pointer;
  color: var(--gl-text);
}

.admin-chip:hover {
  box-shadow: var(--gl-shadow-sm);
}

.avatar {
  background: var(--gl-gradient);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.chevron {
  font-size: 11px;
  color: var(--gl-muted);
}

.content {
  flex: 1;
  padding-top: 26px;
}

.footer {
  padding: 24px;
  text-align: center;
  color: var(--gl-muted);
  font-size: 11px;
  letter-spacing: 0.08em;
}

.drawer-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 4px 18px;
  border-bottom: 1px solid var(--gl-border);
  margin-bottom: 12px;
  color: var(--gl-text);
}

.drawer-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 11px 12px;
  border: none;
  background: transparent;
  border-radius: 10px;
  color: var(--gl-text-2);
  font-size: 13px;
  cursor: pointer;
  text-align: left;
}

.drawer-item.active {
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
  font-weight: 700;
}

@media (max-width: 1024px) {
  .sidebar {
    display: none;
  }

  .mobile-menu {
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }

  .topbar {
    padding: 12px 16px;
  }
}
</style>
