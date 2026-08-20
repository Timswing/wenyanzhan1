// 题库与题目管理 API（教师端内容发布 · 戊-任务1）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）
// 对应后端：QuestionBanksController（/question-banks）、QuestionsController（/questions）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'

/* ==================== 题库 ==================== */

export interface QuestionBank {
  id: number
  name: string
  /** 1-单元闯关 2-独立刷题 3-专项 4-错题重练 */
  bank_type?: number
  unit_id?: number
  /** 0-草稿 1-发布 2-下线 */
  status?: number
  content_version?: number
  created_at?: string
  updated_at?: string
}

export interface QuestionBankPage {
  items: QuestionBank[]
  total: number
  page: number
  page_size: number
}

/**
 * 题库分页
 * GET /question-banks/page
 */
export function getQuestionBankPage(params: {
  page?: number
  page_size?: number
  bank_type?: number
  unit_id?: number
  status?: number
}): Promise<ApiResponse<QuestionBankPage>> {
  return request.get('/question-banks/page', { params }) as unknown as Promise<
    ApiResponse<QuestionBankPage>
  >
}

/**
 * 新建题库
 * POST /question-banks
 */
export function createQuestionBank(data: Partial<QuestionBank>): Promise<ApiResponse<void>> {
  return request.post('/question-banks', data) as unknown as Promise<ApiResponse<void>>
}

/**
 * 更新题库（发布/下架/改名）
 * PUT /question-banks
 */
export function updateQuestionBank(data: Partial<QuestionBank>): Promise<ApiResponse<void>> {
  return request.put('/question-banks', data) as unknown as Promise<ApiResponse<void>>
}

/**
 * 删除题库（软删除）
 * DELETE /question-banks/{id}
 */
export function deleteQuestionBank(id: number): Promise<ApiResponse<void>> {
  return request.delete(`/question-banks/${id}`) as unknown as Promise<ApiResponse<void>>
}

/* ==================== 题目 ==================== */

export interface QuestionOption {
  /** 选项文本 */
  text: string
  /** 是否正确答案：1-是 0-否 */
  is_correct?: number
}

export interface QuestionRow {
  id: number
  bank_id?: number
  unit_id?: number
  article_id?: number
  knowledge_point_id?: number
  question_type?: string
  answer_type?: number
  stem: string
  answer?: string
  answer_regex?: string
  answer_key?: string
  analysis?: string
  difficulty?: number
  status?: number
  content_version?: number
  created_at?: string
  updated_at?: string
}

export interface QuestionDetail extends QuestionRow {
  options?: (QuestionOption & { id?: number; sequence?: number; option_text?: string })[]
}

export interface QuestionPage {
  items: QuestionRow[]
  total: number
  page: number
  page_size: number
}

/**
 * 题目分页
 * GET /questions/page
 */
export function getQuestionPage(params: {
  page?: number
  page_size?: number
  bank_id?: number
  unit_id?: number
  question_type?: string
  difficulty?: number
  status?: number
}): Promise<ApiResponse<QuestionPage>> {
  return request.get('/questions/page', { params }) as unknown as Promise<ApiResponse<QuestionPage>>
}

/**
 * 题目详情（含选项）
 * GET /questions/{id}
 */
export function getQuestionDetail(id: number): Promise<ApiResponse<QuestionDetail>> {
  return request.get(`/questions/${id}`) as unknown as Promise<ApiResponse<QuestionDetail>>
}

/**
 * 新建题目（含选项）
 * POST /questions
 */
export function createQuestion(data: {
  bank_id?: number
  unit_id?: number
  question_type?: string
  answer_type?: number
  stem: string
  answer?: string
  analysis?: string
  difficulty?: number
  status?: number
  options?: QuestionOption[]
}): Promise<ApiResponse<number>> {
  return request.post('/questions', data) as unknown as Promise<ApiResponse<number>>
}

/**
 * 更新题目（含选项重建）
 * PUT /questions
 */
export function updateQuestion(data: {
  id: number
  bank_id?: number
  unit_id?: number
  question_type?: string
  answer_type?: number
  stem?: string
  answer?: string
  analysis?: string
  difficulty?: number
  status?: number
  options?: QuestionOption[]
}): Promise<ApiResponse<void>> {
  return request.put('/questions', data) as unknown as Promise<ApiResponse<void>>
}

/**
 * 删除题目（软删除）
 * DELETE /questions/{id}
 */
export function deleteQuestion(id: number): Promise<ApiResponse<void>> {
  return request.delete(`/questions/${id}`) as unknown as Promise<ApiResponse<void>>
}
