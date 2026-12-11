import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { AbnormalQuery, AbnormalRecord } from '@/types/borrow'

export function pageAllAbnormalApi(params: AbnormalQuery) {
  return http.get<PageResult<AbnormalRecord>>('/admin/abnormal/page', params)
}

export function handleAbnormalApi(data: { id: number; handleRemark: string; responsibleUserId?: number }) {
  return http.put<void>('/admin/abnormal/handle', data)
}
