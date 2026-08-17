// 我的资料 API（对应 /me/profile）
import { request } from '@/api/request'
import type { ApiResponse } from '@/types'

/** 当前用户资料 */
export interface MeProfile {
  user_id: number
  /** 1-学生 2-教师 3-管理员 */
  role: number
  name: string
  /** 学号/教师工号（登录账号） */
  student_number: string
  created_at: string
}

/**
 * 当前用户资料
 * GET /me/profile
 */
export function getMyProfile(): Promise<ApiResponse<MeProfile>> {
  return request.get('/me/profile') as unknown as Promise<ApiResponse<MeProfile>>
}

/**
 * 更新姓名
 * PUT /me/profile，body: { student_name }
 */
export function updateMyProfile(data: { student_name: string }): Promise<ApiResponse<MeProfile>> {
  return request.put('/me/profile', data) as unknown as Promise<ApiResponse<MeProfile>>
}
