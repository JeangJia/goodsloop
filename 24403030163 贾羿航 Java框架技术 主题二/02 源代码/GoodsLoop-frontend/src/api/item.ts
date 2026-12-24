import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ItemDetailVO, ItemForm, ItemQuery, ItemVO, TimeSlot, UploadResult } from '@/types/item'

export function pageItemsApi(params: ItemQuery) {
  return http.get<PageResult<ItemVO>>('/user/item/page', params)
}

export function pageMyItemsApi(params: ItemQuery) {
  return http.get<PageResult<ItemVO>>('/user/item/mine', params)
}

export function itemDetailApi(id: number) {
  return http.get<ItemDetailVO>(`/user/item/${id}`)
}

export function itemSlotsApi(id: number) {
  return http.get<TimeSlot[]>(`/user/item/${id}/slots`)
}

export function createItemApi(data: ItemForm) {
  return http.post<void>('/user/item', data)
}

export function updateItemApi(data: ItemForm) {
  return http.put<void>('/user/item', data)
}

export function deleteItemApi(id: number) {
  return http.del<void>(`/user/item/${id}`)
}

export function offShelfItemApi(id: number) {
  return http.put<void>(`/user/item/${id}/off-shelf`)
}

export function uploadImageApi(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post<UploadResult>('/user/upload', formData)
}
