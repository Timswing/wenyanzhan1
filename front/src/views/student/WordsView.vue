<script setup lang="ts">
// A-09 词汇学习（对接 @/api/vocabulary getUnits + searchWords + markWordLearned + Mock 拦截）
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getUnits, searchWords, markWordLearned } from '@/api/vocabulary'
import type { Unit, Word } from '@/types/vocabulary'
import Toast from '@/components/Toast.vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()

// ========== 单元 ==========
const units = ref<Unit[]>([])
const unitsLoading = ref(true)
const selectedUnitId = ref<number | null>(null)

/**
 * 兼容后端单元状态：
 *   新版后端返回字符串 'draft' | 'published' | 'archived'；
 *   旧版可能返回 Integer（1 已发布 / 0 草稿 / 2 下线）；
 *   也可能缺省。
 */
function normalizeUnitStatus(s: unknown): 'draft' | 'published' | 'archived' {
  if (typeof s === 'string') {
    const v = s.toLowerCase()
    if (v === 'published' || v === 'draft' || v === 'archived') return v
  } else if (typeof s === 'number') {
    if (s === 1) return 'published'
    if (s === 2) return 'archived'
  }
  return 'draft'
}

async function loadUnits(): Promise<void> {
  try {
    const res = await getUnits()
    if (res.data) {
      // 先把 status 规范化（避免 number/string 混用导致找不到 published）
      const normalized = res.data.map((u) => ({
        ...u,
        status: normalizeUnitStatus((u as unknown as { status_raw?: unknown }).status_raw ?? (u as Unit).status),
      })) as Unit[]
      units.value = normalized
      const firstPublished = normalized.find((u) => u.status === 'published')
      if (firstPublished) {
        selectedUnitId.value = firstPublished.id
      } else if (normalized.length) {
        // 兜底：一个已发布的单元都没有，也默认选第一个，保证有词可看
        selectedUnitId.value = normalized[0].id
      }
    }
  } catch {
    // 静默失败
  } finally {
    unitsLoading.value = false
  }
}

// ========== 词条 ==========
const words = ref<Word[]>([])
const wordsLoading = ref(false)
const searchKeyword = ref('')
const learnedSet = ref<Set<number>>(new Set())

/**
 * 把后端返回的原始 words 记录规整成乙端期望的 Word 结构：
 *   - part_of_speech 兼容驼峰/下划线字段名
 *   - meanings 兼容 translation / example_translation，meaningTag / tags 字符串 or 数组
 *   - scene_image / status 缺省补默认
 */
function mapWord(raw: Record<string, unknown>): Word {
  const part_of_speech =
    (raw.part_of_speech as string | undefined) ??
    (raw.partOfSpeech as string | undefined) ??
    '实'
  const unit_id = Number(
    (raw.unit_id as number | string | undefined) ?? (raw.unitId as number | string | undefined) ?? 0,
  )
  const meaningsRaw = (raw.meanings as Array<Record<string, unknown>> | undefined) ?? []
  const meanings: Word['meanings'] = meaningsRaw.map((m, i) => {
    const tagsRaw = (m.tags as unknown) ?? m.meaning_tag ?? ''
    let tags: string[]
    if (Array.isArray(tagsRaw)) tags = tagsRaw.map(String)
    else if (typeof tagsRaw === 'string' && tagsRaw) tags = tagsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    else tags = []
    return {
      id: Number((m.id as number | undefined) ?? i + 1),
      meaning: String((m.meaning as string | undefined) ?? ''),
      example: String((m.example as string | undefined) ?? ''),
      example_translation:
        (m.example_translation as string | undefined) ??
        (m.translation as string | undefined) ??
        '',
      tags,
    }
  })
  return {
    id: Number(raw.id ?? 0),
    word: String(raw.word ?? ''),
    part_of_speech,
    meanings,
    unit_id,
    scene_image: (raw.scene_image as string | undefined) ?? '',
    status: ((raw.status as Word['status'] | undefined) ?? 'published') as Word['status'],
  }
}

async function loadWords(): Promise<void> {
  // 若没有单元选中，也直接查全部（不传 unit_id，后端会返回所有已发布词）
  wordsLoading.value = true
  try {
    const res = await searchWords({
      unit_id: selectedUnitId.value ?? undefined,
      keyword: searchKeyword.value.trim() || undefined,
      page: 1,
      page_size: 50,
    })
    const items = (res.data?.items as Array<Record<string, unknown>> | undefined) ?? []
    words.value = items.map(mapWord)
  } catch {
    words.value = []
  } finally {
    wordsLoading.value = false
  }
}

function onSelectUnit(id: number): void {
  if (selectedUnitId.value === id) return
  selectedUnitId.value = id
  searchKeyword.value = ''
  loadWords()
}

let searchTimer: ReturnType<typeof setTimeout> | null = null
function onSearchInput(): void {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => loadWords(), 300)
}

// ========== 词条详情（底部抽屉） ==========
const detailWord = ref<Word | null>(null)
const markingLearned = ref(false)

function openDetail(w: Word): void {
  detailWord.value = w
}

function closeDetail(): void {
  detailWord.value = null
}

async function onMarkLearned(): Promise<void> {
  if (!detailWord.value) return
  markingLearned.value = true
  try {
    // TODO: 晚上接入真实 API，使用 markWordLearned(id)
    await markWordLearned(detailWord.value.id)
    learnedSet.value.add(detailWord.value.id)
    showToast('success', `已标记「${detailWord.value.word}」为已学`)
  } catch {
    showToast('error', '标记失败，请稍后重试')
  } finally {
    markingLearned.value = false
  }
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
function onBack(): void {
  router.push('/student/dashboard')
}

function onStartQuiz(): void {
  if (selectedUnitId.value !== null) {
    router.push(`/student/quiz/${selectedUnitId.value}`)
  }
}

// ========== 计算属性 ==========
const selectedUnit = computed(
  () => units.value.find((u) => u.id === selectedUnitId.value) ?? null,
)

const cnNumbers = ['一', '二', '三', '四', '五', '六', '七', '八', '九', '十']

onMounted(() => {
  loadUnits().finally(() => {
    // 无论单元是否选中，都尝试加载一次词条
    // - 若选了单元：按单元过滤
    // - 若没单元：拉取全部已发布词，保证页面不空
    loadWords()
  })
})
</script>

<template>
  <div class="words-page">
    <!-- 顶部 -->
    <header class="words-page__header">
      <button class="words-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <h1 class="words-page__title">词汇学习</h1>
      <div class="words-page__seal" aria-hidden="true">字</div>
    </header>

    <!-- 单元选择 -->
    <section class="words-page__panel">
      <div v-if="unitsLoading" class="words-page__center">
        <LoadingSpinner :size="24" tip="加载单元..." />
      </div>
      <div v-else-if="units.length" class="words-page__units-scroll">
        <button
          v-for="u in units"
          :key="u.id"
          class="words-page__unit-chip"
          :class="{
            'words-page__unit-chip--active': u.id === selectedUnitId,
            'words-page__unit-chip--draft': u.status !== 'published',
          }"
          type="button"
          :disabled="u.status !== 'published'"
          @click="onSelectUnit(u.id)"
        >
          {{ u.name }}
          <span v-if="u.status !== 'published'" class="words-page__unit-tag">未开放</span>
        </button>
      </div>
    </section>

    <!-- 搜索 -->
    <section v-if="selectedUnit" class="words-page__panel words-page__search-panel">
      <div class="words-page__search-box">
        <span class="words-page__search-icon" aria-hidden="true">🔍</span>
        <input
          v-model="searchKeyword"
          class="words-page__search-input"
          type="text"
          placeholder="搜索本单元词条..."
          @input="onSearchInput"
        />
      </div>
    </section>

    <!-- 词条列表 -->
    <section class="words-page__panel">
      <div v-if="selectedUnit && !wordsLoading && words.length" class="words-page__list-head">
        <span class="words-page__list-title">{{ selectedUnit.name }}</span>
        <span class="words-page__list-count">共 {{ words.length }} 词</span>
      </div>

      <div v-if="wordsLoading" class="words-page__center">
        <LoadingSpinner :size="28" tip="加载词条..." />
      </div>
      <EmptyState
        v-else-if="!words.length"
        icon="📜"
        title="暂无词条"
        :description="searchKeyword ? '未找到匹配的词条' : '该单元暂无词条'"
      />
      <ul v-else class="words-page__words">
        <li
          v-for="w in words"
          :key="w.id"
          class="words-page__word-card"
          :class="{ 'words-page__word-card--learned': learnedSet.has(w.id) }"
          @click="openDetail(w)"
        >
          <div class="words-page__word-char">{{ w.word }}</div>
          <div class="words-page__word-info">
            <div class="words-page__word-head">
              <span class="words-page__word-pos">{{ w.part_of_speech }}</span>
              <span v-if="learnedSet.has(w.id)" class="words-page__learned-badge">已学</span>
            </div>
            <p class="words-page__word-meaning">
              {{ (w.meanings || []).map((m) => m.meaning).join('；') }}
            </p>
          </div>
          <span class="words-page__word-arrow" aria-hidden="true">›</span>
        </li>
      </ul>

      <!-- 单元闯关入口 -->
      <button
        v-if="selectedUnit && !wordsLoading && words.length"
        class="words-page__quiz-btn"
        type="button"
        @click="onStartQuiz"
      >
        前往本单元闯关 →
      </button>
    </section>

    <!-- 词条详情（底部抽屉） -->
    <Transition name="drawer">
      <div v-if="detailWord" class="words-page__mask" @click.self="closeDetail">
        <div class="words-page__drawer" role="dialog" aria-modal="true">
          <div class="words-page__drawer-handle" aria-hidden="true" />
          <div class="words-page__drawer-char">
            <span class="words-page__drawer-word">{{ detailWord.word }}</span>
            <span class="words-page__drawer-pos">{{ detailWord.part_of_speech }}</span>
          </div>

          <div class="words-page__drawer-meanings">
            <div
              v-for="(m, i) in detailWord.meanings"
              :key="m.id"
              class="words-page__meaning"
            >
              <div class="words-page__meaning-head">
                <span class="words-page__meaning-no">义项{{ cnNumbers[i] || i + 1 }}</span>
                <span
                  v-for="t in m.tags"
                  :key="t"
                  class="words-page__meaning-tag"
                >{{ t }}</span>
              </div>
              <p class="words-page__meaning-text">{{ m.meaning }}</p>
              <div class="words-page__example">
                <p class="words-page__example-line">例：{{ m.example }}</p>
                <p class="words-page__example-trans">{{ m.example_translation }}</p>
              </div>
            </div>
          </div>

          <div class="words-page__drawer-actions">
            <button
              class="words-page__mark-btn"
              type="button"
              :disabled="markingLearned || learnedSet.has(detailWord.id)"
              @click="onMarkLearned"
            >
              {{ learnedSet.has(detailWord.id) ? '✓ 已学习' : markingLearned ? '标记中...' : '标记已学' }}
            </button>
            <button class="words-page__close-btn" type="button" @click="closeDetail">关闭</button>
          </div>
        </div>
      </div>
    </Transition>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线（不修改全局 variables.css） */
.words-page {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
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
.words-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.words-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.words-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.words-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.words-page__seal {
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

/* ---------- 通用面板 ---------- */
.words-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.words-page__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

/* ---------- 单元选择 ---------- */
.words-page__units-scroll {
  display: flex;
  gap: var(--spacing-sm);
  overflow-x: auto;
  padding: var(--spacing-xs) 0;
  -webkit-overflow-scrolling: touch;
}

.words-page__units-scroll::-webkit-scrollbar {
  height: 3px;
}

.words-page__unit-chip {
  flex-shrink: 0;
  padding: var(--spacing-sm) var(--spacing-md);
  font-family: var(--guo-brush);
  font-size: 14px;
  color: var(--guo-ink-light);
  background: transparent;
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-full);
  white-space: nowrap;
  transition: all 0.2s;
  display: inline-flex;
  align-items: center;
  gap: var(--spacing-xs);
}

.words-page__unit-chip:hover:not(:disabled):not(.words-page__unit-chip--active) {
  background: var(--guo-cyan-light);
}

.words-page__unit-chip--active {
  background: var(--guo-cyan);
  color: #fff;
  border-color: var(--guo-cyan);
}

.words-page__unit-chip--draft {
  opacity: 0.5;
  cursor: not-allowed;
  border-style: dashed;
}

.words-page__unit-tag {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: var(--radius-sm);
  background: rgba(0, 0, 0, 0.08);
}

/* ---------- 搜索 ---------- */
.words-page__search-box {
  display: flex;
  align-items: center;
  position: relative;
}

.words-page__search-icon {
  position: absolute;
  left: var(--spacing-md);
  font-size: 14px;
  opacity: 0.6;
}

.words-page__search-input {
  width: 100%;
  height: 42px;
  padding: 0 var(--spacing-md) 0 38px;
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-full);
  font-size: 14px;
  color: var(--guo-ink);
  background: var(--guo-beige);
  transition: border-color 0.2s;
}

.words-page__search-input::placeholder {
  color: var(--guo-ink-light);
  opacity: 0.6;
}

.words-page__search-input:focus {
  outline: none;
  border-color: var(--guo-cyan-dark);
}

/* ---------- 词条列表 ---------- */
.words-page__list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
  padding-bottom: var(--spacing-sm);
  border-bottom: 1px dashed rgba(107, 168, 154, 0.4);
}

.words-page__list-title {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  color: var(--guo-ink);
  letter-spacing: 2px;
}

.words-page__list-count {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.words-page__words {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.words-page__word-card {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.2);
  transition: border-color 0.2s, box-shadow 0.2s, background 0.2s;
  cursor: pointer;
}

.words-page__word-card:hover {
  border-color: var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.words-page__word-card--learned {
  background: var(--guo-cyan-light);
  border-color: rgba(107, 168, 154, 0.4);
}

.words-page__word-char {
  flex-shrink: 0;
  width: clamp(48px, 14vw, 56px);
  height: clamp(48px, 14vw, 56px);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--guo-beige-light);
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-md);
  font-family: var(--guo-brush);
  font-size: clamp(28px, 8vw, 34px);
  font-weight: 700;
  color: var(--guo-ink);
}

.words-page__word-info {
  flex: 1;
  min-width: 0;
}

.words-page__word-head {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-xs);
}

.words-page__word-pos {
  font-size: 12px;
  color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
  padding: 1px 8px;
  border-radius: var(--radius-sm);
}

.words-page__learned-badge {
  font-size: 11px;
  color: var(--guo-cyan-dark);
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-sm);
  padding: 0 6px;
}

.words-page__word-meaning {
  font-size: 13px;
  color: var(--guo-ink-light);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.words-page__word-arrow {
  flex-shrink: 0;
  font-size: 20px;
  color: var(--guo-cyan);
  opacity: 0.6;
}

/* ---------- 闯关入口 ---------- */
.words-page__quiz-btn {
  margin-top: var(--spacing-lg);
  width: 100%;
  height: 44px;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px dashed var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
  transition: background 0.2s, color 0.2s;
}

.words-page__quiz-btn:hover {
  background: var(--guo-cyan-light);
}

/* ---------- 词条详情抽屉 ---------- */
.words-page__mask {
  position: fixed;
  inset: 0;
  background: rgba(58, 54, 49, 0.5);
  z-index: 1000;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.words-page__drawer {
  width: 100%;
  max-width: 520px;
  max-height: 85vh;
  overflow-y: auto;
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl) var(--radius-xl) 0 0;
  padding: var(--spacing-md) clamp(var(--spacing-lg), 5vw, var(--spacing-xl)) var(--spacing-xl);
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.15);
}

.words-page__drawer-handle {
  width: 40px;
  height: 4px;
  background: var(--guo-cyan);
  border-radius: var(--radius-full);
  margin: 0 auto var(--spacing-lg);
}

.words-page__drawer-char {
  text-align: center;
  margin-bottom: var(--spacing-lg);
  padding-bottom: var(--spacing-md);
  border-bottom: 1px solid rgba(107, 168, 154, 0.3);
}

.words-page__drawer-word {
  display: block;
  font-family: var(--guo-brush);
  font-size: clamp(56px, 16vw, 72px);
  font-weight: 700;
  color: var(--guo-ink);
  line-height: 1.2;
}

.words-page__drawer-pos {
  display: inline-block;
  margin-top: var(--spacing-sm);
  padding: 2px var(--spacing-md);
  font-size: 13px;
  color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
  border-radius: var(--radius-full);
}

.words-page__drawer-meanings {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
}

.words-page__meaning-head {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-xs);
}

.words-page__meaning-no {
  font-family: var(--guo-brush);
  font-size: 15px;
  color: var(--guo-cyan-dark);
  font-weight: 600;
  letter-spacing: 1px;
}

.words-page__meaning-tag {
  font-size: 11px;
  padding: 1px 8px;
  border-radius: var(--radius-sm);
  background: var(--guo-seal);
  color: #fff;
}

.words-page__meaning-text {
  font-size: 16px;
  color: var(--guo-ink);
  line-height: 1.6;
  margin-bottom: var(--spacing-sm);
}

.words-page__example {
  padding: var(--spacing-sm) var(--spacing-md);
  background: var(--guo-beige);
  border-left: 3px solid var(--guo-cyan);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
}

.words-page__example-line {
  font-family: var(--guo-brush);
  font-size: 15px;
  color: var(--guo-ink);
  line-height: 1.6;
}

.words-page__example-trans {
  margin-top: var(--spacing-xs);
  font-size: 13px;
  color: var(--guo-ink-light);
}

.words-page__drawer-actions {
  display: flex;
  gap: var(--spacing-md);
  margin-top: var(--spacing-lg);
}

.words-page__mark-btn {
  flex: 1;
  height: 46px;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: background 0.2s, opacity 0.2s;
}

.words-page__mark-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.words-page__mark-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.words-page__close-btn {
  width: 100px;
  height: 46px;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-size: 15px;
  transition: background 0.2s;
}

.words-page__close-btn:hover {
  background: var(--guo-cyan-light);
}

/* ---------- 抽屉过渡 ---------- */
.drawer-enter-active,
.drawer-leave-active {
  transition: opacity 0.25s;
}

.drawer-enter-active .words-page__drawer,
.drawer-leave-active .words-page__drawer {
  transition: transform 0.25s ease;
}

.drawer-enter-from,
.drawer-leave-to {
  opacity: 0;
}

.drawer-enter-from .words-page__drawer,
.drawer-leave-to .words-page__drawer {
  transform: translateY(100%);
}

@media (min-width: 430px) {
  .words-page__title {
    letter-spacing: 6px;
  }
}
</style>
