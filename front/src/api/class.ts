// 班级模块 API（对应 OpenAPI /teacher/classes/* 路径，tags: [教师-班级]）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type {
  ClassInfo,
  ClassListParams,
  ClassStatus,
  ClassStudent,
  CreateClassRequest,
} from '@/types/class'

/**
 * 获取班级列表
 * GET /teacher/classes
 * @param params 可选 status 筛选：active / inactive / all
 */
export function getClasses(
  params?: ClassListParams,
): Promise<ApiResponse<ClassInfo[]>> {
  return request.get('/teacher/classes', { params }) as unknown as Promise<
    ApiResponse<ClassInfo[]>
  >
}

/**
 * 创建班级
 * POST /teacher/classes
 * @param data 班级名称
 */
export function createClass(data: CreateClassRequest): Promise<ApiResponse> {
  return request.post('/teacher/classes', data) as unknown as Promise<ApiResponse>
}

/**
 * 获取班级学生名单
 * GET /teacher/classes/{id}/students
 * @param classId 班级ID
 */
export function getClassStudents(
  classId: number,
): Promise<ApiResponse<ClassStudent[]>> {
  return request.get(`/teacher/classes/${classId}/students`) as unknown as Promise<
    ApiResponse<ClassStudent[]>
  >
}

/**
 * 轮换班级码
 * POST /teacher/classes/{id}/rotate-code
 * @param classId 班级ID
 */
export function rotateClassCode(classId: number): Promise<ApiResponse<string>> {
  return request.post(`/teacher/classes/${classId}/rotate-code`) as unknown as Promise<
    ApiResponse<string>
  >
}

/**
 * 重置学生密码
 * POST /teacher/classes/{id}/students/{studentId}/reset-password
 * @param classId 班级ID
 * @param studentId 学生ID
 */
export function resetStudentPassword(
  classId: number,
  studentId: number,
): Promise<ApiResponse<string>> {
  return request.post(
    `/teacher/classes/${classId}/students/${studentId}/reset-password`,
  ) as unknown as Promise<ApiResponse<string>>
}

/**
 * 启停班级 / 更新班级名称
 * PATCH /teacher/classes/{id}
 * @param classId 班级ID
 * @param data { status: 'active' | 'inactive' } 或 { name }
 */
export function updateClass(
  classId: number,
  data: Partial<{ name: string; status: ClassStatus }>,
): Promise<ApiResponse> {
  return request.patch(`/teacher/classes/${classId}`, data) as unknown as Promise<ApiResponse>
}
