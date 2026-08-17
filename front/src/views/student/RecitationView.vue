<script setup lang="ts">
// A-12 篇章填空练习（真实篇目接口 + 本地挖空兜底 · 计时 + 模拟 TTS 朗读控制栏 · 即时输入判分）
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getArticleDetail } from '@/api/recitation'
import type {
  ArticleDetail,
  ArticleParagraph,
  RecitationBlank,
  RecitationExercise,
  RecitationPiece,
} from '@/types/recitation'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import Toast from '@/components/Toast.vue'

const route = useRoute()
const router = useRouter()

// ========== 篇目加载（真实 API） ==========
const articleId = computed(() => {
  const raw = route.params.id
  const n = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(n) && n > 0 ? n : 0
})

const article = ref<ArticleDetail | null>(null)
const loading = ref(true)
const error = ref(false)

async function loadDetail(): Promise<void> {
  loading.value = true
  error.value = false
  try {
    const res = await getArticleDetail(articleId.value)
    if (res.data) {
      article.value = res.data
      // exercises 来源：优先取后端返回扩展字段，否则本地生成兜底
      const raw = res.data as ArticleDetail & { exercises?: RecitationExercise[] }
      if (Array.isArray(raw.exercises) && raw.exercises.length > 0) {
        exercises.value = raw.exercises
      } else {
        exercises.value = buildExercisesFallback(res.data)
      }
    } else {
      error.value = true
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
    if (!error.value && article.value) {
      startTimer()
    }
  }
}

// ========== TTS 段落（由真实篇目 sections 派生） ==========
const ttsParagraphs = computed<ArticleParagraph[]>(() => {
  if (!article.value) return []
  return (article.value.sections || []).map((sec, idx) => ({
    id: sec.id ?? idx + 1,
    original: (sec.sentences || []).map((s) => s.text).join(''),
  })).filter((p) => p.original.length > 0)
})

// ========== 挖空：后端 exercises 优先，否则本地兜底生成 ==========
const exercises = ref<RecitationExercise[]>([])

const allBlanks = computed<RecitationBlank[]>(() =>
  exercises.value.flatMap((ex) =>
    ex.pieces.flatMap((p) => (p.blank ? [p.blank] : [])),
  ),
)
const totalBlanks = computed(() => allBlanks.value.length)
const notFound = computed(() => !article.value || exercises.value.length === 0)

/**
 * 本地兜底挖空算法：
 * - 从每段中挑出 text 长度 >= 6 的句子
 * - 在句中按标点分句后，取 2~4 个连续汉字作为挖空（常见实词/词组）
 * - 每篇最多生成 6 题，避免太多
 */
function buildExercisesFallback(detail: ArticleDetail): RecitationExercise[] {
  const result: RecitationExercise[] = []
  let blankIdSeq = 1
  let exIdSeq = 1
  const MAX_EX = 6
  const allSentences = (detail.sections || []).flatMap((sec) => sec.sentences || [])

  // 按常见断句标点切分，过滤掉过短的子句
  const splitRegex = /[，。！？；：、,.!?;:]/g
  for (const s of allSentences) {
    if (result.length >= MAX_EX) break
    const parts = (s.text ?? s.originalText ?? '').split(splitRegex).map((p) => p.trim()).filter((p) => p.length >= 4)
    for (const phrase of parts) {
      if (result.length >= MAX_EX) break
      // 挖空位置：从下标 Math.floor(len/3) 开始，取 min(2~4, len-2) 个汉字
      const len = phrase.length
      if (len < 4) continue
      const blankLen = Math.min(4, Math.max(2, Math.floor(len / 3)))
      const start = Math.min(len - blankLen - 1, Math.max(1, Math.floor(len / 3)))
      const before = phrase.slice(0, start)
      const answer = phrase.slice(start, start + blankLen)
      const after = phrase.slice(start + blankLen)
      const pieces: RecitationPiece[] = []
      if (before) pieces.push({ text: before })
      pieces.push({
        blank: {
          id: blankIdSeq++,
          answer,
          hint: `${answer.length}字`,
          sentence_id: s.id,
        },
      })
      if (after) pieces.push({ text: after })
      result.push({ id: exIdSeq++, pieces })
    }
  }
  return result
}

// ========== 挖空输入与即时反馈 ==========
const answers = ref<Record<number, string>>({})
const results = ref<Record<number, boolean | null>>({}) // null = 未作答
const submitted = ref(false)

const filledCount = computed(
  () => allBlanks.value.filter((b) => (answers.value[b.id] ?? '').trim().length > 0).length,
)
const correctCount = computed(
  () => allBlanks.value.filter((b) => results.value[b.id] === true).length,
)
const accuracy = computed(() =>
  totalBlanks.value > 0 ? Math.round((correctCount.value / totalBlanks.value) * 100) : 0,
)

function checkBlank(blankId: number): void {
  const ans = (answers.value[blankId] ?? '').trim()
  if (!ans) {
    results.value[blankId] = null
    return
  }
  const blank = allBlanks.value.find((b) => b.id === blankId)
  results.value[blankId] = !!blank && ans === blank.answer
}

function onInput(e: Event, blankId: number): void {
  answers.value[blankId] = (e.target as HTMLInputElement).value
  if (submitted.value) submitted.value = false
  checkBlank(blankId)
}

function inputClass(blankId: number): string {
  const r = results.value[blankId]
  if (r === true) return 'recite__input--correct'
  if (r === false) return 'recite__input--wrong'
  return ''
}

function wrongBlanksOf(ex: RecitationExercise): RecitationBlank[] {
  return ex.pieces.flatMap((p) =>
    p.blank && results.value[p.blank.id] === false ? [p.blank] : [],
  )
}

function submit(): void {
  for (const b of allBlanks.value) checkBlank(b.id)
  submitted.value = true
  stopTimer()
  const pct = accuracy.value
  if (pct >= 80) showToast('success', `背诵完成！正确率 ${pct}%`)
  else if (pct >= 50) showToast('info', `已提交，继续加油！正确率 ${pct}%`)
  else showToast('warning', `错题较多，建议再诵数遍（正确率 ${pct}%）`)
}

function reset(): void {
  answers.value = {}
  results.value = {}
  submitted.value = false
  seconds.value = 0
  startTimer()
}

// ========== 计时 ==========
const seconds = ref(0)
let timerId: ReturnType<typeof setInterval> | null = null

const formattedTime = computed(() => {
  const m = Math.floor(seconds.value / 60)
  const s = seconds.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

function startTimer(): void {
  stopTimer()
  timerId = setInterval(() => {
    seconds.value += 1
  }, 1000)
}
function stopTimer(): void {
  if (timerId !== null) {
    clearInterval(timerId)
    timerId = null
  }
}

// ========== 模拟 TTS（按字数估算时长推进进度 + 段落高亮，合入自 ch1） ==========
const TTS_TICK_MS = 200
const CHAR_MS = 360

const ttsPlaying = ref(false)
const ttsIdx = ref(0)
const ttsElapsed = ref(0)
const ttsSpeed = ref(1)

const ttsTotalMs = computed(() =>
  ttsParagraphs.value.reduce((sum, p) => sum + p.original.length * CHAR_MS, 0),
)
const ttsProgress = computed(() =>
  ttsTotalMs.value > 0 ? Math.min(100, (ttsElapsed.value / ttsTotalMs.value) * 100) : 0,
)
const ttsCurrentText = computed(() => ttsParagraphs.value[ttsIdx.value]?.original ?? '')

const speedOptions: number[] = [1, 1.5, 2]
let ttsTimerId: ReturnType<typeof setInterval> | null = null

function syncIdx(): void {
  let acc = 0
  for (let i = 0; i < ttsParagraphs.value.length; i++) {
    acc += ttsParagraphs.value[i].original.length * CHAR_MS
    if (ttsElapsed.value < acc) {
      ttsIdx.value = i
      return
    }
  }
  ttsIdx.value = Math.max(0, ttsParagraphs.value.length - 1)
}

function ttsToggle(): void {
  if (notFound.value || ttsTotalMs.value <= 0) return
  ttsPlaying.value ? pauseTts() : playTts()
}
function playTts(): void {
  if (ttsTotalMs.value <= 0) return
  if (ttsElapsed.value >= ttsTotalMs.value) {
    ttsElapsed.value = 0
    ttsIdx.value = 0
  }
  ttsPlaying.value = true
  ttsTimerId = setInterval(() => {
    ttsElapsed.value += TTS_TICK_MS * ttsSpeed.value
    if (ttsElapsed.value >= ttsTotalMs.value) {
      ttsElapsed.value = ttsTotalMs.value
      ttsIdx.value = Math.max(0, ttsParagraphs.value.length - 1)
      pauseTts()
      return
    }
    syncIdx()
  }, TTS_TICK_MS)
}
function pauseTts(): void {
  ttsPlaying.value = false
  if (ttsTimerId !== null) {
    clearInterval(ttsTimerId)
    ttsTimerId = null
  }
}
function ttsRestart(): void {
  pauseTts()
  ttsElapsed.value = 0
  ttsIdx.value = 0
}
function ttsSeek(e: MouseEvent): void {
  if (ttsTotalMs.value <= 0) return
  const target = e.currentTarget as HTMLElement
  const rect = target.getBoundingClientRect()
  const ratio = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width))
  ttsElapsed.value = ratio * ttsTotalMs.value
  syncIdx()
}
function setSpeed(s: number): void {
  ttsSpeed.value = s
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

// ========== 导航 ==========
function backToList(): void {
  router.push('/student/articles')
}

// ========== 生命周期 ==========
onMounted(loadDetail)
onUnmounted(() => {
  stopTimer()
  pauseTts()
})
</script>

<template>
  <div class="recite">
    <!-- 未找到 / 加载失败 -->
    <template v-if="!loading && (error || !article)">
      <header class="recite__header">
        <button class="recite__back" type="button" @click="backToList">←</button>
        <h1 class="recite__title">篇章填空练习</h1>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>
      <section class="recite__panel recite__center">
        <EmptyState icon="📭" title="篇目不存在" description="该篇目可能已下线">
          <button class="recite__primary-btn" type="button" @click="backToList">返回列表</button>
        </EmptyState>
      </section>
    </template>

    <template v-else-if="loading">
      <header class="recite__header">
        <button class="recite__back" type="button" @click="backToList">←</button>
        <h1 class="recite__title">篇章填空练习</h1>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>
      <section class="recite__panel recite__center">
        <LoadingSpinner :size="28" tip="加载篇目..." />
      </section>
    </template>

    <template v-else-if="article">
      <!-- 顶部 -->
      <header class="recite__header">
        <button class="recite__back" type="button" @click="backToList">←</button>
        <div class="recite__brand">
          <h1 class="recite__title">{{ article.title }}</h1>
          <p class="recite__sub">{{ article.dynasty }} · {{ article.author }} · 篇章填空练习</p>
        </div>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>

      <!-- 状态条：计时 / 已填 / 正确率 -->
      <section class="recite__status">
        <div class="recite__stat">
          <span class="recite__stat-label">计时</span>
          <span class="recite__stat-value recite__stat-value--time">{{ formattedTime }}</span>
        </div>
        <div class="recite__stat">
          <span class="recite__stat-label">已填</span>
          <span class="recite__stat-value">{{ filledCount }} / {{ totalBlanks }}</span>
        </div>
        <div v-if="submitted" class="recite__stat">
          <span class="recite__stat-label">正确率</span>
          <span
            class="recite__stat-value"
            :class="accuracy >= 80 ? 'recite__stat-value--good' : 'recite__stat-value--bad'"
          >{{ accuracy }}% · {{ correctCount }}/{{ totalBlanks }}</span>
        </div>
      </section>

      <!-- 模拟 TTS 控制栏（合入自 ch1） -->
      <section v-if="ttsParagraphs.length" class="recite__tts">
        <button
          class="recite__tts-btn"
          type="button"
          :aria-label="ttsPlaying ? '暂停朗读' : '播放朗读'"
          @click="ttsToggle"
        >{{ ttsPlaying ? '⏸' : '▶' }}</button>
        <button
          class="recite__tts-restart"
          type="button"
          aria-label="重新开始"
          @click="ttsRestart"
        >⟲</button>
        <div class="recite__tts-progress" @click="ttsSeek">
          <div class="recite__tts-progress-fill" :style="{ width: ttsProgress + '%' }" />
        </div>
        <div class="recite__tts-info">
          <span class="recite__tts-para">第 {{ ttsParagraphs.length ? ttsIdx + 1 : 0 }} / {{ ttsParagraphs.length }} 段</span>
          <div class="recite__tts-speed">
            <button
              v-for="s in speedOptions"
              :key="s"
              class="recite__tts-speed-btn"
              :class="{ 'recite__tts-speed-btn--active': ttsSpeed === s }"
              type="button"
              @click="setSpeed(s)"
            >{{ s }}x</button>
          </div>
        </div>
      </section>

      <!-- 当前朗读段（播放中或已开始时显示） -->
      <section v-if="ttsPlaying || ttsElapsed > 0" class="recite__tts-current">
        <span class="recite__tts-current-label">朗读中 · 第 {{ ttsIdx + 1 }} 段</span>
        <p class="recite__tts-current-text">{{ ttsCurrentText }}</p>
      </section>

      <!-- 篇目原文（只读，用于对照） -->
      <section class="recite__panel">
        <div class="recite__panel-head">
          <h2 class="recite__section-title">原文对照</h2>
          <span class="recite__panel-tip">共 {{ article.sections.length }} 段</span>
        </div>
        <div
          v-for="section in article.sections"
          :key="section.id"
          class="recite__section"
        >
          <h3 v-if="section.title" class="recite__section-subtitle">{{ section.title }}</h3>
          <p
            v-for="(sentence, si) in section.sentences"
            :key="sentence.id ?? si"
            class="recite__original"
          >{{ sentence.text }}</p>
        </div>
      </section>

      <!-- 暂无挖空时提示 -->
      <section v-if="exercises.length === 0" class="recite__panel recite__center">
        <EmptyState icon="📖" title="该篇目暂未配置挖空" description="原文可查看，后续将支持自定义挖空">
          <button class="recite__primary-btn" type="button" @click="backToList">返回列表</button>
        </EmptyState>
      </section>

      <!-- 挖空练习 -->
      <section v-else class="recite__panel">
        <div class="recite__panel-head">
          <h2 class="recite__section-title">名句填空</h2>
          <span class="recite__panel-tip">共 {{ totalBlanks }} 空 · 输入即判分</span>
        </div>

        <ol class="recite__exercises">
          <li v-for="ex in exercises" :key="ex.id" class="recite__exercise">
            <span class="recite__exercise-no">第 {{ ex.id }} 句</span>
            <p class="recite__sentence">
              <template v-for="(piece, pi) in ex.pieces" :key="pi">
                <span v-if="piece.text" class="recite__text">{{ piece.text }}</span>
                <input
                  v-else-if="piece.blank"
                  :value="answers[piece.blank.id] ?? ''"
                  class="recite__input"
                  :class="inputClass(piece.blank.id)"
                  :style="{ width: (piece.blank.answer.length + 1) + 'em' }"
                  :placeholder="piece.blank.hint"
                  :title="piece.blank.hint"
                  type="text"
                  @input="onInput($event, piece.blank.id)"
                />
              </template>
            </p>
            <!-- 提交后订正 -->
            <ul v-if="submitted && wrongBlanksOf(ex).length" class="recite__correction">
              <li v-for="wb in wrongBlanksOf(ex)" :key="wb.id" class="recite__correction-item">
                <span class="recite__correction-hint">「{{ wb.hint }}」</span>
                <span class="recite__correction-answer">正确：{{ wb.answer }}</span>
              </li>
            </ul>
          </li>
        </ol>

        <!-- 操作区 -->
        <div class="recite__actions">
          <button
            class="recite__primary-btn"
            type="button"
            :disabled="filledCount === 0"
            @click="submit"
          >提交判分</button>
          <button class="recite__ghost-btn" type="button" @click="reset">重新作答</button>
        </div>

        <!-- 提交结果总览 -->
        <p v-if="submitted" class="recite__summary">
          <span :class="accuracy >= 80 ? 'recite__summary--good' : 'recite__summary--bad'">
            {{ accuracy >= 80 ? '背诵流利，可入化境' : '尚需温习，再诵数遍' }}
          </span>
          · 用时 {{ formattedTime }} · 答对 {{ correctCount }}/{{ totalBlanks }}
        </p>
      </section>
    </template>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线 */
.recite {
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
.recite__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}
.recite__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}
.recite__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}
.recite__brand {
  flex: 1;
  min-width: 0;
}
.recite__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.recite__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}
.recite__seal {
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

/* ---------- 状态条 ---------- */
.recite__status {
  display: flex;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}
.recite__stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.recite__stat-label {
  font-size: 12px;
  color: var(--guo-ink-light);
}
.recite__stat-value {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 1px;
}
.recite__stat-value--time {
  color: var(--guo-cyan-dark);
}
.recite__stat-value--good {
  color: var(--guo-cyan-dark);
}
.recite__stat-value--bad {
  color: var(--guo-seal);
}

/* ---------- 模拟 TTS 控制栏 ---------- */
.recite__tts {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}
.recite__tts-btn {
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 18px;
  transition: background 0.2s;
}
.recite__tts-btn:hover {
  background: var(--guo-cyan-dark);
}
.recite__tts-restart {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 16px;
  transition: background 0.2s, color 0.2s;
}
.recite__tts-restart:hover {
  background: var(--guo-cyan);
  color: #fff;
}
.recite__tts-progress {
  flex: 1;
  height: 8px;
  min-width: 0;
  background: var(--guo-cyan-light);
  border-radius: var(--radius-full);
  overflow: hidden;
  cursor: pointer;
}
.recite__tts-progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--guo-cyan), var(--guo-cyan-dark));
  border-radius: var(--radius-full);
  transition: width 0.2s linear;
}
.recite__tts-info {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}
.recite__tts-para {
  font-size: 12px;
  color: var(--guo-ink-light);
}
.recite__tts-speed {
  display: flex;
  gap: 2px;
  background: var(--guo-cyan-light);
  border-radius: var(--radius-full);
  padding: 2px;
}
.recite__tts-speed-btn {
  height: 22px;
  padding: 0 8px;
  border-radius: var(--radius-full);
  font-size: 11px;
  color: var(--guo-ink-light);
  transition: background 0.2s, color 0.2s;
}
.recite__tts-speed-btn--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

/* ---------- 当前朗读段 ---------- */
.recite__tts-current {
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-cyan-light);
  border-radius: var(--radius-xl);
  border-left: 3px solid var(--guo-cyan);
}
.recite__tts-current-label {
  font-size: 12px;
  color: var(--guo-cyan-dark);
  font-weight: 600;
}
.recite__tts-current-text {
  margin-top: var(--spacing-xs);
  font-family: var(--guo-brush);
  font-size: 15px;
  line-height: 1.8;
  color: var(--guo-ink);
  letter-spacing: 1px;
}

/* ---------- 通用面板 ---------- */
.recite__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}
.recite__center {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}
.recite__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
  gap: var(--spacing-sm);
}
.recite__section-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-family: var(--guo-brush);
  font-size: 17px;
  font-weight: 600;
  color: var(--guo-ink);
  letter-spacing: 2px;
  margin: 0;
}
.recite__section-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 16px;
  background: var(--guo-cyan);
  border-radius: var(--radius-sm);
}
.recite__panel-tip {
  font-size: 12px;
  color: var(--guo-ink-light);
}

/* ---------- 原文对照 ---------- */
.recite__section {
  margin-bottom: var(--spacing-md);
}
.recite__section-subtitle {
  font-family: var(--guo-brush);
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  letter-spacing: 2px;
  margin-bottom: var(--spacing-sm);
}
.recite__original {
  font-family: var(--guo-brush);
  font-size: clamp(16px, 4vw, 18px);
  line-height: 2.2;
  color: var(--guo-ink);
  letter-spacing: 1px;
  margin: 0;
}

/* ---------- 挖空练习 ---------- */
.recite__exercises {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
  margin: 0;
  padding: 0;
  list-style: none;
}
.recite__exercise {
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.2);
}
.recite__exercise-no {
  font-size: 12px;
  color: var(--guo-cyan-dark);
  font-weight: 600;
}
.recite__sentence {
  margin-top: var(--spacing-xs);
  font-family: var(--guo-brush);
  font-size: clamp(16px, 4vw, 18px);
  line-height: 2.4;
  color: var(--guo-ink);
  letter-spacing: 1px;
}
.recite__text {
  white-space: pre-wrap;
}
.recite__input {
  display: inline-block;
  box-sizing: border-box;
  margin: 0 2px;
  padding: 6px 10px;
  min-width: 2.6em;
  min-height: 1.9em;
  line-height: 1.4;
  text-align: center;
  font-family: var(--guo-brush);
  font-size: inherit;
  color: var(--guo-ink);
  background: #fff;
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-sm);
  transition: border-color 0.2s, background 0.2s;
  vertical-align: middle;
}
.recite__input::placeholder {
  font-size: 11px;
  color: var(--guo-ink-light);
  opacity: 1;
  transition: opacity 0.15s;
}
.recite__input:focus::placeholder {
  opacity: 0;
}
.recite__input:focus {
  outline: none;
  border-color: var(--guo-cyan-dark);
  box-shadow: 0 0 0 2px var(--guo-cyan-light);
}
.recite__input--correct {
  border-color: var(--guo-correct);
  background: var(--guo-correct-bg);
  color: var(--guo-correct);
  font-weight: 600;
}
.recite__input--wrong {
  border-color: var(--guo-wrong);
  background: var(--guo-wrong-bg);
  color: var(--guo-wrong);
  font-weight: 600;
}

/* 答错订正 */
.recite__correction {
  margin-top: var(--spacing-sm);
  padding-left: var(--spacing-sm);
  border-left: 2px solid var(--guo-seal);
  display: flex;
  flex-direction: column;
  gap: 2px;
  list-style: none;
}
.recite__correction-item {
  font-size: 12px;
  color: var(--guo-ink-light);
}
.recite__correction-hint {
  margin-right: var(--spacing-xs);
}
.recite__correction-answer {
  color: var(--guo-seal);
  font-weight: 600;
}

/* ---------- 操作区 ---------- */
.recite__actions {
  display: flex;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-lg);
}
.recite__primary-btn {
  flex: 1;
  height: 44px;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}
.recite__primary-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}
.recite__primary-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.recite__ghost-btn {
  flex-shrink: 0;
  height: 44px;
  padding: 0 var(--spacing-lg);
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px dashed var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-size: 14px;
  transition: background 0.2s;
}
.recite__ghost-btn:hover {
  background: var(--guo-cyan-light);
}

.recite__summary {
  margin-top: var(--spacing-md);
  text-align: center;
  font-size: 13px;
  color: var(--guo-ink-light);
}
.recite__summary--good {
  color: var(--guo-cyan-dark);
  font-weight: 600;
}
.recite__summary--bad {
  color: var(--guo-seal);
  font-weight: 600;
}

@media (max-width: 480px) {
  .recite__tts {
    flex-wrap: wrap;
  }
  .recite__tts-progress {
    order: 3;
    width: 100%;
    flex-basis: 100%;
  }
  .recite__actions {
    flex-direction: column;
  }
  .recite__ghost-btn {
    width: 100%;
  }
}

@media (min-width: 430px) {
  .recite__title {
    letter-spacing: 6px;
  }
}
</style>
