import axios, { type AxiosInstance, type AxiosResponse } from 'axios'
import { getToken, clearAuth } from '@/utils/auth'

/* ------------------------------------------------------------------
 * UUID v4 生成（无外部依赖），用于 X-Request-Id
 * ------------------------------------------------------------------ */
function uuid(): string {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

/* ------------------------------------------------------------------
 * 轻量 Toast（Element Plus 未完整注册时的兜底通知组件）
 * ------------------------------------------------------------------ */
type ToastType = 'error' | 'warning' | 'info'

function showToast(message: string, type: ToastType = 'error'): void {
  const colors: Record<ToastType, string> = {
    error: '#f56c6c',
    warning: '#e6a23c',
    info: '#409eff',
  }
  const el = document.createElement('div')
  el.setAttribute('role', 'alert')
  el.textContent = message
  el.style.cssText = `
    position: fixed;
    top: 20px;
    left: 50%;
    transform: translateX(-50%);
    padding: 10px 20px;
    border-radius: var(--radius-md, 6px);
    color: #fff;
    background: ${colors[type]};
    z-index: 9999;
    font-size: 14px;
    max-width: 80vw;
    box-shadow: var(--shadow-md, 0 4px 6px rgba(0,0,0,.1));
    pointer-events: none;
    opacity: 0;
    transition: opacity 0.25s;
  `
  document.body.appendChild(el)
  requestAnimationFrame(() => { el.style.opacity = '1' })
  setTimeout(() => {
    el.style.opacity = '0'
    setTimeout(() => el.remove(), 300)
  }, 3000)
}

/* ------------------------------------------------------------------
 * 分页接口统一返回结构
 * ------------------------------------------------------------------ */
export interface PageResult<T> {
  items: T[]       // 当前页数据列表
  total: number    // 总记录数
  page: number     // 当前页码
  page_size: number // 每页条数
}

/* ------------------------------------------------------------------
 * Axios 实例
 * ------------------------------------------------------------------ */
export const request: AxiosInstance = axios.create({
  baseURL: (import.meta.env.VITE_API_BASE_URL as string | undefined) || '/api',
  timeout: 15000,
})

/** 鉴权接口名单：这些请求不应触发 401 重定向，避免死循环 */
const AUTH_SAFE_PATH_RE = /\/(auth|login|logout|refresh|register)/i

/* ---------- 请求拦截器 ---------- */
request.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  config.headers.set('X-Request-Id', uuid())
  return config
})

/* ---------- 响应拦截器 ----------
 * 业务成功判定：HTTP 200 + body.code === 0 才视为成功
 * 成功路径 → 返回 response.data（完整 ApiResponse，业务层访问 .data）
 * 业务失败（code !== 0）→ Toast + reject
 * 错误路径 → Promise.reject(error)，拦截器内部已处理用户提示
 */
request.interceptors.response.use(
  (response: AxiosResponse) => {
    const body = response.data as Record<string, unknown> | undefined
    // 提取 request_id 到 sessionStorage，便于排障
    if (body && typeof body === 'object' && body.request_id) {
      sessionStorage.setItem('last_request_id', String(body.request_id))
    }
    // 若返回体为标准 ApiResponse，按 code 判定业务成败
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return response.data
      }
      const msg = typeof body.message === 'string' ? body.message : '请求失败，请稍后重试'
      showToast(msg, 'error')
      const err = new Error(msg) as Error & { code?: unknown; body?: unknown }
      err.code = body.code
      err.body = body
      return Promise.reject(err)
    }
    // 非标准结构（如文件流 / 空响应），直接返回
    return response.data
  },
  (error) => {
    if (!error.response) {
      // 网络层异常（超时、DNS、无网等）
      showToast('网络异常，请检查网络连接', 'error')
      return Promise.reject(error)
    }

    const status = error.response.status as number
    const isAuthSafe = AUTH_SAFE_PATH_RE.test(error.config?.url || '')

    switch (status) {
      case 401: {
        if (isAuthSafe) {
          // 鉴权接口自身 401，不重复跳转
          return Promise.reject(error)
        }
        clearAuth()
        showToast('登录已过期，请重新登录', 'warning')
        // 统一跳学生登录页（教师也从该页登录）
        window.location.href = '/student/login'
        break
      }
      case 403:
        showToast('无权限', 'error')
        break
      case 404:
        showToast('资源不存在', 'error')
        break
      case 429:
        showToast('操作过于频繁，请稍后再试', 'warning')
        break
      default:
        showToast(error.response?.data?.message || '请求失败，请稍后重试', 'error')
    }

    return Promise.reject(error)
  },
)

export default request
