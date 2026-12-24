import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { BorrowQuery, BorrowRecord, ReservationForm } from '@/types/borrow'

export function reserveApi(data: ReservationForm) {
  return http.post<number>('/user/borrow/reserve', data)
}

export function cancelBorrowApi(id: number) {
  return http.put<void>(`/user/borrow/${id}/cancel`)
}

export function lendBorrowApi(id: number) {
  return http.put<void>(`/user/borrow/${id}/lend`)
}

export function returnBorrowApi(id: number) {
  return http.put<void>(`/user/borrow/${id}/return`)
}

export function rejectBorrowApi(id: number, reason: string) {
  return http.put<void>(`/user/borrow/${id}/reject`, undefined, { reason })
}

export function pageMyBorrowsApi(params: BorrowQuery) {
  return http.get<PageResult<BorrowRecord>>('/user/borrow/my', params)
}

export function pageOwnerBorrowsApi(params: BorrowQuery) {
  return http.get<PageResult<BorrowRecord>>('/user/borrow/owner', params)
}

export function borrowDetailApi(id: number) {
  return http.get<BorrowRecord>(`/user/borrow/${id}`)
}
