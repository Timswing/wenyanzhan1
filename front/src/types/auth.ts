// 认证模块类型定义（对应 OpenAPI 认证模块 schemas）

/** API 层用户身份（含管理员，比全局 Role 多 admin） */
export type ApiRole = 'student' | 'teacher' | 'admin'

/** 学生注册请求（POST /auth/student/register、POST /auth/login 学生端） */
export interface StudentRegisterRequest {
  /** 班级码（教师创建班级时生成） */
  class_code: string
  /** 学生姓名 */
  student_name: string
  /** 学号（班级内唯一） */
  student_number: string
  /** 密码（至少6位） */
  password: string
}

/** 学生登录请求（POST /auth/login 学生端：后端仅按学号+密码登录） */
export interface StudentLoginRequest {
  /** 学号 */
  student_number: string
  /** 密码 */
  password: string
}

/** 教师登录请求（POST /auth/login 教师端：后端暂不支持 account，教师同样用学号登录） */
export interface TeacherLoginRequest {
  /** 教师账号 */
  account: string
  /** 密码 */
  password: string
}

/** 统一登录请求（学生 / 教师） */
export type LoginRequest = StudentLoginRequest | TeacherLoginRequest

/** 登录响应数据（POST /auth/login 成功后返回，与后端 LoginResponse 一致） */
export interface LoginResponse {
  /** 访问令牌（JWT） */
  token: string
  /** 用户ID */
  user_id: number
  /** 用户身份：1=学生 2=教师 3=管理员 */
  role: number
  /** 学生姓名 / 教师姓名 */
  student_name: string
}

/** 刷新令牌请求（POST /auth/refresh） */
export interface RefreshTokenRequest {
  refresh_token: string
}

/** 学生注册响应数据 */
export interface StudentRegisterData {
  user_id: number
  class_id: number
}

/** 修改密码请求（PUT /auth/password） */
export interface ChangePasswordRequest {
  old_password: string
  new_password: string
}
