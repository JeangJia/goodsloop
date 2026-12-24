export interface ApiResult<T = unknown> {
  code: number
  msg?: string
  data: T
}

export interface PageResult<T> {
  total: number
  records: T[]
}

export interface PageQuery {
  page?: number
  pageSize?: number
}
