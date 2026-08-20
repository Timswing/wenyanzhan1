import { request } from './request'

// TTS 语音朗读模块 API（【丁-3】接入真实后端）
// 字段 snake_case 对齐后端契约

/** TTS 音频资产（按段落） */
export interface TtsAsset {
  asset_id: number
  paragraph_index: number
  audio_url: string
  duration_ms: number
}

/** GET /tts/assets?article_id={articleId} —— 获取篇目分段音频 */
export function getTtsAssets(articleId: number) {
  return request.get<TtsAsset[]>('/tts/assets', { params: { article_id: articleId } })
}

/** POST /tts/play/report —— 上报播放事件，用于学习时长统计 */
export function reportTtsPlayEvent(assetId: number) {
  return request.post('/tts/play/report', { asset_id: assetId })
}