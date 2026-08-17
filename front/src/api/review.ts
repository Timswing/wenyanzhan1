// 复习任务模块 API（配合 future 后端 ReviewController 联调）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type { ReviewTask, ReviewTaskAnswerRequest } from '@/types/review'

/**
 * 获取今日复习任务列表
 * GET /review/tasks
 */
export function getReviewTasks(): Promise<ApiResponse<ReviewTask[]>> {
  return request.get('/review/tasks') as unknown as Promise<ApiResponse<ReviewTask[]>>
}

/**
 * 完成单个复习任务
 * POST /review/tasks/{id}/answer
 */
export function answerReviewTask(
  taskId: number,
  data?: ReviewTaskAnswerRequest,
): Promise<ApiResponse> {
  return request.post(
    `/review/tasks/${taskId}/answer`,
    data ?? {},
  ) as unknown as Promise<ApiResponse>
}

/**
 * 刷新复习任务（后端骨架取占位任务）
 * POST /review/tasks/refresh
 */
export function refreshReviewTasks(): Promise<ApiResponse<ReviewTask[]>> {
  return request.post('/review/tasks/refresh') as unknown as Promise<ApiResponse<ReviewTask[]>>
}