// 词汇模块类型定义（对齐后端 Words/WordMeanings/Units 实体）

/** 词条义项（后端 WordMeanings 实体） */
export interface WordMeaning {
  id: number
  /** 释义 */
  meaning: string
  /** 例句原文 */
  example: string
  /** 例句译文（教师端用 translation；学生端兼容 example_translation 别名） */
  translation?: string
  /** 例句译文（学生端别名，与 translation 并存；后端/接口可能返回此字段） */
  example_translation?: string
  /** 标签（通假 / 古今异义 / 词类活用等；教师端用字符串 meaning_tag，学生端用数组 tags） */
  meaning_tag?: string
  /** 标签数组（学生端别名，与 meaning_tag 并存） */
  tags?: string[]
  /** 义项顺序 */
  meaning_seq?: number
  /** 出处 */
  source?: string
}

/** 词条（后端 Words 实体；search 列表不嵌套 meanings，详情 /words/{id} 才带） */
export interface Word {
  id: number
  /** 词条 */
  word: string
  /** 读音 */
  pinyin?: string
  /** 词条类型：1-实词 2-虚词 */
  word_type?: number
  /** 词性：名/动/形/介/连/助 */
  part_of_speech?: string
  /** 所属单元ID */
  unit_id?: number
  /** 状态：0-草稿 1-发布 2-下线 */
  status: number
  /** 场景配图（学生端展示用，可能缺省） */
  scene_image?: string
  /** 难度：1-5 */
  difficulty?: number
  /** 义项（仅详情接口填充） */
  meanings?: WordMeaning[]
  created_at?: string
  updated_at?: string
}

/** 单元（后端 Units 实体，GET /units 返回数组） */
export interface Unit {
  id: number
  /** 单元名称 */
  name: string
  /** 排序序号 */
  sequence?: number
  /** 状态：数字 1-已发布；或字符串枚举 draft/published/archived */
  status: number | 'draft' | 'published' | 'archived'
  /** 单元单词数（仪表盘展示，后端可能返回） */
  word_count?: number
  created_at?: string
}

/** 搜索词条查询参数（GET /words/search） */
export interface WordSearchParams {
  /** 搜索关键字 */
  keyword?: string
  /** 按词性筛选 */
  part_of_speech?: string
  /** 按单元筛选 */
  unit_id?: number
  /** 页码（默认1） */
  page?: number
  /** 每页条数（默认20） */
  page_size?: number
}

// ---------- 闯关题组（OpenAPI 词汇学习 tag） ----------

/** 题型（后端 Questions.question_type：single_choice 等；前端按语义展示） */
export type QuizQuestionType = 'meaning' | 'context' | 'function' | 'single_choice' | 'multi_choice' | 'translation' | 'punctuation' | string

/** 选项（对应 OpenAPI QuizQuestion.options 元素） */
export interface QuizOption {
  key: string
  text: string
}

/** 题目（对应 OpenAPI QuizQuestion schema） */
export interface QuizQuestion {
  id: number
  question_type: QuizQuestionType
  /** 题干 */
  stem: string
  options: QuizOption[]
  /** 是否已作答 */
  answered: boolean
}

/** 题组（对应 OpenAPI QuizSet schema，POST /quiz/sets 响应） */
export interface QuizSet {
  /** 题组ID（字符串） */
  id: string
  unit_id: number
  /** 总题数 */
  total: number
  /** 已答题数 */
  answered: number
  questions: QuizQuestion[]
}

/** 生成题组请求（POST /quiz/sets） */
export interface CreateQuizSetRequest {
  unit_id: number
  /** 题目数量，默认10 */
  question_count?: number
}

/** 提交闯关答案请求（对应 OpenAPI QuizSubmitRequest schema） */
export interface QuizSubmitRequest {
  /** question_id → 答案 映射 */
  answers: Record<string, string>
}

/** 单题判定结果（对应 OpenAPI QuizResult.results 元素） */
export interface QuizResultItem {
  question_id: number
  correct: boolean
  answer: string
  explanation: string
}

/** 闯关结算（对应 OpenAPI QuizResult schema，POST /quiz/sets/{id}/answers 响应） */
export interface QuizResult {
  set_id: string
  correct_count: number
  total_count: number
  /** 正确率 */
  accuracy: number
  /** 是否通过（默认 ≥80%） */
  passed: boolean
  results: QuizResultItem[]
}
