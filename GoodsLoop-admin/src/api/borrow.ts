import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { BorrowQuery, BorrowRecord } from '@/types/borrow'

export function pageAllBorrowsApi(params: BorrowQuery) {
  return http.get<PageResult<BorrowRecord>>('/admin/borrow/page', params)
}

export function borrowDetailApi(id: number) {
  return http.get<BorrowRecord>(`/admin/borrow/${id}`)
}

export function lendBorrowApi(id: number) {
  return http.put<void>(`/admin/borrow/${id}/lend`)
}

export function returnBorrowApi(id: number, handoverCode?: string) {
  return http.put<void>(`/admin/borrow/${id}/return`, undefined, { handoverCode })
}
