import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { AuditForm, ItemDetailVO, ItemQuery, ItemVO } from '@/types/item'

export function pageAllItemsApi(params: ItemQuery) {
  return http.get<PageResult<ItemVO>>('/admin/item/page', params)
}

export function adminItemDetailApi(id: number) {
  return http.get<ItemDetailVO>(`/admin/item/${id}`)
}

export function auditItemApi(data: AuditForm) {
  return http.put<void>('/admin/item/audit', data)
}

export function adminOffShelfItemApi(id: number) {
  return http.put<void>(`/admin/item/${id}/off-shelf`)
}
