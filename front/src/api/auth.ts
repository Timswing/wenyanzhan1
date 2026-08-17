// 认证模块 API（对应 OpenAPI /auth/* 路径，tags: [认证模块]）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type {
  ChangePasswordRequest,
  LoginRequest,
  LoginResponse,
  RefreshTokenRequest,
  StudentRegisterData,
  StudentRegisterRequest,
} from '@/types/auth'

/**
 * 学生注册
 * POST /auth/student/register
 */
export function registerStudent(
  data: StudentRegisterRequest,
): Promise<ApiResponse<StudentRegisterData>> {
  return request.post('/auth/student/register', data) as unknown as Promise<
    ApiResponse<StudentRegisterData>
  >
}

/**
 * 统一登录（学生 / 教师）
 * POST /auth/login
 * @param data 学生传 { class_code, student_name, student_number, password }；教师传 { account, password }
 */
export function login(data: LoginRequest): Promise<ApiResponse<LoginResponse>> {
  return request.post('/auth/login', data) as unknown as Promise<ApiResponse<LoginResponse>>
}

/**
 * 刷新令牌
 * POST /auth/refresh
 */
export function refreshToken(
  data: RefreshTokenRequest,
): Promise<ApiResponse<LoginResponse>> {
  return request.post('/auth/refresh', data) as unknown as Promise<ApiResponse<LoginResponse>>
}

/**
 * 注销
 * POST /auth/logout
 * 需携带 Authorization 头（请求拦截器已自动注入）
 * OpenAPI 未定义 data 字段，返回 ApiResponse（data 可选）
 */
export function logout(): Promise<ApiResponse> {
  return request.post('/auth/logout') as unknown as Promise<ApiResponse>
}

/**
 * 修改密码
 * PUT /auth/password
 * 需携带 Authorization 头
 */
export function changePassword(data: ChangePasswordRequest): Promise<ApiResponse> {
  return request.put('/auth/password', data) as unknown as Promise<ApiResponse>
}
