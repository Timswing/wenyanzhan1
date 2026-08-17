import { request } from './request'
import type { ApiResponse } from '@/types'

export interface PracticeReport {
  id: number
  session_id: number
  total: number
  correct: number
  accuracy: number
  duration: number
  mode: string
  created_at: string
}

export interface RecitationReport {
  id: number
  article_id: number
  filled_count: number
  total_blanks: number
  accuracy: number
  duration: number
  created_at: string
}

export const getPracticeReports = (params?: { page?: number; page_size?: number; mode?: string }) =>
  request.get('/reports/practice', { params })

export const getPracticeReport = (id: number) =>
  request.get(`/reports/practice/${id}`)

export const getRecitationReports = (params?: { page?: number; page_size?: number; article_id?: number }) =>
  request.get('/reports/recitation', { params })

export const getRecitationReport = (id: number) =>
  request.get(`/reports/recitation/${id}`)

export const getSummaryReport = () =>
  request.get('/reports/summary')

/* ============================================================
 * 学生统计报表聚合（/report/*，消除 mock）
 * ============================================================ */

export interface PracticeBar {
  label: string
  value: number // 正确率 %
  count: number // 题量
}

export interface PracticeOverview {
  total_questions: number
  avg_accuracy: number
  total_minutes: number
  streak_days: number
}

export interface PracticeReportAgg {
  overview: PracticeOverview
  by_type: PracticeBar[]
  by_knowledge: PracticeBar[]
  by_article: PracticeBar[]
  by_time: PracticeBar[]
}

/** 当前用户训练报告 */
export function getMyPracticeReport(): Promise<ApiResponse<PracticeReportAgg>> {
  return request.get('/report/practice') as unknown as Promise<ApiResponse<PracticeReportAgg>>
}

export interface RecitationStats {
  completion: number
  blank_accuracy: number
  reading_minutes: number
  practice_count: number
}

export interface RecitationError {
  id: number
  sentence: string
  error_blank: string
  correct_answer: string
  error_count: number
}

export interface RecitationSuggestion {
  id: number
  type: string
  title: string
  reason: string
}

export interface RecitationReportAgg {
  article_id: number
  title: string
  author: string
  dynasty: string
  total_chars: number
  stats: RecitationStats
  error_sentences: RecitationError[]
  suggestions: RecitationSuggestion[]
}

/** 当前用户某篇目背诵报告 */
export function getMyRecitationReport(articleId: number): Promise<ApiResponse<RecitationReportAgg>> {
  return request.get(`/report/recitation/${articleId}`) as unknown as Promise<
    ApiResponse<RecitationReportAgg>
  >
}
