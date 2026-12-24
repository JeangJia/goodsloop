<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { confirmAction } from '@/utils/dialog'
import { ArrowDown, Bell, Collection, Compass, Menu, Plus, Star, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { useNotificationStore } from '@/stores/notification'
import type { NotificationItem } from '@/types/notification'
import { roleText } from '@/utils/format'

const userStore = useUserStore()
const appStore = useAppStore()
const notificationStore = useNotificationStore()
const route = useRoute()
const router = useRouter()

let pollTimer: number | undefined

const initial = computed(() => userStore.displayName.slice(0, 1).toUpperCase())

const links = computed(() => [
  { path: '/items', label: '物品广场', icon: Compass },
  { path: '/mine', label: '我的共享', icon: Collection },
  { path: '/favorites', label: '我的收藏', icon: Star },
])

onMounted(() => {
  notificationStore.fetchUnread()
  pollTimer = window.setInterval(() => notificationStore.fetchUnread(), 45000)
})

onBeforeUnmount(() => {
  if (pollTimer) {
    window.clearInterval(pollTimer)
  }
})

async function openNotification(item: NotificationItem) {
  await notificationStore.markRead(item.id)
  if (item.relatedType === 'ITEM' && item.relatedId) {
    router.push(`/items/${item.relatedId}`)
    return
  }
  router.push('/notifications')
}

async function readAllNotifications() {
  await notificationStore.markAllRead()
}

function isActive(path: string) {
  if (path === '/items') {
    return route.path === '/items' || route.path.startsWith('/items/')
  }
  return route.path === path
}

function goPublish() {
  router.push({ path: '/mine', query: { create: '1' } })
}

function go(path: string) {
  appStore.closeMobileNav()
  router.push(path)
}

async function handleCommand(command: string) {
  if (command === 'logout') {
    const confirmed = await confirmAction('确定退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
    })
    if (!confirmed) {
      return
    }
    await userStore.logout()
    router.push('/login')
    return
  }
  router.push(command)
}
</script>

<template>
  <header class="nav">
    <div class="nav-inner">
      <router-link to="/items" class="brand">
        <span class="brand-mark">
          <el-icon :size="20"><Compass /></el-icon>
        </span>
        <span class="brand-text">
          <strong>GoodsLoop</strong>
          <small>校园闲置循环站</small>
        </span>
      </router-link>

      <nav class="nav-links">
        <button
          v-for="link in links"
          :key="link.path"
          class="nav-link"
          :class="{ active: isActive(link.path) }"
          type="button"
          @click="go(link.path)"
        >
          <el-icon :size="16"><component :is="link.icon" /></el-icon>
          <span>{{ link.label }}</span>
        </button>
      </nav>

      <div class="nav-actions">
        <el-button type="primary" :icon="Plus" class="publish-btn" @click="goPublish">
          发布闲置
        </el-button>

        <el-popover placement="bottom-end" :width="360" trigger="click" @show="notificationStore.fetchLatest()">
          <template #reference>
            <button class="bell-btn" type="button" aria-label="消息通知">
              <el-badge
                :value="notificationStore.unreadCount"
                :max="99"
                :hidden="notificationStore.unreadCount === 0"
              >
                <el-icon :size="20"><Bell /></el-icon>
              </el-badge>
            </button>
          </template>

          <div class="notify-panel">
            <div class="notify-head">
              <strong>消息通知</strong>
              <button
                v-if="notificationStore.unreadCount > 0"
                type="button"
                class="notify-read-all"
                @click="readAllNotifications"
              >
                全部已读
              </button>
            </div>

            <div v-if="notificationStore.latest.length" class="notify-list">
              <button
                v-for="item in notificationStore.latest"
                :key="item.id"
                type="button"
                class="notify-item"
                :class="{ unread: item.readStatus === 0 }"
                @click="openNotification(item)"
              >
                <span class="notify-dot" :class="{ on: item.readStatus === 0 }"></span>
                <span class="notify-copy">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.content }}</span>
                </span>
              </button>
            </div>
            <p v-else class="notify-empty">暂时没有新消息</p>

            <router-link to="/notifications" class="notify-more">查看全部消息 →</router-link>
          </div>
        </el-popover>

        <el-dropdown trigger="click" @command="handleCommand">
          <button class="user-chip" type="button">
            <el-avatar :size="34" :src="userStore.profile?.avatar" class="avatar">
              {{ initial }}
            </el-avatar>
            <span class="user-meta">
              <strong>{{ userStore.displayName }}</strong>
              <small>{{ roleText(userStore.profile?.role) }}</small>
            </span>
            <el-icon class="chevron"><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="/profile">
                <el-icon><User /></el-icon>个人信息
              </el-dropdown-item>
              <el-dropdown-item command="/mine">
                <el-icon><Collection /></el-icon>我的共享
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <button class="mobile-toggle" type="button" @click="appStore.toggleMobileNav">
          <el-icon :size="20"><Menu /></el-icon>
        </button>
      </div>
    </div>

    <transition name="mobile-drop">
      <nav v-if="appStore.mobileNavOpen" class="mobile-nav">
        <button
          v-for="link in links"
          :key="link.path"
          class="mobile-link"
          :class="{ active: isActive(link.path) }"
          type="button"
          @click="go(link.path)"
        >
          <el-icon><component :is="link.icon" /></el-icon>
          {{ link.label }}
        </button>
      </nav>
    </transition>
  </header>
</template>

<style scoped>
.nav {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(18px);
  border-bottom: 1px solid var(--gl-border);
}

.nav-inner {
  max-width: 1240px;
  margin: 0 auto;
  padding: 12px 28px;
  display: flex;
  align-items: center;
  gap: 22px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand-mark {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  color: #fff;
  background: var(--gl-gradient);
  box-shadow: 0 10px 20px rgba(14, 159, 110, 0.28);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand-text strong {
  font-size: 17px;
  letter-spacing: -0.02em;
}

.brand-text small {
  font-size: 11px;
  color: var(--gl-muted);
  letter-spacing: 0.08em;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav-links::-webkit-scrollbar {
  display: none;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  border: none;
  background: transparent;
  color: var(--gl-text-2);
  font-size: 14px;
  font-weight: 500;
  border-radius: 999px;
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.2s ease, background 0.2s ease;
}

.nav-link:hover {
  color: var(--gl-primary-dark);
  background: rgba(14, 159, 110, 0.08);
}

.nav-link.active {
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  font-weight: 700;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.publish-btn {
  border-radius: 999px;
  padding: 10px 18px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 10px 5px 6px;
  background: #fff;
  border: 1px solid var(--gl-border);
  border-radius: 999px;
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.user-chip:hover {
  box-shadow: var(--gl-shadow-sm);
  transform: translateY(-1px);
}

.avatar {
  background: var(--gl-gradient);
  color: #fff;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.1;
}

.user-meta strong {
  font-size: 13px;
}

.user-meta small {
  font-size: 11px;
  color: var(--gl-muted);
}

.chevron {
  color: var(--gl-muted);
  font-size: 12px;
}

.bell-btn {
  width: 38px;
  height: 38px;
  border: 1px solid var(--gl-border);
  border-radius: 50%;
  background: #fff;
  color: var(--gl-text-2);
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: color 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}

.bell-btn:hover {
  color: var(--gl-primary-dark);
  border-color: rgba(14, 159, 110, 0.4);
  box-shadow: var(--gl-shadow-sm);
}

.bell-btn :deep(.el-badge__content) {
  top: 2px;
  right: 4px;
}

.notify-panel {
  margin: -4px -2px;
}

.notify-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--gl-border);
}

.notify-head strong {
  font-size: 14px;
}

.notify-read-all {
  border: none;
  background: transparent;
  color: var(--gl-primary-dark);
  font-size: 12px;
  cursor: pointer;
}

.notify-list {
  display: flex;
  flex-direction: column;
  max-height: 330px;
  overflow-y: auto;
}

.notify-item {
  display: flex;
  gap: 9px;
  padding: 11px 4px;
  border: none;
  border-bottom: 1px solid #f2f6f4;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.notify-item:hover {
  background: #f7fbf9;
}

.notify-dot {
  width: 7px;
  height: 7px;
  margin-top: 6px;
  border-radius: 50%;
  background: transparent;
  flex-shrink: 0;
}

.notify-dot.on {
  background: var(--gl-accent);
}

.notify-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.notify-copy strong {
  font-size: 12px;
  color: var(--gl-text);
}

.notify-copy span {
  color: var(--gl-text-2);
  font-size: 11px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notify-item.unread .notify-copy strong {
  color: var(--gl-primary-dark);
}

.notify-empty {
  padding: 28px 0;
  text-align: center;
  color: var(--gl-muted);
  font-size: 12px;
}

.notify-more {
  display: block;
  padding-top: 10px;
  text-align: center;
  color: var(--gl-primary-dark);
  font-size: 12px;
}

.mobile-toggle {
  display: none;
  border: none;
  background: transparent;
  color: var(--gl-text);
  padding: 6px;
  cursor: pointer;
}

.mobile-nav {
  display: none;
  padding: 8px 20px 16px;
  gap: 6px;
  flex-wrap: wrap;
  border-top: 1px solid var(--gl-border);
}

.mobile-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: #f5f8f6;
  color: var(--gl-text-2);
  padding: 8px 14px;
  border-radius: 999px;
  font-size: 13px;
  cursor: pointer;
}

.mobile-link.active {
  background: var(--gl-surface-soft);
  color: var(--gl-primary-dark);
  font-weight: 700;
}

.mobile-drop-enter-active,
.mobile-drop-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.mobile-drop-enter-from,
.mobile-drop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 1024px) {
  .nav-inner {
    gap: 14px;
    padding: 10px 20px;
  }

  .nav-links {
    display: none;
  }

  .mobile-toggle {
    display: inline-flex;
  }

  .mobile-nav {
    display: flex;
  }

  .publish-btn {
    display: none;
  }
}

@media (max-width: 560px) {
  .user-meta {
    display: none;
  }
}
</style>
