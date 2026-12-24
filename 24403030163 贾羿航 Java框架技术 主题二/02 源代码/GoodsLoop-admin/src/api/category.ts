import { http } from '@/utils/request'
import type { Category, CategoryForm } from '@/types/item'

export function listAllCategoriesApi() {
  return http.get<Category[]>('/admin/category/list')
}

export function createCategoryApi(data: CategoryForm) {
  return http.post<void>('/admin/category', data)
}

export function updateCategoryApi(data: CategoryForm) {
  return http.put<void>('/admin/category', data)
}

export function deleteCategoryApi(id: number) {
  return http.del<void>(`/admin/category/${id}`)
}
