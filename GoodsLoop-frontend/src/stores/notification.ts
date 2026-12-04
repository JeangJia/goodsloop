import { ref } from 'vue'
import { defineStore } from 'pinia'
import {
  markAllNotificationsReadApi,
  markNotificationReadApi,
  pageNotificationsApi,
  unreadNotificationCountApi,
} from '@/api/notification'
import type { NotificationItem } from '@/types/notification'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref(0)
  const latest = ref<NotificationItem[]>([])

  async function fetchUnread() {
    try {
      unreadCount.value = await unreadNotificationCountApi()
    } catch {
      // 通知轮询失败不打断页面其他操作
    }
  }

  async function fetchLatest() {
    try {
      const result = await pageNotificationsApi({ page: 1, pageSize: 5 })
      latest.value = result.records
    } catch {
      latest.value = []
    }
  }

  async function markRead(id: number) {
    const target = latest.value.find((item) => item.id === id)
    if (target && target.readStatus === 0) {
      await markNotificationReadApi(id)
      target.readStatus = 1
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    }
  }

  async function markAllRead() {
    if (unreadCount.value === 0) {
      return
    }
    await markAllNotificationsReadApi()
    unreadCount.value = 0
    latest.value.forEach((item) => {
      item.readStatus = 1
    })
  }

  return { unreadCount, latest, fetchUnread, fetchLatest, markRead, markAllRead }
})
