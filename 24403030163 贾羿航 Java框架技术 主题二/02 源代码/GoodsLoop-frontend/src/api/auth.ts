import { http } from '@/utils/request'
import type { LoginForm, LoginVO, ProfileForm, RegisterForm, UserVO } from '@/types/user'

export function loginApi(data: LoginForm) {
  return http.post<LoginVO>('/user/auth/login', data)
}

export function registerApi(data: RegisterForm) {
  return http.post<void>('/user/auth/register', data)
}

export function getMeApi() {
  return http.get<UserVO>('/user/auth/me')
}

export function logoutApi() {
  return http.post<void>('/user/auth/logout')
}

export function updateProfileApi(data: ProfileForm) {
  return http.put<UserVO>('/user/auth/profile', data)
}

export function changePasswordApi(data: { oldPassword: string; newPassword: string }) {
  return http.put<void>('/user/auth/password', data)
}

export function deleteAccountApi(data: { password: string }) {
  return http.del<void>('/user/auth/account', data)
}
