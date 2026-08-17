// 复习任务模块类型定义（对应后端 ReviewTasks 实体 / ReviewController 联调）

/** 复习任务状态（后端 ReviewTasks.statusStr 字符串枚举） */
export type ReviewTaskStatus = 'pending' | 'completed' | 'expired' | 'cancelled'

/** 复习对象类型（后端 ReviewTasks.objectType） */
export type ReviewObjectType = 'word' | 'article' | 'question' | 'knowledge_point'

/** 复习任务（GET /review/tasks 响应元素，对应后端 ReviewTasks 实体） */
export interface ReviewTask {
  id: number
  /** 对象类型：word/article/question/knowledge_point */
  object_type?: ReviewObjectType
  /** 对象ID（词条/篇目/题目ID） */
  object_id?: number
  /** 状态：整数 0-待办 1-完成 2-过期 3-取消；或字符串枚举 status */
  status: number | ReviewTaskStatus
  /** 状态（字符串枚举，后端 statusStr） */
  status_str: ReviewTaskStatus
  /** 任务内容摘要（学生端展示用，可能缺省） */
  content?: string
  /** 复习间隔（天，学生端展示用） */
  interval_days?: number
  /** 下次复习时间 ISO 8601 */
  next_review_at?: string
  /** 到期时间 ISO 8601（后端 dueAt） */
  due_at?: string
  /** 优先级 */
  priority?: number
  /** 来源 */
  source?: string
  /** 完成时间 ISO 8601 */
  completed_at?: string
  /** 创建时间 ISO 8601 */
  created_at?: string
}

/** 完成任务请求（POST /review/tasks/{id}/answer） */
export interface ReviewTaskAnswerRequest {
  /** 用户是否答对（占用，后端骨架只更新状态） */
  correct?: boolean
}