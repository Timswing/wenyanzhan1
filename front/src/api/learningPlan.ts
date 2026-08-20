import { request } from './request'

// 学习计划 API（【丁-5】接入真实后端）
// 字段 snake_case 对齐后端契约

/** 学习计划 */
export interface LearningPlan {
  daily_minutes: number
  daily_questions: number
  reminder_time: string // HH:mm 格式
  enabled: boolean
}

/** GET /me/learning-plan —— 获取学习计划 */
export function getLearningPlan() {
  return request.get<LearningPlan>('/me/learning-plan')
}

/** PUT /me/learning-plan —— 更新学习计划 */
export function updateLearningPlan(data: LearningPlan) {
  return request.put<LearningPlan>('/me/learning-plan', data)
}