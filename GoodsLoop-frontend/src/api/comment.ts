import { http } from '@/utils/request'
import type { PageQuery, PageResult } from '@/types/api'
import type { ItemComment } from '@/types/comment'

export function pageItemCommentsApi(itemId: number, params: PageQuery = {}) {
  return http.get<PageResult<ItemComment>>(`/user/item/${itemId}/comments`, params)
}

export function addItemCommentApi(itemId: number, content: string, parentId?: number) {
  return http.post<ItemComment>(`/user/item/${itemId}/comments`, { content, parentId })
}
