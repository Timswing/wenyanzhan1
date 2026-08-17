// 篇目模块类型定义（对应后端 ArticlesController / ArticleDetailDTO 联调）

/** 篇目列表项（GET /articles 响应元素，对应后端 Articles 实体） */
export interface Article {
  id: number
  /** 标题 */
  title: string
  /** 作者 */
  author?: string
  /** 朝代 */
  dynasty?: string
  /** 出处 */
  source?: string
  /** 简介（后端字段 introduction） */
  introduction?: string
  /** 列表卡片摘要（视图兼容别名，可能与 introduction 相同） */
  summary?: string
  /** 状态：0-草稿 1-发布 2-下线 */
  status?: number
  /** 发布状态：0-未发布 1-已发布 */
  publishedStatus?: number
  /** 内容版本号 */
  contentVersion?: number
  createdAt?: string
  updatedAt?: string
}

/** 篇目段落（GET /articles/{id}/view sections 元素，对应后端 SectionVO） */
export interface ArticleSection {
  /** 段落ID（后端 sectionId） */
  sectionId: number
  /** 视图兼容别名（部分视图访问 sec.id） */
  id?: number
  /** 段落序号（后端 sectionIndex） */
  sectionIndex?: number
  /** 段落标题（后端 sectionTitle，可为空） */
  sectionTitle?: string
  /** 视图兼容别名（部分视图访问 sec.title） */
  title?: string
  /** 段落内的句子 */
  sentences: ArticleSentence[]
}

/** 篇目句子（对应后端 SentenceVO） */
export interface ArticleSentence {
  /** 句子ID（后端 sentenceId） */
  sentenceId: number
  /** 视图兼容别名（部分视图访问 sentence.id） */
  id?: number
  /** 原文文本（后端 originalText） */
  originalText: string
  /** 视图兼容别名（部分视图访问 sentence.text） */
  text?: string
  /** 译文 */
  translation?: string
  /** 注释/注解 */
  annotation?: string
  /** 句子序号（后端 sentenceIndex） */
  sentenceIndex?: number
}

/** 篇目详情（GET /articles/{id}/view 响应，对应后端 ArticleDetailDTO） */
export interface ArticleDetail extends Article {
  /** 段落列表（每段含句子数组） */
  sections: ArticleSection[]
}

/** 填空练习 · TTS 朗读段落 */
export interface ArticleParagraph {
  id: number
  original: string
}

/** 填空练习 · 挖空块 */
export interface RecitationBlank {
  id: number
  /** 正确答案 */
  answer: string
  /** 提示（通常为字数） */
  hint?: string
  /** 所属句子ID */
  sentence_id?: number
}

/** 填空练习 · 句子片段（普通文本 或 挖空块，二选一） */
export interface RecitationPiece {
  text?: string
  blank?: RecitationBlank
}

/** 填空练习 · 一道挖空题 */
export interface RecitationExercise {
  id: number
  pieces: RecitationPiece[]
}