import { http } from '@/utils/request'
import type { LoginForm, LoginVO, UserVO } from '@/types/user'

export function adminLoginApi(data: LoginForm) {
  return http.post<LoginVO>('/admin/auth/login', data)
}

export function getAdminMeApi() {
  return http.get<UserVO>('/admin/auth/me')
}

export function adminLogoutApi() {
  return http.post<void>('/admin/auth/logout')
}
