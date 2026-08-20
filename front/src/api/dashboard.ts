import { request } from './request'

/** 复习任务项 */
export interface ReviewTask {
  id: number
  title: string
  type: 'vocab' | 'article' | 'quiz'
  status: 'urgent' | 'pending'
  due_at: string // ISO 8601 UTC: yyyy-MM-dd'T'HH:mm:ss'Z'
  article_id?: number
}

/** 学习进度百分比（0~100） */
export interface DashboardProgress {
  vocab: number
  recite: number
  quiz: number
}

/** Dashboard 汇总数据（snake_case 对齐后端契约） */
export interface DashboardData {
  today_review_count: number // 今日待复习数
  today_learned_words: number // 今日已学词数
  total_mastered: number // 总掌握词数
  total_words: number // 总词数
  streak_days: number // 连续学习天数
  today_minutes: number // 今日学习时长（分钟）
  pending_units: number // 待闯关单元数
  article_completed: number // 篇章已完成数
  article_total: number // 篇章总数
  review_tasks: ReviewTask[] // 复习任务列表
  progress: DashboardProgress // 三维度进度百分比
}

/** GET /me/dashboard —— 当前用户首页汇总数据 */
export const getDashboard = () => request.get<DashboardData>('/me/dashboard')