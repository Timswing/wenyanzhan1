// 篇目模块 API（GET /articles、GET /articles/{id}/view）
// 复用 @/api/request 的 axios 实例（响应拦截器已剥离为 response.data）

import { request } from '@/api/request'
import type { PageResult } from '@/api/request'
import type { ApiResponse } from '@/types'
import type { Article, ArticleDetail } from '@/types/recitation'

/**
 * 获取篇目列表（分页）
 * GET /articles?page=&page_size=
 */
export function getArticleList(
  params: { page?: number; page_size?: number; keyword?: string },
): Promise<ApiResponse<PageResult<Article>>> {
  return request.get('/articles', { params }) as unknown as Promise<
    ApiResponse<PageResult<Article>>
  >
}

/**
 * 获取篇目详情（嵌套段落 + 句子）
 * GET /articles/{id}/view
 */
export function getArticleDetail(articleId: number): Promise<ApiResponse<ArticleDetail>> {
  return request.get(`/articles/${articleId}/view`) as unknown as Promise<
    ApiResponse<ArticleDetail>
  >
}