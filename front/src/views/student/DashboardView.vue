<script setup lang="ts">
// A-08 学习仪表盘（对接 @/api/vocabulary getUnits + Mock 拦截）
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { clearAuth, getUserName } from '@/utils/auth'
import { getUnits } from '@/api/vocabulary'
import type { Unit } from '@/types/vocabulary'
import Toast from '@/components/Toast.vue'

// ========== 类型 ==========
type TaskStatus = 'pending' | 'urgent'

interface ReviewTask {
  id: number
  name: string
  deadline: string
  status: TaskStatus
}

interface ProgressItem {
  key: string
  label: string
  percent: number
  color: string
}

interface QuickEntry {
  key: string
  label: string
  icon: string
  to?: string
}

// ========== 顶部日期 ==========
const weekDays = ['日', '一', '二', '三', '四', '五', '六']
const now = new Date()
const todayText = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 星期${weekDays[now.getDay()]}`
const helloName = getUserName() || '同学'

// ========== API 数据 ==========
const units = ref<Unit[]>([])
const unitsLoading = ref(true)

async function loadUnits(): Promise<void> {
  try {
    const res = await getUnits()
    if (res.data) {
      units.value = res.data
    }
  } catch {
    // 静默失败，面板展示空状态
  } finally {
    unitsLoading.value = false
  }
}

onMounted(() => {
  loadUnits()
})

// ========== 静态数据（Day2 无对应 API，后续接口就绪后迁移） ==========
const reviewTasks: ReviewTask[] = [
  { id: 1, name: '《岳阳楼记》背诵复习', deadline: '今日 21:00', status: 'urgent' },
  { id: 2, name: '第三单元词汇闯关', deadline: '明日 08:00', status: 'pending' },
  { id: 3, name: '《醉翁亭记》填空练习', deadline: '08-14', status: 'pending' },
]

const progressList: ProgressItem[] = [
  { key: 'vocab', label: '词汇掌握率', percent: 65, color: 'var(--color-primary)' },
  { key: 'recite', label: '背诵完成率', percent: 40, color: 'var(--color-warning)' },
  { key: 'quiz', label: '测验正确率', percent: 78, color: 'var(--color-success)' },
]

const quickEntries: QuickEntry[] = [
  { key: 'words', label: '词汇学习', icon: '📖', to: '/student/words' },
  { key: 'recite', label: '篇章背诵', icon: '📜', to: '/student/articles' },
  { key: 'practice', label: '刷题训练', icon: '✍️', to: '/student/practice' },
]

// ========== 路由跳转 ==========
const router = useRouter()

function onEntry(entry: QuickEntry): void {
  if (entry.to) {
    router.push(entry.to)
  } else {
    showToast('info', '该功能将在后续页面完成')
  }
}

// ========== 退出登录 ==========
function onLogout(): void {
  clearAuth()
  router.push('/student/login')
}

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}
</script>

<template>
  <div class="dashboard">
    <!-- 顶部欢迎 -->
    <header class="dashboard__header">
      <div class="dashboard__welcome">
        <p class="dashboard__hello">欢迎回来，{{ helloName }}</p>
        <p class="dashboard__date">{{ todayText }}</p>
      </div>
      <div class="dashboard__header-right">
        <div class="dashboard__seal" aria-hidden="true">文</div>
        <button class="dashboard__logout" type="button" @click="onLogout">退出登录</button>
      </div>
    </header>

    <!-- 今日复习任务 -->
    <section class="dashboard__panel">
      <div class="dashboard__panel-head">
        <h2 class="dashboard__panel-title">今日复习任务</h2>
        <router-link class="dashboard__link" to="/student/review">查看全部</router-link>
      </div>
      <ul class="dashboard__tasks">
        <li v-for="t in reviewTasks" :key="t.id" class="dashboard__task">
          <div class="dashboard__task-info">
            <p class="dashboard__task-name">{{ t.name }}</p>
            <p class="dashboard__task-deadline">
              <span class="dashboard__dot" :class="{ 'dashboard__dot--urgent': t.status === 'urgent' }" />
              截止：{{ t.deadline }}
            </p>
          </div>
          <span v-if="t.status === 'urgent'" class="dashboard__badge">即将到期</span>
        </li>
      </ul>
    </section>

    <!-- 单元列表（API 拉取） -->
    <section class="dashboard__panel">
      <div class="dashboard__panel-head">
        <h2 class="dashboard__panel-title">学习单元</h2>
      </div>
      <div v-if="unitsLoading" class="dashboard__loading">加载中...</div>
      <ul v-else-if="units.length" class="dashboard__units">
        <li v-for="u in units" :key="u.id" class="dashboard__unit">
          <span class="dashboard__unit-name">{{ u.name }}</span>
          <span class="dashboard__unit-count">{{ u.word_count ?? 0 }} 词</span>
        </li>
      </ul>
      <p v-else class="dashboard__empty">暂无单元数据</p>
    </section>

    <!-- 学习进度概览 -->
    <section class="dashboard__panel">
      <div class="dashboard__panel-head">
        <h2 class="dashboard__panel-title">学习进度概览</h2>
      </div>
      <div class="dashboard__progress-list">
        <div v-for="p in progressList" :key="p.key" class="dashboard__progress">
          <div class="dashboard__progress-label">
            <span>{{ p.label }}</span>
            <span class="dashboard__progress-value">{{ p.percent }}%</span>
          </div>
          <div class="dashboard__bar">
            <div class="dashboard__bar-fill" :style="{ width: `${p.percent}%`, background: p.color }" />
          </div>
        </div>
      </div>
    </section>

    <!-- 快速入口 -->
    <section class="dashboard__panel">
      <div class="dashboard__panel-head">
        <h2 class="dashboard__panel-title">快速入口</h2>
      </div>
      <div class="dashboard__entries">
        <button
          v-for="e in quickEntries"
          :key="e.key"
          class="dashboard__entry"
          type="button"
          @click="onEntry(e)"
        >
          <span class="dashboard__entry-icon">{{ e.icon }}</span>
          <span class="dashboard__entry-label">{{ e.label }}</span>
        </button>
      </div>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
.dashboard {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* ========== 顶部欢迎头 ========== */
.dashboard__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  box-shadow: var(--shadow-sm);
  position: relative;
}

/* 朱砂顶饰条 */
.dashboard__header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 20px;
  right: 20px;
  height: 3px;
  background: linear-gradient(90deg,
    transparent 0%,
    var(--color-primary) 20%,
    var(--color-primary) 80%,
    transparent 100%);
  border-radius: 2px;
}

.dashboard__welcome {
  min-width: 0;
}

.dashboard__hello {
  font-family: var(--font-family-display);
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-ink);
  letter-spacing: 3px;
}

.dashboard__date {
  margin-top: var(--spacing-xs);
  font-size: 13px;
  color: var(--color-ink-soft);
  letter-spacing: 1px;
}

.dashboard__header-right {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.dashboard__seal {
  flex-shrink: 0;
  width: clamp(42px, 12vw, 56px);
  height: clamp(42px, 12vw, 56px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-hover) 100%);
  color: var(--color-text-inverse);
  font-family: var(--font-family-display);
  font-size: clamp(20px, 6vw, 26px);
  font-weight: 700;
  box-shadow: 0 3px 8px rgba(179, 58, 58, 0.4);
  /* 印章旋转 + 粗糙感 */
  transform: rotate(-3deg);
  letter-spacing: 0;
}

.dashboard__logout {
  flex-shrink: 0;
  padding: var(--spacing-xs) var(--spacing-md);
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-ink-soft);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  letter-spacing: 2px;
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}

.dashboard__logout:hover {
  color: var(--color-primary);
  border-color: var(--color-primary);
  background: var(--color-primary-lighter);
}

/* ========== 面板（卷轴式） ========== */
.dashboard__panel {
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
  position: relative;
}

/* 面板装饰：顶部朱砂细线 */
.dashboard__panel::before {
  content: '';
  position: absolute;
  top: 4px;
  left: 16px;
  right: 16px;
  height: 2px;
  background: linear-gradient(90deg,
    transparent 0%,
    var(--color-primary-light) 30%,
    var(--color-primary-light) 70%,
    transparent 100%);
  opacity: 0.6;
}

.dashboard__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
}

.dashboard__panel-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-family: var(--font-family-display);
  font-size: 17px;
  font-weight: 600;
  color: var(--color-ink);
  letter-spacing: 3px;
}

.dashboard__panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 18px;
  background: var(--color-primary);
  border-radius: 2px;
}

.dashboard__link {
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-primary);
  letter-spacing: 2px;
}

.dashboard__link:hover {
  color: var(--color-primary-hover);
  text-decoration: underline;
}

/* ========== 任务列表 ========== */
.dashboard__tasks {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.dashboard__task {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-sm);
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  transition: background 0.2s;
}

.dashboard__task:hover {
  background: var(--color-primary-lighter);
}

.dashboard__task-info { min-width: 0; }

.dashboard__task-name {
  font-family: var(--font-family);
  font-size: 14px;
  color: var(--color-ink);
  font-weight: 500;
  letter-spacing: 1px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dashboard__task-deadline {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-ink-soft);
}

.dashboard__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-ink-faint);
}

.dashboard__dot--urgent {
  background: var(--color-primary);
  box-shadow: 0 0 0 2px var(--color-primary-light);
}

.dashboard__badge {
  flex-shrink: 0;
  padding: 3px var(--spacing-sm);
  font-family: var(--font-family-display);
  font-size: 11px;
  color: var(--color-primary);
  background: var(--color-primary-lighter);
  border: 1px solid var(--color-primary-light);
  border-radius: var(--radius-sm);
  letter-spacing: 2px;
}

/* ========== 单元列表 ========== */
.dashboard__loading,
.dashboard__empty {
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-ink-soft);
  text-align: center;
  padding: var(--spacing-md);
  letter-spacing: 2px;
}

.dashboard__units {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.dashboard__unit {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: background 0.2s, border-color 0.2s;
}

.dashboard__unit:hover {
  background: var(--color-primary-lighter);
  border-color: var(--color-primary-light);
}

.dashboard__unit-name {
  font-family: var(--font-family-display);
  font-size: 15px;
  color: var(--color-ink);
  font-weight: 500;
  letter-spacing: 2px;
}

.dashboard__unit-count {
  font-family: var(--font-family);
  font-size: 12px;
  color: var(--color-ink-soft);
}

/* ========== 进度条 ========== */
.dashboard__progress-list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.dashboard__progress-label {
  display: flex;
  justify-content: space-between;
  font-family: var(--font-family-display);
  font-size: 13px;
  color: var(--color-ink);
  margin-bottom: var(--spacing-xs);
  letter-spacing: 2px;
}

.dashboard__progress-value {
  font-weight: 600;
  color: var(--color-primary);
}

.dashboard__bar {
  height: 10px;
  background: var(--color-bg-tertiary);
  border-radius: var(--radius-full);
  overflow: hidden;
  box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.08);
}

.dashboard__bar-fill {
  height: 100%;
  border-radius: var(--radius-full);
  transition: width 0.4s ease;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.3);
}

/* ========== 快速入口 ========== */
.dashboard__entries {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--spacing-sm);
}

.dashboard__entry {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) var(--spacing-xs);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  transition: background 0.2s, border-color 0.2s, transform 0.15s;
}

.dashboard__entry:hover {
  background: var(--color-primary-lighter);
  border-color: var(--color-primary-light);
  transform: translateY(-2px);
}

.dashboard__entry-icon {
  font-size: 28px;
  line-height: 1;
  /* 古风去 emoji，用印章风格文字；保留但缩小对比度 */
  filter: grayscale(30%) sepia(20%);
}

.dashboard__entry-label {
  font-family: var(--font-family-display);
  font-size: 14px;
  color: var(--color-ink);
  letter-spacing: 3px;
}

@media (min-width: 390px) {
  .dashboard__entries { gap: var(--spacing-md); }
  .dashboard__entry-icon { font-size: 32px; }
}

@media (min-width: 430px) {
  .dashboard__hello { letter-spacing: 4px; }
  .dashboard__panel-title { font-size: 18px; }
}
</style>
