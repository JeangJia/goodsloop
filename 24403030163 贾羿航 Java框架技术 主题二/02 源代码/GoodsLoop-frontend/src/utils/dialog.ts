import { ElMessageBox } from 'element-plus'

interface ConfirmOptions {
  confirmButtonText?: string
  type?: 'success' | 'warning' | 'info' | 'error'
}

/**
 * 统一的确认弹窗，取消时返回 false 而不是抛出未处理的 Promise 异常
 */
export async function confirmAction(
  message: string,
  title: string,
  options: ConfirmOptions = {},
): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: options.confirmButtonText ?? '确定',
      cancelButtonText: '取消',
      type: options.type ?? 'warning',
    })
    return true
  } catch {
    return false
  }
}

/**
 * 统一的输入弹窗，取消或内容为空时返回 null
 */
export async function promptAction(
  message: string,
  title: string,
  placeholder = '',
): Promise<string | null> {
  try {
    const { value } = await ElMessageBox.prompt(message, title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: placeholder,
      inputPattern: /\S+/,
      inputErrorMessage: '内容不能为空',
    })
    return value
  } catch {
    return null
  }
}
