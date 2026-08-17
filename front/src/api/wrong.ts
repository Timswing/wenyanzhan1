// 错题本模块 API（配合 future 后端 WrongQuestionsController 联调）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type { WrongQuestion } from '@/types/wrong'

/**
 * 获取错题列表
 * GET /wrong-questions/list
 */
export function getWrongQuestions(): Promise<ApiResponse<WrongQuestion[]>> {
  return request.get('/wrong-questions/list') as unknown as Promise<ApiResponse<WrongQuestion[]>>
}

/**
 * 移除错题
 * DELETE /wrong-questions/{id}
 */
export function deleteWrongQuestion(id: number): Promise<ApiResponse> {
  return request.delete(`/wrong-questions/${id}`) as unknown as Promise<ApiResponse>
}

/**
 * 标记错题已巩固
 * PUT /wrong-questions/{id}/consolidated/{isConsolidated}
 */
export function consolidateWrongQuestion(id: number, isConsolidated = true): Promise<ApiResponse> {
  return request.put(
    `/wrong-questions/${id}/consolidated/${isConsolidated}`,
  ) as unknown as Promise<ApiResponse>
}