import type { PageQuery } from './api'

export interface NotificationItem {
  id: number
  type: string
  typeDesc: string
  title: string
  content: string
  relatedType?: string
  relatedId?: number
  readStatus: number
  createTime: string
}

export interface NotificationQuery extends PageQuery {
  type?: string
  readStatus?: number | ''
}
