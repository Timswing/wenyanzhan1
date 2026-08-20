// 挖空规则管理 API（教师端内容发布 · 戊-任务6）
// 对应后端：ClozeRulesController（/cloze-rules）

import { request } from '@/api/request'
import type { ApiResponse } from '@/types'

export interface ClozeRule {
  id?: number
  article_id?: number
  sentence_id?: number
  /** 冗余句子原文（join article_sentences） */
  sentence_text?: string
  /** 1-关键字 2-词组 3-整句 */
  cloze_type?: number
  position?: string
  answer?: string
  hint?: string
  status?: number
  content_version?: number
}

export interface ClozeRulePage {
  records: ClozeRule[]
  total: number
  page: number
  size: number
}

/**
 * 挖空规则分页（可按篇目过滤）
 * GET /cloze-rules?article_id=&page=&size=
 */
export function getClozeRules(params: {
  article_id?: number
  page?: number
  size?: number
}): Promise<ApiResponse<ClozeRulePage>> {
  return request.get('/cloze-rules', { params }) as unknown as Promise<ApiResponse<ClozeRulePage>>
}

/**
 * 新建挖空规则
 * POST /cloze-rules
 */
export function createClozeRule(data: {
  article_id: number
  sentence_id: number
  cloze_type: number
  position?: string
  answer: string
  hint?: string
}): Promise<ApiResponse<ClozeRule>> {
  return request.post('/cloze-rules', data) as unknown as Promise<ApiResponse<ClozeRule>>
}

/**
 * 更新挖空规则
 * PUT /cloze-rules/{id}
 */
export function updateClozeRule(
  id: number,
  data: {
    article_id?: number
    sentence_id?: number
    cloze_type?: number
    position?: string
    answer?: string
    hint?: string
  },
): Promise<ApiResponse<ClozeRule>> {
  return request.put(`/cloze-rules/${id}`, data) as unknown as Promise<ApiResponse<ClozeRule>>
}

/**
 * 删除挖空规则（逻辑删除）
 * DELETE /cloze-rules/{id}
 */
export function deleteClozeRule(id: number): Promise<ApiResponse<void>> {
  return request.delete(`/cloze-rules/${id}`) as unknown as Promise<ApiResponse<void>>
}
