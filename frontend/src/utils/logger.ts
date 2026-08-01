/**
 * 统一日志工具：生产环境降级，避免泄露用户消息内容等敏感信息
 */

const isDev = import.meta.env.DEV

export const logger = {
  debug(...args: unknown[]): void {
    if (isDev) {
      console.debug('[debug]', ...args)
    }
  },
  info(...args: unknown[]): void {
    if (isDev) {
      console.log('[info]', ...args)
    }
  },
  warn(...args: unknown[]): void {
    console.warn('[warn]', ...args)
  },
  error(...args: unknown[]): void {
    console.error('[error]', ...args)
  }
}
