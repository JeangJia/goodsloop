import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { UserCredit, UserQuery, UserVO } from '@/types/user'

export function pageUsersApi(params: UserQuery) {
  return http.get<PageResult<UserVO>>('/admin/user/page', params)
}

export function updateUserStatusApi(id: number, status: number) {
  return http.put<void>(`/admin/user/${id}/status`, undefined, { status })
}

export function resetUserPasswordApi(id: number) {
  return http.put<void>(`/admin/user/${id}/reset-password`)
}

export function getUserCreditApi(id: number) {
  return http.get<UserCredit>(`/admin/user/${id}/credit`)
}
