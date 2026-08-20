import { request } from './request'

// 学习报告分享 API（【丁-5】骨架，逻辑待后端对接）
// 字段 snake_case 对齐后端契约
// 时间格式：yyyy-MM-dd'T'HH:mm:ss'Z'（UTC），前端用原生 Date 处理

/** 分享链接创建结果 */
export interface ReportShare {
  share_id: number
  share_url: string
  token: string
  expire_at: string // UTC 时间
  valid_days: number
}

/** POST /reports/{reportId}/shares —— 创建分享链接 */
export function createReportShare(reportId: number, validDays: number) {
  return request.post<ReportShare>(`/reports/${reportId}/shares`, { valid_days: validDays })
}

/** DELETE /reports/{reportId}/shares/{shareId} —— 撤销分享 */
export function revokeReportShare(reportId: number, shareId: number) {
  return request.delete(`/reports/${reportId}/shares/${shareId}`)
}

/** GET /shared/reports/{token} —— 获取被分享的报告（访客查看） */
export function getSharedReport(token: string) {
  return request.get<unknown>(`/shared/reports/${token}`)
}