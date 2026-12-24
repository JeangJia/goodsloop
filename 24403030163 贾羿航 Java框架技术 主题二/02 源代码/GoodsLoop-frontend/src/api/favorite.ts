import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { PageQuery } from '@/types/api'
import type { ItemVO } from '@/types/item'

export function addFavoriteApi(itemId: number) {
  return http.post<boolean>(`/user/favorite/${itemId}`)
}

export function removeFavoriteApi(itemId: number) {
  return http.del<boolean>(`/user/favorite/${itemId}`)
}

export function pageFavoritesApi(params: PageQuery) {
  return http.get<PageResult<ItemVO>>('/user/favorite/page', params)
}
