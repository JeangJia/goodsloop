<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { confirmAction } from '@/utils/dialog'
import { ArrowDown, Collection, Compass, Menu, Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { roleText } from '@/utils/format'

const userStore = useUserStore()
const appStore = useAppStore()
const route = useRoute()
const router = useRouter()

const initial = computed(() => userStore.displayName.slice(0, 1).toUpperCase())

const links = computed(() => [
  { path: '/items', label: '物品广场', icon: Compass },
  { path: '/mine', label: '我的共享', icon: Collection },
])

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
