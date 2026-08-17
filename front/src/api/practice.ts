// 独立刷题模块 API（配合 future 后端 PracticeController 联调）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import type {
  CreatePracticeSessionRequest,
  PracticeAnswerRequest,
  PracticeAttemptResult,
  PracticeQuestion,
  PracticeSession,
  PracticeSubmitRequest,
} from '@/types/practice'

/**
 * 创建练习会话
 * POST /practice/sessions
 */
export function createPracticeSession(
  data?: CreatePracticeSessionRequest,
): Promise<ApiResponse<PracticeSession>> {
  return request.post('/practice/sessions', data ?? {}) as unknown as Promise<
    ApiResponse<PracticeSession>
  >
}

/**
 * 拉取会话题目
 * GET /practice/sessions/{id}/questions
 */
export function getPracticeQuestions(
  sessionId: number,
): Promise<ApiResponse<PracticeQuestion[]>> {
  return request.get(`/practice/sessions/${sessionId}/questions`) as unknown as Promise<
    ApiResponse<PracticeQuestion[]>
  >
}

/**
 * 提交单题作答，返回判定结果
 * POST /practice/sessions/{id}/answers
 */
export function submitPracticeAnswer(
  sessionId: number,
  data: PracticeAnswerRequest,
): Promise<ApiResponse<PracticeAttemptResult>> {
  return request.post(`/practice/sessions/${sessionId}/answers`, data) as unknown as Promise<
    ApiResponse<PracticeAttemptResult>
  >
}

/**
 * 交卷
 * POST /practice/sessions/{id}/submit
 */
export function submitPracticeSession(
  sessionId: number,
  data?: PracticeSubmitRequest,
): Promise<ApiResponse> {
  return request.post(
    `/practice/sessions/${sessionId}/submit`,
    data ?? {},
  ) as unknown as Promise<ApiResponse>
}