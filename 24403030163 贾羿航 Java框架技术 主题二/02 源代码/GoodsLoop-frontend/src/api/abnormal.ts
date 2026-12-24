import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { AbnormalForm, AbnormalQuery, AbnormalRecord } from '@/types/borrow'

export function reportAbnormalApi(data: AbnormalForm) {
  return http.post<void>('/user/abnormal', data)
}

export function pageMyAbnormalApi(params: AbnormalQuery) {
  return http.get<PageResult<AbnormalRecord>>('/user/abnormal/my', params)
}
