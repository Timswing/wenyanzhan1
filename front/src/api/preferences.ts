import { request } from './request'

export interface UserPreferences {
  id: number
  user_id: number
  theme: 'light' | 'dark' | 'auto'
  font_size: 'small' | 'medium' | 'large'
  daily_goal: number
  notification_enabled: boolean
  tts_speed: number
  tts_autoplay: boolean
}

export const getPreferences = () =>
  request.get('/preferences')

export const updatePreferences = (data: Partial<UserPreferences>) =>
  request.put('/preferences', data)

export const resetPreferences = () =>
  request.post('/preferences/reset')
