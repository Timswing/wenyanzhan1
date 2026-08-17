// 词汇模块 API（对应 OpenAPI /units、/words/*、/quiz/* 路径，tags: [词汇学习]）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { PageResult } from '@/api/request'
import type { ApiResponse } from '@/types'
import type {
  CreateQuizSetRequest,
  QuizResult,
  QuizSet,
  QuizSubmitRequest,
  Unit,
  Word,
  WordMeaning,
  WordSearchParams,
} from '@/types/vocabulary'

/**
 * 获取单元列表
 * GET /units
 */
export function getUnits(): Promise<ApiResponse<Unit[]>> {
  return request.get('/units') as unknown as Promise<ApiResponse<Unit[]>>
}

/**
 * 获取词条详情
 * GET /words/{id}
 * @param wordId 词条ID
 */
export function getWordDetail(wordId: number): Promise<ApiResponse<Word>> {
  return request.get(`/words/${wordId}`) as unknown as Promise<ApiResponse<Word>>
}

/**
 * 搜索词条
 * GET /words/search
 * @param params 搜索参数（keyword / part_of_speech / unit_id / page / page_size）
 */
export function searchWords(
  params: WordSearchParams,
): Promise<ApiResponse<PageResult<Word>>> {
  return request.get('/words/search', { params }) as unknown as Promise<
    ApiResponse<PageResult<Word>>
  >
}

/**
 * 标记词条已学习
 * POST /words/{id}/learn
 * @param wordId 词条ID
 */
export function markWordLearned(wordId: number): Promise<ApiResponse> {
  return request.post(`/words/${wordId}/learn`) as unknown as Promise<ApiResponse>
}

/* ---------- 教师端 · 词条 / 义项管理（/words、/word-meanings CRUD，Jackson snake_case） ---------- */

/**
 * 新建词条
 * POST /words（request_id 为表非空字段，前端生成）
 */
export function createWord(data: {
  word: string
  pinyin?: string
  /** 1-实词 2-虚词 */
  word_type?: number
  part_of_speech?: string
  unit_id?: number
  /** 0-草稿 1-发布 2-下线 */
  status?: number
}): Promise<ApiResponse<number>> {
  return request.post('/words', {
    ...data,
    request_id: `tword-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
  }) as unknown as Promise<ApiResponse<number>>
}

/**
 * 更新词条（按 body.id 更新非空字段）
 * PUT /words
 */
export function updateWord(data: Partial<Word>): Promise<ApiResponse> {
  return request.put('/words', data) as unknown as Promise<ApiResponse>
}

/**
 * 删除词条（软删除，status=2 下线）
 * DELETE /words/{id}
 */
export function deleteWord(id: number): Promise<ApiResponse> {
  return request.delete(`/words/${id}`) as unknown as Promise<ApiResponse>
}

/**
 * 新建义项
 * POST /word-meanings
 */
export function createWordMeaning(data: {
  word_id: number
  meaning_seq?: number
  meaning: string
  example?: string
  translation?: string
  source?: string
  meaning_tag?: string
}): Promise<ApiResponse> {
  return request.post('/word-meanings', data) as unknown as Promise<ApiResponse>
}

/**
 * 更新义项（按 body.id 更新非空字段）
 * PUT /word-meanings
 */
export function updateWordMeaning(
  data: Partial<WordMeaning> & { id: number },
): Promise<ApiResponse> {
  return request.put('/word-meanings', data) as unknown as Promise<ApiResponse>
}

/**
 * 删除义项
 * DELETE /word-meanings/{id}
 */
export function deleteWordMeaning(id: number): Promise<ApiResponse> {
  return request.delete(`/word-meanings/${id}`) as unknown as Promise<ApiResponse>
}

/**
 * 生成单元闯关题组
 * POST /quiz/sets
 * @param data 单元ID + 题目数量（默认10）
 */
export function createQuizSet(data: CreateQuizSetRequest): Promise<ApiResponse<QuizSet>> {
  return request.post('/quiz/sets', data) as unknown as Promise<ApiResponse<QuizSet>>
}

/**
 * 提交闯关答案
 * POST /quiz/sets/{id}/answers
 * @param quizSetId 题组ID（字符串）
 * @param data 答案映射 { question_id → 答案 }
 */
export function submitQuizAnswers(
  quizSetId: string,
  data: QuizSubmitRequest,
): Promise<ApiResponse<QuizResult>> {
  return request.post(`/quiz/sets/${quizSetId}/answers`, data) as unknown as Promise<
    ApiResponse<QuizResult>
  >
}
