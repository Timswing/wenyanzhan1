/**
 * 本地 Mock 拦截器
 * 原理：替换 axios 实例的 adapter，匹配到 Mock 路由时直接返回构造的响应，
 *       未匹配则透传给原始 adapter（发起真实网络请求）。
 * 无需额外依赖，仅在 dev 模式启用。
 */

import type { AxiosAdapter, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { request } from '@/api/request'
import {
  mockArticleDetails,
  mockArticles,
  mockClassStudents,
  mockClasses,
  mockQuizBank,
  mockStudents,
  mockTeachers,
  mockUnits,
  mockWords,
} from './data'

// ---------- 工具函数 ----------

/** 构造 AxiosResponse */
function makeResponse(
  config: InternalAxiosRequestConfig,
  data: unknown,
  status = 200,
): AxiosResponse {
  return {
    data,
    status,
    statusText: status === 200 ? 'OK' : 'Error',
    headers: {},
    config,
    request: {},
  }
}

/** 构造成功 ApiResponse */
function ok(data: unknown, message = 'OK') {
  return { code: 200, message, data, request_id: `mock-${Date.now()}` }
}

/** 构造错误 ApiResponse（HTTP 非 2xx，触发 axios reject → 响应拦截器 error 分支） */
function fail(code: number, message: string) {
  return { code, message, data: null, request_id: `mock-${Date.now()}` }
}

/** 解析请求体 */
function parseBody(config: InternalAxiosRequestConfig): Record<string, unknown> {
  const raw = config.data
  if (!raw) return {}
  if (typeof raw === 'string') {
    try { return JSON.parse(raw) } catch { return {} }
  }
  return raw as Record<string, unknown>
}

/** 模拟网络延迟 */
function delay(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

// ---------- 路由匹配 ----------

async function matchMock(config: InternalAxiosRequestConfig): Promise<AxiosResponse | null> {
  const url = (config.url || '').replace(/^\/api/, '')
  const method = (config.method || 'get').toLowerCase()

  await delay(200 + Math.random() * 200)

  // ===== 认证模块 =====

  if (method === 'post' && url === '/auth/student/register') {
    const body = parseBody(config)
    const exists = mockStudents.some((s) => s.student_number === body.student_number)
    if (exists) {
      return makeResponse(config, fail(409, '该学号已注册'), 409)
    }
    const newStudent = {
      class_code: body.class_code as string,
      student_name: body.student_name as string,
      student_number: body.student_number as string,
      password: body.password as string,
      user_id: 200 + mockStudents.length + 1,
      class_id: mockClasses.find((c) => c.class_code === body.class_code)?.id ?? 1,
    }
    mockStudents.push(newStudent)
    return makeResponse(config, ok({ user_id: newStudent.user_id, class_id: newStudent.class_id }, '注册成功'))
  }

  if (method === 'post' && url === '/auth/login') {
    const body = parseBody(config)

    // 教师登录（有 account 字段）
    if (body.account) {
      const teacher = mockTeachers.find(
        (t) => t.account === body.account && t.password === body.password,
      )
      if (!teacher) {
        return makeResponse(config, fail(401, '账号或密码错误'), 401)
      }
      return makeResponse(config, ok({
        access_token: `mock-token-${teacher.account}-${Date.now()}`,
        refresh_token: `mock-refresh-${teacher.account}`,
        token_type: 'Bearer',
        expires_in: 7200,
        user_id: teacher.user_id,
        role: 'teacher',
        name: teacher.name,
      }))
    }

    // 学生登录（有 class_code 字段）
    const student = mockStudents.find(
      (s) =>
        s.class_code === body.class_code &&
        s.student_name === body.student_name &&
        s.student_number === body.student_number &&
        s.password === body.password,
    )
    if (!student) {
      return makeResponse(config, fail(401, '班级码、姓名或学号不匹配'), 401)
    }
    return makeResponse(config, ok({
      access_token: `mock-token-${student.student_number}-${Date.now()}`,
      refresh_token: `mock-refresh-${student.student_number}`,
      token_type: 'Bearer',
      expires_in: 7200,
      user_id: student.user_id,
      role: 'student',
      name: student.student_name,
    }))
  }

  if (method === 'post' && url === '/auth/refresh') {
    const body = parseBody(config)
    return makeResponse(config, ok({
      access_token: `mock-token-refreshed-${Date.now()}`,
      refresh_token: body.refresh_token as string,
      token_type: 'Bearer',
      expires_in: 7200,
      user_id: 201,
      role: 'student',
      name: '小明',
    }))
  }

  if (method === 'post' && url === '/auth/logout') {
    return makeResponse(config, ok(null, '已注销'))
  }

  if (method === 'put' && url === '/auth/password') {
    return makeResponse(config, ok(null, '密码修改成功'))
  }

  // ===== 班级模块 =====

  if (method === 'get' && url === '/teacher/classes') {
    return makeResponse(config, ok(mockClasses))
  }

  if (method === 'post' && url === '/teacher/classes') {
    const body = parseBody(config)
    const newClass = {
      id: mockClasses.length + 1,
      name: body.name as string,
      class_code: `CLS${String(mockClasses.length + 1).padStart(3, '0')}`,
      status: 'active' as const,
      student_count: 0,
      created_at: new Date().toISOString(),
    }
    mockClasses.push(newClass)
    return makeResponse(config, ok(newClass, '班级创建成功'))
  }

  const classStudentsMatch = url.match(/^\/teacher\/classes\/(\d+)\/students$/)
  if (method === 'get' && classStudentsMatch) {
    return makeResponse(config, ok(mockClassStudents))
  }

  const rotateCodeMatch = url.match(/^\/teacher\/classes\/(\d+)\/rotate-code$/)
  if (method === 'post' && rotateCodeMatch) {
    return makeResponse(config, ok(null, '班级码已更新'))
  }

  const resetPwdMatch = url.match(/^\/teacher\/classes\/(\d+)\/students\/(\d+)\/reset-password$/)
  if (method === 'post' && resetPwdMatch) {
    return makeResponse(config, ok(null, '密码已重置为 123456'))
  }

  // ===== 词汇模块 =====

  if (method === 'get' && url === '/units') {
    return makeResponse(config, ok(mockUnits))
  }

  const wordDetailMatch = url.match(/^\/words\/(\d+)$/)
  if (method === 'get' && wordDetailMatch) {
    const wordId = Number(wordDetailMatch[1])
    const word = mockWords.find((w) => w.id === wordId)
    if (!word) {
      return makeResponse(config, fail(404, '词条不存在'), 404)
    }
    return makeResponse(config, ok(word))
  }

  if (method === 'get' && url === '/words/search') {
    const params = config.params || {}
    const keyword = (params.keyword as string || '').toLowerCase()
    let results = mockWords
    if (keyword) {
      results = results.filter(
        (w) => w.word.toLowerCase().includes(keyword) ||
          w.meanings.some((m) => m.meaning.toLowerCase().includes(keyword)),
      )
    }
    // 按单元筛选（Day3 词汇学习页需要按单元浏览词条）
    if (params.unit_id !== undefined && params.unit_id !== null && params.unit_id !== '') {
      results = results.filter((w) => w.unit_id === Number(params.unit_id))
    }
    const page = params.page || 1
    const pageSize = params.page_size || 20
    return makeResponse(config, ok({
      items: results,
      total: results.length,
      page,
      page_size: pageSize,
    }))
  }

  const learnMatch = url.match(/^\/words\/(\d+)\/learn$/)
  if (method === 'post' && learnMatch) {
    return makeResponse(config, ok(null, '已记录学习事件'))
  }

  if (method === 'post' && url === '/quiz/sets') {
    const body = parseBody(config)
    const unitId = Number(body.unit_id) || 1
    // 从题库筛选本单元题目，剥离正确答案与解析后返回
    const questions = mockQuizBank
      .filter((q) => q.unit_id === unitId)
      .map((q) => ({
        id: q.id,
        question_type: q.question_type,
        stem: q.stem,
        options: q.options,
        answered: false,
      }))
    return makeResponse(config, ok({
      id: `quiz-set-u${unitId}-${Date.now()}`,
      unit_id: unitId,
      total: questions.length,
      answered: 0,
      questions,
    }))
  }

  const quizAnswersMatch = url.match(/^\/quiz\/sets\/(.+)\/answers$/)
  if (method === 'post' && quizAnswersMatch) {
    // 动态判题：支持逐题提交（单条 answer）或批量提交
    const body = parseBody(config)
    const answers = (body.answers || {}) as Record<string, string>
    const results = Object.entries(answers).map(([qid, ans]) => {
      const q = mockQuizBank.find((b) => b.id === Number(qid))
      if (!q) {
        return { question_id: Number(qid), correct: false, answer: '', explanation: '题目不存在' }
      }
      return {
        question_id: q.id,
        correct: q.correct_answer === ans,
        answer: q.correct_answer,
        explanation: q.explanation,
      }
    })
    const correctCount = results.filter((r) => r.correct).length
    const totalCount = results.length
    return makeResponse(config, ok({
      set_id: quizAnswersMatch[1],
      correct_count: correctCount,
      total_count: totalCount,
      accuracy: totalCount > 0 ? correctCount / totalCount : 0,
      passed: totalCount > 0 && correctCount / totalCount >= 0.8,
      results,
    }))
  }

  // ===== 篇章阅读模块 =====

  if (method === 'get' && url === '/articles') {
    return makeResponse(config, ok(mockArticles))
  }

  const articleDetailMatch = url.match(/^\/articles\/(\d+)$/)
  if (method === 'get' && articleDetailMatch) {
    const id = Number(articleDetailMatch[1])
    const detail = mockArticleDetails[id]
    if (!detail) {
      return makeResponse(config, fail(404, '篇目不存在'), 404)
    }
    return makeResponse(config, ok(detail))
  }

  // 未匹配 → 透传
  return null
}

// ---------- 安装 Mock ----------

const originalAdapter = request.defaults.adapter as AxiosAdapter

const mockAdapter: AxiosAdapter = async (config) => {
  const matched = await matchMock(config)
  if (matched) {
    return matched
  }
  return originalAdapter(config)
}

/** 在 dev 模式下启用 Mock 拦截 */
export function setupMock(): void {
  if (import.meta.env.DEV) {
    request.defaults.adapter = mockAdapter
    console.info('[Mock] 本地 Mock 拦截已启用')
  }
}
