import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { NotificationItem, NotificationQuery } from '@/types/notification'

export function pageNotificationsApi(params: NotificationQuery) {
  return http.get<PageResult<NotificationItem>>('/user/notification/page', params)
}

export function unreadNotificationCountApi() {
  return http.get<number>('/user/notification/unread-count')
}

export function markNotificationReadApi(id: number) {
  return http.put<void>(`/user/notification/${id}/read`)
}

export function markAllNotificationsReadApi() {
  return http.put<void>('/user/notification/read-all')
}
