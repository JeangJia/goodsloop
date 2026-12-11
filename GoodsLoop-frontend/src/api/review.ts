import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ReviewItem, ReviewPending, ReviewSubmit, UserCredit } from '@/types/review'

export function getPendingReviewsApi(params: { page: number; pageSize: number }) {
  return http.get<PageResult<ReviewPending>>('/user/review/pending', { params })
}

export function getReceivedReviewsApi(params: { page: number; pageSize: number }) {
  return http.get<PageResult<ReviewItem>>('/user/review/received', { params })
}

export function submitReviewApi(data: ReviewSubmit) {
  return http.post<void>('/user/review', data)
}

export function getMyCreditApi() {
  return http.get<UserCredit>('/user/review/credit')
}
