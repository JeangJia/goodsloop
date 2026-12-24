import type { PageQuery } from './api'
import type { ReviewItem } from './review'

export type Role = 'STUDENT' | 'ADMIN'

export interface LoginForm {
  username: string
  password: string
}

export interface RegisterForm {
  username: string
  realName: string
  studentNo: string
  phone: string
  idCard: string
  email?: string
  password: string
  confirmPassword: string
}

export interface LoginVO {
  id: number
  username: string
  realName: string
  nickname?: string
  role: Role
  avatar?: string
  token: string
}

export interface UserVO {
  id: number
  username: string
  realName: string
  nickname?: string
  studentNo?: string
  idCard?: string
  phone?: string
  email?: string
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
  nickname?: string
  email?: string
  avatar?: string
}

export interface UserPublicProfile {
  id: number
  nickname?: string
  realName: string
  avatar?: string
  creditScore: number
  reviewCount: number
  averageRating?: number
  completedBorrowCount: number
  recentReviews: ReviewItem[]
}
