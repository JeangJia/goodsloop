import { http } from '@/utils/request'
import type { Category } from '@/types/item'

export function listCategoriesApi() {
  return http.get<Category[]>('/user/category/list')
}
