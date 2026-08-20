<script setup lang="ts">
// A-20 训练报告（总览 · 四维度 CSS 条形图 · 维度切换）
// TODO: 后端 /report/practice 汇总接口字段待补齐（getMyPracticeReport），
//       当前用占位数据渲染，接口就绪后替换 fetchReport 内调用即可。
// 时间规范：后端返回 yyyy-MM-dd'T'HH:mm:ss'Z' (UTC)，前端用原生 Date 处理，
//           例：new Date(iso).toISOString().slice(0, 10)，禁止引入 dayjs 等。
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()

// ========== 类型定义（snake_case 对齐后端契约）==========
interface PracticeBar {
  label: string
  value: number // 正确率 0~100
  count: number // 题量
}
interface PracticeOverview {
  total_questions: number
  avg_accuracy: number
  total_minutes: number
  streak_days: number
}
interface PracticeReportData {
  overview: PracticeOverview
  by_type: PracticeBar[]
  by_knowledge: PracticeBar[]
  by_article: PracticeBar[]
  by_time: PracticeBar[]
}

// ========== 三态 ==========
const loading = ref(false)
const error = ref(false)
const errorMsg = ref('')
const report = ref<PracticeReportData | null>(null)

// TODO: 后端补齐 getMyPracticeReport()（GET /report/practice）后替换为真实调用
async function fetchReport(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    // const { data } = await getMyPracticeReport()
    // report.value = data
    // 占位数据，结构与 mock 对齐，待后端接口就绪后替换
    report.value = {
      overview: { total_questions: 248, avg_accuracy: 84, total_minutes: 312, streak_days: 8 },
      by_type: [
        { label: '单选题', value: 88, count: 120 },
        { label: '多选题', value: 72, count: 48 },
        { label: '填空题', value: 91, count: 56 },
        { label: '判断题', value: 95, count: 24 },
      ],
      by_knowledge: [
        { label: '一词多义', value: 79, count: 68 },
        { label: '古今异义', value: 86, count: 52 },
        { label: '词义辨析', value: 73, count: 44 },
        { label: '虚词用法', value: 92, count: 38 },
        { label: '特殊句式', value: 68, count: 46 },
      ],
      by_article: [
        { label: '岳阳楼记', value: 90, count: 62 },
        { label: '桃花源记', value: 82, count: 54 },
        { label: '陋室铭', value: 88, count: 38 },
        { label: '醉翁亭记', value: 71, count: 48 },
        { label: '爱莲说', value: 85, count: 46 },
      ],
      by_time: [
        { label: '本周', value: 87, count: 68 },
        { label: '上周', value: 81, count: 62 },
        { label: '两周前', value: 76, count: 54 },
        { label: '三周前', value: 84, count: 64 },
      ],
    }
  } catch (e: unknown) {
    error.value = true
    errorMsg.value = e instanceof Error ? e.message : '加载训练报告失败'
  } finally {
    loading.value = false
  }
}

onMounted(fetchReport)

// ========== 维度切换 ==========
type Dimension = '题型' | '知识点' | '篇目' | '时间'
const dimensions: Dimension[] = ['题型', '知识点', '篇目', '时间']
const activeDim = ref<Dimension>('题型')

const dimensionData = computed<PracticeBar[]>(() => {
  if (!report.value) return []
  switch (activeDim.value) {
    case '题型': return report.value.by_type
    case '知识点': return report.value.by_knowledge
    case '篇目': return report.value.by_article
    case '时间': return report.value.by_time
    default: return []
  }
})

// 环形进度条
function dashOffset(percent: number): number {
  const circumference = 2 * Math.PI * 36
  return circumference * (1 - percent / 100)
}

// 条形图颜色：根据正确率区间返回不同色阶
function barColor(value: number): string {
  if (value >= 90) return 'var(--guo-correct)'
  if (value >= 80) return 'var(--guo-cyan)'
  if (value >= 70) return '#d4a84b'
  return 'var(--guo-wrong)'
}

// 薄弱项：正确率最低的维度项
const weakest = computed<PracticeBar | null>(() => {
  const list = dimensionData.value
  if (list.length === 0) return null
  return list.reduce((min, cur) => (cur.value < min.value ? cur : min), list[0])
})

function goBack(): void {
  router.back()
}
</script>

<template>
  <div class="pr">
    <!-- 顶部 -->
    <header class="pr__hero">
      <button class="pr__back" type="button" @click="goBack">←</button>
      <div class="pr__hero-body">
        <h1 class="pr__title">训练报告</h1>
        <p class="pr__sub">近 4 周刷题数据汇总</p>
      </div>
      <div class="pr__seal" aria-hidden="true">练</div>
    </header>

    <!-- 三态：加载 / 错误 / 空 / 正常 -->
    <LoadingSpinner v-if="loading" :size="40" tip="加载训练报告中..." />
    <ErrorTip v-else-if="error" title="加载失败" :message="errorMsg" @retry="fetchReport" />
    <EmptyState v-else-if="!report" icon="📊" title="暂无训练数据" description="还没有练习记录，去刷题看看吧" />

    <!-- 训练总览 -->
    <template v-else>
    <section class="pr__overview">
      <!-- 累计刷题 -->
      <div class="pr__ov-card">
        <svg class="pr__ring" viewBox="0 0 80 80">
          <circle class="pr__ring-bg" cx="40" cy="40" r="36" />
          <circle
            class="pr__ring-fill"
            cx="40"
            cy="40"
            r="36"
            :stroke-dashoffset="dashOffset(report.overview.avg_accuracy)"
          />
        </svg>
        <div class="pr__ring-text">
          <span class="pr__ring-value">{{ report.overview.avg_accuracy }}%</span>
          <span class="pr__ring-label">平均正确率</span>
        </div>
      </div>

      <!-- 其他三项 -->
      <div class="pr__ov-stats">
        <div class="pr__ov-item">
          <span class="pr__ov-icon">📝</span>
          <span class="pr__ov-value">{{ report.overview.total_questions }}</span>
          <span class="pr__ov-label">累计刷题</span>
        </div>
        <div class="pr__ov-item">
          <span class="pr__ov-icon">⏱️</span>
          <span class="pr__ov-value">{{ report.overview.total_minutes }}</span>
          <span class="pr__ov-label">训练分钟</span>
        </div>
        <div class="pr__ov-item">
          <span class="pr__ov-icon">🔥</span>
          <span class="pr__ov-value">{{ report.overview.streak_days }}</span>
          <span class="pr__ov-label">连续天数</span>
        </div>
      </div>
    </section>

    <!-- 维度切换 -->
    <section class="pr__dims">
      <button
        v-for="d in dimensions"
        :key="d"
        class="pr__dim"
        :class="{ 'pr__dim--active': activeDim === d }"
        type="button"
        @click="activeDim = d"
      >{{ d }}</button>
    </section>

    <!-- 条形图 -->
    <section class="pr__chart">
      <h2 class="pr__chart-title">{{ activeDim }}维度 · 正确率对比</h2>
      <ul class="pr__bars">
        <li
          v-for="(item, idx) in dimensionData"
          :key="idx"
          class="pr__bar-row"
        >
          <span class="pr__bar-label">{{ item.label }}</span>
          <div class="pr__bar-track">
            <div
              class="pr__bar-fill"
              :style="{ width: item.value + '%', background: barColor(item.value) }"
            />
          </div>
          <span class="pr__bar-value" :style="{ color: barColor(item.value) }">{{ item.value }}%</span>
          <span class="pr__bar-count">{{ item.count }} 题</span>
        </li>
      </ul>
    </section>

    <!-- 薄弱项提示 -->
    <section class="pr__weak">
      <h2 class="pr__weak-title">
        <span>⚠️</span>
        薄弱项提醒
      </h2>
      <p class="pr__weak-desc">
        当前「{{ activeDim }}」维度中，正确率最低的项目需要重点复习。
      </p>
      <div v-if="weakest" class="pr__weak-tag">
        {{ weakest.label }} · {{ weakest.value }}%
      </div>
    </section>
    </template>
  </div>
</template>

<style scoped>
.pr {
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
.pr__hero {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.pr__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.pr__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.pr__hero-body {
  flex: 1;
  min-width: 0;
}

.pr__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.pr__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.pr__seal {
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

/* ---------- 总览 ---------- */
.pr__overview {
  display: flex;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.pr__ov-card {
  flex-shrink: 0;
  position: relative;
  width: 100px;
  height: 100px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.pr__ring {
  width: 100px;
  height: 100px;
  transform: rotate(-90deg);
}

.pr__ring-bg {
  fill: none;
  stroke: var(--guo-beige);
  stroke-width: 6;
}

.pr__ring-fill {
  fill: none;
  stroke: var(--guo-cyan);
  stroke-width: 6;
  stroke-linecap: round;
  stroke-dasharray: 226.2;
  transition: stroke-dashoffset 0.6s ease;
}

.pr__ring-text {
  position: absolute;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.pr__ring-value {
  font-family: var(--guo-brush);
  font-size: 20px;
  font-weight: 700;
  color: var(--guo-ink);
  line-height: 1;
}

.pr__ring-label {
  font-size: 10px;
  color: var(--guo-ink-light);
}

.pr__ov-stats {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-around;
  gap: var(--spacing-sm);
}

.pr__ov-item {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.pr__ov-icon {
  font-size: 18px;
  flex-shrink: 0;
}

.pr__ov-value {
  font-family: var(--guo-brush);
  font-size: 22px;
  font-weight: 700;
  color: var(--guo-cyan-dark);
  line-height: 1;
}

.pr__ov-label {
  font-size: 12px;
  color: var(--guo-ink-light);
}

/* ---------- 维度切换 ---------- */
.pr__dims {
  display: flex;
  gap: var(--spacing-sm);
}

.pr__dim {
  flex: 1;
  height: 38px;
  border-radius: var(--radius-md);
  background: var(--guo-beige-light);
  font-size: 14px;
  color: var(--guo-ink);
  transition: background 0.2s, color 0.2s;
}

.pr__dim:hover {
  background: var(--guo-cyan-light);
}

.pr__dim--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

/* ---------- 条形图 ---------- */
.pr__chart {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.pr__chart-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-md);
}

.pr__bars {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  margin: 0;
  padding: 0;
  list-style: none;
}

.pr__bar-row {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.pr__bar-label {
  flex-shrink: 0;
  width: 70px;
  font-size: 13px;
  font-family: var(--guo-brush);
  color: var(--guo-ink);
  text-align: right;
}

.pr__bar-track {
  flex: 1;
  height: 14px;
  background: var(--guo-beige);
  border-radius: var(--radius-full);
  overflow: hidden;
}

.pr__bar-fill {
  height: 100%;
  border-radius: var(--radius-full);
  transition: width 0.5s ease, background 0.3s ease;
}

.pr__bar-value {
  flex-shrink: 0;
  width: 42px;
  font-size: 13px;
  font-weight: 700;
  text-align: right;
}

.pr__bar-count {
  flex-shrink: 0;
  width: 48px;
  font-size: 11px;
  color: var(--guo-ink-light);
  text-align: right;
}

/* ---------- 薄弱项 ---------- */
.pr__weak {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
  border-left: 3px solid var(--guo-wrong);
}

.pr__weak-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: var(--guo-ink);
}

.pr__weak-desc {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--guo-ink-light);
}

.pr__weak-tag {
  display: inline-block;
  margin-top: var(--spacing-sm);
  padding: 4px 14px;
  border-radius: var(--radius-full);
  background: rgba(184, 68, 45, 0.1);
  color: var(--guo-wrong);
  font-size: 13px;
  font-weight: 600;
  font-family: var(--guo-brush);
}

@media (max-width: 480px) {
  .pr__bar-label {
    width: 56px;
    font-size: 12px;
  }

  .pr__bar-count {
    display: none;
  }
}

@media (min-width: 430px) {
  .pr__title {
    letter-spacing: 6px;
  }
}
</style>
