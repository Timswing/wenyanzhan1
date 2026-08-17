<script setup lang="ts">
// A-23 薄弱分析（数据来自后端班级聚合接口，支持篇目/单元/时间筛选）
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getClasses } from '@/api/class'
import {
  getClassAnalysis,
  type WeakAnalysis,
  type WeakWord,
  type ErrorSentence,
  type HighFreqWrong,
} from '@/api/analysis'

const route = useRoute()
const router = useRouter()

const classId = computed<number>(() => {
  const raw = route.params.id
  const n = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(n) && n > 0 ? n : 0
})

const loading = ref(true)
const className = ref('全部班级')

const weakWords = ref<WeakWord[]>([])
const errorSentences = ref<ErrorSentence[]>([])
const highFreq = ref<HighFreqWrong[]>([])

function goBack(): void {
  router.push(classId.value ? `/teacher/dashboard/${classId.value}` : '/teacher/classes')
}

// ========== 数据加载 ==========
async function loadData(): Promise<void> {
  loading.value = true
  try {
    if (classId.value > 0) {
      const anaRes = await getClassAnalysis(classId.value)
      const ana: WeakAnalysis | undefined = anaRes?.data
      weakWords.value = ana?.weak_words ?? []
      errorSentences.value = ana?.error_sentences ?? []
      highFreq.value = ana?.high_freq_wrong ?? []
    }
  } catch {
    weakWords.value = []
    errorSentences.value = []
    highFreq.value = []
  } finally {
    loading.value = false
  }
}

async function loadClassName(): Promise<void> {
  try {
    const clsRes = await getClasses()
    className.value = clsRes?.data?.find((c) => c.id === classId.value)?.name ?? '全部班级'
  } catch {
    className.value = '全部班级'
  }
}

onMounted(() => {
  loadClassName()
  loadData()
})

// ========== 筛选器 ==========
type TimeKey = 'all' | '7d' | '30d'

const filterUnit = ref<number>(0) // 0 = 全部
const filterArticle = ref<number>(0) // 0 = 全部
const filterTime = ref<TimeKey>('all')

const timeOptions: { value: TimeKey; label: string }[] = [
  { value: 'all', label: '全部时间' },
  { value: '7d', label: '近 7 天' },
  { value: '30d', label: '近 30 天' },
]

// 以当前时间为时间筛选基准
const TODAY_MS = Date.now()

function withinDays(dateStr: string, days: number): boolean {
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return false
  const diff = (TODAY_MS - d.getTime()) / 86_400_000
  return diff >= 0 && diff <= days
}

function matchTime(dateStr: string): boolean {
  if (filterTime.value === 'all') return true
  return withinDays(dateStr, filterTime.value === '7d' ? 7 : 30)
}

const hasAnyFilter = computed(
  () => filterUnit.value !== 0 || filterArticle.value !== 0 || filterTime.value !== 'all',
)

function resetFilters(): void {
  filterUnit.value = 0
  filterArticle.value = 0
  filterTime.value = 'all'
}

// ========== 筛选后列表 ==========
// 单元/篇目下拉选项从聚合数据内聚：单元源自薄弱词+高频错题，篇目源自易错句
const unitOptions = computed(() => {
  const map = new Map<number, string>()
  for (const w of weakWords.value) {
    if (w.unit_id) map.set(w.unit_id, w.unit_name || `单元 ${w.unit_id}`)
  }
  for (const q of highFreq.value) {
    if (q.unit_id) map.set(q.unit_id, q.unit_name || `单元 ${q.unit_id}`)
  }
  return [...map.entries()].map(([id, name]) => ({ id, name }))
})

const articleOptions = computed(() => {
  const map = new Map<number, string>()
  for (const s of errorSentences.value) {
    if (s.article_id) map.set(s.article_id, s.source || `篇目 ${s.article_id}`)
  }
  return [...map.entries()].map(([id, source]) => ({ id, source }))
})

const filteredWeakWords = computed<WeakWord[]>(() =>
  weakWords.value
    .filter((w) => filterUnit.value === 0 || w.unit_id === filterUnit.value)
    .filter((w) => matchTime(w.last_wrong_at)),
)

const filteredErrorSentences = computed(() =>
  errorSentences.value
    .filter((s) => filterArticle.value === 0 || s.article_id === filterArticle.value)
    .filter((s) => matchTime(s.last_wrong_at)),
)

const filteredHighFreq = computed<HighFreqWrong[]>(() =>
  highFreq.value
    .filter((q) => filterUnit.value === 0 || q.unit_id === filterUnit.value)
    .filter((q) => matchTime(q.last_wrong_at)),
)

// ========== 趋势 ==========
const trendText: Record<WeakWord['trend'], string> = {
  up: '↑ 上升',
  down: '↓ 下降',
  flat: '→ 持平',
}

const trendClass: Record<WeakWord['trend'], string> = {
  up: 'ana__trend--up',
  down: 'ana__trend--down',
  flat: 'ana__trend--flat',
}
</script>

<template>
  <div class="ana">
    <!-- 顶部 -->
    <header class="ana__header">
      <div class="ana__brand">
        <button class="ana__back" type="button" @click="goBack">← 返回</button>
        <div class="ana__brand-text">
          <h1 class="ana__title">薄弱分析</h1>
          <p class="ana__sub">{{ className }} · 数据来自班级实时聚合{{ loading ? '，加载中…' : '' }}</p>
        </div>
        <div class="ana__seal" aria-hidden="true">析</div>
      </div>
    </header>

    <!-- 筛选器 -->
    <section class="ana__filter">
      <div class="ana__filter-group">
        <label class="ana__filter-field">
          <span class="ana__filter-label">篇目</span>
          <select v-model="filterArticle" class="ana__select">
            <option :value="0">全部篇目</option>
            <option v-for="a in articleOptions" :key="a.id" :value="a.id">{{ a.source }}</option>
          </select>
        </label>
        <label class="ana__filter-field">
          <span class="ana__filter-label">单元</span>
          <select v-model="filterUnit" class="ana__select">
            <option :value="0">全部单元</option>
            <option v-for="u in unitOptions" :key="u.id" :value="u.id">{{ u.name }}</option>
          </select>
        </label>
        <label class="ana__filter-field">
          <span class="ana__filter-label">时间</span>
          <select v-model="filterTime" class="ana__select">
            <option v-for="t in timeOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
          </select>
        </label>
      </div>
      <button v-if="hasAnyFilter" class="ana__reset" type="button" @click="resetFilters">
        重置筛选
      </button>
    </section>

    <!-- 薄弱词排行 -->
    <section class="ana__panel">
      <div class="ana__panel-head">
        <h2 class="ana__panel-title">薄弱词排行</h2>
        <span class="ana__panel-tip">共 {{ filteredWeakWords.length }} 词</span>
      </div>
      <ul v-if="filteredWeakWords.length" class="ana__list">
        <li v-for="w in filteredWeakWords" :key="w.rank" class="ana__row">
          <span class="ana__rank" :class="{ 'ana__rank--top': w.rank <= 3 }">{{ w.rank }}</span>
          <div class="ana__row-main">
            <div class="ana__row-head">
              <span class="ana__word">{{ w.word }}</span>
              <span class="ana__unit">{{ w.unit_name }}</span>
            </div>
            <div class="ana__bar">
              <div class="ana__bar-fill" :style="{ width: `${w.error_rate}%` }" />
            </div>
          </div>
          <div class="ana__row-stat">
            <span class="ana__rate">{{ w.error_rate }}%</span>
            <span class="ana__count">错 {{ w.error_count }} 次</span>
            <span class="ana__trend" :class="trendClass[w.trend]">{{ trendText[w.trend] }}</span>
          </div>
        </li>
      </ul>
      <p v-else class="ana__empty">当前筛选条件下暂无薄弱词数据</p>
    </section>

    <!-- 易错句排行 -->
    <section class="ana__panel">
      <div class="ana__panel-head">
        <h2 class="ana__panel-title">易错句排行</h2>
        <span class="ana__panel-tip">共 {{ filteredErrorSentences.length }} 句</span>
      </div>
      <ul v-if="filteredErrorSentences.length" class="ana__list">
        <li v-for="s in filteredErrorSentences" :key="s.rank" class="ana__row">
          <span class="ana__rank" :class="{ 'ana__rank--top': s.rank <= 3 }">{{ s.rank }}</span>
          <div class="ana__row-main">
            <div class="ana__row-head">
              <span class="ana__word">{{ s.sentence }}</span>
              <span class="ana__unit">{{ s.source }}</span>
            </div>
            <div class="ana__bar">
              <div class="ana__bar-fill ana__bar-fill--warn" :style="{ width: `${s.error_rate}%` }" />
            </div>
          </div>
          <div class="ana__row-stat">
            <span class="ana__rate">{{ s.error_rate }}%</span>
            <span class="ana__count">错 {{ s.error_count }} 次</span>
          </div>
        </li>
      </ul>
      <p v-else class="ana__empty">当前筛选条件下暂无易错句数据</p>
    </section>

    <!-- 高频错题排行 -->
    <section class="ana__panel">
      <div class="ana__panel-head">
        <h2 class="ana__panel-title">高频错题排行</h2>
        <span class="ana__panel-tip">共 {{ filteredHighFreq.length }} 题</span>
      </div>
      <ul v-if="filteredHighFreq.length" class="ana__list">
        <li v-for="q in filteredHighFreq" :key="q.rank" class="ana__row ana__row--multi">
          <span class="ana__rank" :class="{ 'ana__rank--top': q.rank <= 3 }">{{ q.rank }}</span>
          <div class="ana__row-main">
            <p class="ana__stem">{{ q.stem }}</p>
            <p class="ana__row-sub">
              <span class="ana__unit">{{ q.unit_name }}</span>
              <span class="ana__count">错 {{ q.wrong_count }} 次 · 错误率 {{ q.wrong_rate }}%</span>
              <span class="ana__unit">最近：{{ q.last_wrong_at }}</span>
            </p>
          </div>
        </li>
      </ul>
      <p v-else class="ana__empty">当前筛选条件下暂无高频错题数据</p>
    </section>
  </div>
</template>

<style scoped>
.ana {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg-secondary);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* 顶部 */
.ana__header {
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-sm);
}

.ana__brand {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.ana__back {
  flex-shrink: 0;
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 13px;
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: color 0.2s, border-color 0.2s;
}

.ana__back:hover {
  color: var(--color-danger);
  border-color: var(--color-danger);
}

.ana__brand-text {
  flex: 1;
  min-width: 0;
}

.ana__title {
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
}

.ana__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

.ana__seal {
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

/* 筛选器 */
.ana__filter {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--spacing-md);
  flex-wrap: wrap;
  padding: var(--spacing-md) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.ana__filter-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-md);
}

.ana__filter-field {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.ana__filter-label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.ana__select {
  height: 38px;
  min-width: 150px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg);
  transition: border-color 0.2s;
}

.ana__select:focus {
  outline: none;
  border-color: var(--color-danger);
}

.ana__reset {
  height: 38px;
  padding: 0 var(--spacing-md);
  font-size: 13px;
  color: var(--color-danger);
  border: 1px solid var(--color-danger);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: background 0.2s, color 0.2s;
}

.ana__reset:hover {
  background: var(--color-danger);
  color: var(--color-text-inverse);
}

/* 面板 */
.ana__panel {
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.ana__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
  gap: var(--spacing-sm);
}

.ana__panel-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
}

.ana__panel-title::before {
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

.ana__panel-tip {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

/* 列表 */
.ana__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin: 0;
  padding: 0;
  list-style: none;
}

.ana__row {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
}

.ana__row--multi {
  align-items: flex-start;
}

.ana__rank {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-text-secondary);
  background: var(--color-bg-tertiary);
  border-radius: var(--radius-full);
}

.ana__rank--top {
  color: var(--color-text-inverse);
  background: var(--color-danger);
}

.ana__row-main {
  flex: 1;
  min-width: 0;
}

.ana__row-head {
  display: flex;
  align-items: baseline;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-xs);
}

.ana__word {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
}

.ana__unit {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.ana__stem {
  font-size: 14px;
  color: var(--color-text);
  line-height: 1.5;
}

.ana__row-sub {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

.ana__bar {
  height: 6px;
  background: var(--color-bg-tertiary);
  border-radius: var(--radius-full);
  overflow: hidden;
}

.ana__bar-fill {
  height: 100%;
  background: var(--color-danger);
  border-radius: var(--radius-full);
  transition: width 0.4s ease;
}

.ana__bar-fill--warn {
  background: var(--color-warning);
}

.ana__row-stat {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}

.ana__rate {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-danger);
}

.ana__count {
  font-size: 11px;
  color: var(--color-text-secondary);
}

.ana__trend {
  font-size: 11px;
}

.ana__trend--up {
  color: var(--color-danger);
}

.ana__trend--down {
  color: var(--color-success);
}

.ana__trend--flat {
  color: var(--color-text-placeholder);
}

.ana__empty {
  padding: var(--spacing-xl);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
}

@media (max-width: 480px) {
  .ana__row {
    flex-wrap: wrap;
  }
  .ana__row-stat {
    flex-direction: row;
    align-items: center;
    width: 100%;
    justify-content: flex-end;
    gap: var(--spacing-sm);
  }
  .ana__select {
    min-width: 0;
    width: 100%;
  }
  .ana__filter-field {
    width: 100%;
  }
}
</style>
