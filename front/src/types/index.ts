// 全局通用类型定义

/** 用户身份：学生 / 教师 */
export type Role = 'student' | 'teacher'

/**
 * 统一 API 响应结构（对应 OpenAPI ApiResponse schema）
 * 注意：OpenAPI 中 data 不在 required 列表，此处标记为可选
 */
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data?: T
  request_id: string
}
