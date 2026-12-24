import { http } from '@/utils/request'
import type { StatOverview, TopItem, TrendItem } from '@/types/stat'

export function statOverviewApi() {
  return http.get<StatOverview>('/admin/stat/overview')
}

export function statTrendApi() {
  return http.get<TrendItem[]>('/admin/stat/trend')
}

export function statTopApi(limit = 5) {
  return http.get<TopItem[]>('/admin/stat/top', { limit })
}
