// 个人中心 / 偏好设置 API（配合 future 后端 UserPreferencesController 联调）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type { UserPreferences } from '@/types/profile'

/**
 * 获取当前用户偏好设置
 * GET /me/preferences
 */
export function getPreferences(): Promise<ApiResponse<UserPreferences>> {
  return request.get('/me/preferences') as unknown as Promise<ApiResponse<UserPreferences>>
}

/**
 * 更新当前用户偏好设置
 * PUT /me/preferences
 */
export function updatePreferences(data: UserPreferences): Promise<ApiResponse<UserPreferences>> {
  return request.put('/me/preferences', data) as unknown as Promise<ApiResponse<UserPreferences>>
}