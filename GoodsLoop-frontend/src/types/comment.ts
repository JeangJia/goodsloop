export interface ItemComment {
  id: number
  itemId: number
  parentId?: number
  userId: number
  userName: string
  userAvatar?: string
  replyToUserId?: number
  replyToUserName?: string
  content: string
  createTime: string
  replies?: ItemComment[]
}
