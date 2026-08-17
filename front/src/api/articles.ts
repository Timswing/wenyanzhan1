import { request } from './request'
import type { ApiResponse } from '@/types'

export interface Article {
  id: number
  title: string
  author: string
  content: string
  unit: string
  difficulty: 'easy' | 'medium' | 'hard'
  created_at: string
}

export interface ArticleListParams {
  page?: number
  page_size?: number
  unit?: string
  difficulty?: string
  keyword?: string
}

export const getArticleList = (params?: ArticleListParams) =>
  request.get('/articles', { params })

/* ---------- 教师端 · 篇目管理（/api/articles CRUD，Jackson snake_case） ---------- */

/** 篇目行（GET /articles 列表项） */
export interface ArticleRow {
  id: number
  title: string
  author: string
  dynasty: string
  /** 出处 */
  source: string
  /** 0-草稿 1-已发布 2-已下线 */
  status: number
  content_version: number
  created_at: string
  updated_at: string
}

export interface ArticlePage {
  items: ArticleRow[]
  total: number
  page: number
  page_size: number
}

/**
 * 篇目分页列表（教师内容管理）
 * GET /articles?page=&page_size=&keyword=
 */
export function getArticlePage(params: { page?: number; page_size?: number; keyword?: string }):
  Promise<ApiResponse<ArticlePage>> {
  return request.get('/articles', { params }) as unknown as Promise<ApiResponse<ArticlePage>>
}

/**
 * 新建篇目
 * POST /articles，request_id 为表非空字段，前端生成
 */
export function createArticleItem(data: {
  title: string
  author?: string
  dynasty?: string
  source?: string
  status?: number
}): Promise<ApiResponse<void>> {
  return request.post('/articles', {
    ...data,
    request_id: `pub-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
  }) as unknown as Promise<ApiResponse<void>>
}

/**
 * 更新篇目状态（发布/下架）
 * PUT /articles（按 body.id 更新非空字段）
 */
export function updateArticleStatus(id: number, status: number): Promise<ApiResponse<void>> {
  return request.put('/articles', { id, status }) as unknown as Promise<ApiResponse<void>>
}

/**
 * 删除篇目（软删除）
 * DELETE /articles/{id}
 */
export function deleteArticleItem(id: number): Promise<ApiResponse<void>> {
  return request.delete(`/articles/${id}`) as unknown as Promise<ApiResponse<void>>
}
