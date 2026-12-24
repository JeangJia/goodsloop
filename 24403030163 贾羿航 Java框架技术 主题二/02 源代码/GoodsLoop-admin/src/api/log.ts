import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { AdminLogQuery, AdminLogVO } from '@/types/log'

export function getAdminLogPageApi(params: AdminLogQuery) {
  return http.get<PageResult<AdminLogVO>>('/admin/log/page', { params })
}
