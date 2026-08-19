// 独立刷题模块类型定义（配合 future 后端 PracticeController 联调）

/** 创建练习会话请求（POST /practice/sessions） */
export interface CreatePracticeSessionRequest {
  /** 模式：1-顺序 2-随机 3-专项 4-错题重练 */
  mode?: number
  /** 题库ID */
  bank_id?: number
  /** 专项：单元过滤 */
  unit_id?: number
  /** 专项：题型过滤 */
  question_type?: string
  /** 题量，默认 10，上限 50 */
  limit?: number
}

/** 练习会话信息（POST /practice/sessions 响应，对应后端 PracticeSessions 实体） */
export interface PracticeSession {
  id: number
  /** 题库ID */
  bank_id?: number
  /** 模式：1-顺序 2-随机 3-专项 4-错题重练 */
  mode?: number
  /** 会话状态：0-进行中 1-已交卷 2-已删除 */
  status: number
  /** 开始时间 ISO 8601 */
  started_at?: string
  /** 交卷时间 ISO 8601 */
  submitted_at?: string
  /** 创建时间 ISO 8601 */
  created_at?: string
}

/** 后端原始题目选项（未转字母序时的源数据，字段可缺省） */
export interface RawQuestionOption {
  sequence?: number
  option_text?: string
  is_correct?: number
  key?: string
  text?: string
}

/** 练习题目（GET /practice/sessions/{id}/questions 响应元素） */
export interface PracticeQuestion {
  id: number
  /** 会话内题目快照ID（提交作答时必传） */
  session_item_id?: number
  /** 题干 */
  stem: string
  /** 选项列表 */
  options: PracticeOption[]
  /** 题型 */
  question_type?: string
  /** 答题类型：1-客观选择题（可缺省，视图据此判断客观题） */
  answer_type?: number
  /** 是否已作答 */
  answered?: boolean
  /** 参考答案（仅已作答时返回，选择题为选项 key；主观题为文本） */
  answer?: string
  /** 解析（仅已作答时返回） */
  analysis?: string
}

/** 练习题目选项 */
export interface PracticeOption {
  key: string
  text: string
  /** 是否正确项（可缺省，用于推断正确答案） */
  isCorrect?: boolean
}

/** 单题提交请求（POST /practice/sessions/{id}/answers） */
export interface PracticeAnswerRequest {
  /** 会话内题目快照ID（必传） */
  session_item_id: number
  /** 学生作答的选项 key（后端 PracticeAttempts.userAnswer） */
  user_answer: string
  /** 幂等键（必传，建议前端生成 UUID） */
  request_id: string
  /** 单题作答耗时（毫秒，可选） */
  duration_ms?: number
}

/**
 * 单题判定结果（POST /practice/sessions/{id}/answers 响应）
 * 后端返回：is_correct / correct_answer / analysis / question_id
 */
export interface PracticeAttemptResult {
  question_id: number
  /** 是否答对 */
  is_correct: boolean
  /** 正确答案选项 key */
  correct_answer: string
  /** 解析 */
  analysis: string
}

/** 交卷请求（POST /practice/sessions/{id}/submit） */
export interface PracticeSubmitRequest {
  /** 最终得分（可选，后端骨架可能忽略） */
  score?: number
}