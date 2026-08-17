// 班级模块类型定义（对应 OpenAPI 教师-班级 schemas）

/** 班级状态（对应 OpenAPI Class.status enum） */
export type ClassStatus = 'active' | 'inactive'

/** 班级列表查询参数（GET /teacher/classes） */
export interface ClassListParams {
  /** 按状态筛选：active / inactive / all */
  status?: 'active' | 'inactive' | 'all'
}

/** 班级信息（对应 OpenAPI Class schema，GET /teacher/classes 响应元素） */
export interface ClassInfo {
  id: number
  name: string
  /** 班级码（学生注册时使用） */
  class_code: string
  status: ClassStatus
  /** 学生人数 */
  student_count: number
  /** 创建时间 ISO 8601 */
  created_at: string
}

/** 创建班级请求（POST /teacher/classes） */
export interface CreateClassRequest {
  name: string
}

/**
 * 班级学生信息（GET /teacher/classes/{id}/students 响应元素）
 * ⚠️ OpenAPI 未定义此响应 schema，字段根据 StudentProgress schema 推断
 */
export interface ClassStudent {
  student_id: number
  name: string
  student_number: string
  /** 是否脱敏（教师端默认脱敏） */
  masked: boolean
}
