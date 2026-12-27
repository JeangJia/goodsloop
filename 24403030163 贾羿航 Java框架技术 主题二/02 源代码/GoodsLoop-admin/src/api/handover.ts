import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'

export interface HandoverStaff {
  id: number
  name: string
  station: string
  status: number
}

export interface HandoverRecord {
  id: number
  borrowId: number
  staffId: number
  staffName: string
  station: string
  itemTitle: string
  action: 'LEND' | 'RETURN'
  conditionNote: string
  createTime: string
}

export interface HandoverStaffForm {
  name: string
  station: string
  status: number
}

export interface HandoverForm {
  staffId: number
  conditionNote: string
  handoverCode?: string
}

export function listHandoverStaff() {
  return http.get<HandoverStaff[]>('/admin/handover/staff')
}

export function saveHandoverStaff(form: HandoverStaffForm, id?: number) {
  return id == null
    ? http.post<void>('/admin/handover/staff', form)
    : http.put<void>(`/admin/handover/staff/${id}`, form)
}

export function confirmHandover(borrowId: number, action: 'LEND' | 'RETURN', form: HandoverForm) {
  return http.post<void>(`/admin/handover/${borrowId}/${action}`, form)
}

export function reportHandoverAbnormal(borrowId: number, form: { staffId: number; type: number; description: string }) {
  return http.post<void>(`/admin/handover/borrow/${borrowId}/abnormal`, form)
}

export function pageHandoverHistory(page: number, pageSize: number) {
  return http.get<PageResult<HandoverRecord>>('/admin/handover/history', { page, pageSize })
}

export interface HandoverStaffStat {
  staffId: number
  name: string
  station: string
  status: number
  lendCount: number
  returnCount: number
  abnormalCount: number
  abnormalRate: number
}

export function listHandoverStaffStats() {
  return http.get<HandoverStaffStat[]>('/admin/handover/stats')
}
