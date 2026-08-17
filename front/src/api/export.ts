// 教师端数据导出 API（对应 /teacher/export/*）
// 复用 @/api/request 的 axios 实例；下载用原生 fetch（避免拦截器剥离响应头）

import { request } from '@/api/request'
import { getToken } from '@/utils/auth'
import type { ApiResponse } from '@/types'

/** 导出任务（后端 ExportJobVO，JSON snake_case 输出） */
export interface ExportJob {
  id: number
  /** 导出类型：班级成绩/错题汇总/学习时长/词汇掌握 */
  type: string
  /** 导出范围说明（班级名或"全部班级"） */
  scope: string
  /** 状态：success / processing / failed */
  status: 'success' | 'processing' | 'failed'
  /** 生成时间 yyyy-MM-dd HH:mm */
  created_at: string
  /** 文件大小文本，如 "48 KB" */
  size: string
  /** 数据行数 */
  rows: number
  file_url: string
}

export const EXPORT_TYPES = ['班级成绩', '错题汇总', '学习时长', '词汇掌握'] as const
export type ExportType = (typeof EXPORT_TYPES)[number]

/**
 * 创建导出任务（后端同步生成 CSV）
 * POST /teacher/export/tasks
 * @param type 导出类型
 * @param scope 'all'（全部班级）或班级ID字符串
 */
export function createExportTask(type: string, scope: string): Promise<ApiResponse<ExportJob>> {
  return request.post('/teacher/export/tasks', { type, scope }) as unknown as Promise<
    ApiResponse<ExportJob>
  >
}

/**
 * 当前操作者导出任务列表（按 id 倒序）
 * GET /teacher/export/tasks
 */
export function getExportTasks(): Promise<ApiResponse<ExportJob[]>> {
  return request.get('/teacher/export/tasks') as unknown as Promise<ApiResponse<ExportJob[]>>
}

/**
 * 下载导出 CSV 文件（原生 fetch 携带 Token，返回 Blob 与文件名）
 * GET /teacher/export/download/{id}
 */
export async function downloadExportFile(id: number): Promise<{ blob: Blob; filename: string }> {
  const token = getToken()
  const resp = await fetch(`/api/teacher/export/download/${id}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  if (!resp.ok) {
    throw new Error(`下载失败（${resp.status}）`)
  }
  const blob = await resp.blob()
  const disposition = resp.headers.get('content-disposition') || ''
  const m = disposition.match(/filename\*?=(?:UTF-8''|")?([^";]+)/i)
  let filename = `export_${id}.csv`
  if (m) {
    try {
      filename = decodeURIComponent(m[1].replace(/"/g, ''))
    } catch {
      filename = m[1].replace(/"/g, '')
    }
  }
  return { blob, filename }
}

/** 触发浏览器下载 */
export function triggerDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}