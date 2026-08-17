<script setup lang="ts">
// 学生端/教师端统一外壳：
// 教师端 = 底部导航栏（班级/内容/导出/我的，退出在「我的」页）
// 学生端 = 渲染子页面 + 左下角悬浮「退出登录」按钮
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { clearAuth } from '@/utils/auth'

const router = useRouter()
const route = useRoute()

// 登录页不显示任何外壳元素
const isLoginPage = computed(() => route.path.endsWith('/login'))
// 教师端显示底部导航
const isTeacher = computed(() => route.path.startsWith('/teacher'))

interface NavItem {
  key: string
  label: string
  icon: string
  path: string
  match: string[]
}

const navItems: NavItem[] = [
  { key: 'classes', label: '班级', icon: '📚', path: '/teacher/classes', match: ['/teacher/classes', '/teacher/dashboard', '/teacher/analysis', '/teacher/student'] },
  { key: 'content', label: '内容', icon: '✍️', path: '/teacher/content', match: ['/teacher/content'] },
  { key: 'export', label: '导出', icon: '📦', path: '/teacher/export', match: ['/teacher/export'] },
  { key: 'profile', label: '我的', icon: '👤', path: '/teacher/profile', match: ['/teacher/profile'] },
]

const activeKey = computed<string>(() => {
  const item = navItems.find((n) => n.match.some((p) => route.path === p || route.path.startsWith(p + '/')))
  return item?.key ?? ''
})

function go(item: NavItem): void {
  if (item.path !== route.path) {
    router.push(item.path)
  }
}

function onLogout(): void {
  clearAuth()
  router.replace('/student/login')
}
</script>

<template>
  <div class="ushell" :class="{ 'ushell--teacher': isTeacher && !isLoginPage }">
    <router-view />

    <!-- 学生端：悬浮退出按钮（左下角，避开学生端底部 Tab 栏） -->
    <button
      v-if="!isLoginPage && !isTeacher"
      class="ushell__logout"
      type="button"
      title="退出登录"
      @click="onLogout"
    >
      <span>退出登录</span>
    </button>

    <!-- 教师端：底部导航栏 -->
    <nav v-if="isTeacher && !isLoginPage" class="ushell__nav" aria-label="教师端主导航">
      <button
        v-for="item in navItems"
        :key="item.key"
        type="button"
        class="ushell__nav-btn"
        :class="{ 'ushell__nav-btn--on': activeKey === item.key }"
        @click="go(item)"
      >
        <span class="ushell__nav-icon" aria-hidden="true">{{ item.icon }}</span>
        <span class="ushell__nav-label">{{ item.label }}</span>
      </button>
    </nav>
  </div>
</template>

<style scoped>
.ushell {
  --sh-cyan: #6ba89a;
  --sh-cyan-dark: #4f8f80;
  --sh-cyan-light: #e8f2ef;
  --sh-ink: #3a3631;
  --sh-ink-light: #6b645a;
  --sh-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100vh;
  font-family: var(--sh-brush);
  position: relative;
}

/* 教师端页面底部留出导航高度 */
.ushell--teacher {
  padding-bottom: calc(64px + env(safe-area-inset-bottom, 0px));
}

/* 学生端悬浮退出按钮 */
.ushell__logout {
  position: fixed;
  left: calc(16px + env(safe-area-inset-left, 0px));
  bottom: calc(92px + env(safe-area-inset-bottom, 0px));
  z-index: 200;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 16px;
  border: none;
  border-radius: 999px;
  cursor: pointer;
  background: linear-gradient(160deg, var(--sh-cyan), var(--sh-cyan-dark));
  color: #fff;
  font-family: var(--sh-brush);
  font-size: 14px;
  letter-spacing: 2px;
  font-weight: 600;
  box-shadow: 0 6px 18px rgba(79, 143, 128, 0.35),
    inset 0 1px 0 rgba(255, 255, 255, 0.25);
  transition:
    transform 0.15s ease,
    box-shadow 0.2s ease,
    filter 0.2s ease;
  user-select: none;
}

.ushell__logout:hover {
  filter: brightness(1.05);
  box-shadow: 0 8px 22px rgba(79, 143, 128, 0.45);
}

.ushell__logout:active {
  transform: scale(0.95);
}

/* 教师端底部导航栏 */
.ushell__nav {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 200;
  display: flex;
  max-width: 720px;
  margin: 0 auto;
  padding: 6px 8px calc(6px + env(safe-area-inset-bottom, 0px));
  background: rgba(250, 246, 238, 0.96);
  border-top: 1px solid rgba(107, 168, 154, 0.35);
  box-shadow: 0 -4px 16px rgba(58, 54, 49, 0.08);
  backdrop-filter: blur(8px);
}

.ushell__nav-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 6px 0 4px;
  border: none;
  background: transparent;
  cursor: pointer;
  color: var(--sh-ink-light);
  transition: color 0.2s ease;
}

.ushell__nav-btn--on {
  color: var(--sh-cyan-dark);
}

.ushell__nav-icon {
  font-size: 20px;
  line-height: 1;
  filter: grayscale(0.6) opacity(0.75);
  transition: filter 0.2s ease, transform 0.15s ease;
}

.ushell__nav-btn--on .ushell__nav-icon {
  filter: none;
  transform: translateY(-1px) scale(1.08);
}

.ushell__nav-label {
  font-family: var(--sh-brush);
  font-size: 12px;
  letter-spacing: 2px;
}

@media (min-width: 1024px) {
  .ushell__logout {
    bottom: 28px;
    left: 24px;
  }

  .ushell__nav {
    left: 50%;
    transform: translateX(-50%);
    border-radius: 16px 16px 0 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .ushell__logout,
  .ushell__nav-btn,
  .ushell__nav-icon {
    transition: none;
  }
}
</style>
