/**
 * 全局常量：抽取散落各处的魔法数字/字符串，统一管理
 */

/** 消息分页大小 */
export const MESSAGE_PAGE_SIZE = 50

/** 临时消息与真实消息匹配的时间窗口（毫秒） */
export const TEMP_MESSAGE_MATCH_WINDOW_MS = 30000

/** 验证码倒计时秒数 */
export const VERIFY_CODE_COUNTDOWN_SECONDS = 60

/** "正在输入" 状态超时（毫秒） */
export const TYPING_STATUS_TIMEOUT_MS = 3000

/** 加载更多消息后保持滚动位置的延迟（毫秒） */
export const LOAD_MORE_SCROLL_RESET_DELAY_MS = 100

/** 对话框关闭后重置状态的延迟（毫秒） */
export const DIALOG_RESET_DELAY_MS = 300

/** WebSocket 重连：断开后等待毫秒数 */
export const WS_RECONNECT_DISCONNECT_DELAY_MS = 1000

/** WebSocket 重连：连接后检查状态等待毫秒数 */
export const WS_RECONNECT_CHECK_DELAY_MS = 2000

/** 输入框最大字符数 */
export const MESSAGE_INPUT_MAX_LENGTH = 2000

/** 消息预览截断长度 */
export const MESSAGE_PREVIEW_MAX_LENGTH = 20

/** localStorage 键名 */
export const STORAGE_KEYS = {
  TOKEN: 'token',
  USER: 'user',
  REMEMBERED_ACCOUNT: 'remembered_account'
} as const

/** 常用 emoji 列表 */
export const COMMON_EMOJIS = [
  '😀', '😃', '😄', '😁', '😆', '😅', '😂', '🤣', '😊', '😇',
  '🙂', '🙃', '😉', '😌', '😍', '🥰', '😘', '😗', '😙', '😚',
  '😋', '😛', '😝', '😜', '🤪', '🤨', '🧐', '🤓', '😎', '🤩',
  '🥳', '😏', '😒', '😞', '😔', '😟', '😕', '🙁', '☹️', '😣',
  '😖', '😫', '😩', '🥺', '😢', '😭', '😤', '😠', '😡', '🤬',
  '🤯', '😳', '🥵', '🥶', '😱', '😨', '😰', '😥', '😓', '🤗',
  '🤔', '🤭', '🤫', '🤥', '😶', '😐', '😑', '😬', '🙄', '😯',
  '😦', '😧', '😮', '😲', '🥱', '😴', '🤤', '😪', '😵', '🤮',
  '🤧', '😷', '🤒', '🤕', '🤑', '🤠'
] as const
