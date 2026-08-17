<script setup lang="ts">
// A-17 个人中心（对接 GET/PUT /me/preferences 偏好读写）
// 学习计划/报告分享相关 UI 后端未建，保持 Mock
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getPreferences, updatePreferences } from '@/api/profile'
import type { FontSize, ThemeMode, UserPreferences } from '@/types/profile'
import Toast from '@/components/Toast.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()

const loading = ref(true)
const saving = ref(false)

const prefs = reactive<UserPreferences>({
  font_size: 'md',
  theme: 'light',
  night_mode: false,
  follow_system: true,
})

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

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

async function loadPreferences(): Promise<void> {
  loading.value = true
  try {
    const res = await getPreferences()
    if (res.data) {
      Object.assign(prefs, res.data)
    }
  } catch {
    // 后端未就绪时保持默认值，页面仍可交互
  } finally {
    loading.value = false
  }
}

async function savePreferences(): Promise<void> {
  saving.value = true
  try {
    await updatePreferences({ ...prefs })
    showToast('success', '偏好设置已保存')
  } catch {
    showToast('error', '保存失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

function onBack(): void {
  router.push('/student/dashboard')
}

onMounted(loadPreferences)
</script>

<template>
  <div class="profile-page">
    <header class="profile-page__header">
      <button class="profile-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <h1 class="profile-page__title">个人中心</h1>
      <div class="profile-page__seal" aria-hidden="true">我</div>
    </header>

    <section v-if="loading" class="profile-page__panel profile-page__center">
      <LoadingSpinner :size="28" tip="加载偏好设置..." />
    </section>

    <template v-else>
      <!-- 偏好设置 -->
      <section class="profile-page__panel">
        <h2 class="profile-page__section-title">偏好设置</h2>

        <div class="profile-page__setting">
          <span class="profile-page__setting-label">字号</span>
          <div class="profile-page__segmented">
            <button
              v-for="f in fontSizes"
              :key="f.key"
              class="profile-page__segment"
              :class="{ 'profile-page__segment--active': prefs.font_size === f.key }"
              type="button"
              @click="prefs.font_size = f.key"
            >
              {{ f.label }}
            </button>
          </div>
        </div>

        <div class="profile-page__setting">
          <span class="profile-page__setting-label">主题</span>
          <div class="profile-page__segmented">
            <button
              v-for="t in themes"
              :key="t.key"
              class="profile-page__segment"
              :class="{ 'profile-page__segment--active': prefs.theme === t.key }"
              type="button"
              @click="prefs.theme = t.key"
            >
              {{ t.label }}
            </button>
          </div>
        </div>

        <div class="profile-page__setting">
          <span class="profile-page__setting-label">夜间模式</span>
          <button
            class="profile-page__switch"
            :class="{ 'profile-page__switch--on': prefs.night_mode }"
            type="button"
            role="switch"
            :aria-checked="prefs.night_mode"
            @click="prefs.night_mode = !prefs.night_mode"
          >
            <span class="profile-page__switch-thumb" />
          </button>
        </div>

        <div class="profile-page__setting">
          <span class="profile-page__setting-label">跟随系统</span>
          <button
            class="profile-page__switch"
            :class="{ 'profile-page__switch--on': prefs.follow_system }"
            type="button"
            role="switch"
            :aria-checked="prefs.follow_system"
            @click="prefs.follow_system = !prefs.follow_system"
          >
            <span class="profile-page__switch-thumb" />
          </button>
        </div>

        <button
          class="profile-page__save-btn"
          type="button"
          :disabled="saving"
          @click="savePreferences"
        >
          {{ saving ? '保存中...' : '保存设置' }}
        </button>
      </section>

      <!-- 学习计划 / 报告分享（Mock 占位） -->
      <section class="profile-page__panel profile-page__mock">
        <h2 class="profile-page__section-title">学习计划 / 报告分享</h2>
        <p class="profile-page__mock-tip">该功能开发中，敬请期待</p>
      </section>
    </template>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：与 WordsView 一致的浅青配色 */
.profile-page {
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
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  color: var(--guo-ink);
}

.profile-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.profile-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.profile-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.profile-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.profile-page__seal {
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

.profile-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.profile-page__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

.profile-page__section-title {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  color: var(--guo-ink);
  letter-spacing: 2px;
  margin-bottom: var(--spacing-lg);
}

.profile-page__setting {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-md);
  padding: var(--spacing-md) 0;
  border-bottom: 1px dashed rgba(107, 168, 154, 0.3);
}

.profile-page__setting-label {
  font-size: 14px;
  color: var(--guo-ink);
}

.profile-page__segmented {
  display: flex;
  gap: var(--spacing-xs);
  background: var(--guo-beige);
  border-radius: var(--radius-full);
  padding: var(--spacing-xs);
}

.profile-page__segment {
  padding: var(--spacing-xs) var(--spacing-sm);
  border-radius: var(--radius-full);
  font-size: 13px;
  color: var(--guo-ink-light);
  transition: background 0.2s, color 0.2s;
}

.profile-page__segment--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

.profile-page__switch {
  width: 48px;
  height: 28px;
  border-radius: var(--radius-full);
  background: var(--guo-beige);
  border: 1px solid rgba(107, 168, 154, 0.4);
  position: relative;
  transition: background 0.2s;
}

.profile-page__switch-thumb {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 20px;
  height: 20px;
  border-radius: var(--radius-full);
  background: var(--guo-ink-light);
  transition: transform 0.2s, background 0.2s;
}

.profile-page__switch--on {
  background: var(--guo-cyan);
  border-color: var(--guo-cyan);
}

.profile-page__switch--on .profile-page__switch-thumb {
  transform: translateX(20px);
  background: #fff;
}

.profile-page__save-btn {
  width: 100%;
  height: 46px;
  margin-top: var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}

.profile-page__save-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.profile-page__save-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.profile-page__mock-tip {
  font-size: 14px;
  color: var(--guo-ink-light);
}

@media (min-width: 430px) {
  .profile-page__title {
    letter-spacing: 6px;
  }
}
</style>