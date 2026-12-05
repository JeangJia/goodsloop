export interface ReviewPending {
  borrowId: number
  itemId: number
  itemTitle: string
  itemCover?: string
  targetUserId: number
  targetUserName: string
  actualReturnTime?: string
}

export interface ReviewSubmit {
  borrowId: number
  rating: number
  content?: string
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
