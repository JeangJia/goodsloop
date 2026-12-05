import { http } from '@/utils/request'
import type { PageResult } from '@/types/api'
import type { ReviewPending, ReviewSubmit, UserCredit } from '@/types/review'

export function getPendingReviewsApi(params: { page: number; pageSize: number }) {
  return http.get<PageResult<ReviewPending>>('/user/review/pending', { params })
}

export function submitReviewApi(data: ReviewSubmit) {
  return http.post<void>('/user/review', data)
}

export function getMyCreditApi() {
  return http.get<UserCredit>('/user/review/credit')
}
