<script setup lang="ts">
// A-14 独立刷题（顺序/随机/专项/错题 四模式 · 对接 /practice/sessions 真实接口）
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  createPracticeSession,
  getPracticeQuestions,
  submitPracticeAnswer,
  submitPracticeSession,
} from '@/api/practice'
import type {
  CreatePracticeSessionRequest,
  PracticeAttemptResult,
  PracticeOption,
  PracticeQuestion,
  RawQuestionOption,
} from '@/types/practice'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import Toast from '@/components/Toast.vue'

const router = useRouter()

// ========== 模式与知识点（四模式切换 UI 合入自 ch1） ==========
type PracticeMode = '顺序' | '随机' | '专项' | '错题'

const modes: { key: PracticeMode; label: string; desc: string }[] = [
  { key: '顺序', label: '顺序', desc: '按序逐题' },
  { key: '随机', label: '随机', desc: '随机出题' },
  { key: '专项', label: '专项', desc: '按知识点' },
  { key: '错题', label: '错题', desc: '只练错题' },
]

const topics = ['全部', '一词多义', '古今异义', '词义辨析'] as const
type TopicKey = (typeof topics)[number]

const mode = ref<PracticeMode>('顺序')
const topic = ref<TopicKey>('全部')
/** 是否已创建会话（创建后锁定模式） */
const sessionStarted = ref(false)

function selectMode(m: PracticeMode): void {
  if (sessionStarted.value) return
  mode.value = m
}
function selectTopic(t: TopicKey): void {
  if (sessionStarted.value) return
  topic.value = t
}

// ========== 会话 / 题目 ==========
const sessionId = ref<number | null>(null)
const questions = ref<PracticeQuestion[]>([])
const loading = ref(true)
const startError = ref(false)

const currentIndex = ref(0)
/** 选择题：选中的 A/B/C/D；主观题：null，用 subjectiveText */
const selectedKey = ref<string | null>(null)
/** 主观题作答文本（填空/翻译/问答） */
const subjectiveText = ref<string>('')
const submitting = ref(false)
const result = ref<PracticeAttemptResult | null>(null)
const isSubmitting = ref(false)

/** 累计：已答 / 正确 */
const answeredCount = ref(0)
const correctCount = ref(0)

const currentQuestion = computed(() => questions.value[currentIndex.value] ?? null)

/** 是否为客观选择题（有 option 列表），否则走主观题作答区 */
const isObjective = computed<boolean>(() => {
  const q = currentQuestion.value
  if (!q) return false
  const opts = q.options
  if (Array.isArray(opts) && opts.length > 0) return true
  const qt = (q.question_type || '').toLowerCase()
  return qt.includes('choice') || q.answer_type === 1
})

/** 后端 RawQuestionOption → 前端渲染 PracticeOption（key=A/B/C/D…） */
function mapOptions(raw: RawQuestionOption[] | null | undefined): PracticeOption[] {
  if (!Array.isArray(raw) || raw.length === 0) return []
  return raw
    .slice()
    .sort((a, b) => {
      const sa = a.sequence ?? 0
      const sb = b.sequence ?? 0
      // 后端未给 sequence 时保持原始顺序（稳定排序）
      return sa === 0 && sb === 0 ? 0 : sa - sb
    })
    .map((o, idx) => ({
      // 优先使用后端已生成的 key/text（PracticeQuestionDTO.OptionVO），兼容旧字段
      key: o.key ?? sequenceToLetter(o.sequence ?? idx),
      text: o.text ?? o.option_text ?? '',
      isCorrect: o.isCorrect === true || Number(o.is_correct) === 1,
    }))
}

/** sequence 0→A 1→B 2→C 3→D 4→E … */
function sequenceToLetter(n: number): string {
  const v = Math.max(0, Math.floor(Number(n) || 0))
  return String.fromCharCode('A'.charCodeAt(0) + v)
}

/** 当前题渲染选项列表 */
const currentOptionList = computed<PracticeOption[]>(() =>
  mapOptions(currentQuestion.value?.options),
)

/**
 * 推断当前题的正确答案 key（选择题优先用 is_correct 的选项）；否则返回 q.answer 首字母
 */
function inferCorrectKeyOrText(q: PracticeQuestion | null): string {
  if (!q) return ''
  const list = mapOptions(q.options)
  const right = list.find((o) => o.isCorrect)
  if (right) return right.key
  const a = q.answer || ''
  if (a) {
    const m = a.match(/[A-Z]/)
    if (m) return m[0]
  }
  return a
}

const correctOptionKey = computed<string>(() => inferCorrectKeyOrText(currentQuestion.value))

/** 派生：进度 / 完成态 / 正确率 / 是否末题 */
const poolSize = computed(() => questions.value.length)
const finished = computed(
  () => sessionStarted.value && poolSize.value > 0 && currentIndex.value >= poolSize.value,
)
const accuracy = computed(() =>
  answeredCount.value > 0 ? Math.round((correctCount.value / answeredCount.value) * 100) : 0,
)
const isLast = computed(() => currentIndex.value === poolSize.value - 1)
const isCurrentCorrect = computed(
  () => result.value?.is_correct === true,
)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

// ========== Fisher-Yates shuffle（仅在前端本地"随机"模式使用） ==========
function shuffle<T>(arr: T[]): T[] {
  const a = arr.slice()
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[a[i], a[j]] = [a[j], a[i]]
  }
  return a
}

// ========== 创建会话（结合模式传参） ==========
async function startSession(): Promise<void> {
  loading.value = true
  startError.value = false
  try {
    const payload: CreatePracticeSessionRequest = {
      bank_id: 1,
      question_count: 10,
    }
    // 专项模式：如果后端后续支持 topic / knowledge_point 字段，可在此扩展
    // 错题模式：可扩展 bank_id = 错题本题库
    const session = await createPracticeSession(payload)
    if (!session.data) {
      startError.value = true
      return
    }
    sessionId.value = session.data.id
    const qRes = await getPracticeQuestions(session.data.id)
    let list: PracticeQuestion[] = qRes.data ?? []
    // 前端本地处理模式（后端尚未提供对应参数时，前端兜底）
    if (mode.value === '随机') list = shuffle(list)
    if (mode.value === '专项' && topic.value !== '全部') {
      // 兜底：本地按题干包含关键字粗略过滤（后续后端支持字段后走 API 参数）
      const kw = topic.value
      list = list.filter((q) => (q.stem || '').includes(kw) || (q.analysis || '').includes(kw))
    }
    if (mode.value === '错题') {
      // 兜底：若无错题接口则保留空列表，UI 显示空态
      list = list.filter((q) => (q as PracticeQuestion & { is_wrong?: boolean }).is_wrong)
    }
    questions.value = list
    currentIndex.value = 0
    answeredCount.value = 0
    correctCount.value = 0
    result.value = null
    selectedKey.value = null
    subjectiveText.value = ''
    sessionStarted.value = true
  } catch {
    startError.value = true
  } finally {
    loading.value = false
  }
}

/** 点击"开始练习"按钮（模式选定后再创建会话） */
function onStart(): void {
  startSession()
}

/** 重置模式选择（未进入会话时，或交卷完成后） */
function resetToModeSelect(): void {
  sessionStarted.value = false
  sessionId.value = null
  questions.value = []
  currentIndex.value = 0
  answeredCount.value = 0
  correctCount.value = 0
  result.value = null
  selectedKey.value = null
  subjectiveText.value = ''
  loading.value = false
  startError.value = false
}

// ========== 作答交互 ==========
function selectOption(key: string): void {
  if (submitting.value || result.value) return
  selectedKey.value = key
}

async function onCheckAnswer(): Promise<void> {
  if (!sessionId.value || !currentQuestion.value) return
  const q = currentQuestion.value

  const userAnswer = isObjective.value
    ? (selectedKey.value ?? '')
    : subjectiveText.value.trim()

  if (isObjective.value && !userAnswer) {
    showToast('warning', '请先选择一个选项')
    return
  }
  if (!isObjective.value && !userAnswer) {
    showToast('warning', '请输入你的作答')
    return
  }

  submitting.value = true
  try {
    const res = await submitPracticeAnswer(sessionId.value, {
      question_id: q.id,
      user_answer: userAnswer,
    })
    const data = (res.data ?? {}) as Partial<PracticeAttemptResult>
    // 优先信任后端判定（后端已基于 question_options.is_correct 计算）；
    // 后端未返回时，客观题用前端推断的 key 兜底比对
    let isCorrect = typeof data.is_correct === 'boolean'
      ? data.is_correct
      : (isObjective.value && userAnswer === (correctOptionKey.value || '') && !!userAnswer)
    const merged: PracticeAttemptResult = {
      question_id: data.question_id ?? q.id,
      is_correct: isCorrect,
      correct_answer: typeof data.correct_answer === 'string' && data.correct_answer
        ? data.correct_answer
        : (isObjective.value ? correctOptionKey.value : (q.answer ?? '')),
      analysis:
        typeof data.analysis === 'string' && data.analysis
          ? data.analysis
          : (q.analysis ?? ''),
    }
    result.value = merged
    // 累计
    answeredCount.value += 1
    if (merged.is_correct) correctCount.value += 1
    if (!merged.is_correct && !merged.analysis) {
      if (isObjective.value) {
        showToast('info', `正确答案：${merged.correct_answer}`)
      }
    }
  } catch {
    showToast('error', '提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

function nextQuestion(): void {
  if (currentIndex.value < questions.value.length - 1) {
    currentIndex.value += 1
    selectedKey.value = null
    subjectiveText.value = ''
    result.value = null
  } else {
    // 触发完成态
    currentIndex.value = questions.value.length
  }
}

async function onSubmitSession(): Promise<void> {
  if (!sessionId.value) return
  isSubmitting.value = true
  try {
    await submitPracticeSession(sessionId.value)
    showToast('success', '交卷成功')
    setTimeout(() => router.push('/student/dashboard'), 500)
  } catch {
    showToast('error', '交卷失败，请稍后重试')
  } finally {
    isSubmitting.value = false
  }
}

function onBack(): void {
  router.push('/student/dashboard')
}

onMounted(() => {
  // 首屏：停留在模式选择页，用户点"开始练习"后再创建会话
  loading.value = false
})

// 模式变更：若已在会话中，禁止变更（UI 已 disable）；这里留空
watch([mode, topic], () => { /* 禁用后无动作 */ })
</script>

<template>
  <div class="practice-page">
    <!-- 顶部 -->
    <header class="practice-page__header">
      <button class="practice-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <div class="practice-page__brand">
        <h1 class="practice-page__title">独立刷题</h1>
        <p v-if="!sessionStarted" class="practice-page__sub">四模式可选 · 对接真实题库</p>
        <p v-else class="practice-page__sub">{{ mode }}模式{{ mode === '专项' ? ` · ${topic}` : '' }}</p>
      </div>
      <div class="practice-page__seal" aria-hidden="true">练</div>
    </header>

    <!-- ========== 模式选择页（会话创建前） ========== -->
    <template v-if="!sessionStarted && !loading">
      <section class="practice-page__modes">
        <button
          v-for="m in modes"
          :key="m.key"
          class="practice-page__mode"
          :class="{ 'practice-page__mode--active': mode === m.key }"
          type="button"
          @click="selectMode(m.key)"
        >
          <span class="practice-page__mode-label">{{ m.label }}</span>
          <span class="practice-page__mode-desc">{{ m.desc }}</span>
        </button>
      </section>

      <section v-if="mode === '专项'" class="practice-page__topics">
        <span class="practice-page__topics-label">知识点</span>
        <button
          v-for="t in topics"
          :key="t"
          class="practice-page__topic"
          :class="{ 'practice-page__topic--active': topic === t }"
          type="button"
          @click="selectTopic(t)"
        >{{ t }}</button>
      </section>

      <section class="practice-page__panel practice-page__start">
        <h2 class="practice-page__start-title">准备就绪</h2>
        <p class="practice-page__start-desc">
          已选 <strong>{{ mode }}</strong>
          <template v-if="mode === '专项'">（知识点：{{ topic }}）</template>
          ，点击下方按钮创建练习会话
        </p>
        <button
          class="practice-page__submit-btn practice-page__start-btn"
          type="button"
          @click="onStart"
        >开始练习 →</button>
      </section>
    </template>

    <!-- ========== 加载 / 错误 ========== -->
    <section v-else-if="loading" class="practice-page__panel practice-page__center">
      <LoadingSpinner :size="28" tip="生成练习题目..." />
    </section>

    <section v-else-if="startError || !questions.length" class="practice-page__panel">
      <EmptyState
        icon="📭"
        :title="startError ? '无法生成练习' : '该模式暂无题目'"
        :description="startError ? '请稍后再试' : '请切换其他模式或知识点'"
      >
        <div class="practice-page__btn-row">
          <button class="practice-page__retry-btn" type="button" @click="startSession">重试</button>
          <button class="practice-page__ghost-btn" type="button" @click="resetToModeSelect">切换模式</button>
        </div>
      </EmptyState>
    </section>

    <!-- ========== 完成态 ========== -->
    <template v-else-if="finished">
      <section class="practice-page__panel practice-page__center practice-page__finish">
        <div class="practice-page__finish-seal" aria-hidden="true">成</div>
        <h2 class="practice-page__finish-title">本组练习完成</h2>
        <p class="practice-page__finish-stat">
          共答 {{ answeredCount }} 题 · 正确 {{ correctCount }} 题 · 正确率 {{ accuracy }}%
        </p>
        <div class="practice-page__btn-row">
          <button class="practice-page__submit-btn" type="button" @click="resetToModeSelect">
            再来一组
          </button>
          <button
            class="practice-page__ghost-btn"
            type="button"
            :disabled="isSubmitting"
            @click="onSubmitSession"
          >
            {{ isSubmitting ? '交卷中...' : '交卷返回' }}
          </button>
        </div>
      </section>
    </template>

    <!-- ========== 答题中 ========== -->
    <template v-else-if="currentQuestion">
      <!-- 统计条（合入自 ch1） -->
      <section class="practice-page__status">
        <div class="practice-page__stat">
          <span class="practice-page__stat-label">进度</span>
          <span class="practice-page__stat-value">{{ Math.min(currentIndex + 1, poolSize) }} / {{ poolSize }}</span>
        </div>
        <div class="practice-page__stat">
          <span class="practice-page__stat-label">已答</span>
          <span class="practice-page__stat-value">{{ answeredCount }}</span>
        </div>
        <div class="practice-page__stat">
          <span class="practice-page__stat-label">正确</span>
          <span class="practice-page__stat-value practice-page__stat-value--good">{{ correctCount }}</span>
        </div>
        <div class="practice-page__stat">
          <span class="practice-page__stat-label">正确率</span>
          <span class="practice-page__stat-value">{{ accuracy }}%</span>
        </div>
      </section>

      <!-- 进度条 -->
      <section class="practice-page__progress">
        <div class="practice-page__progress-bar">
          <div
            class="practice-page__progress-fill"
            :style="{ width: `${((currentIndex + 1) / questions.length) * 100}%` }"
          />
        </div>
        <span class="practice-page__progress-text">第 {{ currentIndex + 1 }} 题</span>
      </section>

      <!-- 题目 -->
      <section class="practice-page__panel">
        <h2 class="practice-page__stem">{{ currentQuestion.stem }}</h2>
        <!-- 选择题：渲染 A/B/C/D 选项 -->
        <ul v-if="isObjective && currentOptionList.length" class="practice-page__options">
          <li
            v-for="opt in currentOptionList"
            :key="opt.key"
            class="practice-page__option"
            :class="{
              'practice-page__option--selected': selectedKey === opt.key && !result,
              'practice-page__option--correct': result && opt.key === result.correct_answer,
              'practice-page__option--wrong':
                result && selectedKey === opt.key && opt.key !== result.correct_answer,
              'practice-page__option--dim':
                result && !(opt.key === result.correct_answer) && !(selectedKey === opt.key),
            }"
            @click="selectOption(opt.key)"
          >
            <span class="practice-page__option-key">{{ opt.key }}</span>
            <span class="practice-page__option-text">{{ opt.text }}</span>
            <span
              v-if="result && opt.key === result.correct_answer"
              class="practice-page__option-mark practice-page__option-mark--ok"
            >✓</span>
            <span
              v-else-if="result && selectedKey === opt.key && opt.key !== result.correct_answer"
              class="practice-page__option-mark practice-page__option-mark--no"
            >✗</span>
          </li>
        </ul>
        <!-- 主观题：文本作答区 -->
        <div v-else class="practice-page__subjective">
          <textarea
            v-model="subjectiveText"
            :disabled="!!result"
            class="practice-page__subjective-input"
            placeholder="请在此输入你的作答（翻译、填空或解释均可）..."
          />
        </div>
      </section>

      <!-- 判定反馈 -->
      <section
        v-if="result"
        class="practice-page__feedback"
        :class="{
          'practice-page__feedback--correct': isCurrentCorrect,
          'practice-page__feedback--wrong': !isCurrentCorrect,
        }"
      >
        <div class="practice-page__feedback-head">
          <p class="practice-page__feedback-title">
            {{ isCurrentCorrect ? '✓ 回答正确' : '✗ 回答错误' }}
          </p>
          <p v-if="!isCurrentCorrect" class="practice-page__feedback-answer">
            正确答案：{{ result.correct_answer }}
          </p>
        </div>
        <p class="practice-page__feedback-analysis">{{ result.analysis }}</p>
      </section>

      <!-- 操作 -->
      <section class="practice-page__actions">
        <button
          v-if="!result"
          class="practice-page__submit-btn"
          type="button"
          :disabled="(isObjective ? !selectedKey : !subjectiveText.trim()) || submitting"
          @click="onCheckAnswer"
        >
          {{ submitting ? '判定中...' : '提交答案' }}
        </button>
        <button
          v-if="!result && !isLast"
          class="practice-page__ghost-btn"
          type="button"
          @click="nextQuestion"
        >
          下一题 →
        </button>
        <button
          v-if="result && !isLast"
          class="practice-page__submit-btn"
          type="button"
          @click="nextQuestion"
        >
          下一题 →
        </button>
        <button
          v-if="result && isLast"
          class="practice-page__submit-btn"
          type="button"
          @click="nextQuestion"
        >
          查看结果 →
        </button>
      </section>
    </template>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线 */
.practice-page {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-correct: #3d8b54;
  --guo-correct-bg: #dff0ec;
  --guo-wrong: #b8442d;
  --guo-wrong-bg: #f6e3de;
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
.practice-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.practice-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}
.practice-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.practice-page__brand {
  flex: 1;
  min-width: 0;
}

.practice-page__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.practice-page__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.practice-page__seal {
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

/* ---------- 模式切换（合入自 ch1） ---------- */
.practice-page__modes {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--spacing-sm);
}

.practice-page__mode {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--spacing-md) var(--spacing-sm);
  background: var(--guo-beige-light);
  border: 1px solid transparent;
  border-radius: var(--radius-lg);
  transition: background 0.2s, border-color 0.2s, color 0.2s;
}
.practice-page__mode:hover {
  background: var(--guo-cyan-light);
}
.practice-page__mode--active {
  background: var(--guo-cyan);
  border-color: var(--guo-cyan-dark);
}
.practice-page__mode--active .practice-page__mode-label,
.practice-page__mode--active .practice-page__mode-desc {
  color: #fff;
}

.practice-page__mode-label {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 2px;
}
.practice-page__mode-desc {
  font-size: 11px;
  color: var(--guo-ink-light);
}

/* ---------- 知识点 chip（合入自 ch1） ---------- */
.practice-page__topics {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}
.practice-page__topics-label {
  flex-shrink: 0;
  font-family: var(--guo-brush);
  font-size: 13px;
  color: var(--guo-ink-light);
}
.practice-page__topic {
  height: 30px;
  padding: 0 var(--spacing-md);
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 13px;
  transition: background 0.2s, color 0.2s;
}
.practice-page__topic--active {
  background: var(--guo-cyan-dark);
  color: #fff;
  font-weight: 600;
}

/* ---------- 开始练习面板 ---------- */
.practice-page__start {
  text-align: center;
}
.practice-page__start-title {
  font-family: var(--guo-brush);
  font-size: 20px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 3px;
  margin-bottom: var(--spacing-sm);
}
.practice-page__start-desc {
  font-size: 14px;
  color: var(--guo-ink-light);
  margin-bottom: var(--spacing-lg);
}
.practice-page__start-btn {
  width: 60%;
}

/* ---------- 统计条（合入自 ch1） ---------- */
.practice-page__status {
  display: flex;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}
.practice-page__stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.practice-page__stat-label {
  font-size: 12px;
  color: var(--guo-ink-light);
}
.practice-page__stat-value {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 1px;
}
.practice-page__stat-value--good {
  color: var(--guo-correct);
}

/* ---------- 通用面板 ---------- */
.practice-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}
.practice-page__center {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  min-height: 200px;
  text-align: center;
}
.practice-page__btn-row {
  display: flex;
  gap: var(--spacing-sm);
  justify-content: center;
  flex-wrap: wrap;
}
.practice-page__retry-btn {
  padding: var(--spacing-sm) var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 14px;
  transition: background 0.2s;
}
.practice-page__retry-btn:hover {
  background: var(--guo-cyan-dark);
}
.practice-page__ghost-btn {
  height: 40px;
  padding: 0 var(--spacing-lg);
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-size: 14px;
  transition: background 0.2s;
}
.practice-page__ghost-btn:hover {
  background: var(--guo-cyan-light);
}

/* ---------- 进度条 ---------- */
.practice-page__progress {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}
.practice-page__progress-bar {
  flex: 1;
  height: 8px;
  border-radius: var(--radius-full);
  background: var(--guo-beige-light);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}
.practice-page__progress-fill {
  height: 100%;
  border-radius: var(--radius-full);
  background: var(--guo-cyan);
  transition: width 0.3s ease;
}
.practice-page__progress-text {
  flex-shrink: 0;
  font-family: var(--guo-brush);
  font-size: 14px;
  color: var(--guo-cyan-dark);
}

/* ---------- 题目 ---------- */
.practice-page__stem {
  font-family: var(--guo-brush);
  font-size: clamp(18px, 4.5vw, 22px);
  font-weight: 600;
  color: var(--guo-ink);
  line-height: 1.8;
  margin-bottom: var(--spacing-lg);
}
.practice-page__options {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  list-style: none;
  margin: 0;
  padding: 0;
}
.practice-page__option {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border: 1px solid rgba(107, 168, 154, 0.25);
  border-radius: var(--radius-lg);
  cursor: pointer;
  transition: all 0.2s;
}
.practice-page__option:hover {
  border-color: var(--guo-cyan);
}
.practice-page__option--selected {
  border-color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
}
.practice-page__option--correct {
  border-color: var(--guo-correct);
  background: var(--guo-correct-bg);
  cursor: default;
}
.practice-page__option--wrong {
  border-color: var(--guo-wrong);
  background: var(--guo-wrong-bg);
  cursor: default;
}
.practice-page__option--dim {
  opacity: 0.55;
  cursor: default;
}
.practice-page__option-key {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-family: var(--guo-brush);
  font-size: 14px;
  font-weight: 700;
}
.practice-page__option--correct .practice-page__option-key {
  background: var(--guo-correct);
  color: #fff;
}
.practice-page__option--wrong .practice-page__option-key {
  background: var(--guo-wrong);
  color: #fff;
}
.practice-page__option-text {
  flex: 1;
  font-size: 15px;
  color: var(--guo-ink);
  line-height: 1.6;
}
.practice-page__option-mark {
  flex-shrink: 0;
  font-size: 16px;
  font-weight: 700;
}
.practice-page__option-mark--ok { color: var(--guo-correct); }
.practice-page__option-mark--no { color: var(--guo-wrong); }

/* 主观题 */
.practice-page__subjective {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}
.practice-page__subjective-input {
  width: 100%;
  min-height: 140px;
  padding: var(--spacing-md);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.3);
  background: #fff;
  color: var(--guo-ink);
  font-size: 15px;
  line-height: 1.7;
  font-family: inherit;
  resize: vertical;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.practice-page__subjective-input:focus {
  outline: none;
  border-color: var(--guo-cyan);
  box-shadow: 0 0 0 3px rgba(107, 168, 154, 0.18);
}
.practice-page__subjective-input:disabled {
  background: var(--guo-beige-light);
  color: var(--guo-ink-light);
  cursor: default;
}

/* 判定反馈 */
.practice-page__feedback {
  padding: var(--spacing-md) var(--spacing-lg);
  border-radius: var(--radius-lg);
  border-left: 4px solid;
}
.practice-page__feedback--correct {
  background: var(--guo-correct-bg);
  border-color: var(--guo-correct);
}
.practice-page__feedback--wrong {
  background: var(--guo-wrong-bg);
  border-color: var(--guo-wrong);
}
.practice-page__feedback-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-xs);
}
.practice-page__feedback-title {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  color: var(--guo-ink);
  margin: 0;
}
.practice-page__feedback-answer {
  font-size: 14px;
  color: var(--guo-wrong);
  margin: 0;
}
.practice-page__feedback-analysis {
  font-size: 14px;
  color: var(--guo-ink-light);
  line-height: 1.6;
  margin: 0;
}

/* 操作 */
.practice-page__actions {
  display: flex;
  justify-content: center;
  gap: var(--spacing-md);
  flex-wrap: wrap;
}
.practice-page__submit-btn {
  min-width: 160px;
  height: 48px;
  padding: 0 var(--spacing-xl);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}
.practice-page__submit-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}
.practice-page__submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 完成态 */
.practice-page__finish-seal {
  width: 56px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--guo-seal);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 26px;
  font-weight: 700;
  margin-bottom: var(--spacing-md);
}
.practice-page__finish-title {
  font-family: var(--guo-brush);
  font-size: 20px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 3px;
  margin: 0 0 var(--spacing-sm) 0;
}
.practice-page__finish-stat {
  font-size: 13px;
  color: var(--guo-ink-light);
  margin: 0 0 var(--spacing-lg) 0;
}

@media (max-width: 480px) {
  .practice-page__modes {
    grid-template-columns: repeat(2, 1fr);
  }
  .practice-page__actions {
    flex-direction: column;
  }
  .practice-page__submit-btn,
  .practice-page__ghost-btn,
  .practice-page__start-btn {
    width: 100%;
    min-width: 0;
  }
}

@media (min-width: 430px) {
  .practice-page__title {
    letter-spacing: 6px;
  }
}
</style>
