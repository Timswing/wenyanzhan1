import { request } from './request'
import type { ApiResponse } from '@/types'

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
