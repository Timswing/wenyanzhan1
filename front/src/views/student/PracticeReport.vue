<script setup lang="ts">
// A-20 训练报告（总览 · 四维度 CSS 条形图 · 维度切换）
// 数据来自 @/mock/data（mockPracticeReport），不调真实接口
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { mockPracticeReport } from '@/mock/data'
import type { MockPracticeBar } from '@/mock/data'

const router = useRouter()

const report = ref({ ...mockPracticeReport })

// ========== 维度切换 ==========
type Dimension = '题型' | '知识点' | '篇目' | '时间'
const dimensions: Dimension[] = ['题型', '知识点', '篇目', '时间']
const activeDim = ref<Dimension>('题型')

const dimensionData = computed<MockPracticeBar[]>(() => {
  switch (activeDim.value) {
    case '题型': return report.value.by_type
    case '知识点': return report.value.by_knowledge
    case '篇目': return report.value.by_article
    case '时间': return report.value.by_time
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

    <!-- 训练总览 -->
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
      <div class="pr__weak-tag">
        {{ dimensionData.reduce((min, cur) => cur.value < min.value ? cur : min, dimensionData[0]).label }}
        ·
        {{ dimensionData.reduce((min, cur) => cur.value < min.value ? cur : min, dimensionData[0]).value }}%
      </div>
    </section>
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

  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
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
