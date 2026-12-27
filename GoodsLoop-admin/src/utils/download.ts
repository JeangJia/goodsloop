import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken } from './auth'

/**
 * 以附件形式下载后端返回的文件流（CSV/Excel 等）。
 * 走独立的 axios 实例，避开统一响应拦截器对 JSON 结构的解析。
 */
export async function downloadFile(url: string, params?: Record<string, unknown>, filename = 'export.csv') {
  const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'
  const token = getToken()
  try {
    const response = await axios.get(url, {
      baseURL,
      params,
      headers: token ? { token } : undefined,
      responseType: 'blob',
    })
    const blob = response.data as Blob
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = filename
    link.click()
    URL.revokeObjectURL(link.href)
    ElMessage.success('文件已下载')
  } catch (error) {
    const message = (error as { response?: { data?: Blob } }).response?.data instanceof Blob
      ? '导出失败，请稍后重试'
      : '网络异常，请稍后重试'
    ElMessage.error(message)
  }
}
