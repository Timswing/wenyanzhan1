import { request } from './request'

// 背诵模块 API（【丁-3】接入真实后端）
// 字段 snake_case 对齐后端契约
// 时间格式：yyyy-MM-dd'T'HH:mm:ss'Z'（UTC），前端用原生 Date 处理

/** 篇章原文段落（用于 TTS 朗读） */
export interface RecitationParagraph {
  original: string
}

/** 背诵用文章详情 */
export interface RecitationArticle {
  article_id: number
  title: string
  dynasty: string
  author: string
  paragraphs: RecitationParagraph[]
}

/** 填空位 */
export interface RecitationBlank {
  blank_id: number
  answer: string
  hint: string
}

/** 题面片段（文本段 或 填空位） */
export interface RecitationPiece {
  text?: string
  blank?: RecitationBlank
}

/** 练习题 */
export interface RecitationExercise {
  exercise_id: number
  pieces: RecitationPiece[]
}

/** createRecitationSession 返回 */
export interface RecitationSession {
  session_id: number
  exercises: RecitationExercise[]
}

/** 提交答案后的判定项 */
export interface RecitationResult {
  blank_id: number
  is_correct: boolean
  correct_answer: string
}

/** GET /recitation/articles/{articleId} —— 背诵用文章详情 */
export function getArticleDetail(articleId: number) {
  return request.get<RecitationArticle>(`/recitation/articles/${articleId}`)
}

/** POST /recitation/session —— 创建背诵会话，返回 session_id + 挖空题面 */
export function createRecitationSession(articleId: number) {
  return request.post<RecitationSession>('/recitation/session', { article_id: articleId })
}

/** POST /recitation/answers —— 提交答案，返回每个空位的判定（is_correct + correct_answer） */
export function submitRecitationAnswers(sessionId: number, answers: Record<number, string>) {
  const payload = Object.entries(answers).map(([blankId, answer]) => ({
    blank_id: Number(blankId),
    answer,
  }))
  return request.post<RecitationResult[]>('/recitation/answers', {
    session_id: sessionId,
    answers: payload,
  })
}