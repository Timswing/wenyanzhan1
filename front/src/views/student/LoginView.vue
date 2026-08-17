<script setup lang="ts">
// A-07 学生登录 / 注册（对接 @/api/auth + Mock 拦截）
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { setAuth } from '@/utils/auth'
import { login, registerStudent } from '@/api/auth'
import type { Role } from '@/types'
import Toast from '@/components/Toast.vue'

type Mode = 'login' | 'register'

const router = useRouter()
const mode = ref<Mode>('login')
const loading = ref(false)

const form = reactive({
  class_code: '',
  student_name: '',
  student_number: '',
  password: '',
  confirmPassword: '',
})

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

// ========== 演示账号 ==========
const demoAccounts = [
  { label: '小明', class_code: 'CLS001', student_name: '小明', student_number: 'student001' },
  { label: '小红', class_code: 'CLS001', student_name: '小红', student_number: 'student002' },
]

function fillDemo(d: (typeof demoAccounts)[0]): void {
  form.class_code = d.class_code
  form.student_name = d.student_name
  form.student_number = d.student_number
  form.password = '123456'
  form.confirmPassword = ''
  mode.value = 'login'
}

// ========== 教师演示快捷登录 ==========
async function loginAsTeacherDemo(): Promise<void> {
  loading.value = true
  try {
    const res = await login({ student_number: 'teacher001', password: 'teacher123' })
    if (!res.data) {
      showToast('error', '服务器响应异常')
      return
    }
    const { token, student_name } = res.data
    setAuth(token, 'teacher', student_name)
    showToast('success', `欢迎回来，${student_name}`)
    setTimeout(() => router.push('/teacher/classes'), 300)
  } catch (err: unknown) {
    const msg = (err as unknown as { response?: { data?: { message?: string } } })?.response?.data
      ?.message
    showToast('error', msg || '请求失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// ========== 校验 ==========
function validate(): string {
  if (!form.class_code.trim()) return '请输入班级码'
  if (!form.student_name.trim()) return '请输入姓名'
  if (!form.student_number.trim()) return '请输入学号'
  if (form.password.length < 6) return '密码至少 6 位'
  if (mode.value === 'register' && form.password !== form.confirmPassword) return '两次密码不一致'
  return ''
}

// ========== 提交 ==========
async function onSubmit(): Promise<void> {
  const err = validate()
  if (err) {
    showToast('warning', err)
    return
  }

  loading.value = true
  try {
    if (mode.value === 'login') {
      const res = await login({
        student_number: form.student_number.trim(),
        password: form.password,
      })
      if (!res.data) {
        showToast('error', '服务器响应异常')
        return
      }
      const { token, role, student_name } = res.data
      // 后端 role 为数字：1=学生 2=教师 3=管理员
      const roleKey: Role = role === 2 ? 'teacher' : 'student'
      setAuth(token, roleKey, student_name)
      showToast('success', `欢迎回来，${student_name}`)
      setTimeout(
        () => router.push(roleKey === 'teacher' ? '/teacher/classes' : '/student/dashboard'),
        300,
      )
    } else {
      const res = await registerStudent({
        class_code: form.class_code.trim(),
        student_name: form.student_name.trim(),
        student_number: form.student_number.trim(),
        password: form.password,
      })
      if (!res.data) {
        showToast('error', '服务器响应异常')
        return
      }
      showToast('success', '注册成功，请登录')
      switchMode('login')
    }
  } catch (err: unknown) {
    const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    showToast('error', msg || '请求失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// ========== 切换登录 / 注册 ==========
function switchMode(next: Mode): void {
  mode.value = next
  form.password = ''
  form.confirmPassword = ''
}
</script>

<template>
  <div class="login-page">
    <header class="login-page__brand">
      <h1 class="login-page__logo">文言斩</h1>
      <p class="login-page__slogan">每日一文 · 厚积薄发</p>
    </header>

    <main class="login-page__card">
      <div class="login-page__tabs" role="tablist">
        <button
          class="login-page__tab"
          :class="{ 'login-page__tab--active': mode === 'login' }"
          role="tab"
          :aria-selected="mode === 'login'"
          @click="switchMode('login')"
        >
          登录
        </button>
        <button
          class="login-page__tab"
          :class="{ 'login-page__tab--active': mode === 'register' }"
          role="tab"
          :aria-selected="mode === 'register'"
          @click="switchMode('register')"
        >
          注册
        </button>
      </div>

      <form class="login-page__form" @submit.prevent="onSubmit">
        <label class="login-page__field">
          <span class="login-page__label">班级码</span>
          <input
            v-model="form.class_code"
            class="login-page__input"
            type="text"
            placeholder="如 CLS001"
            autocomplete="off"
          />
        </label>

        <label class="login-page__field">
          <span class="login-page__label">姓名</span>
          <input
            v-model="form.student_name"
            class="login-page__input"
            type="text"
            placeholder="请输入姓名"
            autocomplete="name"
          />
        </label>

        <label class="login-page__field">
          <span class="login-page__label">学号</span>
          <input
            v-model="form.student_number"
            class="login-page__input"
            type="text"
            placeholder="如 student001"
            autocomplete="username"
          />
        </label>

        <label class="login-page__field">
          <span class="login-page__label">密码</span>
          <input
            v-model="form.password"
            class="login-page__input"
            type="password"
            placeholder="至少 6 位"
            autocomplete="current-password"
          />
        </label>

        <label v-if="mode === 'register'" class="login-page__field">
          <span class="login-page__label">确认密码</span>
          <input
            v-model="form.confirmPassword"
            class="login-page__input"
            type="password"
            placeholder="请再次输入密码"
            autocomplete="new-password"
          />
        </label>

        <button class="login-page__submit" type="submit" :disabled="loading">
          {{ loading ? '处理中...' : mode === 'login' ? '登 录' : '注 册' }}
        </button>
      </form>

      <div v-if="mode === 'login'" class="login-page__demo">
        <p class="login-page__demo-title">演示账号（点击填充）</p>
        <div class="login-page__demo-list">
          <button
            v-for="d in demoAccounts"
            :key="d.student_number"
            class="login-page__demo-item"
            type="button"
            @click="fillDemo(d)"
          >
            {{ d.label }}（{{ d.class_code }} / {{ d.student_number }}）
          </button>
        </div>
        <button
          class="login-page__demo-item login-page__demo-item--teacher"
          type="button"
          :disabled="loading"
          @click="loginAsTeacherDemo"
        >
          教师演示：teacher001 / 123456（王老师）
        </button>
      </div>
    </main>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: clamp(var(--spacing-lg), 8vw, var(--spacing-2xl)) var(--spacing-md);
  position: relative;
  overflow: hidden;
}

/* 顶部祥云装饰条 */
.login-page::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 6px;
  background: repeating-linear-gradient(
    90deg,
    var(--color-primary) 0,
    var(--color-primary) 16px,
    transparent 16px,
    transparent 32px
  );
  opacity: 0.85;
}

.login-page__brand {
  text-align: center;
  margin-bottom: clamp(var(--spacing-lg), 6vw, var(--spacing-2xl));
  position: relative;
  z-index: 1;
}

.login-page__logo {
  font-family: var(--font-family-display);
  font-size: clamp(36px, 11vw, 52px);
  font-weight: 700;
  color: var(--color-primary);
  letter-spacing: 12px;
  text-indent: 12px;
  /* 印章阴影感 */
  text-shadow:
    0 1px 0 rgba(179, 58, 58, 0.15),
    1px 1px 0 rgba(179, 58, 58, 0.08);
}

.login-page__slogan {
  margin-top: var(--spacing-md);
  font-family: var(--font-family-display);
  font-size: clamp(13px, 3.5vw, 16px);
  color: var(--color-ink-soft);
  letter-spacing: 8px;
  text-indent: 8px;
}

.login-page__card {
  width: clamp(280px, 92vw, 440px);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  box-shadow: var(--shadow-md);
  position: relative;
  z-index: 1;
  /* 卷轴式装饰：上下朱砂线 */
}

.login-page__card::before,
.login-page__card::after {
  content: '';
  position: absolute;
  left: var(--spacing-md);
  right: var(--spacing-md);
  height: 3px;
  background: linear-gradient(90deg,
    transparent 0%,
    var(--color-primary) 30%,
    var(--color-primary) 70%,
    transparent 100%);
  border-radius: 2px;
}

.login-page__card::before { top: 6px; }
.login-page__card::after  { bottom: 6px; }

.login-page__tabs {
  display: flex;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-lg);
  border-bottom: 1px solid var(--color-border);
}

.login-page__tab {
  flex: 1;
  padding: var(--spacing-sm) 0;
  font-family: var(--font-family-display);
  font-size: 15px;
  color: var(--color-ink-muted);
  border-bottom: 2px solid transparent;
  transition: color 0.2s, border-color 0.2s;
  letter-spacing: 4px;
}

.login-page__tab--active {
  color: var(--color-primary);
  border-bottom-color: var(--color-primary);
  font-weight: 600;
}

.login-page__form {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.login-page__field {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.login-page__label {
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-ink-soft);
  letter-spacing: 3px;
}

.login-page__input {
  height: 44px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 15px;
  font-family: var(--font-family);
  color: var(--color-ink);
  background: var(--color-bg);
  transition: border-color 0.2s, box-shadow 0.2s;
}

.login-page__input::placeholder {
  color: var(--color-ink-faint);
}

.login-page__input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px var(--color-primary-light);
}

.login-page__submit {
  margin-top: var(--spacing-sm);
  height: 46px;
  border-radius: var(--radius-md);
  background: linear-gradient(180deg, var(--color-primary) 0%, var(--color-primary-hover) 100%);
  color: var(--color-text-inverse);
  font-family: var(--font-family-display);
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 8px;
  text-indent: 8px;
  box-shadow: 0 4px 10px rgba(179, 58, 58, 0.3);
  transition: transform 0.15s, box-shadow 0.2s;
}

.login-page__submit:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 14px rgba(179, 58, 58, 0.4);
}

.login-page__submit:active:not(:disabled) {
  transform: translateY(0);
}

.login-page__submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.login-page__demo {
  margin-top: var(--spacing-lg);
  padding-top: var(--spacing-md);
  border-top: 1px dashed var(--color-border-secondary);
}

.login-page__demo-title {
  font-family: var(--font-family-display);
  font-size: 12px;
  color: var(--color-ink-muted);
  margin-bottom: var(--spacing-sm);
  letter-spacing: 2px;
}

.login-page__demo-list {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
}

.login-page__demo-item {
  padding: var(--spacing-xs) var(--spacing-md);
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-primary);
  background: var(--color-primary-lighter);
  border: 1px solid var(--color-primary-light);
  border-radius: var(--radius-sm);
  transition: background 0.2s, color 0.2s;
}

.login-page__demo-item:hover {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.login-page__demo-item--teacher {
  margin-top: var(--spacing-sm);
  color: var(--color-ochre);
  background: var(--color-ochre-soft);
  border: 1px solid var(--color-gold-soft);
}

.login-page__demo-item--teacher:hover:not(:disabled) {
  background: var(--color-ochre);
  color: var(--color-text-inverse);
}

.login-page__demo-item--teacher:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (min-width: 390px) {
  .login-page__input {
    height: 46px;
  }
  .login-page__submit {
    height: 48px;
  }
}

@media (min-width: 430px) {
  .login-page__card {
    padding: var(--spacing-xl);
  }
}
</style>
