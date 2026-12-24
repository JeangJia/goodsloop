import type { PageQuery } from './api'

export interface BorrowRecord {
  id: number
  itemId: number
  itemTitle: string
  coverImage?: string
  ownerId: number
  ownerName: string
  borrowerId: number
  borrowerName: string
  startTime: string
  endTime: string
  actualReturnTime?: string
  handoverCode?: string
  handoverLocation?: string
  createTime: string
  status: number
  statusDesc: string
  overdue: boolean
  overdueDays: number
  remark?: string
  cancelReason?: string
  canCancel: boolean
  canLend: boolean
  canRequestReturn: boolean
  canReturn: boolean
  canReportAbnormal: boolean
}

export interface BorrowQuery extends PageQuery {
  status?: number | ''
  includeReturned?: boolean
  itemId?: number
  keyword?: string
  startDate?: string
  endDate?: string
  borrowerId?: number
  ownerId?: number
}

export interface ReservationForm {
  itemId: number
  startTime: string
  endTime: string
  remark?: string
}

export interface AbnormalRecord {
  id: number
  borrowId: number
  itemId: number
  itemTitle: string
  coverImage?: string
  userId: number
  reporterName: string
  borrowerId?: number
  borrowerName?: string
  ownerId?: number
  ownerName?: string
  responsibleUserId?: number
  responsibleUserName?: string
  type: number
  typeDesc: string
  description: string
  images?: string
  handleStatus: number
  handleStatusDesc: string
  handleRemark?: string
  createTime: string
  updateTime: string
}

export interface AbnormalQuery extends PageQuery {
  type?: number | ''
  handleStatus?: number | ''
  keyword?: string
  userId?: number
}

export interface AbnormalForm {
  borrowId: number
  type: number
  description: string
  images?: string
}
