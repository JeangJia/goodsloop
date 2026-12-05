export type TagType = 'success' | 'warning' | 'info' | 'danger' | 'primary'

export interface StatusMeta {
  text: string
  type: TagType
}

export function formatDateTime(value?: string | null): string {
  if (!value) {
    return '--'
  }
  return value.replace('T', ' ').slice(0, 16)
}

export function formatCurrency(value?: number | string | null): string {
  const num = Number(value ?? 0)
  return `¥${num.toFixed(2)}`
}

export function itemStatusMeta(status?: number | null): StatusMeta {
  switch (status) {
    case 0:
      return { text: '待审核', type: 'info' }
    case 1:
      return { text: '可借', type: 'success' }
    case 2:
      return { text: '借出中', type: 'warning' }
    case 3:
      return { text: '已下架', type: 'info' }
    case 4:
      return { text: '已驳回', type: 'danger' }
    default:
      return { text: '未知', type: 'info' }
  }
}

export function borrowStatusMeta(status?: number | null): StatusMeta {
  switch (status) {
    case 0:
      return { text: '待借出', type: 'primary' }
    case 1:
      return { text: '借用中', type: 'warning' }
    case 2:
      return { text: '已归还', type: 'success' }
    case 3:
      return { text: '已取消', type: 'info' }
    case 4:
      return { text: '已驳回', type: 'danger' }
    case 5:
      return { text: '待确认归还', type: 'primary' }
    default:
      return { text: '未知', type: 'info' }
  }
}

export function conditionText(level?: number | null): string {
  const map: Record<number, string> = {
    1: '全新',
    2: '良好',
    3: '一般',
    4: '有使用痕迹',
  }
  return map[level ?? 0] ?? '未知'
}

export function abnormalTypeText(type?: number | null): string {
  const map: Record<number, string> = {
    1: '损坏',
    2: '丢失',
    3: '逾期',
    4: '其他',
  }
  return map[type ?? 0] ?? '未知'
}

export function abnormalTypeMeta(type?: number | null): StatusMeta {
  const text = abnormalTypeText(type)
  const map: Record<number, TagType> = { 1: 'danger', 2: 'danger', 3: 'warning', 4: 'info' }
  return { text, type: map[type ?? 0] ?? 'info' }
}

export function handleStatusMeta(status?: number | null): StatusMeta {
  return status === 1 ? { text: '已处理', type: 'success' } : { text: '待处理', type: 'warning' }
}

export function roleText(role?: string): string {
  return role === 'ADMIN' ? '管理员' : '学生'
}
