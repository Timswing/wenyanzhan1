<script setup lang="ts">
// A-12 篇章填空练习（接真实后端：createRecitationSession 挖空 + submitRecitationAnswers 判分 + getTtsAssets 朗读）
// 时间用原生 Date 处理，禁止引入 dayjs
import { ref, computed, onMounted, onUnmounted, onActivated, onDeactivated } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import Toast from '@/components/Toast.vue'
import {
  getArticleDetail,
  createRecitationSession,
  submitRecitationAnswers,
  type RecitationArticle,
  type RecitationExercise,
  type RecitationBlank,
  type RecitationResult,
} from '@/api/recitation'
import { getTtsAssets, reportTtsPlayEvent, type TtsAsset } from '@/api/tts'

const route = useRoute()
const router = useRouter()

// ========== 文章定位 ==========
const articleId = computed(() => {
  const raw = route.params.id
  const n = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(n) && n > 0 ? n : 0
})

// ========== 三态 ==========
const loading = ref(false)
const error = ref(false)
const errorMsg = ref('')

// ========== 数据（由后端 API 填充，snake_case）==========
const article = ref<RecitationArticle | null>(null)
const exercises = ref<RecitationExercise[]>([])
const sessionId = ref<number>(0)

const allBlanks = computed<RecitationBlank[]>(() =>
  exercises.value.flatMap((ex) =>
    ex.pieces.flatMap((p) => (p.blank ? [p.blank] : [])),
  ),
)
const totalBlanks = computed(() => allBlanks.value.length)
const notFound = computed(() => !article.value || exercises.value.length === 0)

// ========== 挖空输入与提交反馈（后端判分） ==========
const answers = ref<Record<number, string>>({})
const results = ref<Record<number, RecitationResult | null>>({}) // 后端判定结果
const submitted = ref(false)
const hasStarted = ref(false)
const submitting = ref(false)

function onFocus(): void {
  if (hasStarted.value) return
  hasStarted.value = true
  startTimer()
}

const filledCount = computed(
  () => allBlanks.value.filter((b) => (answers.value[b.blank_id] ?? '').trim().length > 0).length,
)
const correctCount = computed(
  () => allBlanks.value.filter((b) => results.value[b.blank_id]?.is_correct === true).length,
)
const accuracy = computed(() =>
  totalBlanks.value > 0 ? Math.round((correctCount.value / totalBlanks.value) * 100) : 0,
)

function onInput(e: Event, blankId: number): void {
  answers.value[blankId] = (e.target as HTMLInputElement).value
  // 提交后若继续编辑，清除已提交态（便于重新作答）
  if (submitted.value) submitted.value = false
}

function inputClass(blankId: number): string {
  const r = results.value[blankId]
  if (r?.is_correct === true) return 'recite__input--correct'
  if (r && !r.is_correct) return 'recite__input--wrong'
  return ''
}

function wrongBlanksOf(ex: RecitationExercise): RecitationBlank[] {
  return ex.pieces.flatMap((p) =>
    p.blank && results.value[p.blank.blank_id]?.is_correct === false ? [p.blank] : [],
  )
}

// 提交答案到后端，按返回的 is_correct / correct_answer 渲染对错
async function submit(): Promise<void> {
  if (submitting.value || sessionId.value === 0) return
  submitting.value = true
  try {
    const { data } = await submitRecitationAnswers(sessionId.value, answers.value)
    const map: Record<number, RecitationResult | null> = {}
    for (const r of data) map[r.blank_id] = r
    for (const b of allBlanks.value) {
      if (!(b.blank_id in map)) map[b.blank_id] = null
    }
    results.value = map
    submitted.value = true
    stopTimer()
  } catch {
    showToast('提交失败，请重试', 'info')
  } finally {
    submitting.value = false
  }
}

function reset(): void {
  answers.value = {}
  results.value = {}
  submitted.value = false
  seconds.value = 0
  hasStarted.value = false
  stopTimer()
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

// ========== TTS 朗读（真实 audio / speechSynthesis 降级）==========
const ttsAssets = ref<TtsAsset[]>([])
const ttsParagraphs = computed(() => article.value?.paragraphs ?? [])

const ttsPlaying = ref(false)
const ttsIdx = ref(0)
const ttsElapsed = ref(0) // 秒
const ttsDuration = ref(0) // 秒
const ttsSpeed = ref(1)

// <audio> 引用（有音频资产时使用）
const audioRef = ref<HTMLAudioElement | null>(null)
const hasAudioAssets = computed(() => ttsAssets.value.length > 0)

const ttsProgress = computed(() =>
  ttsDuration.value > 0 ? Math.min(100, (ttsElapsed.value / ttsDuration.value) * 100) : 0,
)
const ttsCurrentText = computed(() => ttsParagraphs.value[ttsIdx.value]?.original ?? '')

const speedOptions: number[] = [1, 1.5, 2]
const playMode = ref<'paragraph' | 'full'>('paragraph')
const selectedParaIdx = ref(0)

const toastVisible = ref(false)
const toastMessage = ref('')
const toastType = ref<'success' | 'info'>('success')
function showToast(msg: string, type: 'success' | 'info' = 'success'): void {
  toastMessage.value = msg
  toastType.value = type
  toastVisible.value = true
}
const ToastUtil = {
  success: (msg: string) => showToast(msg, 'success'),
  info: (msg: string) => showToast(msg, 'info'),
}

function togglePlayMode(mode: 'paragraph' | 'full'): void {
  if (playMode.value === mode) return
  playMode.value = mode
  ToastUtil.success(`已切换至${mode === 'full' ? '全文' : '段落'}朗读`)
  if (ttsPlaying.value) pauseTts()
  if (mode === 'paragraph') {
    ttsIdx.value = Math.min(selectedParaIdx.value, Math.max(0, ttsParagraphs.value.length - 1))
  } else {
    ttsIdx.value = 0
  }
  ttsElapsed.value = 0
}

function onParaChange(): void {
  if (ttsPlaying.value) pauseTts()
  ttsIdx.value = Math.min(selectedParaIdx.value, Math.max(0, ttsParagraphs.value.length - 1))
  ttsElapsed.value = 0
}

// 当前段对应的音频资产
function currentAsset(): TtsAsset | undefined {
  return ttsAssets.value.find((a) => a.paragraph_index === ttsIdx.value)
}

function ttsToggle(): void {
  if (notFound.value || ttsParagraphs.value.length === 0) return
  ttsPlaying.value ? pauseTts() : playTts()
}

function playTts(): void {
  if (ttsParagraphs.value.length === 0) return
  if (playMode.value === 'paragraph') {
    ttsIdx.value = Math.min(selectedParaIdx.value, ttsParagraphs.value.length - 1)
  }
  ttsPlaying.value = true

  if (hasAudioAssets.value && audioRef.value) {
    // 真实音频播放
    const asset = currentAsset()
    if (asset) {
      audioRef.value.src = asset.audio_url
      audioRef.value.playbackRate = ttsSpeed.value
      audioRef.value.play().catch(() => {
        // 播放失败，降级 speechSynthesis
        speakCurrent()
      })
      reportTtsPlayEvent(asset.asset_id).catch(() => {
        /* 上报失败不影响播放 */
      })
    } else {
      // 当前段无音频，降级
      speakCurrent()
    }
  } else {
    // 无音频资产，降级浏览器语音
    speakCurrent()
  }
}

function pauseTts(): void {
  ttsPlaying.value = false
  if (audioRef.value) audioRef.value.pause()
  if ('speechSynthesis' in window) window.speechSynthesis.cancel()
  stopTtsEstimate()
}

// speechSynthesis 朗读当前段，结束后推进下一段（全文模式）
function speakCurrent(): void {
  if (!('speechSynthesis' in window)) {
    showToast('当前浏览器不支持语音朗读', 'info')
    ttsPlaying.value = false
    return
  }
  window.speechSynthesis.cancel()
  const text = ttsCurrentText.value
  if (!text) {
    ttsPlaying.value = false
    return
  }
  const utter = new SpeechSynthesisUtterance(text)
  utter.lang = 'zh-CN'
  utter.rate = ttsSpeed.value
  utter.onend = () => {
    if (!ttsPlaying.value) return
    if (playMode.value === 'paragraph') {
      // 段落模式：读完选中段即停
      ttsPlaying.value = false
      stopTtsEstimate()
      return
    }
    // 全文模式：推进下一段
    if (ttsIdx.value < ttsParagraphs.value.length - 1) {
      ttsIdx.value += 1
      ttsElapsed.value = 0
      speakCurrent()
    } else {
      ttsPlaying.value = false
      stopTtsEstimate()
    }
  }
  utter.onerror = () => {
    ttsPlaying.value = false
    stopTtsEstimate()
  }
  window.speechSynthesis.speak(utter)
  // 无精确时长，按字数估算（约 0.3 秒/字）
  ttsDuration.value = Math.max(1, Math.ceil(text.length * 0.3))
  startTtsEstimate()
}

let ttsEstimateId: ReturnType<typeof setInterval> | null = null
function startTtsEstimate(): void {
  stopTtsEstimate()
  ttsEstimateId = setInterval(() => {
    if (!ttsPlaying.value) return
    ttsElapsed.value += 1
    if (ttsDuration.value > 0 && ttsElapsed.value >= ttsDuration.value) {
      ttsElapsed.value = ttsDuration.value
    }
  }, 1000)
}
function stopTtsEstimate(): void {
  if (ttsEstimateId !== null) {
    clearInterval(ttsEstimateId)
    ttsEstimateId = null
  }
}

function ttsRestart(): void {
  pauseTts()
  ttsIdx.value =
    playMode.value === 'paragraph'
      ? Math.min(selectedParaIdx.value, Math.max(0, ttsParagraphs.value.length - 1))
      : 0
  ttsElapsed.value = 0
}

function ttsSeek(e: MouseEvent): void {
  const target = e.currentTarget as HTMLElement
  const rect = target.getBoundingClientRect()
  const ratio = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width))
  if (hasAudioAssets.value && audioRef.value && ttsDuration.value > 0) {
    audioRef.value.currentTime = ratio * ttsDuration.value
    ttsElapsed.value = audioRef.value.currentTime
  } else {
    ttsElapsed.value = ratio * Math.max(1, ttsDuration.value)
  }
}

function setSpeed(s: number): void {
  ttsSpeed.value = s
  if (audioRef.value) audioRef.value.playbackRate = s
}

// <audio> 元素事件回调
function onAudioTimeUpdate(): void {
  if (audioRef.value) ttsElapsed.value = audioRef.value.currentTime
}
function onAudioDurationChange(): void {
  if (audioRef.value && !isNaN(audioRef.value.duration)) {
    ttsDuration.value = audioRef.value.duration
  }
}
function onAudioEnded(): void {
  if (playMode.value === 'paragraph') {
    ttsPlaying.value = false
    return
  }
  // 全文模式：推进下一段
  if (ttsIdx.value < ttsParagraphs.value.length - 1) {
    ttsIdx.value += 1
    ttsElapsed.value = 0
    playTts()
  } else {
    ttsPlaying.value = false
  }
}

// ========== 数据加载 ==========
async function loadDetail(): Promise<void> {
  if (articleId.value === 0) return
  loading.value = true
  error.value = false
  try {
    // 并行获取文章详情 + 创建会话 + TTS 资产
    const [{ data: art }, { data: session }, { data: assets }] = await Promise.all([
      getArticleDetail(articleId.value),
      createRecitationSession(articleId.value),
      getTtsAssets(articleId.value),
    ])
    article.value = art
    sessionId.value = session.session_id
    exercises.value = session.exercises
    ttsAssets.value = assets
  } catch (e: unknown) {
    error.value = true
    errorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

// ========== 导航 ==========
function goBack(): void {
  router.replace('/student/articles')
}

// ========== 生命周期 ==========
onMounted(() => {
  loadDetail()
})
onUnmounted(() => {
  stopTimer()
  pauseTts()
  stopTtsEstimate()
})

// KeepAlive 缓存组件：切回时重置，切走时清理
onActivated(() => {
  seconds.value = 0
  hasStarted.value = false
  stopTimer()
})
onDeactivated(() => {
  stopTimer()
  pauseTts()
  stopTtsEstimate()
})
</script>

<template>
  <div class="recite">
    <!-- 音频元素（有 TTS 资产时由 playTts 驱动，无资产则降级 speechSynthesis） -->
    <audio
      ref="audioRef"
      @timeupdate="onAudioTimeUpdate"
      @durationchange="onAudioDurationChange"
      @ended="onAudioEnded"
      hidden
    />

    <!-- 加载中 -->
    <template v-if="loading">
      <header class="recite__header">
        <button class="recite__back" type="button" @click="goBack">←</button>
        <h1 class="recite__title">篇章填空练习</h1>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>
      <section class="recite__panel recite__center">
        <LoadingSpinner />
      </section>
    </template>

    <!-- 加载失败 -->
    <template v-else-if="error">
      <header class="recite__header">
        <button class="recite__back" type="button" @click="goBack">←</button>
        <h1 class="recite__title">篇章填空练习</h1>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>
      <section class="recite__panel recite__center">
        <ErrorTip title="加载失败" :message="errorMsg" @retry="loadDetail" />
      </section>
    </template>

    <!-- 未找到 -->
    <template v-else-if="notFound">
      <header class="recite__header">
        <button class="recite__back" type="button" @click="goBack">←</button>
        <h1 class="recite__title">篇章填空练习</h1>
        <div class="recite__seal" aria-hidden="true">诵</div>
      </header>
      <section class="recite__panel recite__center">
        <EmptyState icon="📭" title="篇目不存在" description="该篇目暂无背诵练习">
          <button class="recite__primary-btn" type="button" @click="goBack">返回篇章列表</button>
        </EmptyState>
      </section>
    </template>

    <template v-else>
      <!-- 顶部 -->
      <header class="recite__header">
        <button class="recite__back" type="button" @click="goBack">←</button>
        <div class="recite__brand">
          <h1 class="recite__title">{{ article!.title }}</h1>
          <p class="recite__sub">{{ article!.dynasty }} · {{ article!.author }} · 篇章填空练习</p>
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

      <!-- TTS 朗读控制栏（真实 audio / speechSynthesis 降级） -->
      <section class="recite__tts">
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
          <span class="recite__tts-para">第 {{ ttsIdx + 1 }} / {{ ttsParagraphs.length }} 段</span>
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
        <div class="recite__tts-mode">
          <button
            class="recite__tts-mode-btn"
            :class="{ 'recite__tts-mode-btn--active': playMode === 'paragraph' }"
            type="button"
            @click="togglePlayMode('paragraph')"
          >段落</button>
          <button
            class="recite__tts-mode-btn"
            :class="{ 'recite__tts-mode-btn--active': playMode === 'full' }"
            type="button"
            @click="togglePlayMode('full')"
          >全文</button>
        </div>
        <select
          v-if="playMode === 'paragraph'"
          v-model="selectedParaIdx"
          class="recite__tts-select"
          @change="onParaChange"
        >
          <option
            v-for="(_p, i) in ttsParagraphs"
            :key="i"
            :value="i"
          >第{{ i + 1 }}段</option>
        </select>
      </section>

      <!-- 当前朗读段落（播放中或已开始时显示） -->
      <section v-if="ttsPlaying || ttsElapsed > 0" class="recite__tts-current">
        <span class="recite__tts-current-label">朗读中 · 第 {{ ttsIdx + 1 }} 段</span>
        <p class="recite__tts-current-text">{{ ttsCurrentText }}</p>
      </section>

      <!-- 挖空练习 -->
      <section class="recite__panel">
        <div class="recite__panel-head">
          <h2 class="recite__section-title">名句填空</h2>
          <span class="recite__panel-tip">共 {{ totalBlanks }} 空 · 提交后判分</span>
        </div>

        <ol class="recite__exercises">
          <li v-for="ex in exercises" :key="ex.exercise_id" class="recite__exercise">
            <span class="recite__exercise-no">第 {{ ex.exercise_id }} 句</span>
            <p class="recite__sentence">
              <template v-for="(piece, pi) in ex.pieces" :key="pi">
                <span v-if="piece.text" class="recite__text">{{ piece.text }}</span>
                <input
                  v-else-if="piece.blank"
                  :value="answers[piece.blank.blank_id] ?? ''"
                  class="recite__input"
                  :class="inputClass(piece.blank.blank_id)"
                  :style="{ width: (piece.blank.answer.length + 1) + 'em' }"
                  :placeholder="piece.blank.hint"
                  :title="piece.blank.hint"
                  type="text"
                  @input="onInput($event, piece.blank.blank_id)"
                  @focus="onFocus"
                />
              </template>
            </p>
            <!-- 提交后对答错的空给出正确答案 -->
            <ul v-if="submitted && wrongBlanksOf(ex).length" class="recite__correction">
              <li v-for="wb in wrongBlanksOf(ex)" :key="wb.blank_id" class="recite__correction-item">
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
            :disabled="filledCount === 0 || submitting"
            @click="submit"
          >{{ submitting ? '提交中…' : '提交判分' }}</button>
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
  </div>
  <Toast
    v-model:visible="toastVisible"
    :message="toastMessage"
    :type="toastType"
  />
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线（与 ArticlesView/WordsView 一致） */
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
  margin-top: var(--spacing-xs);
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

/* ---------- TTS 控制栏 ---------- */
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

/* ---------- 段落/全文切换 ---------- */
.recite__tts-mode {
  display: flex;
  gap: 2px;
  background: var(--guo-cyan-light);
  border-radius: var(--radius-full);
  padding: 2px;
  flex-shrink: 0;
}

.recite__tts-mode-btn {
  height: 26px;
  padding: 0 12px;
  border-radius: var(--radius-full);
  font-size: 12px;
  font-family: var(--guo-brush);
  color: var(--guo-ink-light);
  background: var(--guo-beige-light);
  transition: background 0.2s, color 0.2s;
}

.recite__tts-mode-btn--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

.recite__tts-select {
  flex-shrink: 0;
  height: 26px;
  padding: 0 28px 0 10px;
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-full);
  background: var(--guo-beige-light);
  color: var(--guo-ink);
  font-family: var(--guo-brush);
  font-size: 12px;
  cursor: pointer;
  outline: none;
  appearance: none;
  -webkit-appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='10' height='6' viewBox='0 0 10 6'%3E%3Cpath d='M1 1l4 4 4-4' stroke='%234f8f80' stroke-width='1.5' fill='none' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 8px center;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.recite__tts-select:hover {
  border-color: var(--guo-cyan-dark);
}

.recite__tts-select:focus {
  border-color: var(--guo-cyan-dark);
  box-shadow: 0 0 0 2px var(--guo-cyan-light);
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