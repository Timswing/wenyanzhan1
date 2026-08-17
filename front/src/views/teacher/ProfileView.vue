<script setup lang="ts">
// 教师端「我的」页面：资料卡 + 修改姓名 + 修改密码 + 偏好设置 + 退出登录
// 对接 GET/PUT /me/profile、PUT /auth/password、GET/PUT /me/preferences
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyProfile, updateMyProfile, type MeProfile } from '@/api/me'
import { changePassword } from '@/api/auth'
import { getPreferences, updatePreferences } from '@/api/profile'
import type { FontSize, ThemeMode, UserPreferences } from '@/types/profile'
import { clearAuth } from '@/utils/auth'
import Toast from '@/components/Toast.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()

const loading = ref(true)
const profile = ref<MeProfile | null>(null)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

// ========== 资料与修改姓名 ==========
const nameDraft = ref('')
const savingName = ref(false)

async function loadProfile(): Promise<void> {
  loading.value = true
  try {
    const res = await getMyProfile()
    if (res.data) {
      profile.value = res.data
      nameDraft.value = res.data.name
    }
  } catch {
    /* 保持空态 */
  } finally {
    loading.value = false
  }
}

async function saveName(): Promise<void> {
  const name = nameDraft.value.trim()
  if (!name) {
    showToast('warning', '姓名不能为空')
    return
  }
  if (name === profile.value?.name) {
    showToast('info', '姓名未变化')
    return
  }
  savingName.value = true
  try {
    const res = await updateMyProfile({ student_name: name })
    if (res.data) {
      profile.value = res.data
      nameDraft.value = res.data.name
    }
    showToast('success', '姓名已更新')
  } catch {
    showToast('error', '保存失败，请稍后重试')
  } finally {
    savingName.value = false
  }
}

// ========== 修改密码 ==========
const pwdForm = reactive({ old_password: '', new_password: '', confirm: '' })
const savingPwd = ref(false)

async function savePassword(): Promise<void> {
  if (!pwdForm.old_password || !pwdForm.new_password) {
    showToast('warning', '请填写旧密码与新密码')
    return
  }
  if (pwdForm.new_password.length < 6) {
    showToast('warning', '新密码至少 6 位')
    return
  }
  if (pwdForm.new_password !== pwdForm.confirm) {
    showToast('warning', '两次输入的新密码不一致')
    return
  }
  savingPwd.value = true
  try {
    await changePassword({
      old_password: pwdForm.old_password,
      new_password: pwdForm.new_password,
    })
    pwdForm.old_password = ''
    pwdForm.new_password = ''
    pwdForm.confirm = ''
    showToast('success', '密码已修改')
  } catch {
    showToast('error', '修改失败，请检查旧密码是否正确')
  } finally {
    savingPwd.value = false
  }
}

// ========== 偏好设置 ==========
const prefs = reactive<UserPreferences>({
  font_size: 'md',
  theme: 'light',
  night_mode: false,
  follow_system: true,
})
const savingPrefs = ref(false)

const fontSizes: { key: FontSize; label: string }[] = [
  { key: 'xs', label: '特小' },
  { key: 'sm', label: '小' },
  { key: 'md', label: '中' },
  { key: 'lg', label: '大' },
  { key: 'xl', label: '特大' },
]

const themes: { key: ThemeMode; label: string }[] = [
  { key: 'light', label: '浅色' },
  { key: 'dark', label: '深色' },
]

async function loadPreferences(): Promise<void> {
  try {
    const res = await getPreferences()
    if (res.data) Object.assign(prefs, res.data)
  } catch {
    /* 后端未就绪时保持默认值 */
  }
}

async function savePreferences(): Promise<void> {
  savingPrefs.value = true
  try {
    await updatePreferences({ ...prefs })
    showToast('success', '偏好设置已保存')
  } catch {
    showToast('error', '保存失败，请稍后重试')
  } finally {
    savingPrefs.value = false
  }
}

// ========== 退出登录 ==========
function onLogout(): void {
  clearAuth()
  router.replace('/student/login')
}

const roleLabel = computed(() => {
  if (profile.value?.role === 2) return '教师'
  if (profile.value?.role === 3) return '管理员'
  return '用户'
})

onMounted(() => {
  loadProfile()
  loadPreferences()
})
</script>

<template>
  <div class="tprofile">
    <header class="tprofile__header">
      <button class="tprofile__back" type="button" aria-label="返回" @click="router.push('/teacher/classes')">
        ←
      </button>
      <h1 class="tprofile__title">我的</h1>
      <div class="tprofile__seal" aria-hidden="true">吾</div>
    </header>

    <section v-if="loading" class="tprofile__panel tprofile__center">
      <LoadingSpinner :size="28" tip="加载资料..." />
    </section>

    <template v-else>
      <!-- 资料卡 -->
      <section class="tprofile__panel tprofile__card">
        <div class="tprofile__avatar" aria-hidden="true">{{ (profile?.name || '师')[0] }}</div>
        <div class="tprofile__card-body">
          <div class="tprofile__card-name">
            {{ profile?.name || '未命名' }}
            <span class="tprofile__badge">{{ roleLabel }}</span>
          </div>
          <p class="tprofile__card-line">工号：{{ profile?.student_number || '—' }}</p>
          <p class="tprofile__card-line">注册时间：{{ profile?.created_at || '—' }}</p>
        </div>
      </section>

      <!-- 修改姓名 -->
      <section class="tprofile__panel">
        <h2 class="tprofile__section-title">修改姓名</h2>
        <div class="tprofile__inline-form">
          <input
            v-model="nameDraft"
            class="tprofile__input"
            type="text"
            maxlength="32"
            placeholder="输入新姓名"
            autocomplete="off"
          />
          <button class="tprofile__btn" type="button" :disabled="savingName" @click="saveName">
            {{ savingName ? '保存中...' : '保存' }}
          </button>
        </div>
      </section>

      <!-- 修改密码 -->
      <section class="tprofile__panel">
        <h2 class="tprofile__section-title">修改密码</h2>
        <form class="tprofile__pwd-form" @submit.prevent="savePassword">
          <input
            v-model="pwdForm.old_password"
            class="tprofile__input"
            type="password"
            placeholder="旧密码"
            autocomplete="current-password"
          />
          <input
            v-model="pwdForm.new_password"
            class="tprofile__input"
            type="password"
            placeholder="新密码（至少 6 位）"
            autocomplete="new-password"
          />
          <input
            v-model="pwdForm.confirm"
            class="tprofile__input"
            type="password"
            placeholder="确认新密码"
            autocomplete="new-password"
          />
          <button class="tprofile__btn" type="submit" :disabled="savingPwd">
            {{ savingPwd ? '提交中...' : '修改密码' }}
          </button>
        </form>
      </section>

      <!-- 偏好设置 -->
      <section class="tprofile__panel">
        <h2 class="tprofile__section-title">偏好设置</h2>

        <div class="tprofile__setting">
          <span class="tprofile__setting-label">字号</span>
          <div class="tprofile__segmented">
            <button
              v-for="f in fontSizes"
              :key="f.key"
              type="button"
              :class="['tprofile__seg-btn', { 'tprofile__seg-btn--on': prefs.font_size === f.key }]"
              @click="prefs.font_size = f.key"
            >
              {{ f.label }}
            </button>
          </div>
        </div>

        <div class="tprofile__setting">
          <span class="tprofile__setting-label">主题</span>
          <div class="tprofile__segmented">
            <button
              v-for="t in themes"
              :key="t.key"
              type="button"
              :class="['tprofile__seg-btn', { 'tprofile__seg-btn--on': prefs.theme === t.key }]"
              @click="prefs.theme = t.key"
            >
              {{ t.label }}
            </button>
          </div>
        </div>

        <button class="tprofile__btn" type="button" :disabled="savingPrefs" @click="savePreferences">
          {{ savingPrefs ? '保存中...' : '保存偏好' }}
        </button>
      </section>

      <!-- 退出登录 -->
      <button class="tprofile__logout" type="button" @click="onLogout">退出登录</button>
    </template>

    <Toast
      :visible="toastVisible"
      :type="toastType"
      :message="toastMessage"
      @close="toastVisible = false"
    />
  </div>
</template>

<style scoped>
/* 国风局部样式：与教师端其他页面一致 */
.tprofile {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100vh;
  max-width: 720px;
  margin: 0 auto;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  color: var(--guo-ink);
}

.tprofile__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.tprofile__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border: none;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  cursor: pointer;
  transition: background 0.2s, color 0.2s;
}

.tprofile__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.tprofile__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  letter-spacing: 4px;
}

.tprofile__seal {
  flex-shrink: 0;
  width: clamp(36px, 10vw, 44px);
  height: clamp(36px, 10vw, 44px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--guo-seal);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 700;
}

.tprofile__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.tprofile__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

/* 资料卡 */
.tprofile__card {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.tprofile__avatar {
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: linear-gradient(150deg, var(--guo-cyan), var(--guo-cyan-dark));
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 28px;
  font-weight: 700;
}

.tprofile__card-body {
  flex: 1;
  min-width: 0;
}

.tprofile__card-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--guo-brush);
  font-size: 20px;
  font-weight: 700;
}

.tprofile__badge {
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 12px;
  letter-spacing: 2px;
}

.tprofile__card-line {
  margin-top: 6px;
  color: var(--guo-ink-light);
  font-size: 13px;
}

.tprofile__section-title {
  margin-bottom: var(--spacing-md);
  font-family: var(--guo-brush);
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 2px;
  color: var(--guo-ink);
}

/* 表单 */
.tprofile__inline-form {
  display: flex;
  gap: var(--spacing-sm);
}

.tprofile__input {
  flex: 1;
  min-width: 0;
  height: 44px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-md);
  background: #fff;
  color: var(--guo-ink);
  font-size: 14px;
}

.tprofile__input:focus {
  outline: none;
  border-color: var(--guo-cyan-dark);
  box-shadow: 0 0 0 3px rgba(107, 168, 154, 0.2);
}

.tprofile__pwd-form {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.tprofile__pwd-form .tprofile__btn {
  align-self: flex-start;
  margin-top: 4px;
}

.tprofile__btn {
  height: 44px;
  padding: 0 24px;
  border: none;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.tprofile__btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.tprofile__btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 偏好 */
.tprofile__setting {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-md);
}

.tprofile__setting-label {
  flex-shrink: 0;
  width: 40px;
  color: var(--guo-ink-light);
  font-size: 14px;
}

.tprofile__segmented {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tprofile__seg-btn {
  padding: 6px 14px;
  border: 1px solid var(--guo-cyan);
  border-radius: 999px;
  background: #fff;
  color: var(--guo-cyan-dark);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s, color 0.2s;
}

.tprofile__seg-btn--on {
  background: var(--guo-cyan);
  color: #fff;
}

/* 退出登录 */
.tprofile__logout {
  height: 48px;
  border: 1px solid var(--guo-seal);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--guo-seal);
  font-family: var(--guo-brush);
  font-size: 16px;
  letter-spacing: 4px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s, color 0.2s;
}

.tprofile__logout:hover {
  background: var(--guo-seal);
  color: #fff;
}
</style>
