import type { PageQuery } from './api'

export type Role = 'STUDENT' | 'ADMIN' | 'HANDOVER'
/** 管理端登录身份 */
export type StaffRole = 'ADMIN' | 'HANDOVER'

export interface LoginForm {
  username: string
  password: string
  role?: StaffRole
}

export interface RegisterForm {
  username: string
  password: string
  realName: string
  studentNo: string
  phone?: string
}

export interface LoginVO {
  id: number
  username: string
  realName: string
  role: Role
  avatar?: string
  token: string
}

export interface UserVO {
  id: number
  username: string
  realName: string
  studentNo?: string
  phone?: string
  avatar?: string
  role: Role
  roleDesc?: string
  status: number
  createTime?: string
}

export interface UserQuery extends PageQuery {
  keyword?: string
  role?: Role | ''
  status?: number | ''
}

export interface ProfileForm {
  realName: string
  phone?: string
  avatar?: string
}

export interface UserCredit {
  userId: number
  username: string
  realName: string
  avatar?: string
  creditScore: number
  reviewCount: number
  averageRating: number
  overdueCount: number
  abnormalCount: number
  completedBorrowCount: number
}
