<script setup lang="ts">
// A-14 独立刷题（顺序/随机/专项/错题 四模式 · 后端 mode 分流 · 断点续答）
// 对接后端：createPracticeSession / getPracticeSession / submitPracticeAnswer / finishPractice
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import {
  createPracticeSession,
  getPracticeSession,
  submitPracticeAnswer,
  finishPractice,
  type PracticeQuestion,
} from '@/api/practice'
import { getUnits } from '@/api/vocabulary'
import type { Unit } from '@/types/vocabulary'

const router = useRouter()

// ========== 模式映射（前端中文 → 后端枚举） ==========
type FrontMode = '顺序' | '随机' | '专项' | '错题'
type BackMode = 'sequential' | 'random' | 'special' | 'wrong'
const MODE_MAP: Record<FrontMode, BackMode> = {
  顺序: 'sequential',
  随机: 'random',
  专项: 'special',
  错题: 'wrong',
}
const modes: { key: FrontMode; label: string; desc: string }[] = [
  { key: '顺序', label: '顺序', desc: '按序逐题' },
  { key: '随机', label: '随机', desc: '随机出题' },
  { key: '专项', label: '专项', desc: '按单元' },
  { key: '错题', label: '错题', desc: '只练错题' },
]

const mode = ref<FrontMode>('顺序')

// ========== 单元选择（专项模式） ==========
const units = ref<Unit[]>([])
const selectedUnitId = ref<number | null>(null)
const unitsLoading = ref(false)

async function loadUnits(): Promise<void> {
  unitsLoading.value = true
  try {
    const { data } = await getUnits()
    units.value = data ?? []
    if (units.value.length && selectedUnitId.value == null) {
      selectedUnitId.value = units.value[0].id
    }
  } catch {
    units.value = []
  } finally {
    unitsLoading.value = false
  }
}

function selectUnit(id: number): void {
  if (id === selectedUnitId.value) return
  selectedUnitId.value = id
  // 切换单元 = 重新出题
  startPractice()
}

// ========== 题池与作答状态（按题位记忆，切题保留选择/判分状态） ==========
interface AnswerState {
  selected: string | null
  submitted: boolean
  is_correct?: boolean
  correct_answer?: string
  explanation?: string
}
const pool = ref<PracticeQuestion[]>([])
const answers = ref<AnswerState[]>([])
const currentIdx = ref(0)
const answeredCount = ref(0)
const correctCount = ref(0)
const sessionId = ref<number | null>(null)

// 三态
const loading = ref(false)
const error = ref(false)
const errorMsg = ref('加载题目失败，请重试')

// 断点续答 storage key
const SESSION_KEY = 'practice_session'

interface StoredSession {
  session_id: number
  mode: FrontMode
  unit_id: number | null
  current_idx: number
  answered_count: number
  correct_count: number
  answers: AnswerState[]
  completed: boolean
}

function saveSession(): void {
  if (sessionId.value == null) return
  const store: StoredSession = {
    session_id: sessionId.value,
    mode: mode.value,
    unit_id: selectedUnitId.value,
    current_idx: currentIdx.value,
    answered_count: answeredCount.value,
    correct_count: correctCount.value,
    answers: answers.value.slice(),
    completed: false,
  }
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(store))
}

function clearSession(): void {
  sessionStorage.removeItem(SESSION_KEY)
}

function ensureAnswer(): void {
  if (!answers.value[currentIdx.value]) {
    answers.value[currentIdx.value] = { selected: null, submitted: false }
  }
}

// ========== 启动新会话（后端按 mode 分流，前端不做 shuffle/filter） ==========
async function startPractice(): Promise<void> {
  loading.value = true
  error.value = false
  pool.value = []
  answers.value = []
  currentIdx.value = 0
  answeredCount.value = 0
  correctCount.value = 0
  sessionId.value = null
  try {
    const payload: {
      bank_id: number
      question_count: number
      mode: BackMode
      unit_id?: number
    } = {
      bank_id: 1,
      question_count: 10,
      mode: MODE_MAP[mode.value],
    }
    if (mode.value === '专项' && selectedUnitId.value != null) {
      payload.unit_id = selectedUnitId.value
    }
    const { data } = await createPracticeSession(payload)
    if (!data) {
      throw new Error('会话数据为空')
    }
    sessionId.value = data.id
    pool.value = data.questions ?? []
    answers.value = new Array(pool.value.length)
      .fill(null)
      .map(() => ({ selected: null, submitted: false }))
    if (pool.value.length > 0) saveSession()
  } catch {
    error.value = true
    errorMsg.value = '加载题目失败，请重试'
  } finally {
    loading.value = false
  }
}

// ========== 断点续答恢复 ==========
async function resumeSession(stored: StoredSession): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const { data } = await getPracticeSession(stored.session_id)
    if (!data) {
      throw new Error('会话数据为空')
    }
    sessionId.value = data.id
    pool.value = data.questions ?? []
    mode.value = stored.mode
    selectedUnitId.value = stored.unit_id
    // 恢复本地作答快照
    answers.value = stored.answers.slice()
    while (answers.value.length < pool.value.length) {
      answers.value.push({ selected: null, submitted: false })
    }
    currentIdx.value = Math.min(stored.current_idx, pool.value.length)
    answeredCount.value = stored.answered_count
    correctCount.value = stored.correct_count
  } catch {
    // 恢复失败：清缓存，走新建流程
    clearSession()
    await startPractice()
  } finally {
    loading.value = false
  }
}

// ========== 派生 ==========
const current = computed<PracticeQuestion | null>(
  () => pool.value[currentIdx.value] ?? null,
)
const currentAnswer = computed<AnswerState | null>(
  () => answers.value[currentIdx.value] ?? null,
)
const selected = computed<string | null>(
  () => currentAnswer.value?.selected ?? null,
)
const submitted = computed<boolean>(
  () => currentAnswer.value?.submitted ?? false,
)
const finished = computed(
  () => pool.value.length > 0 && currentIdx.value >= pool.value.length,
)
const accuracy = computed(() =>
  answeredCount.value > 0
    ? Math.round((correctCount.value / answeredCount.value) * 100)
    : 0,
)
const isCorrect = computed(
  () => submitted.value && (currentAnswer.value?.is_correct ?? false),
)
const isFirst = computed(() => currentIdx.value === 0)
const isLast = computed(() => currentIdx.value === pool.value.length - 1)
const isEmpty = computed(
  () => !loading.value && !error.value && pool.value.length === 0,
)

// ========== 交互 ==========
function selectMode(m: FrontMode): void {
  if (m === mode.value) return
  mode.value = m
  // 切换模式 = 重新出题（覆盖当前会话）
  startPractice()
}

function selectOption(key: string): void {
  if (submitted.value) return
  ensureAnswer()
  answers.value[currentIdx.value]!.selected = key
}

function optionClass(key: string): string {
  const a = currentAnswer.value
  if (!a?.submitted) {
    return a?.selected === key ? 'prac__option--selected' : ''
  }
  if (a.correct_answer && key === a.correct_answer) return 'prac__option--correct'
  if (key === a.selected) return 'prac__option--wrong'
  return 'prac__option--dim'
}

async function submit(): Promise<void> {
  if (!current.value || !selected.value || submitted.value || sessionId.value == null) return
  ensureAnswer()
  const a = answers.value[currentIdx.value]!
  error.value = false
  try {
    // 后端判分，前端不再本地比对 correct_answer
    const res = await submitPracticeAnswer(
      sessionId.value,
      current.value.question_id,
      a.selected!,
    )
    const data = (res as { data?: { is_correct: boolean; correct_answer: string; explanation: string } }).data
    a.submitted = true
    a.is_correct = data?.is_correct ?? false
    a.correct_answer = data?.correct_answer
    a.explanation = data?.explanation
    answeredCount.value += 1
    if (a.is_correct) correctCount.value += 1
    saveSession()
  } catch {
    error.value = true
    errorMsg.value = '提交失败，请重试'
  }
}

function prev(): void {
  if (isFirst.value) return
  currentIdx.value -= 1
  saveSession()
}

async function next(): Promise<void> {
  if (!submitted.value) return
  if (currentIdx.value < pool.value.length - 1) {
    currentIdx.value += 1
    saveSession()
  } else {
    // 完成本组
    currentIdx.value = pool.value.length
    if (sessionId.value != null) {
      try {
        await finishPractice(sessionId.value)
      } catch {
        // 忽略 finish 失败，不影响本地结果展示
      }
    }
    clearSession()
  }
}

async function restart(): Promise<void> {
  clearSession()
  await startPractice()
}

function goBack(): void {
  router.push('/student/dashboard')
}

function retry(): void {
  startPractice()
}

// ========== 初始化：断点续答优先 ==========
onMounted(async () => {
  await loadUnits()
  const raw = sessionStorage.getItem(SESSION_KEY)
  if (raw) {
    try {
      const stored = JSON.parse(raw) as StoredSession
      if (stored.session_id && !stored.completed) {
        await resumeSession(stored)
        return
      }
    } catch {
      clearSession()
    }
  }
  await startPractice()
})
</script>

<template>
  <div class="prac">
    <!-- 顶部 -->
    <header class="prac__header">
      <button class="prac__back" type="button" @click="goBack">←</button>
      <div class="prac__brand">
        <h1 class="prac__title">独立刷题</h1>
        <p class="prac__sub">四模式 · 后端分流 · 断点续答</p>
      </div>
      <div class="prac__seal" aria-hidden="true">练</div>
    </header>

    <!-- 模式切换 -->
    <section class="prac__modes">
      <button
        v-for="m in modes"
        :key="m.key"
        class="prac__mode"
        :class="{ 'prac__mode--active': mode === m.key }"
        type="button"
        @click="selectMode(m.key)"
      >
        <span class="prac__mode-label">{{ m.label }}</span>
        <span class="prac__mode-desc">{{ m.desc }}</span>
      </button>
    </section>

    <!-- 专项模式：单元选择器 -->
    <section v-if="mode === '专项'" class="prac__topics">
      <span class="prac__topics-label">单元</span>
      <span v-if="unitsLoading" class="prac__topic prac__topic--hint">加载中…</span>
      <button
        v-for="u in units"
        :key="u.id"
        class="prac__topic"
        :class="{ 'prac__topic--active': selectedUnitId === u.id }"
        type="button"
        @click="selectUnit(u.id)"
      >{{ u.name }}</button>
    </section>

    <!-- 加载中 -->
    <section v-if="loading" class="prac__panel prac__center">
      <LoadingSpinner />
    </section>

    <!-- 加载失败 -->
    <section v-else-if="error" class="prac__panel prac__center">
      <ErrorTip :message="errorMsg" @retry="retry" />
    </section>

    <!-- 统计条 -->
    <section v-else-if="pool.length" class="prac__status">
      <div class="prac__stat">
        <span class="prac__stat-label">进度</span>
        <span class="prac__stat-value">{{ Math.min(currentIdx + 1, pool.length) }} / {{ pool.length }}</span>
      </div>
      <div class="prac__stat">
        <span class="prac__stat-label">已答</span>
        <span class="prac__stat-value">{{ answeredCount }}</span>
      </div>
      <div class="prac__stat">
        <span class="prac__stat-label">正确</span>
        <span class="prac__stat-value prac__stat-value--good">{{ correctCount }}</span>
      </div>
      <div class="prac__stat">
        <span class="prac__stat-label">正确率</span>
        <span class="prac__stat-value">{{ accuracy }}%</span>
      </div>
    </section>

    <!-- 空题池（如错题模式无错题） -->
    <section v-else-if="isEmpty" class="prac__panel prac__center">
      <EmptyState icon="📭" title="该模式暂无题目" description="请切换其他模式或单元" />
    </section>

    <!-- 完成态 -->
    <section v-else-if="finished" class="prac__panel prac__center prac__finish">
      <div class="prac__finish-seal" aria-hidden="true">成</div>
      <h2 class="prac__finish-title">本组练习完成</h2>
      <p class="prac__finish-stat">
        共答 {{ answeredCount }} 题 · 正确 {{ correctCount }} 题 · 正确率 {{ accuracy }}%
      </p>
      <button class="prac__primary-btn" type="button" @click="restart">再来一组</button>
    </section>

    <!-- 题目 -->
    <template v-else-if="current">
      <section class="prac__panel">
        <div class="prac__q-head">
          <span class="prac__q-no">第 {{ currentIdx + 1 }} 题</span>
          <span class="prac__q-meta">{{ current!.unit_name ?? '' }}{{ current!.topic ? ' · ' + current!.topic : '' }}</span>
          <span v-if="current!.is_wrong" class="prac__q-wrong">错题</span>
        </div>
        <p class="prac__stem">{{ current!.stem }}</p>

        <ul class="prac__options">
          <li
            v-for="opt in current!.options"
            :key="opt.key"
            class="prac__option"
            :class="optionClass(opt.key)"
            @click="selectOption(opt.key)"
          >
            <span class="prac__option-key">{{ opt.key }}</span>
            <span class="prac__option-text">{{ opt.text }}</span>
            <span v-if="submitted && opt.key === currentAnswer?.correct_answer" class="prac__option-mark prac__option-mark--ok">✓</span>
            <span v-else-if="submitted && opt.key === selected" class="prac__option-mark prac__option-mark--no">✗</span>
          </li>
        </ul>
      </section>

      <!-- 解析 -->
      <section
        v-if="submitted"
        class="prac__panel prac__explain"
        :class="isCorrect ? 'prac__explain--good' : 'prac__explain--bad'"
      >
        <div class="prac__explain-head">
          <span class="prac__explain-verdict">{{ isCorrect ? '✓ 回答正确' : '✗ 回答错误' }}</span>
          <span class="prac__explain-answer">正确答案：{{ currentAnswer?.correct_answer }}</span>
        </div>
        <p class="prac__explain-body">{{ currentAnswer?.explanation }}</p>
      </section>

      <!-- 操作：上一题（左·次级） / 提交判分（中·主） / 下一题（右·次级） -->
      <div class="prac__actions">
        <button
          v-if="currentIdx > 0"
          class="prac__secondary-btn"
          type="button"
          @click="prev"
        >上一题</button>
        <button
          class="prac__primary-btn"
          type="button"
          :disabled="!selected || submitted"
          @click="submit"
        >提交判分</button>
        <button
          class="prac__secondary-btn"
          type="button"
          :disabled="!submitted"
          @click="next"
        >
          {{ isLast ? '完成本组' : '下一题' }}
        </button>
      </div>
    </template>
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线（与 ArticlesView/RecitationView 一致） */
.prac {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-correct: #3d8b54;
  --guo-correct-bg: #e6f2ea;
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
.prac__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.prac__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.prac__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.prac__brand {
  flex: 1;
  min-width: 0;
}

.prac__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.prac__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--guo-ink-light);
}

.prac__seal {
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

/* ---------- 模式切换 ---------- */
.prac__modes {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--spacing-sm);
}

.prac__mode {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--spacing-md) var(--spacing-sm);
  background: var(--guo-beige-light);
  border: 1px solid transparent;
  border-radius: var(--radius-lg);
  transition: background 0.2s, border-color 0.2s, color 0.2s;
}

.prac__mode:hover {
  background: var(--guo-cyan-light);
}

.prac__mode--active {
  background: var(--guo-cyan);
  border-color: var(--guo-cyan-dark);
}

.prac__mode--active .prac__mode-label,
.prac__mode--active .prac__mode-desc {
  color: #fff;
}

.prac__mode-label {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 2px;
}

.prac__mode-desc {
  font-size: 11px;
  color: var(--guo-ink-light);
}

/* ---------- 知识点 ---------- */
.prac__topics {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.prac__topics-label {
  flex-shrink: 0;
  font-family: var(--guo-brush);
  font-size: 13px;
  color: var(--guo-ink-light);
}

.prac__topic {
  height: 30px;
  padding: 0 var(--spacing-md);
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 13px;
  transition: background 0.2s, color 0.2s;
}

.prac__topic--active {
  background: var(--guo-cyan-dark);
  color: #fff;
  font-weight: 600;
}

.prac__topic--hint {
  color: var(--guo-ink-light);
  font-size: 13px;
  padding: 0 var(--spacing-md);
  display: inline-flex;
  align-items: center;
}

/* ---------- 统计条 ---------- */
.prac__status {
  display: flex;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.prac__stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.prac__stat-label {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.prac__stat-value {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 1px;
}

.prac__stat-value--good {
  color: var(--guo-correct);
}

/* ---------- 通用面板 ---------- */
.prac__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.prac__center {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  min-height: 200px;
  text-align: center;
}

/* ---------- 题目 ---------- */
.prac__q-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-md);
}

.prac__q-no {
  font-family: var(--guo-brush);
  font-size: 14px;
  font-weight: 700;
  color: var(--guo-cyan-dark);
  letter-spacing: 1px;
}

.prac__q-meta {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.prac__q-wrong {
  font-size: 11px;
  color: #fff;
  background: var(--guo-seal);
  padding: 1px 8px;
  border-radius: var(--radius-full);
}

.prac__stem {
  font-family: var(--guo-brush);
  font-size: clamp(17px, 4vw, 19px);
  line-height: 1.8;
  color: var(--guo-ink);
  letter-spacing: 1px;
  margin-bottom: var(--spacing-lg);
}

/* ---------- 选项 ---------- */
.prac__options {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin: 0;
  padding: 0;
  list-style: none;
}

.prac__option {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border: 1px solid rgba(107, 168, 154, 0.25);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.prac__option:hover {
  border-color: var(--guo-cyan);
  background: var(--guo-cyan-light);
}

.prac__option-key {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-family: var(--guo-brush);
  font-size: 14px;
  font-weight: 700;
  transition: background 0.2s, color 0.2s;
}

.prac__option-text {
  flex: 1;
  font-size: 15px;
  color: var(--guo-ink);
  line-height: 1.5;
}

.prac__option-mark {
  flex-shrink: 0;
  font-size: 16px;
  font-weight: 700;
}

.prac__option-mark--ok {
  color: var(--guo-correct);
}

.prac__option-mark--no {
  color: var(--guo-wrong);
}

/* 选中态（未提交） */
.prac__option--selected {
  border-color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
}

.prac__option--selected .prac__option-key {
  background: var(--guo-cyan-dark);
  color: #fff;
}

/* 提交后：正确 */
.prac__option--correct {
  border-color: var(--guo-correct);
  background: var(--guo-correct-bg);
  cursor: default;
}

.prac__option--correct .prac__option-key {
  background: var(--guo-correct);
  color: #fff;
}

/* 提交后：选中但错误 */
.prac__option--wrong {
  border-color: var(--guo-wrong);
  background: var(--guo-wrong-bg);
  cursor: default;
}

.prac__option--wrong .prac__option-key {
  background: var(--guo-wrong);
  color: #fff;
}

/* 提交后：其余淡化 */
.prac__option--dim {
  opacity: 0.55;
  cursor: default;
}

/* ---------- 解析 ---------- */
.prac__explain {
  border-left: 4px solid var(--guo-cyan);
}

.prac__explain--good {
  border-left-color: var(--guo-correct);
}

.prac__explain--bad {
  border-left-color: var(--guo-wrong);
}

.prac__explain-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-md);
  margin-bottom: var(--spacing-sm);
}

.prac__explain-verdict {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 1px;
}

.prac__explain--good .prac__explain-verdict {
  color: var(--guo-correct);
}

.prac__explain--bad .prac__explain-verdict {
  color: var(--guo-wrong);
}

.prac__explain-answer {
  font-size: 13px;
  color: var(--guo-ink-light);
}

.prac__explain-body {
  font-size: 14px;
  line-height: 1.7;
  color: var(--guo-ink);
  text-indent: 2em;
}

/* ---------- 操作：三栏 上一题 / 提交 / 下一题 ---------- */
.prac__actions {
  display: grid;
  grid-template-columns: 1fr 1.3fr 1fr;
  gap: var(--spacing-sm);
}

.prac__primary-btn {
  width: 100%;
  height: 46px;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}

.prac__primary-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.prac__primary-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 次级按钮：描边 + 墨灰，悬停变浅青描边 */
.prac__secondary-btn {
  width: 100%;
  height: 46px;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-ink-light);
  color: var(--guo-ink-light);
  font-family: var(--guo-brush);
  font-size: 14px;
  letter-spacing: 1px;
  transition: background 0.2s, color 0.2s, border-color 0.2s, opacity 0.2s;
}

.prac__secondary-btn:hover:not(:disabled) {
  background: var(--guo-cyan-light);
  border-color: var(--guo-cyan);
  color: var(--guo-cyan-dark);
}

.prac__secondary-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* ---------- 完成态 ---------- */
.prac__finish-seal {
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

.prac__finish-title {
  font-family: var(--guo-brush);
  font-size: 20px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 3px;
  margin-bottom: var(--spacing-sm);
}

.prac__finish-stat {
  font-size: 13px;
  color: var(--guo-ink-light);
  margin-bottom: var(--spacing-lg);
}

.prac__finish .prac__primary-btn {
  width: 60%;
}

@media (max-width: 480px) {
  .prac__modes {
    grid-template-columns: repeat(2, 1fr);
  }
  .prac__actions {
    grid-template-columns: 1fr 1fr;
  }
  .prac__primary-btn {
    grid-column: 1 / -1;
    order: -1;
  }
  .prac__finish .prac__primary-btn {
    width: 100%;
  }
}

@media (min-width: 430px) {
  .prac__title {
    letter-spacing: 6px;
  }
}
</style>