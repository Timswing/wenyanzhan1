<script setup lang="ts">
// A-10 单元闯关（对接 @/api/vocabulary createQuizSet + submitQuizAnswers + Mock 拦截）
// 断点续答：通过 localStorage 缓存进度，刷新后恢复至上次作答位置
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { createQuizSet, submitQuizAnswers } from '@/api/vocabulary'
import type { QuizSet, QuizResultItem, QuizQuestionType } from '@/types/vocabulary'
import Toast from '@/components/Toast.vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()
const route = useRoute()
const unitId = Number(route.params.unitId) || 1

// ========== 状态 ==========
const quizSet = ref<QuizSet | null>(null)
const currentIndex = ref(0)
const answers = ref<Record<string, string>>({})        // questionId → 选中选项 key
const results = ref<Record<string, QuizResultItem>>({}) // questionId → 判定结果
const loading = ref(true)
const submitting = ref(false)
const finished = ref(false)

// ========== 断点续答缓存 ==========
const CACHE_KEY = `quiz_progress_${unitId}`

interface QuizCache {
  quizSet: QuizSet
  answers: Record<string, string>
  results: Record<string, QuizResultItem>
  currentIndex: number
  finished: boolean
}

function saveCache(): void {
  if (!quizSet.value) return
  // 存「恢复点」而非当前显示索引：第一道未提交题的索引。
  // 提交成功后恢复点即推进到下一题，刷新后落到下一未答题而非已答完的题；
  // 会话内 currentIndex 仍停在已提交题以展示反馈，不受影响。
  const questions = quizSet.value.questions
  let resumeIndex = 0
  while (
    resumeIndex < questions.length &&
    results.value[String(questions[resumeIndex].id)]
  ) {
    resumeIndex++
  }
  // 全部已提交但未点「查看结果」时，停在最后一题（保留结果页入口）
  if (resumeIndex >= questions.length) {
    resumeIndex = questions.length - 1
  }
  const cache: QuizCache = {
    quizSet: quizSet.value,
    answers: answers.value,
    results: results.value,
    currentIndex: resumeIndex,
    finished: finished.value,
  }
  localStorage.setItem(CACHE_KEY, JSON.stringify(cache))
}

function clearCache(): void {
  localStorage.removeItem(CACHE_KEY)
}

function loadCache(): QuizCache | null {
  const raw = localStorage.getItem(CACHE_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as QuizCache
  } catch {
    return null
  }
}

// ========== 加载题组 ==========
async function loadQuiz(): Promise<void> {
  loading.value = true
  // 优先读断点缓存
  const cached = loadCache()
  if (cached && cached.quizSet) {
    quizSet.value = cached.quizSet
    answers.value = cached.answers || {}
    results.value = cached.results || {}
    currentIndex.value = cached.currentIndex || 0
    finished.value = cached.finished || false
    loading.value = false
    return
  }
  // 无缓存 → 请求新题组
  try {
    // TODO: 晚上接入真实 API，使用 createQuizSet({ unit_id })
    const res = await createQuizSet({ unit_id: unitId })
    if (!res.data) {
      showToast('error', '题组加载失败')
      return
    }
    quizSet.value = res.data
    currentIndex.value = 0
    answers.value = {}
    results.value = {}
    finished.value = false
    saveCache()
  } catch {
    showToast('error', '题组加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

// ========== 计算属性 ==========
const total = computed(() => quizSet.value?.questions.length ?? 0)
const currentQuestion = computed(() => quizSet.value?.questions[currentIndex.value] ?? null)
const currentAnswer = computed(() => {
  if (!currentQuestion.value) return ''
  return answers.value[String(currentQuestion.value.id)] || ''
})
const currentResult = computed(() => {
  if (!currentQuestion.value) return null
  return results.value[String(currentQuestion.value.id)] || null
})
const isSubmitted = computed(() => currentResult.value !== null)

const answeredCount = computed(() => Object.keys(results.value).length)
const correctCount = computed(() =>
  Object.values(results.value).filter((r) => r.correct).length,
)
const accuracy = computed(() => {
  if (answeredCount.value === 0) return 0
  return Math.round((correctCount.value / answeredCount.value) * 100)
})
const progressPercent = computed(() => {
  if (total.value === 0) return 0
  return Math.round(((currentIndex.value + 1) / total.value) * 100)
})
const passed = computed(() => {
  if (answeredCount.value === 0) return false
  return correctCount.value / answeredCount.value >= 0.8
})

const questionTypeLabel: Record<QuizQuestionType, string> = {
  meaning: '词义辨析',
  context: '语境理解',
  function: '用法判定',
}

// ========== 交互 ==========
function onSelectOption(key: string): void {
  if (!currentQuestion.value || isSubmitted.value) return
  answers.value[String(currentQuestion.value.id)] = key
  saveCache()
}

async function onSubmit(): Promise<void> {
  if (!currentQuestion.value || !currentAnswer.value || isSubmitted.value) return
  if (!quizSet.value) return
  submitting.value = true
  try {
    // TODO: 晚上接入真实 API，使用 submitQuizAnswers(setId, { answers: { [qid]: ans } })
    const res = await submitQuizAnswers(quizSet.value.id, {
      answers: { [String(currentQuestion.value.id)]: currentAnswer.value },
    })
    if (!res.data || !res.data.results.length) {
      showToast('error', '提交失败')
      return
    }
    results.value[String(currentQuestion.value.id)] = res.data.results[0]
    saveCache()
  } catch {
    showToast('error', '提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

function onNext(): void {
  if (currentIndex.value + 1 >= total.value) {
    finished.value = true
    saveCache()
    return
  }
  currentIndex.value++
  saveCache()
}

function onRetry(): void {
  clearCache()
  loadQuiz()
}

function onBack(): void {
  router.push('/student/words')
}

// ========== 选项状态判定 ==========
function optionClass(qid: number, key: string): string {
  const ans = answers.value[String(qid)]
  const result = results.value[String(qid)]
  if (!result) {
    return ans === key ? 'quiz__option--selected' : ''
  }
  if (key === result.answer) {
    return 'quiz__option--correct'
  }
  if (ans === key && key !== result.answer) {
    return 'quiz__option--wrong'
  }
  return 'quiz__option--dim'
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

onMounted(() => {
  loadQuiz()
})
</script>

<template>
  <div class="quiz-page">
    <!-- 顶部进度 -->
    <header class="quiz-page__header">
      <div class="quiz-page__top">
        <button class="quiz-page__back" type="button" aria-label="返回" @click="onBack">←</button>
        <h1 class="quiz-page__title">单元闯关</h1>
        <div class="quiz-page__seal" aria-hidden="true">闯</div>
      </div>

      <div v-if="!loading && quizSet" class="quiz-page__progress">
        <div class="quiz-page__progress-row">
          <span class="quiz-page__progress-label">进度</span>
          <span class="quiz-page__progress-value">第 {{ currentIndex + 1 }} / {{ total }} 题</span>
        </div>
        <div class="quiz-page__bar">
          <div class="quiz-page__bar-fill quiz-page__bar-fill--progress" :style="{ width: `${progressPercent}%` }" />
        </div>

        <div class="quiz-page__progress-row">
          <span class="quiz-page__progress-label">正确率</span>
          <span class="quiz-page__progress-value">{{ accuracy }}% （答对 {{ correctCount }} / 已答 {{ answeredCount }}）</span>
        </div>
        <div class="quiz-page__bar">
          <div class="quiz-page__bar-fill quiz-page__bar-fill--accuracy" :style="{ width: `${accuracy}%` }" />
        </div>
      </div>
    </header>

    <!-- 加载中 -->
    <section v-if="loading" class="quiz-page__panel quiz-page__center">
      <LoadingSpinner :size="32" tip="正在生成闯关题组..." />
    </section>

    <!-- 空题组 -->
    <section v-else-if="quizSet && total === 0" class="quiz-page__panel">
      <EmptyState icon="📜" title="暂无闯关题目" description="该单元尚未发布闯关题组" />
      <button class="quiz-page__back-btn quiz-page__back-btn--center" type="button" @click="onBack">返回词汇</button>
    </section>

    <!-- 闯关进行中 -->
    <section v-else-if="quizSet && !finished && currentQuestion" class="quiz-page__panel">
      <div class="quiz-page__q-head">
        <span class="quiz-page__q-no">第 {{ currentIndex + 1 }} 题</span>
        <span class="quiz-page__q-type">{{ questionTypeLabel[currentQuestion.question_type] }}</span>
      </div>

      <p class="quiz-page__q-stem">{{ currentQuestion.stem }}</p>

      <ul class="quiz-page__options">
        <li
          v-for="opt in currentQuestion.options"
          :key="opt.key"
          class="quiz__option"
          :class="optionClass(currentQuestion.id, opt.key)"
          @click="onSelectOption(opt.key)"
        >
          <span class="quiz__option-key">{{ opt.key }}</span>
          <span class="quiz__option-text">{{ opt.text }}</span>
          <span
            v-if="isSubmitted && opt.key === currentResult?.answer"
            class="quiz__option-mark"
          >✓</span>
          <span
            v-else-if="isSubmitted && currentAnswer === opt.key && opt.key !== currentResult?.answer"
            class="quiz__option-mark quiz__option-mark--wrong"
          >✗</span>
        </li>
      </ul>

      <!-- 解析反馈 -->
      <div
        v-if="isSubmitted && currentResult"
        class="quiz-page__feedback"
        :class="{ 'quiz-page__feedback--correct': currentResult.correct, 'quiz-page__feedback--wrong': !currentResult.correct }"
      >
        <p class="quiz-page__feedback-title">
          {{ currentResult.correct ? '✅ 回答正确' : '❌ 回答错误' }}
        </p>
        <p class="quiz-page__feedback-answer">正确答案：{{ currentResult.answer }}</p>
        <p class="quiz-page__feedback-explain">{{ currentResult.explanation }}</p>
      </div>

      <!-- 操作按钮 -->
      <div class="quiz-page__actions">
        <button
          v-if="!isSubmitted"
          class="quiz-page__submit-btn"
          type="button"
          :disabled="!currentAnswer || submitting"
          @click="onSubmit"
        >
          {{ submitting ? '提交中...' : '提交答案' }}
        </button>
        <button
          v-else
          class="quiz-page__next-btn"
          type="button"
          @click="onNext"
        >
          {{ currentIndex + 1 >= total ? '查看结果 →' : '下一题 →' }}
        </button>
      </div>
    </section>

    <!-- 闯关完成 -->
    <section v-else-if="finished" class="quiz-page__panel quiz-page__result">
      <div class="quiz-page__result-icon">{{ passed ? '🎉' : '💪' }}</div>
      <h2 class="quiz-page__result-title">{{ passed ? '闯关成功！' : '再接再厉！' }}</h2>
      <div class="quiz-page__result-score">
        <span class="quiz-page__result-correct">{{ correctCount }}</span>
        <span class="quiz-page__result-divider">/</span>
        <span class="quiz-page__result-total">{{ total }}</span>
      </div>
      <p class="quiz-page__result-accuracy">正确率 {{ accuracy }}%</p>
      <p class="quiz-page__result-pass" :class="{ 'quiz-page__result-pass--ok': passed }">
        {{ passed ? '✓ 达到通关标准（≥80%）' : '✗ 未达通关标准（需 ≥80%）' }}
      </p>
      <div class="quiz-page__result-actions">
        <button class="quiz-page__retry-btn" type="button" @click="onRetry">再练一次</button>
        <button class="quiz-page__back-btn" type="button" @click="onBack">返回词汇</button>
      </div>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线（与 WordsView 一致，不污染全局） */
.quiz-page {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-gold: #c9a14a;
  --guo-green: #5a9b6a;
  --guo-green-light: #eaf3ec;
  --guo-red-light: #f7e8e5;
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
.quiz-page__header {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.quiz-page__top {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.quiz-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.quiz-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.quiz-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.quiz-page__seal {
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

/* ---------- 进度条 ---------- */
.quiz-page__progress {
  margin-top: var(--spacing-lg);
  padding-top: var(--spacing-md);
  border-top: 1px dashed rgba(107, 168, 154, 0.4);
}

.quiz-page__progress-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-xs);
}

.quiz-page__progress-label {
  font-family: var(--guo-brush);
  font-size: 14px;
  color: var(--guo-ink-light);
  letter-spacing: 1px;
}

.quiz-page__progress-value {
  font-size: 13px;
  color: var(--guo-ink);
  font-weight: 600;
}

.quiz-page__bar {
  height: 8px;
  background: rgba(107, 168, 154, 0.15);
  border-radius: var(--radius-full);
  overflow: hidden;
  margin-bottom: var(--spacing-md);
}

.quiz-page__bar:last-child {
  margin-bottom: 0;
}

.quiz-page__bar-fill {
  height: 100%;
  border-radius: var(--radius-full);
  transition: width 0.4s ease;
}

.quiz-page__bar-fill--progress {
  background: var(--guo-cyan);
}

.quiz-page__bar-fill--accuracy {
  background: var(--guo-gold);
}

/* ---------- 通用面板 ---------- */
.quiz-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  box-shadow: var(--shadow-sm);
}

.quiz-page__center {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}

/* ---------- 题目 ---------- */
.quiz-page__q-head {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-md);
}

.quiz-page__q-no {
  font-family: var(--guo-brush);
  font-size: 15px;
  color: var(--guo-cyan-dark);
  font-weight: 600;
  letter-spacing: 1px;
}

.quiz-page__q-type {
  font-size: 12px;
  color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
  padding: 2px 10px;
  border-radius: var(--radius-full);
}

.quiz-page__q-stem {
  font-family: var(--guo-brush);
  font-size: clamp(17px, 4.5vw, 19px);
  line-height: 1.7;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-lg);
  letter-spacing: 1px;
}

/* ---------- 选项 ---------- */
.quiz-page__options {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.quiz__option {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border: 1px solid rgba(107, 168, 154, 0.25);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s, transform 0.1s;
}

.quiz__option:active {
  transform: scale(0.99);
}

/* 选中状态：浅青色（项目国风主题色） */
.quiz__option--selected {
  background: var(--guo-cyan-light);
  border-color: var(--guo-cyan);
  box-shadow: 0 0 0 1px var(--guo-cyan) inset;
}

.quiz__option--selected .quiz__option-key {
  background: var(--guo-cyan);
  color: #fff;
}

/* 提交后：正确选项标绿 */
.quiz__option--correct {
  background: var(--guo-green-light);
  border-color: var(--guo-green);
}

.quiz__option--correct .quiz__option-key {
  background: var(--guo-green);
  color: #fff;
}

/* 提交后：选错的标红 */
.quiz__option--wrong {
  background: var(--guo-red-light);
  border-color: var(--guo-seal);
}

.quiz__option--wrong .quiz__option-key {
  background: var(--guo-seal);
  color: #fff;
}

/* 提交后：未选中的其他选项变淡 */
.quiz__option--dim {
  opacity: 0.5;
}

.quiz__option-key {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: var(--guo-beige-light);
  border: 1px solid rgba(107, 168, 154, 0.4);
  font-size: 14px;
  font-weight: 600;
  color: var(--guo-cyan-dark);
  transition: background 0.2s, color 0.2s;
}

.quiz__option-text {
  flex: 1;
  font-size: 15px;
  color: var(--guo-ink);
  line-height: 1.5;
}

.quiz__option-mark {
  flex-shrink: 0;
  font-size: 18px;
  color: var(--guo-green);
  font-weight: 700;
}

.quiz__option-mark--wrong {
  color: var(--guo-seal);
}

/* ---------- 解析反馈 ---------- */
.quiz-page__feedback {
  margin-top: var(--spacing-lg);
  padding: var(--spacing-md) var(--spacing-lg);
  border-radius: var(--radius-md);
  border-left: 3px solid;
}

.quiz-page__feedback--correct {
  background: var(--guo-green-light);
  border-left-color: var(--guo-green);
}

.quiz-page__feedback--wrong {
  background: var(--guo-red-light);
  border-left-color: var(--guo-seal);
}

.quiz-page__feedback-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: var(--spacing-sm);
}

.quiz-page__feedback--correct .quiz-page__feedback-title {
  color: var(--guo-green);
}

.quiz-page__feedback--wrong .quiz-page__feedback-title {
  color: var(--guo-seal);
}

.quiz-page__feedback-answer {
  font-size: 13px;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-xs);
}

.quiz-page__feedback-explain {
  font-size: 13px;
  color: var(--guo-ink-light);
  line-height: 1.6;
}

/* ---------- 操作按钮 ---------- */
.quiz-page__actions {
  margin-top: var(--spacing-lg);
}

.quiz-page__submit-btn,
.quiz-page__next-btn {
  width: 100%;
  height: 48px;
  border-radius: var(--radius-md);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}

.quiz-page__submit-btn {
  background: var(--guo-cyan);
  color: #fff;
}

.quiz-page__submit-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.quiz-page__submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.quiz-page__next-btn {
  background: var(--guo-gold);
  color: #fff;
}

.quiz-page__next-btn:hover {
  opacity: 0.9;
}

/* ---------- 结果页 ---------- */
.quiz-page__result {
  text-align: center;
  padding: var(--spacing-2xl) clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
}

.quiz-page__result-icon {
  font-size: 56px;
  line-height: 1;
  margin-bottom: var(--spacing-md);
}

.quiz-page__result-title {
  font-family: var(--guo-brush);
  font-size: clamp(22px, 6vw, 26px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
  margin-bottom: var(--spacing-lg);
}

.quiz-page__result-score {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: var(--spacing-xs);
  margin-bottom: var(--spacing-sm);
}

.quiz-page__result-correct {
  font-family: var(--guo-brush);
  font-size: 48px;
  font-weight: 700;
  color: var(--guo-cyan-dark);
}

.quiz-page__result-divider {
  font-size: 28px;
  color: var(--guo-ink-light);
}

.quiz-page__result-total {
  font-size: 28px;
  color: var(--guo-ink-light);
}

.quiz-page__result-accuracy {
  font-size: 15px;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-sm);
}

.quiz-page__result-pass {
  font-size: 13px;
  color: var(--guo-seal);
  margin-bottom: var(--spacing-xl);
}

.quiz-page__result-pass--ok {
  color: var(--guo-green);
}

.quiz-page__result-actions {
  display: flex;
  gap: var(--spacing-md);
}

.quiz-page__retry-btn {
  flex: 1;
  height: 46px;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: background 0.2s;
}

.quiz-page__retry-btn:hover {
  background: var(--guo-cyan-dark);
}

.quiz-page__back-btn {
  width: 120px;
  height: 46px;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-size: 15px;
  transition: background 0.2s;
}

.quiz-page__back-btn:hover {
  background: var(--guo-cyan-light);
}

.quiz-page__back-btn--center {
  width: 140px;
  margin: var(--spacing-lg) auto 0;
}

@media (min-width: 430px) {
  .quiz-page__title {
    letter-spacing: 6px;
  }
  .quiz-page__q-stem {
    letter-spacing: 2px;
  }
}
</style>
