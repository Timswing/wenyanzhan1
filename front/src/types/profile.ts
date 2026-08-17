// 个人中心 / 偏好设置类型定义（配合 future 后端 UserPreferencesController 联调）

/** 字号语义枚举（后端 Integer 1-5 映射） */
export type FontSize = 'xs' | 'sm' | 'md' | 'lg' | 'xl'

/** 主题语义枚举 */
export type ThemeMode = 'light' | 'dark'

/** 用户偏好设置（GET/PUT /me/preferences） */
export interface UserPreferences {
  /** 字号：xs / sm / md / lg / xl */
  font_size: FontSize
  /** 主题：light / dark */
  theme: ThemeMode
  /** 夜间模式 */
  night_mode: boolean
  /** 跟随系统 */
  follow_system: boolean
}