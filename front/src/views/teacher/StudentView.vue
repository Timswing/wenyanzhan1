<script setup lang="ts">
// A-24 学生详情（数据来自后端接口；切换学生使用该生所在班的真实名单）
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getStudentDetail, type StudentDetail } from '@/api/analysis'
import { getClassStudents } from '@/api/class'
import type { ClassStudent } from '@/types/class'

const route = useRoute()
const router = useRouter()

const studentId = computed<number>(() => {
  const raw = route.params.id
  const n = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(n) && n > 0 ? n : 0
})

const loading = ref(true)
const detail = ref<StudentDetail | null>(null)
const classmates = ref<ClassStudent[]>([])

async function loadDetail(): Promise<void> {
  loading.value = true
  detail.value = null
  try {
    const res = await getStudentDetail(studentId.value)
    detail.value = res?.data ?? null
    if (detail.value?.class_id) {
      const cRes = await getClassStudents(detail.value.class_id)
      classmates.value = cRes?.data ?? []
    } else {
      classmates.value = []
    }
  } catch {
    detail.value = null
    classmates.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadDetail)

function goBack(): void {
  router.push('/teacher/classes')
}

// 学号脱敏：保留前缀与年份，末尾以 * 替代（如 STU20260012 → STU2026****）
function maskNumber(num: string): string {
  if (!num) return ''
  const len = num.length
  if (len <= 4) return num.replace(/./g, '*')
  const prefix = num.slice(0, len - 4)
  return prefix + '****'
}

function switchStudent(e: Event): void {
  const v = Number((e.target as HTMLSelectElement).value)
  if (v && v !== studentId.value) {
    router.push(`/teacher/student/${v}`)
  }
}

const actionIcon: Record<string, string> = {
  单元闯关: '⚔️',
  刷题闯关: '⚔️',
  词汇学习: '📖',
  篇章背诵: '📜',
  错题复习: '🔁',
}

function actionIconOf(action: string): string {
  return actionIcon[action] ?? '·'
}
</script>

<template>
  <div class="stu">
    <!-- 顶部 -->
    <header class="stu__header">
      <div class="stu__brand">
        <button class="stu__back" type="button" @click="goBack">← 返回</button>
        <div class="stu__brand-text">
          <h1 class="stu__title">学生详情</h1>
          <p class="stu__sub" v-if="detail">
            {{ detail.name }} · {{ maskNumber(detail.student_number) }} · {{ detail.class_name }}
          </p>
          <p class="stu__sub" v-else>加载中...</p>
        </div>
        <div class="stu__seal" aria-hidden="true">生</div>
      </div>
      <div class="stu__switch">
        <label class="stu__switch-label" for="stu-switch">切换学生</label>
        <select
          id="stu-switch"
          class="stu__select"
          :value="studentId"
          @change="switchStudent"
        >
          <option v-for="c in classmates" :key="c.student_id" :value="c.student_id">
            {{ c.name }}（{{ c.student_number }}）
          </option>
        </select>
      </div>
    </header>

    <template v-if="detail">
      <!-- 进度统计 -->
      <section class="stu__stats">
        <div class="stu__stat">
          <p class="stu__stat-value">
            {{ detail.progress.vocab_mastered }}<span class="stu__stat-unit">/{{ detail.progress.vocab_total }}</span>
          </p>
          <p class="stu__stat-label">词汇掌握</p>
        </div>
        <div class="stu__stat">
          <p class="stu__stat-value">
            {{ detail.progress.recite_completed }}<span class="stu__stat-unit">/{{ detail.progress.recite_total }}</span>
          </p>
          <p class="stu__stat-label">背诵完成</p>
        </div>
        <div class="stu__stat">
          <p class="stu__stat-value">{{ detail.progress.accuracy }}<span class="stu__stat-unit">%</span></p>
          <p class="stu__stat-label">平均正确率</p>
        </div>
        <div class="stu__stat">
          <p class="stu__stat-value">{{ detail.progress.wrong_count }}</p>
          <p class="stu__stat-label">错题数</p>
        </div>
        <div class="stu__stat">
          <p class="stu__stat-value">{{ detail.progress.streak_days }}</p>
          <p class="stu__stat-label">连续学习(天)</p>
        </div>
      </section>

      <!-- 训练轨迹 -->
      <section class="stu__panel">
        <div class="stu__panel-head">
          <h2 class="stu__panel-title">训练轨迹</h2>
          <span class="stu__panel-tip">最近 {{ detail.trajectory.length }} 条记录</span>
        </div>
        <ol class="stu__timeline">
          <li v-for="t in detail.trajectory" :key="t.id" class="stu__tl-item">
            <span class="stu__tl-dot">{{ actionIconOf(t.action) }}</span>
            <div class="stu__tl-body">
              <div class="stu__tl-head">
                <span class="stu__tl-action">{{ t.action }}</span>
                <span class="stu__tl-time">{{ t.time }}</span>
              </div>
              <p class="stu__tl-detail">{{ t.detail }}</p>
            </div>
          </li>
        </ol>
      </section>

      <!-- 错题列表 -->
      <section class="stu__panel">
        <div class="stu__panel-head">
          <h2 class="stu__panel-title">错题列表</h2>
          <span class="stu__panel-tip">共 {{ detail.wrong_questions.length }} 题</span>
        </div>
        <ul class="stu__wrong">
          <li v-for="w in detail.wrong_questions" :key="w.id" class="stu__wrong-item">
            <p class="stu__wrong-stem">{{ w.stem }}</p>
            <div class="stu__wrong-answers">
              <span class="stu__wrong-my">我的答案：{{ w.my_answer }}</span>
              <span class="stu__wrong-correct">正确答案：{{ w.correct_answer }}</span>
            </div>
            <p class="stu__wrong-meta">错 {{ w.wrong_count }} 次 · {{ w.time }}</p>
          </li>
        </ul>
      </section>
    </template>

    <section v-else class="stu__empty">未找到该学生数据</section>
  </div>
</template>

<style scoped>
.stu {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg-secondary);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* 顶部 */
.stu__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-md);
  flex-wrap: wrap;
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-sm);
}

.stu__brand {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  min-width: 0;
}

.stu__back {
  flex-shrink: 0;
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 13px;
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: color 0.2s, border-color 0.2s;
}

.stu__back:hover {
  color: var(--color-danger);
  border-color: var(--color-danger);
}

.stu__brand-text {
  flex: 1;
  min-width: 0;
}

.stu__title {
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
}

.stu__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

.stu__seal {
  flex-shrink: 0;
  width: clamp(40px, 12vw, 52px);
  height: clamp(40px, 12vw, 52px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--color-danger);
  color: var(--color-text-inverse);
  font-size: clamp(18px, 5vw, 24px);
  font-weight: 700;
}

.stu__switch {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.stu__switch-label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.stu__select {
  height: 38px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg);
}

.stu__select:focus {
  outline: none;
  border-color: var(--color-danger);
}

/* 统计 */
.stu__stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--spacing-md);
}

.stu__stat {
  padding: var(--spacing-md) var(--spacing-lg);
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.stu__stat-value {
  font-size: clamp(20px, 5vw, 26px);
  font-weight: 700;
  color: var(--color-text);
  letter-spacing: 1px;
}

.stu__stat-unit {
  margin-left: 2px;
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.stu__stat-label {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 面板 */
.stu__panel {
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.stu__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
  gap: var(--spacing-sm);
}

.stu__panel-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
}

.stu__panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 16px;
  background: var(--color-danger);
  border-radius: var(--radius-sm);
}

.stu__panel-tip {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

/* 时间线 */
.stu__timeline {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  margin: 0;
  padding: 0;
  list-style: none;
}

.stu__tl-item {
  display: flex;
  gap: var(--spacing-md);
}

.stu__tl-dot {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-full);
}

.stu__tl-body {
  flex: 1;
  min-width: 0;
  padding-bottom: var(--spacing-md);
  border-left: 2px dashed var(--color-border);
  padding-left: var(--spacing-md);
  margin-left: -1px;
}

.stu__tl-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-sm);
}

.stu__tl-action {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}

.stu__tl-time {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.stu__tl-detail {
  margin-top: var(--spacing-xs);
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

/* 错题 */
.stu__wrong {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin: 0;
  padding: 0;
  list-style: none;
}

.stu__wrong-item {
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
}

.stu__wrong-stem {
  font-size: 14px;
  color: var(--color-text);
  line-height: 1.5;
}

.stu__wrong-answers {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-md);
  margin-top: var(--spacing-xs);
  font-size: 12px;
}

.stu__wrong-my {
  color: var(--color-danger);
}

.stu__wrong-correct {
  color: var(--color-success);
}

.stu__wrong-meta {
  margin-top: var(--spacing-xs);
  font-size: 11px;
  color: var(--color-text-placeholder);
}

.stu__empty {
  padding: var(--spacing-2xl);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

@media (min-width: 640px) {
  .stu__stats {
    grid-template-columns: repeat(5, 1fr);
  }
}
</style>
