<script setup lang="ts">
// 学生端首页 · 5 张功能卡 + 学习进度区
// 图标仅用 Emoji 占位，不引入任何图标库
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import EmptyState from '@/components/EmptyState.vue'
import Toast from '@/components/Toast.vue'
import { getDashboard, type DashboardData, type ReviewTask } from '@/api/dashboard'

const router = useRouter()

interface Feature {
  key: string
  title: string
  icon: string
  description: string
  to: string
}

// 核心快捷入口（4 张）：第一行 2 张，第二行 2 张
const coreRow1: Feature[] = [
  { key: 'words',      title: '词汇学习', icon: 'icon-xuexi-',     description: '速记字词，夯实根基。', to: '/student/words' },
  { key: 'articles',   title: '篇章中心', icon: 'icon-xuexi1',    description: '通读经典，默写填空。', to: '/student/articles' },
]
const coreRow2: Feature[] = [
  { key: 'practice',   title: '独立刷题', icon: 'icon-xuexi',     description: '即时反馈，巩固脉络。', to: '/student/practice' },
  { key: 'quiz',       title: '单元闯关', icon: 'icon-chuangguan', description: '逐层挑战，循序渐进。', to: '/student/quiz/1' },
]

interface SimpleStat {
  key: string
  label: string
  value: string
}

interface ProgressItem {
  key: string
  label: string
  percent: number
}

// ========== 三态 ==========
const loading = ref(false)
const error = ref(false)
const errorMsg = ref('')
const dashboard = ref<DashboardData | null>(null)

// 统计数据卡（从 dashboard 动态生成，snake_case 字段对齐后端）
const simpleStats = computed<SimpleStat[]>(() => {
  const d = dashboard.value
  if (!d) return []
  return [
    { key: 'review', label: '今日待复习', value: `${d.today_review_count} 题` },
    { key: 'learned', label: '今日已学词', value: `${d.today_learned_words} 个` },
    { key: 'mastered', label: '总掌握词汇', value: `${d.total_mastered} / ${d.total_words}` },
    { key: 'streak', label: '连续学习', value: `${d.streak_days} 天` },
    { key: 'time', label: '今日时长', value: `${d.today_minutes} 分` },
  ]
})

// 进度条（vocab / recite / quiz 三维度百分比，对齐后端 progress 对象）
const progressItems = computed<ProgressItem[]>(() => {
  const p = dashboard.value?.progress
  if (!p) return []
  return [
    { key: 'vocab', label: '词汇进度', percent: p.vocab },
    { key: 'recite', label: '背诵进度', percent: p.recite },
    { key: 'quiz', label: '闯关进度', percent: p.quiz },
  ]
})

// 复习任务（urgent 优先排序）
const reviewTasks = computed<ReviewTask[]>(() => {
  const tasks = dashboard.value?.review_tasks ?? []
  return [...tasks].sort((a, b) => {
    if (a.status === 'urgent' && b.status !== 'urgent') return -1
    if (b.status === 'urgent' && a.status !== 'urgent') return 1
    return 0
  })
})

// 时间格式化（原生 Date 处理 UTC，禁止引入 dayjs 等第三方依赖）
function formatDueDate(iso: string): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (isNaN(d.getTime())) return iso
  return `${d.getMonth() + 1}月${d.getDate()}日 ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
}

function taskTypeLabel(type: string): string {
  const map: Record<string, string> = { vocab: '词汇', article: '篇章', quiz: '闯关' }
  return map[type] ?? type
}

async function fetchDashboard(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const { data } = await getDashboard()
    dashboard.value = data
  } catch (e: unknown) {
    error.value = true
    errorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function go(to: string): void {
  router.push(to)
}

// Toast 占位（保留组件挂载即可，暂不触发）
const toastVisible = ref(false)
const toastMessage = ref('')

// —— 进入视口动画（替代 motion/react 的 whileInView）——
const panelRef = ref<HTMLElement | null>(null)
const statRef = ref<HTMLElement | null>(null)
const visiblePanel = ref(false)
const visibleStat = ref(false)

let observer: IntersectionObserver | null = null

onMounted(async () => {
  fetchDashboard()
  await nextTick()
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (prefersReduced) {
    visiblePanel.value = true
    visibleStat.value = true
    return
  }

  observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue
        const name = (entry.target as HTMLElement).dataset.name
        if (name === 'panel' && !visiblePanel.value) visiblePanel.value = true
        if (name === 'stat' && !visibleStat.value) visibleStat.value = true
      }
    },
    { threshold: 0.12 }
  )
  panelRef.value && observer.observe(panelRef.value)
  statRef.value && observer.observe(statRef.value)
})

onUnmounted(() => {
  observer?.disconnect()
  observer = null
})
</script>

<template>
  <section class="dash">
    <!-- 顶部欢迎横幅（仅欢迎文字，无图标） -->
    <header class="dash__banner">
      <div class="dash__welcome">
        <h1 class="dash__hello">欢迎回来，同学</h1>
        <p class="dash__hello-sub">温故而知新，可以为师矣</p>
      </div>
    </header>

    <!-- 核心入口大卡片：5 张卡（上 3 下 2，第二行居中均分） -->
    <section
      class="dash__panel"
      :class="{ 'is-visible': visiblePanel }"
      data-name="panel"
      ref="panelRef"
    >
      <h3 class="dash__panel-title">核心学习</h3>

      <!-- 第一行：3 张 -->
      <div class="dash__row dash__row--3">
        <button
          v-for="(f, i) in coreRow1"
          :key="f.key"
          type="button"
          class="dash-card"
          :class="{ 'is-visible': visiblePanel }"
          :style="{ transitionDelay: `${i * 0.08}s` }"
          @click="go(f.to)"
        >
          <i class="iconfont dash-card__icon" :class="f.icon"></i>
          <h4 class="dash-card__title">{{ f.title }}</h4>
          <p class="dash-card__desc">{{ f.description }}</p>
        </button>
      </div>

      <!-- 第二行：2 张居中均分（容器 max-width 限宽 + 自身 grid 1fr 1fr） -->
      <div class="dash__row dash__row--2">
        <button
          v-for="(f, i) in coreRow2"
          :key="f.key"
          type="button"
          class="dash-card"
          :class="{ 'is-visible': visiblePanel }"
          :style="{ transitionDelay: `${(i + 3) * 0.08}s` }"
          @click="go(f.to)"
        >
          <i class="iconfont dash-card__icon" :class="f.icon"></i>
          <h4 class="dash-card__title">{{ f.title }}</h4>
          <p class="dash-card__desc">{{ f.description }}</p>
        </button>
      </div>
    </section>

    <!-- 学习进度区块（独立铺满，接真实后端 /me/dashboard） -->
    <section
      class="dash__panel dash__panel--stat"
      :class="{ 'is-visible': visibleStat }"
      data-name="stat"
      ref="statRef"
    >
      <h3 class="dash__panel-title">学习进度</h3>

      <!-- 三态：loading / error / empty / 正常 -->
      <LoadingSpinner v-if="loading" />
      <ErrorTip
        v-else-if="error"
        title="数据加载失败"
        :message="errorMsg"
        @retry="fetchDashboard"
      />
      <EmptyState
        v-else-if="!dashboard"
        icon="📜"
        title="暂无学习数据"
        description="快去开始第一天的学习吧"
      />
      <template v-else>
        <!-- 上方：统计数据卡（今日待复习 / 已学词 / 掌握词汇 / 连续天数 / 今日时长） -->
        <div class="dash-stats">
          <div
            v-for="(s, i) in simpleStats"
            :key="s.key"
            class="dash-stats__card"
            :class="{ 'is-visible': visibleStat }"
            :style="{ transitionDelay: `${i * 0.08}s` }"
          >
            <span class="dash-stats__label">{{ s.label }}</span>
            <span class="dash-stats__value">{{ s.value }}</span>
          </div>
        </div>

        <!-- 中部：三维度进度条（vocab / recite / quiz） -->
        <div class="dash-progress-list">
          <div
            v-for="(p, i) in progressItems"
            :key="p.key"
            class="dash-progress"
            :class="{ 'is-visible': visibleStat }"
            :style="{ transitionDelay: `${0.16 + i * 0.08}s` }"
          >
            <div class="dash-progress__head">
              <span class="dash-progress__label">{{ p.label }}</span>
              <span class="dash-progress__value">{{ p.percent }}%</span>
            </div>
            <div
              class="dash-progress__bar"
              role="progressbar"
              :aria-label="p.label"
              :aria-valuenow="p.percent"
              aria-valuemin="0"
              aria-valuemax="100"
            >
              <div
                class="dash-progress__fill"
                :style="{ width: `${p.percent}%` }"
              ></div>
            </div>
          </div>
        </div>

        <!-- 下方：今日复习任务列表 -->
        <div v-if="reviewTasks.length" class="dash-tasks">
          <h4 class="dash-tasks__title">今日复习任务</h4>
          <div class="dash-tasks__list">
            <div
              v-for="t in reviewTasks"
              :key="t.id"
              class="dash-task"
              :class="`dash-task--${t.status}`"
            >
              <div class="dash-task__main">
                <span class="dash-task__type">{{ taskTypeLabel(t.type) }}</span>
                <span class="dash-task__name">{{ t.title }}</span>
              </div>
              <div class="dash-task__meta">
                <span
                  class="dash-task__status"
                  :class="`dash-task__status--${t.status}`"
                >
                  {{ t.status === 'urgent' ? '紧急' : '待办' }}
                </span>
                <span v-if="t.due_at" class="dash-task__due">{{ formatDueDate(t.due_at) }}</span>
              </div>
            </div>
          </div>
        </div>
      </template>
    </section>

    <Toast v-model:visible="toastVisible" type="info" :message="toastMessage" :duration="1500" />
  </section>
</template>

<style scoped>
.dash {
  /* —— 国风调色板（对齐 ReviewView 风格：米白外底 + 米白卡片 + 浅青强调）—— */
  --dash-bg: #f5efe2;            /* 米白外底（与底栏 / 任务页背景统一） */
  --dash-card: #faf6ee;          /* 卡片米白（与任务页 rev__item / rev__stats 数据卡完全一致） */
  --dash-cyan: #6ba89a;          /* 浅青强调 */
  --dash-cyan-dark: #4f8f80;
  --dash-cyan-light: #e8f2ef;
  --dash-ink: #3a3631;
  --dash-ink-light: #6b645a;
  --dash-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;
  --dash-radius: 12px;           /* 圆角 12px（对齐任务页紧凑感） */
  --dash-gap: 20px;              /* 间隙 20px（稍紧凑） */

  min-height: 100%;
  padding: clamp(6px, 0.8vw, 10px) clamp(14px, 3vw, 36px) clamp(18px, 2vw, 26px);
  background: var(--dash-bg);
  background-image:
    radial-gradient(circle at 8% 0%, rgba(107, 168, 154, 0.05) 0%, transparent 42%),
    radial-gradient(circle at 92% 100%, rgba(107, 168, 154, 0.04) 0%, transparent 42%);
  color: var(--dash-ink);
  font-family: var(--dash-brush);
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: var(--dash-gap);
}

/* ---------- 顶部欢迎横幅 ---------- */
.dash__banner {
  padding: clamp(12px, 2vw, 16px) clamp(16px, 3vw, 22px);
  background: var(--dash-card);
  border-radius: var(--dash-radius);
  border-left: 4px solid var(--dash-cyan);
  box-shadow: 0 1px 3px rgba(58, 54, 49, 0.05);
}

.dash__hello {
  font-family: var(--dash-brush);
  font-size: clamp(18px, 2.2vw, 24px);
  font-weight: 700;
  color: var(--dash-ink);
  letter-spacing: 3px;
  margin: 0;
}

.dash__hello-sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--dash-ink-light);
  letter-spacing: 1px;
}

/* ---------- 大卡片容器（横向拉满） ---------- */
.dash__panel {
  background: var(--dash-card);
  border-radius: var(--dash-radius);
  padding: clamp(18px, 2vw, 26px);
  border: 1px solid rgba(107, 168, 154, 0.12);
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.05);
  /* 进入动画初始态 */
  opacity: 0;
  transform: translateY(-8px);
  filter: blur(4px);
  transition: opacity 0.8s ease, transform 0.8s ease, filter 0.8s ease;
}

.dash__panel.is-visible {
  opacity: 1;
  transform: translateY(0);
  filter: blur(0);
}

/* 大卡片小标题（对齐任务页风格：去竖线装饰，纯文字加粗靠左） */
.dash__panel-title {
  margin: 0 0 14px 0;
  padding-left: 0;
  font-family: var(--dash-brush);
  font-size: clamp(15px, 1.5vw, 17px);
  font-weight: 700;
  color: var(--dash-ink);
  letter-spacing: 2px;
}

/* ---------- 两行容器 ---------- */
.dash__row {
  display: grid;
  gap: var(--dash-gap);
}

/* 第一行：2 列 1fr */
.dash__row--3 {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin-bottom: var(--dash-gap);
}

/* 第二行：2 列 1fr */
.dash__row--2 {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

/* ---------- 功能卡片（尺寸一致，纯白卡） ---------- */
.dash-card {
  appearance: none;
  border: 1px solid transparent;
  background: var(--dash-bg);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  gap: 10px;
  font-family: var(--dash-brush);
  color: var(--dash-ink);
  border-radius: var(--dash-radius);
  box-shadow: 0 1px 3px rgba(58, 54, 49, 0.05);
  padding: clamp(20px, 2vw, 28px) clamp(14px, 1.5vw, 20px);
  min-height: 150px;
  /* 进入动画初始态 */
  opacity: 0;
  transform: translateY(-8px);
  filter: blur(4px);
  transition:
    opacity 0.8s ease,
    transform 0.8s ease,
    filter 0.8s ease,
    background 0.25s ease,
    border-color 0.25s ease,
    box-shadow 0.25s ease;
}

.dash-card.is-visible {
  opacity: 1;
  transform: translateY(0);
  filter: blur(0);
}

.dash-card:hover {
  background: var(--dash-cyan-light);
  border-color: var(--dash-cyan);
  box-shadow: 0 4px 12px rgba(107, 168, 154, 0.18);
}

.dash-card:active {
  transform: scale(0.98);
}

.dash-card__icon {
  font-size: clamp(28px, 3vw, 38px);
  line-height: 1;
}

.dash-card__title {
  font-family: var(--dash-brush);
  font-weight: 700;
  font-size: clamp(15px, 1.5vw, 19px);
  letter-spacing: 3px;
  color: var(--dash-cyan-dark);
  margin: 0;
}

.dash-card__desc {
  line-height: 1.6;
  font-size: clamp(12px, 0.9vw, 13px);
  color: var(--dash-ink-light);
  letter-spacing: 1px;
  margin: 0;
}

/* ---------- 学习进度：上方 3 张数据卡 + 下方 1 条进度条 ---------- */

/* 3 张均等数据卡：桌面端 3 列，手机端自动换行 2 / 3 列自适应 */
.dash-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--dash-gap);
  margin-bottom: var(--dash-gap);
}

.dash-stats__card {
  background: var(--dash-card);
  border-radius: var(--dash-radius);
  padding: clamp(16px, 1.6vw, 22px) 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  box-shadow: 0 1px 3px rgba(58, 54, 49, 0.05);
  border: 1px solid transparent;
  transition:
    border-color 0.2s ease,
    transform 0.15s ease,
    opacity 0.8s ease,
    filter 0.8s ease;
  opacity: 0;
  transform: translateY(-8px);
  filter: blur(4px);
  /* 卡片高度由内容决定，默认一行字 3 张等高 */
}

.dash-stats__card.is-visible {
  opacity: 1;
  transform: translateY(0);
  filter: blur(0);
}

.dash-stats__card:hover {
  border-color: var(--dash-cyan);
  transform: translateY(-2px);
}

.dash-stats__label {
  font-size: clamp(11px, 0.9vw, 13px);
  color: var(--dash-ink-light);
  letter-spacing: 1px;
  text-align: center;
}

.dash-stats__value {
  font-family: var(--dash-brush);
  font-weight: 800;
  font-size: clamp(18px, 2vw, 24px);
  letter-spacing: 1px;
  color: var(--dash-cyan-dark);
  line-height: 1.2;
}

/* 下方：独立通栏进度条卡片 */
.dash-progress {
  background: var(--dash-card);
  border-radius: var(--dash-radius);
  padding: clamp(16px, 1.8vw, 24px) clamp(16px, 2vw, 28px);
  display: flex;
  flex-direction: column;
  gap: 12px;
  box-shadow: 0 1px 3px rgba(58, 54, 49, 0.05);
  border: 1px solid transparent;
  transition:
    border-color 0.2s ease,
    opacity 0.8s ease,
    transform 0.8s ease,
    filter 0.8s ease;
  opacity: 0;
  transform: translateY(-8px);
  filter: blur(4px);
}

.dash-progress.is-visible {
  opacity: 1;
  transform: translateY(0);
  filter: blur(0);
}

.dash-progress:hover {
  border-color: var(--dash-cyan);
}

.dash-progress__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.dash-progress__label {
  font-size: clamp(11px, 0.9vw, 13px);
  color: var(--dash-ink-light);
  letter-spacing: 1px;
}

.dash-progress__value {
  font-family: var(--dash-brush);
  font-weight: 700;
  font-size: clamp(13px, 1.2vw, 15px);
  color: var(--dash-cyan-dark);
  letter-spacing: 0.5px;
  white-space: nowrap;
}

.dash-progress__bar {
  width: 100%;
  height: 6px;                 /* 纤细精致 */
  background: #efece4;         /* 极浅灰底 */
  border-radius: 999px;
  overflow: hidden;
}

.dash-progress__fill {
  height: 100%;
  background: var(--dash-cyan); /* 项目浅青 #6ba89a */
  border-radius: 999px;
  transition: width 0.6s ease;
}

/* ---------- 多条进度条列表容器 ---------- */
.dash-progress-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: var(--dash-gap);
}

/* ---------- 复习任务列表 ---------- */
.dash-tasks {
  border-top: 1px dashed rgba(107, 168, 154, 0.25);
  padding-top: var(--dash-gap);
}

.dash-tasks__title {
  margin: 0 0 12px;
  font-family: var(--dash-brush);
  font-size: clamp(13px, 1.2vw, 15px);
  font-weight: 700;
  color: var(--dash-ink);
  letter-spacing: 2px;
}

.dash-tasks__list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dash-task {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  background: var(--dash-bg);
  border-radius: 10px;
  border-left: 3px solid var(--dash-cyan);
  transition: background 0.2s ease;
}

.dash-task--urgent {
  border-left-color: #c45c4a; /* 朱砂红：紧急 */
}

.dash-task--pending {
  border-left-color: var(--dash-cyan); /* 浅青：待办 */
}

.dash-task:hover {
  background: var(--dash-cyan-light);
}

.dash-task__main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.dash-task__type {
  flex-shrink: 0;
  padding: 2px 8px;
  font-size: 11px;
  color: var(--dash-cyan-dark);
  background: var(--dash-cyan-light);
  border-radius: 4px;
  letter-spacing: 1px;
}

.dash-task__name {
  font-size: clamp(13px, 1.1vw, 14px);
  color: var(--dash-ink);
  letter-spacing: 1px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dash-task__meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.dash-task__status {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  letter-spacing: 1px;
}

.dash-task__status--urgent {
  color: #c45c4a;
  background: rgba(196, 92, 74, 0.12);
}

.dash-task__status--pending {
  color: var(--dash-cyan-dark);
  background: var(--dash-cyan-light);
}

.dash-task__due {
  font-size: 11px;
  color: var(--dash-ink-light);
  letter-spacing: 0.5px;
  white-space: nowrap;
}

/* ============================================================
   移动端适配（≤480px：手机竖屏）
   - 降低 padding / gap，避免卡片撑爆
   - 缩小字号、Emoji 尺寸
   - 保持"上 3 下 2 + 第二行居中"和 4 张数据卡横向排列，
     但用相对尺寸自适应（flex/grid 1fr，不写死宽度）
   ============================================================ */
@media (max-width: 480px) {
  .dash {
    --dash-gap: 12px;
    padding: 6px 12px 16px;
    gap: var(--dash-gap);
  }

  /* 横幅缩小 */
  .dash__banner {
    padding: 10px 14px;
    border-left-width: 3px;
  }
  .dash__hello {
    font-size: 17px;
    letter-spacing: 2px;
  }
  .dash__hello-sub {
    font-size: 11px;
  }

  /* 大卡容器内边距缩小 */
  .dash__panel {
    padding: 14px 12px;
  }
  .dash__panel-title {
    font-size: 14px;
    letter-spacing: 1.5px;
    margin-bottom: 12px;
  }

  /* 功能卡缩小：pad 减少、min-height 降低 */
  .dash-card {
    padding: 14px 8px;
    min-height: 110px;
    gap: 6px;
  }
  .dash-card__icon {
    font-size: 24px;
  }
  .dash-card__title {
    font-size: 13px;
    letter-spacing: 1.5px;
  }
  .dash-card__desc {
    font-size: 10.5px;
    line-height: 1.5;
    letter-spacing: 0.5px;
  }

  /* 第二行 2 张居中：小屏下 max-width 公式仍然有效，
     但因为 --dash-gap 变了所以会自动适配；这里额外让其
     内容更匀称。 */
  .dash__row--2 {
    /* 直接沿用变量即可，无需改动 */
  }

  /* 学习进度：3 张数据卡小屏 → 自动换行（2列），不挤爆 */
  .dash-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--dash-gap);
    margin-bottom: var(--dash-gap);
  }
  .dash-stats__card {
    padding: 14px 10px;
    gap: 4px;
  }
  .dash-stats__value {
    font-size: 17px;
    letter-spacing: 0.5px;
  }
  .dash-stats__label {
    font-size: 10px;
    letter-spacing: 0.3px;
    line-height: 1.3;
  }

  /* 进度条卡：小屏下更纤细紧凑 */
  .dash-progress {
    padding: 14px 14px;
    gap: 10px;
  }
  .dash-progress__value {
    font-size: 13px;
    letter-spacing: 0.3px;
  }
  .dash-progress__label {
    font-size: 10.5px;
  }
  .dash-progress__bar {
    height: 5px;            /* 手机上更细 */
  }
}

/* 更小的屏幕（≤380px，iPhone SE 等）进一步收一点 */
@media (max-width: 380px) {
  .dash {
    --dash-gap: 10px;
    padding: 4px 10px 14px;
  }
  .dash-card {
    padding: 12px 6px;
    min-height: 104px;
    border-radius: 14px;
  }
  .dash-card__icon {
    font-size: 22px;
  }
  .dash-card__title {
    font-size: 12.5px;
    letter-spacing: 1px;
  }
  .dash-card__desc {
    font-size: 10px;
  }
  .dash-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .dash-stats__card {
    padding: 12px 8px;
    border-radius: 14px;
  }
  .dash-stats__value {
    font-size: 15px;
  }
  .dash-stats__label {
    font-size: 9.5px;
  }
  .dash-progress {
    padding: 12px 12px;
    border-radius: 14px;
  }
}

/* 尊重「减弱动效」系统偏好 */
@media (prefers-reduced-motion: reduce) {
  .dash__panel,
  .dash-card,
  .dash-stats__card,
  .dash-progress {
    opacity: 1 !important;
    transform: none !important;
    filter: none !important;
    transition: background 0.25s ease, border-color 0.25s ease, box-shadow 0.25s ease !important;
  }
}
</style>