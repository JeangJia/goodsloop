export interface AdminLogVO {
  id: number
  adminId: number
  adminName: string
  action: string
  targetType: string
  targetId?: number
  detail?: string
  createTime: string
}

export interface AdminLogQuery {
  page: number
  pageSize: number
  keyword?: string
  action?: string
}
