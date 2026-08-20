<script setup lang="ts">
// A-19 背诵报告（篇目信息 · 核心统计 · 易错句 · 复习建议）
// TODO: 后端 /report/recitation/{articleId} 接口字段待补齐（getMyRecitationReport），
//       当前用占位数据渲染，接口就绪后替换 fetchReport 内调用即可。
// 时间规范：后端返回 yyyy-MM-dd'T'HH:mm:ss'Z' (UTC)，前端用原生 Date 处理，
//           例：new Date(iso).toISOString().slice(0, 10)，禁止引入 dayjs 等。
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const route = useRoute()

// 路由参数 articleId（路由暂未配置动态段，兼容 params/query 与默认值）
const articleId = Number(route.params.articleId ?? route.query.articleId ?? 1) || 1

// ========== 类型定义（snake_case 对齐后端契约）==========
interface ErrorSentence {
  id: number
  sentence: string
  error_blank: string
  correct_answer: string
  error_count: number
}
interface Suggestion {
  id: number
  type: string
  title: string
  reason: string
}
interface RecitationStats {
  completion: number
  blank_accuracy: number
  reading_minutes: number
  practice_count: number
}
interface RecitationReportData {
  article_id: number
  title: string
  author: string
  dynasty: string
  total_chars: number
  stats: RecitationStats
  error_sentences: ErrorSentence[]
  suggestions: Suggestion[]
}

// ========== 三态 ==========
const loading = ref(false)
const error = ref(false)
const errorMsg = ref('')
const report = ref<RecitationReportData | null>(null)

// TODO: 后端补齐 getMyRecitationReport(articleId)（GET /report/recitation/{articleId}）后替换为真实调用
async function fetchReport(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    // const { data } = await getMyRecitationReport(articleId)
    // report.value = data
    // 占位数据，结构与 mock 对齐，待后端接口就绪后替换
    report.value = {
      article_id: articleId,
      title: '岳阳楼记',
      author: '范仲淹',
      dynasty: '北宋',
      total_chars: 368,
      stats: { completion: 80, blank_accuracy: 90, reading_minutes: 24, practice_count: 3 },
      error_sentences: [
        { id: 1, sentence: '衔远山，吞长江，浩浩汤汤，横无际涯', error_blank: '极涯', correct_answer: '际涯', error_count: 3 },
        { id: 2, sentence: '日星隐曜，山岳潜形', error_blank: '隐跃', correct_answer: '隐曜', error_count: 2 },
        { id: 3, sentence: '上下天光，一碧万顷', error_blank: '壁', correct_answer: '碧', error_count: 2 },
        { id: 4, sentence: '长烟一空，皓月千里', error_blank: '浩', correct_answer: '皓', error_count: 1 },
      ],
      suggestions: [
        { id: 1, type: '背诵', title: '重背第三段「春和景明」', reason: '该段挖空正确率仅 60%，建议结合译文反复诵读' },
        { id: 2, type: '词汇', title: '复习「际涯」「皓月」等高频错词', reason: '这些词在多次练习中均出现错误，需强化记忆' },
        { id: 3, type: '刷题', title: '完成《岳阳楼记》专项选择题 10 题', reason: '通过选择题巩固词义理解，提升整体正确率' },
      ],
    }
  } catch (e: unknown) {
    error.value = true
    errorMsg.value = e instanceof Error ? e.message : '加载背诵报告失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchReport)

// ========== 样式辅助 ==========
function suggestionTypeClass(type: string): string {
  switch (type) {
    case '词汇': return 'rpt__tag--vocab'
    case '背诵': return 'rpt__tag--recite'
    case '刷题': return 'rpt__tag--quiz'
    default: return ''
  }
}

// 环形进度条：根据百分比计算 stroke-dashoffset
function dashOffset(percent: number): number {
  const circumference = 2 * Math.PI * 36
  return circumference * (1 - percent / 100)
}

function goBack(): void {
  router.back()
}
</script>

<template>
  <div class="rpt">
    <!-- 顶部篇目信息 -->
    <header class="rpt__hero">
      <button class="rpt__back" type="button" @click="goBack">←</button>
      <div class="rpt__hero-body">
        <h1 class="rpt__title">{{ report?.title ?? '背诵报告' }}</h1>
        <p v-if="report" class="rpt__meta">
          {{ report.dynasty }} · {{ report.author }} · 全文 {{ report.total_chars }} 字
        </p>
      </div>
      <div class="rpt__seal" aria-hidden="true">报</div>
    </header>

    <!-- 三态：加载 / 错误 / 空 / 正常 -->
    <LoadingSpinner v-if="loading" :size="40" tip="加载背诵报告中..." />
    <ErrorTip v-else-if="error" title="加载失败" :message="errorMsg" @retry="fetchReport" />
    <EmptyState v-else-if="!report" icon="📜" title="暂无背诵报告" description="还没有这篇目的背诵记录" />

    <!-- 核心统计卡片 -->
    <template v-else>
    <section class="rpt__stats">
      <!-- 篇目完成度 -->
      <div class="rpt__stat-card">
        <svg class="rpt__ring" viewBox="0 0 80 80">
          <circle class="rpt__ring-bg" cx="40" cy="40" r="36" />
          <circle
            class="rpt__ring-fill"
            cx="40"
            cy="40"
            r="36"
            :stroke-dashoffset="dashOffset(report.stats.completion)"
          />
        </svg>
        <div class="rpt__ring-text">
          <span class="rpt__ring-value">{{ report.stats.completion }}%</span>
          <span class="rpt__ring-label">完成度</span>
        </div>
      </div>

      <!-- 挖空正确率 -->
      <div class="rpt__stat-card">
        <svg class="rpt__ring" viewBox="0 0 80 80">
          <circle class="rpt__ring-bg" cx="40" cy="40" r="36" />
          <circle
            class="rpt__ring-fill rpt__ring-fill--green"
            cx="40"
            cy="40"
            r="36"
            :stroke-dashoffset="dashOffset(report.stats.blank_accuracy)"
          />
        </svg>
        <div class="rpt__ring-text">
          <span class="rpt__ring-value">{{ report.stats.blank_accuracy }}%</span>
          <span class="rpt__ring-label">正确率</span>
        </div>
      </div>

      <!-- 朗读总时长 -->
      <div class="rpt__stat-card rpt__stat-card--simple">
        <span class="rpt__simple-icon">🔊</span>
        <span class="rpt__simple-value">{{ report.stats.reading_minutes }}</span>
        <span class="rpt__simple-label">分钟朗读</span>
      </div>

      <!-- 练习次数 -->
      <div class="rpt__stat-card rpt__stat-card--simple">
        <span class="rpt__simple-icon">📝</span>
        <span class="rpt__simple-value">{{ report.stats.practice_count }}</span>
        <span class="rpt__simple-label">次练习</span>
      </div>
    </section>

    <!-- 易错句列表 -->
    <section class="rpt__section">
      <h2 class="rpt__section-title">
        <span class="rpt__section-icon">⚠️</span>
        易错句列表
        <span class="rpt__section-count">{{ report.error_sentences.length }}</span>
      </h2>
      <ul class="rpt__error-list">
        <li
          v-for="item in report.error_sentences"
          :key="item.id"
          class="rpt__error-item"
        >
          <div class="rpt__error-head">
            <span class="rpt__error-no">#{{ item.id }}</span>
            <span class="rpt__error-count">错 {{ item.error_count }} 次</span>
          </div>
          <p class="rpt__error-sentence">{{ item.sentence }}</p>
          <div class="rpt__error-detail">
            <span class="rpt__error-label">易错空：</span>
            <span class="rpt__error-blank">{{ item.error_blank }}</span>
            <span class="rpt__error-arrow">→</span>
            <span class="rpt__error-correct">{{ item.correct_answer }}</span>
          </div>
        </li>
      </ul>
    </section>

    <!-- 建议复习内容 -->
    <section class="rpt__section">
      <h2 class="rpt__section-title">
        <span class="rpt__section-icon">💡</span>
        建议复习内容
      </h2>
      <ul class="rpt__sugg-list">
        <li
          v-for="s in report.suggestions"
          :key="s.id"
          class="rpt__sugg-item"
        >
          <span class="rpt__tag" :class="suggestionTypeClass(s.type)">{{ s.type }}</span>
          <div class="rpt__sugg-body">
            <h3 class="rpt__sugg-title">{{ s.title }}</h3>
            <p class="rpt__sugg-reason">{{ s.reason }}</p>
          </div>
        </li>
      </ul>
    </section>
    </template>
  </div>
</template>

<style scoped>
.rpt {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-correct: #3d8b54;
  --guo-wrong: #b8442d;
  --guo-wrong-bg: rgba(184, 68, 45, 0.08);
  --guo-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100%;
  padding: clamp(6px, 0.8vw, 10px) clamp(var(--spacing-md), 4vw, var(--spacing-lg)) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige);
  background-image:
    radial-gradient(circle at 10% 0%, rgba(107, 168, 154, 0.08) 0%, transparent 40%),
    radial-gradient(circle at 90% 100%, rgba(184, 68, 45, 0.05) 0%, transparent 40%);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  color: var(--guo-ink);
}

/* ---------- 顶部 ---------- */
.rpt__hero {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.rpt__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.rpt__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.rpt__hero-body {
  flex: 1;
  min-width: 0;
}

.rpt__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.rpt__meta {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.rpt__seal {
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

/* ---------- 统计卡片 ---------- */
.rpt__stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--spacing-sm);
}

.rpt__stat-card {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: var(--spacing-md);
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  position: relative;
  min-height: 120px;
}

/* 环形进度条 */
.rpt__ring {
  width: 76px;
  height: 76px;
  transform: rotate(-90deg);
}

.rpt__ring-bg {
  fill: none;
  stroke: var(--guo-beige);
  stroke-width: 6;
}

.rpt__ring-fill {
  fill: none;
  stroke: var(--guo-cyan);
  stroke-width: 6;
  stroke-linecap: round;
  stroke-dasharray: 226.2;
  transition: stroke-dashoffset 0.6s ease;
}

.rpt__ring-fill--green {
  stroke: var(--guo-correct);
}

.rpt__ring-text {
  position: absolute;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.rpt__ring-value {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  line-height: 1;
}

.rpt__ring-label {
  font-size: 11px;
  color: var(--guo-ink-light);
}

/* 简洁统计卡 */
.rpt__stat-card--simple {
  gap: 4px;
}

.rpt__simple-icon {
  font-size: 22px;
}

.rpt__simple-value {
  font-family: var(--guo-brush);
  font-size: 26px;
  font-weight: 700;
  color: var(--guo-cyan-dark);
  line-height: 1;
}

.rpt__simple-label {
  font-size: 11px;
  color: var(--guo-ink-light);
}

/* ---------- section 通用 ---------- */
.rpt__section {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.rpt__section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  padding-left: 4px;
}

.rpt__section-icon {
  font-size: 16px;
}

.rpt__section-count {
  font-size: 12px;
  color: var(--guo-wrong);
  background: var(--guo-wrong-bg);
  padding: 1px 8px;
  border-radius: var(--radius-full);
}

/* ---------- 易错句列表 ---------- */
.rpt__error-list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin: 0;
  padding: 0;
  list-style: none;
}

.rpt__error-item {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
  border-left: 3px solid var(--guo-wrong);
}

.rpt__error-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-xs);
}

.rpt__error-no {
  font-family: var(--guo-brush);
  font-size: 13px;
  font-weight: 700;
  color: var(--guo-ink-light);
}

.rpt__error-count {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: var(--radius-full);
  background: var(--guo-wrong-bg);
  color: var(--guo-wrong);
  font-weight: 600;
}

.rpt__error-sentence {
  font-family: var(--guo-brush);
  font-size: 15px;
  line-height: 1.8;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-sm);
}

.rpt__error-detail {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  font-size: 12px;
  flex-wrap: wrap;
}

.rpt__error-label {
  color: var(--guo-ink-light);
}

.rpt__error-blank {
  padding: 1px 8px;
  border-radius: var(--radius-sm);
  background: var(--guo-wrong-bg);
  color: var(--guo-wrong);
  font-weight: 600;
}

.rpt__error-arrow {
  color: var(--guo-ink-light);
}

.rpt__error-correct {
  padding: 1px 8px;
  border-radius: var(--radius-sm);
  background: rgba(61, 139, 84, 0.1);
  color: var(--guo-correct);
  font-weight: 600;
}

/* ---------- 复习建议 ---------- */
.rpt__sugg-list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin: 0;
  padding: 0;
  list-style: none;
}

.rpt__sugg-item {
  display: flex;
  gap: var(--spacing-sm);
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.rpt__tag {
  flex-shrink: 0;
  font-size: 11px;
  padding: 2px 10px;
  border-radius: var(--radius-full);
  font-weight: 500;
  height: fit-content;
}

.rpt__tag--vocab {
  background: #fef3e7;
  color: #b8732d;
}

.rpt__tag--recite {
  background: #e7f0ef;
  color: #4f8f80;
}

.rpt__tag--quiz {
  background: #eee7f5;
  color: #6b4f8f;
}

.rpt__sugg-body {
  flex: 1;
  min-width: 0;
}

.rpt__sugg-title {
  font-family: var(--guo-brush);
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  line-height: 1.4;
}

.rpt__sugg-reason {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
  line-height: 1.6;
}

@media (min-width: 480px) {
  .rpt__stats {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (min-width: 430px) {
  .rpt__title {
    letter-spacing: 6px;
  }
}
</style>
