import { request } from './request'
import type { ApiResponse } from '@/types'

export interface PracticeSession {
  id: number
  mode: 'sequential' | 'random' | 'special' | 'wrong'
  total_questions: number
  correct_count: number
  duration: number
  created_at: string
}

export interface PracticeSubmitResult {
  is_correct: boolean
  correct_answer: string
  explanation: string
}

/** 练习题面（后端返回，不含正确答案；提交后由 submitPracticeAnswer 返回判分） */
export interface PracticeQuestion {
  question_id: number
  stem: string
  options: { key: string; text: string }[]
  unit_name?: string
  topic?: string
  is_wrong?: boolean
}

/** 会话详情（含题面快照，用于断点续答恢复） */
export interface PracticeSessionDetail {
  id: number
  mode: 'sequential' | 'random' | 'special' | 'wrong'
  total_questions: number
  correct_count: number
  duration: number
  created_at: string
  questions: PracticeQuestion[]
  answered?: number
}

export const getPracticeHistory = (params?: { page?: number; page_size?: number }) =>
  request.get('/practice/history', { params })

export const getPracticeSession = (id: number): Promise<ApiResponse<PracticeSessionDetail>> =>
  request.get(`/practice/sessions/${id}`) as unknown as Promise<ApiResponse<PracticeSessionDetail>>

export const startPractice = (data: { mode: string; topic?: string }) =>
  request.post('/practice/start', data)

/**
 * 创建练习会话（四模式由后端 mode 分流，返回题面快照）
 * POST /practice/sessions
 * @param data bank_id + question_count + mode + unit_id?(专项模式)
 */
export function createPracticeSession(data: {
  bank_id: number
  question_count: number
  mode: 'sequential' | 'random' | 'special' | 'wrong'
  unit_id?: number
}): Promise<ApiResponse<PracticeSessionDetail>> {
  return request.post('/practice/sessions', data) as unknown as Promise<
    ApiResponse<PracticeSessionDetail>
  >
}

export const submitPracticeAnswer = (sessionId: number, questionId: number, answer: string) =>
  request.post(`/practice/sessions/${sessionId}/answers`, { question_id: questionId, answer })

export const finishPractice = (sessionId: number) =>
  request.post(`/practice/sessions/${sessionId}/finish`)

export const deletePracticeSession = (id: number) =>
  request.delete(`/practice/sessions/${id}`)