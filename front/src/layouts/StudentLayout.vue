<script setup lang="ts">
// 学生端主布局：底部 4 Tab 导航 + 页面内容区（KeepAlive 缓存）
// 国风主题：米白、浅青、楷体、大圆角、淡阴影；图标使用 Iconfont（文言斩 项目图标库）
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()

interface TabItem {
  key: string
  label: string
  icon: string
  to: string
  matchPrefix: string
}

const tabs: TabItem[] = [
  { key: 'home',       label: '首页', icon: 'icon-shouye', to: '/student/home',       matchPrefix: '/student/home' },
  { key: 'reviewtask', label: '任务', icon: 'icon-renwu', to: '/student/reviewtask', matchPrefix: '/student/reviewtask' },
  { key: 'errorbook',  label: '错题', icon: 'icon-cuoti', to: '/student/errorbook',  matchPrefix: '/student/errorbook' },
  { key: 'profile',    label: '我',   icon: 'icon-wode',  to: '/student/profile',    matchPrefix: '/student/profile' },
]

/**
 * 当前激活 Tab：
 * - 4 个主路径严格匹配时高亮
 * - 其他下钻页面（词汇、闯关、刷题、报告等）不高亮任何 Tab
 */
const activeKey = computed<string>(() => {
  const p = route.path
  const hit = tabs.find((t) => p === t.to || p.startsWith(t.matchPrefix + '/'))
  return hit ? hit.key : ''
})

function onTabClick(tab: TabItem): void {
  if (route.path === tab.to) return
  router.push(tab.to)
}
</script>

<template>
  <div class="sl">
    <!-- 页面内容区（由路由填充，KeepAlive 缓存切页状态） -->
    <main class="sl__main">
      <router-view v-slot="{ Component }">
        <KeepAlive :max="15">
          <component :is="Component" />
        </KeepAlive>
      </router-view>
    </main>

    <!-- 底部 Tab 导航栏 -->
    <nav class="sl__tabbar" role="tablist" aria-label="学生端主导航">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="sl-tab"
        :class="{ 'sl-tab--active': activeKey === tab.key }"
        role="tab"
        :aria-selected="activeKey === tab.key"
        :aria-label="tab.label"
        @click="onTabClick(tab)"
      >
        <i class="iconfont sl-tab__icon" :class="tab.icon"></i>
        <span class="sl-tab__label">{{ tab.label }}</span>
      </button>
    </nav>
  </div>
</template>

<style scoped>
.sl {
  /* —— 国风调色板（与 DashboardView 保持一致）—— */
  --sl-beige: #f5efe2;
  --sl-beige-light: #faf6ee;
  --sl-cyan: #6ba89a;
  --sl-cyan-dark: #4f8f80;
  --sl-cyan-light: #e8f2ef;
  --sl-ink: #3a3631;
  --sl-ink-light: #6b645a;
  --sl-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100vh;
  background: var(--sl-beige);
  font-family: var(--sl-brush);
  color: var(--sl-ink);
  /* 留出底部 Tab 栏空间 */
  padding-bottom: calc(72px + env(safe-area-inset-bottom, 0px));
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  position: relative;
}

/* 内容区：完全交给子页面自行排布，不做任何限制 */
.sl__main {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 0;
}

/* ---------- 底部 Tab 栏（白色平整贴底，对齐任务页风格） ---------- */
.sl__tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
  padding: 8px clamp(12px, 3vw, 24px) calc(8px + env(safe-area-inset-bottom, 0px));
  background: #f5efe2;
  border-top: 1px solid rgba(58, 54, 49, 0.08);
  box-shadow: 0 -1px 8px rgba(58, 54, 49, 0.04);
}

.sl-tab {
  appearance: none;
  border: none;
  background: transparent;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 6px 8px 4px;
  border-radius: 14px;
  font-family: var(--sl-brush);
  color: var(--sl-ink-light);
  transition:
    color 0.2s ease,
    background 0.2s ease,
    transform 0.15s ease;
  user-select: none;
}

.sl-tab:hover {
  color: var(--sl-cyan-dark);
  background: var(--sl-cyan-light);
}

.sl-tab:active {
  transform: scale(0.96);
}

.sl-tab--active {
  color: var(--sl-cyan-dark);
  background: var(--sl-cyan-light);
  box-shadow: inset 0 0 0 1px rgba(107, 168, 154, 0.35);
}

.sl-tab__icon {
  font-size: clamp(20px, 3vw, 24px);
  line-height: 1;
}

.sl-tab__label {
  font-size: clamp(12px, 1.2vw, 13px);
  letter-spacing: 2px;
  font-weight: 600;
}

/* 桌面端：底部栏全宽贴底，与任务页统一（不再悬浮圆角） */
@media (min-width: 1024px) {
  .sl__tabbar {
    max-width: none;
    left: 0;
    right: 0;
    transform: none;
    border-left: none;
    border-right: none;
    border-top-left-radius: 0;
    border-top-right-radius: 0;
  }
}

/* 尊重「减弱动效」系统偏好 */
@media (prefers-reduced-motion: reduce) {
  .sl-tab {
    transition: none;
  }
}
</style>
