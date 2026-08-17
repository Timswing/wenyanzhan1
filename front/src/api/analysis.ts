// 教师端统计报表 API（对应 /teacher/classes/{id}/analysis、/teacher/students/{studentId}）
import { request } from '@/api/request'
import type { ApiResponse } from '@/types'

/* ---------- 薄弱分析 ---------- */
export interface WeakWord {
  rank: number
  word: string
  unit_id: number
  unit_name: string
  error_count: number
  error_rate: number
  trend: 'up' | 'down' | 'flat'
  last_wrong_at: string
}

export interface ErrorSentence {
  rank: number
  sentence: string
  source: string
  article_id: number
  error_count: number
  error_rate: number
  last_wrong_at: string
}

export interface HighFreqWrong {
  rank: number
  stem: string
  unit_id: number
  unit_name: string
  wrong_count: number
  wrong_rate: number
  last_wrong_at: string
}

export interface WeakAnalysis {
  weak_words: WeakWord[]
  error_sentences: ErrorSentence[]
  high_freq_wrong: HighFreqWrong[]
}

/**
 * 班级薄弱分析
 * GET /teacher/classes/{classId}/analysis
 */
export function getClassAnalysis(classId: number): Promise<ApiResponse<WeakAnalysis>> {
  return request.get(`/teacher/classes/${classId}/analysis`) as unknown as Promise<
    ApiResponse<WeakAnalysis>
  >
}

/* ---------- 学生详情 ---------- */
export interface StudentProgress {
  vocab_mastered: number
  vocab_total: number
  recite_completed: number
  recite_total: number
  accuracy: number
  wrong_count: number
  streak_days: number
}

export interface StudentTrajectory {
  id: number
  time: string
  action: string
  detail: string
}

export interface StudentWrong {
  id: number
  stem: string
  my_answer: string
  correct_answer: string
  wrong_count: number
  time: string
}

export interface StudentDetail {
  student_id: number
  name: string
  student_number: string
  class_name: string
  class_id: number
  progress: StudentProgress
  trajectory: StudentTrajectory[]
  wrong_questions: StudentWrong[]
}

/**
 * 学生详情（后端按学生解析其当前班级再校验归属）
 * GET /teacher/students/{studentId}
 */
export function getStudentDetail(studentId: number): Promise<ApiResponse<StudentDetail>> {
  return request.get(`/teacher/students/${studentId}`) as unknown as Promise<
    ApiResponse<StudentDetail>
  >
}

/* ---------- 班级看板 ---------- */
export interface DailyCount {
  /** yyyy-MM-dd */
  date: string
  attempts: number
}

export interface ClassOverview {
  class_id: number
  class_name: string
  class_code: string
  status: 'active' | 'inactive'
  student_count: number
  /** 近 7 日有作答的学生数 */
  active_count: number
  /** 0-100 */
  avg_accuracy: number
  total_attempts: number
  /** 近 7 日每日作答量（已补零，固定 7 项） */
  daily: DailyCount[]
}

/**
 * 名下全部班级看板概览
 * GET /teacher/classes/overview
 */
export function getClassOverviewList(): Promise<ApiResponse<ClassOverview[]>> {
  return request.get('/teacher/classes/overview') as unknown as Promise<
    ApiResponse<ClassOverview[]>
  >
}