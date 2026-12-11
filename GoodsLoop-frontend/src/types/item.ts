import type { PageQuery } from './api'
import type { ReviewItem } from './review'

export interface ItemVO {
  id: number
  ownerId: number
  ownerName: string
  categoryId: number
  categoryName: string
  title: string
  coverImage?: string
  pickupLocation?: string
  conditionLevel: number
  conditionDesc: string
  deposit: number
  itemValue: number
  status: number
  statusDesc: string
  borrowCount: number
  createTime: string
}

export interface TimeSlot {
  startTime: string
  endTime: string
  status: number
  statusDesc: string
}

export interface ItemDetailVO extends ItemVO {
  description?: string
  ownerAvatar?: string
  ownerPhone?: string
  ownerCreditScore?: number
  ownerReviewCount?: number
  ownerAverageRating?: number
  ownerRecentReviews?: ReviewItem[]
  borrowNote?: string
  auditRemark?: string
  occupiedSlots: TimeSlot[]
  favoriteCount: number
  favorited: boolean
}

export interface ItemQuery extends PageQuery {
  keyword?: string
  categoryId?: number | ''
  status?: number | ''
  ownerId?: number
  sort?: 'latest' | 'popular'
}

export interface ItemForm {
  id?: number
  categoryId: number | null
  title: string
  description: string
  coverImage: string
  conditionLevel: number
  deposit: number
  itemValue: number
  borrowNote: string
  pickupLocation: string
}

export interface Category {
  id: number
  name: string
  icon?: string
  sort: number
  status: number
}

export interface CategoryForm {
  id?: number
  name: string
  icon?: string
  sort: number
  status?: number
}

export interface AuditForm {
  id: number
  approved: boolean
  auditRemark?: string
}

export interface UploadResult {
  url: string
  fileName: string
}
