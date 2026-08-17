import { request } from './request'

export interface TTSRequest {
  text: string
  voice?: string
  speed?: number
  pitch?: number
  format?: 'mp3' | 'wav'
}

export interface TTSResponse {
  audio_url: string
  duration: number
  format: string
}

export const synthesize = (data: TTSRequest) =>
  request.post<TTSRequest, TTSResponse>('/tts/synthesize', data)

export const getVoices = () =>
  request.get('/tts/voices')

export const getTTSConfig = () =>
  request.get('/tts/config')

export const updateTTSConfig = (data: Partial<{ speed: number; voice: string; autoplay: boolean }>) =>
  request.put('/tts/config', data)
