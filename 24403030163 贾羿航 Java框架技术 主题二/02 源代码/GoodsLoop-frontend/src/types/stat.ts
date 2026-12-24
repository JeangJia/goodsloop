export interface StatOverview {
  itemTotal: number
  availableCount: number
  lentCount: number
  pendingAuditCount: number
  activeReservationCount: number
  borrowingCount: number
  returnedCount: number
  abnormalCount: number
  userCount: number
  abnormalRate: number
}

export interface TrendItem {
  month: string
  borrowCount: number
  returnCount: number
}

export interface TopItem {
  itemId: number
  title: string
  coverImage?: string
  borrowCount: number
}
