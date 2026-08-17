// 错题本模块类型定义（对应后端 WrongQuestionVO / WrongQuestionsController 联调）

/** 错题选项（对应 questions 的解析选项项） */
export interface WrongOption {
  /** 选项编号（A/B/C/D） */
  key: string
  /** 选项文本 */
  text: string
}

/** 错题记录（GET /wrong-questions/list 响应元素，对应后端 WrongQuestionVO） */
export interface WrongQuestion {
  id: number
  /** 关联题目ID */
  question_id: number
  /** 题干（后端 question_content，LEFT JOIN questions.stem） */
  question_content: string
  /** 题目类型：single_choice/multi_choice/translation/punctuation */
  question_type?: string
  /** 选项（后端暂以 String 占位，非数组；后续扩展选项表后可能为 JSON。学生端按 {key,text} 数组渲染） */
  options?: WrongOption[]
  /** 标准答案 */
  correct_answer?: string
  /** 解析 */
  analysis?: string
  /** 答错次数 */
  wrong_count?: number
  /** 答对次数 */
  correct_count?: number
  /** 是否已巩固：0-否 1-是（数字）；或布尔 */
  is_consolidated: number | boolean
  /** 最近答错时间 ISO 8601 */
  last_wrong_at?: string
  /** 创建时间 ISO 8601 */
  created_at?: string
}