# 乙 · 前端交付物（文言斩 WenYanZhan）

> 交付人：乙（前端负责人）
> 交付日期：2026-08-16
> 交付范围：前端全局适配、学生端页面联调、教师端存根兼容
> 技术栈：Vue 3 + TypeScript + Vite

本目录为乙在本次冲刺中负责的前端源码，按 `front/src` 相对结构组织，可直接覆盖回项目使用。

---

## 一、交付清单

### 1. 全局适配（2 个）

| 文件 | 说明 |
|------|------|
| `api/request.ts` | axios 实例 + 响应拦截器：业务成功判定 `code===0`、错误统一处理、`request_id` 提取存 sessionStorage |
| `types/auth.ts` | 认证模块类型定义（登录/注册/刷新/改密），含 `LoginResponse` 出参结构 |

### 2. API 模块 + 类型定义（9 组）

| API 模块 | 类型定义 | 对应页面 |
|----------|----------|----------|
| `api/auth.ts` | `types/auth.ts` | 登录/注册 |
| `api/vocabulary.ts` | `types/vocabulary.ts` | 词汇 |
| `api/recitation.ts` | `types/recitation.ts` | 背诵 |
| `api/practice.ts` | `types/practice.ts` | 独立刷题 |
| `api/review.ts` | `types/review.ts` | 复习任务 |
| `api/wrong.ts` | `types/wrong.ts` | 错题本 |
| `api/profile.ts` | `types/profile.ts` | 个人中心 |
| `api/class.ts` | `types/class.ts` | 班级（教师端） |
| — | `types/index.ts` | 全局类型（ApiResponse 等） |

### 3. 学生端页面（8 个）

| 页面 | 说明 |
|------|------|
| `views/student/LoginView.vue` | 登录 / 注册，接入 `POST /auth/login`、`POST /auth/student/register` |
| `views/student/WordsView.vue` | 词汇浏览，接入 `GET /words/search`、`GET /words/{id}` |
| `views/student/ArticlesView.vue` | 文言文阅读 |
| `views/student/RecitationView.vue` | 背诵模块（由空壳改为真实功能） |
| `views/student/PracticeView.vue` | 独立刷题（创建会话 / 拉题 / 提交作答 / 交卷） |
| `views/student/ReviewView.vue` | 复习任务 |
| `views/student/WrongView.vue` | 错题本 |
| `views/student/ProfileView.vue` | 个人中心 |

### 4. 教师端存根兼容（1 个）

| 文件 | 说明 |
|------|------|
| `views/teacher/ClassesView.vue` | 班级管理，兼容 5 个存根接口，空数组不崩溃 |

---

## 二、验证情况

- 通过 `vue-tsc` 类型检查，0 报错。
- 通过 `vite build` 生产构建，0 报错。
- 后端 8080 联调抽查：登录、词汇搜索/详情、练习会话、错题本等接口返回 `code=0`。

---

## 三、联调待确认项（与甲对齐）

1. **教师端登录字段**：前端 `TeacherLoginRequest` 传 `account`，后端 `LoginRequest` 仅 `studentNumber`，需后端补 `account` 或前端改传 `student_number`。
2. **创建练习会话入参**：前端传 `unit_id`+`question_count`，后端 `PracticeSessions` 仅 `bank_id`，需后端扩展字段。
3. **练习会话出参**：前端期望 `status(string)/total_count/answered_count`，后端返回 `status(int)/bank_id`，需对齐契约。

---

## 四、文件清单

```
front/src/
├── api/
│   ├── request.ts          # 全局请求适配
│   ├── auth.ts             # 认证模块
│   ├── vocabulary.ts       # 词汇模块
│   ├── recitation.ts       # 背诵模块
│   ├── practice.ts         # 练习模块
│   ├── review.ts           # 复习模块
│   ├── wrong.ts            # 错题模块
│   ├── profile.ts          # 个人中心
│   └── class.ts            # 班级模块
├── types/
│   ├── index.ts            # 全局类型
│   ├── auth.ts
│   ├── vocabulary.ts
│   ├── recitation.ts
│   ├── practice.ts
│   ├── review.ts
│   ├── wrong.ts
│   ├── profile.ts
│   └── class.ts
└── views/
    ├── student/
    │   ├── LoginView.vue
    │   ├── WordsView.vue
    │   ├── ArticlesView.vue
    │   ├── RecitationView.vue
    │   ├── PracticeView.vue
    │   ├── ReviewView.vue
    │   ├── WrongView.vue
    │   └── ProfileView.vue
    └── teacher/
        └── ClassesView.vue
```

> 说明：`types/index.ts` 为全局共享类型（`ApiResponse` 等），未在本轮 git 变更中，但为 API 模块编译依赖，一并纳入交付。