<script setup lang="ts">
// A-11 篇章阅读（对接 GET /articles、GET /articles/{id}/view）
// 通过查询参数 ?articleId=X 展示不同篇目；无参时显示篇目列表
import { ref, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getArticleList, getArticleDetail } from '@/api/recitation'
import type { Article, ArticleDetail } from '@/types/recitation'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'

const router = useRouter()
const route = useRoute()

type ReadMode = 'original' | 'translation' | 'bilingual'
type FontSize = 'sm' | 'md' | 'lg'

// ========== 路由参数 ==========
const articleId = computed(() => {
  const raw = route.query.articleId
  return raw ? Number(raw) : null
})
const isReading = computed(() => articleId.value !== null)

// ========== 列表状态 ==========
const articles = ref<Article[]>([])
const listLoading = ref(true)

async function loadList(): Promise<void> {
  listLoading.value = true
  try {
    const res = await getArticleList({ page: 1, page_size: 50 })
    articles.value = res.data?.items ?? []
  } catch {
    articles.value = []
  } finally {
    listLoading.value = false
  }
}

// ========== 详情状态 ==========
const article = ref<ArticleDetail | null>(null)
const detailLoading = ref(false)
const detailError = ref(false)

async function loadDetail(id: number): Promise<void> {
  detailLoading.value = true
  detailError.value = false
  article.value = null
  try {
    const res = await getArticleDetail(id)
    if (res.data) {
      article.value = res.data
      window.scrollTo(0, 0)
    } else {
      detailError.value = true
    }
  } catch {
    detailError.value = true
  } finally {
    detailLoading.value = false
  }
}

// ========== 段落 ==========
// 后端 ArticleDetail 返回 sections[]，每段含 sentences[]；此处组装为段落
interface Paragraph {
  id: number
  title: string
  original: string
  translation: string
}

const paragraphs = computed<Paragraph[]>(() => {
  if (!article.value) return []
  return article.value.sections.map((s) => ({
    id: s.id ?? s.sectionId ?? 0,
    title: s.title ?? s.sectionTitle ?? '',
    original: s.sentences.map((x) => x.text).join(''),
    translation: s.sentences
      .map((x) => x.translation ?? '')
      .filter(Boolean)
      .join(''),
  }))
})

// ========== UI 状态 ==========
const mode = ref<ReadMode>('original')
const fontSize = ref<FontSize>('md')

const modeTabs: { key: ReadMode; label: string }[] = [
  { key: 'original', label: '原文' },
  { key: 'translation', label: '译文' },
  { key: 'bilingual', label: '原文对照' },
]

const fontSizes: { key: FontSize; label: string }[] = [
  { key: 'sm', label: '小' },
  { key: 'md', label: '中' },
  { key: 'lg', label: '大' },
]

const cnNumbers = ['一', '二', '三', '四', '五', '六', '七', '八', '九', '十']

// ========== 导航 ==========
function openArticle(id: number): void {
  router.push({ path: '/student/articles', query: { articleId: String(id) } })
}

function backToList(): void {
  router.push('/student/articles')
}

function onBack(): void {
  router.push('/student/dashboard')
}

function onRecitation(): void {
  if (articleId.value !== null) {
    router.push(`/student/recitation/${articleId.value}`)
  }
}

// 段落跳转
function scrollToParagraph(index: number): void {
  const el = document.getElementById(`para-${index}`)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

// ========== 监听路由参数切换视图 ==========
watch(
  articleId,
  async (id) => {
    if (id !== null) {
      await loadDetail(id)
    } else if (articles.value.length === 0) {
      await loadList()
    } else {
      listLoading.value = false
    }
  },
  { immediate: true },
)
</script>

<template>
  <div class="articles-page">
    <!-- ========== 列表视图 ========== -->
    <template v-if="!isReading">
      <header class="articles-page__header">
        <button class="articles-page__back" type="button" aria-label="返回" @click="onBack">←</button>
        <h1 class="articles-page__title">篇章阅读</h1>
        <div class="articles-page__seal" aria-hidden="true">篇</div>
      </header>

      <section class="articles-page__panel">
        <div v-if="listLoading" class="articles-page__center">
          <LoadingSpinner :size="28" tip="加载篇目..." />
        </div>
        <EmptyState
          v-else-if="!articles.length"
          icon="📜"
          title="暂无篇目"
          description="篇目将在后续发布"
        />
        <ul v-else class="articles-page__list">
          <li
            v-for="a in articles"
            :key="a.id"
            class="articles-page__card"
            @click="openArticle(a.id)"
          >
            <div class="articles-page__card-head">
              <h2 class="articles-page__card-title">{{ a.title }}</h2>
              <span class="articles-page__card-arrow" aria-hidden="true">›</span>
            </div>
            <p class="articles-page__card-meta">{{ a.dynasty }} · {{ a.author }}</p>
            <p class="articles-page__card-summary">{{ a.summary }}</p>
          </li>
        </ul>
      </section>
    </template>

    <!-- ========== 阅读视图 ========== -->
    <template v-else>
      <header class="articles-page__header">
        <button class="articles-page__back" type="button" aria-label="返回列表" @click="backToList">←</button>
        <h1 class="articles-page__title">{{ article?.title || '篇章阅读' }}</h1>
        <div class="articles-page__seal" aria-hidden="true">读</div>
      </header>

      <!-- 字号切换 -->
      <section class="articles-page__toolbar">
        <div class="articles-page__font-toggle">
          <span class="articles-page__font-label">字号</span>
          <button
            v-for="f in fontSizes"
            :key="f.key"
            class="articles-page__font-btn"
            :class="{ 'articles-page__font-btn--active': fontSize === f.key }"
            type="button"
            @click="fontSize = f.key"
          >
            {{ f.label }}
          </button>
        </div>
      </section>

      <!-- 加载中 -->
      <section v-if="detailLoading" class="articles-page__panel articles-page__center">
        <LoadingSpinner :size="28" tip="加载篇目内容..." />
      </section>

      <!-- 错误 -->
      <section v-else-if="detailError" class="articles-page__panel">
        <EmptyState icon="📭" title="篇目不存在" description="该篇目可能已下线">
          <button class="articles-page__back-btn" type="button" @click="backToList">返回列表</button>
        </EmptyState>
      </section>

      <!-- 阅读内容 -->
      <template v-else-if="article">
        <!-- 三模式 Tab -->
        <section class="articles-page__tabs">
          <button
            v-for="t in modeTabs"
            :key="t.key"
            class="articles-page__tab"
            :class="{ 'articles-page__tab--active': mode === t.key }"
            type="button"
            @click="mode = t.key"
          >
            {{ t.label }}
          </button>
        </section>

        <!-- 段落导航 -->
        <section class="articles-page__para-nav">
          <span class="articles-page__para-nav-label">段落</span>
          <button
            v-for="(p, i) in paragraphs"
            :key="p.id"
            class="articles-page__para-chip"
            type="button"
            @click="scrollToParagraph(i)"
          >
            {{ cnNumbers[i] || i + 1 }}
          </button>
        </section>

        <!-- 正文 -->
        <section class="articles-page__panel" :class="`articles-page__content--${fontSize}`">
          <p class="articles-page__author">{{ article.dynasty }} · {{ article.author }}</p>

          <div
            v-for="(p, i) in paragraphs"
            :key="p.id"
            :id="`para-${i}`"
            class="articles-page__para"
          >
            <p
              v-if="mode !== 'translation'"
              class="articles-page__original"
            >{{ p.original }}</p>
            <p
              v-if="mode !== 'original'"
              class="articles-page__translation"
            >{{ p.translation }}</p>
          </div>
        </section>

        <!-- 背诵入口 -->
        <button
          class="articles-page__recite-btn"
          type="button"
          @click="onRecitation"
        >
          前往本文背诵练习 →
        </button>
      </template>
    </template>
  </div>
</template>

<style scoped>
/* 国风局部样式：米白背景 + 浅青点缀 + 楷体衬线（与 WordsView/QuizView 一致） */
.articles-page {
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
.articles-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.articles-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.articles-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.articles-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.articles-page__seal {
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
.articles-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.articles-page__center {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 160px;
}

/* ---------- 列表卡片 ---------- */
.articles-page__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.articles-page__card {
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.2);
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, background 0.2s;
}

.articles-page__card:hover {
  border-color: var(--guo-cyan);
  box-shadow: var(--shadow-sm);
  background: var(--guo-cyan-light);
}

.articles-page__card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-xs);
}

.articles-page__card-title {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 2px;
}

.articles-page__card-arrow {
  font-size: 20px;
  color: var(--guo-cyan);
}

.articles-page__card-meta {
  font-size: 12px;
  color: var(--guo-cyan-dark);
  margin-bottom: var(--spacing-xs);
}

.articles-page__card-summary {
  font-size: 13px;
  color: var(--guo-ink-light);
  line-height: 1.5;
}

/* ---------- 工具栏（字号） ---------- */
.articles-page__toolbar {
  display: flex;
  justify-content: flex-end;
}

.articles-page__font-toggle {
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  background: var(--guo-beige-light);
  border-radius: var(--radius-full);
  padding: var(--spacing-xs) var(--spacing-sm);
  box-shadow: var(--shadow-sm);
}

.articles-page__font-label {
  font-size: 12px;
  color: var(--guo-ink-light);
  padding: 0 var(--spacing-xs);
}

.articles-page__font-btn {
  width: 30px;
  height: 30px;
  border-radius: var(--radius-full);
  font-size: 13px;
  color: var(--guo-ink-light);
  transition: background 0.2s, color 0.2s;
}

.articles-page__font-btn--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

/* ---------- 三模式 Tab ---------- */
.articles-page__tabs {
  display: flex;
  background: var(--guo-beige-light);
  border-radius: var(--radius-full);
  padding: var(--spacing-xs);
  box-shadow: var(--shadow-sm);
}

.articles-page__tab {
  flex: 1;
  padding: var(--spacing-sm) 0;
  font-family: var(--guo-brush);
  font-size: 15px;
  color: var(--guo-ink-light);
  border-radius: var(--radius-full);
  letter-spacing: 2px;
  transition: background 0.2s, color 0.2s;
}

.articles-page__tab--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

/* ---------- 段落导航 ---------- */
.articles-page__para-nav {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: var(--spacing-sm) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.articles-page__para-nav-label {
  flex-shrink: 0;
  font-family: var(--guo-brush);
  font-size: 13px;
  color: var(--guo-ink-light);
}

.articles-page__para-chip {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-family: var(--guo-brush);
  font-size: 14px;
  font-weight: 600;
  transition: background 0.2s, color 0.2s;
}

.articles-page__para-chip:hover {
  background: var(--guo-cyan);
  color: #fff;
}

/* ---------- 正文 ---------- */
.articles-page__author {
  font-size: 13px;
  color: var(--guo-cyan-dark);
  text-align: center;
  margin-bottom: var(--spacing-lg);
  padding-bottom: var(--spacing-md);
  border-bottom: 1px dashed rgba(107, 168, 154, 0.3);
}

.articles-page__para {
  margin-bottom: var(--spacing-lg);
  scroll-margin-top: 80px;
}

.articles-page__para:last-child {
  margin-bottom: 0;
}

.articles-page__original {
  font-family: var(--guo-brush);
  line-height: 2;
  color: var(--guo-ink);
  letter-spacing: 1px;
  text-indent: 2em;
}

.articles-page__translation {
  margin-top: var(--spacing-sm);
  line-height: 1.8;
  color: var(--guo-ink-light);
  text-indent: 2em;
  padding-top: var(--spacing-sm);
  border-top: 1px dashed rgba(107, 168, 154, 0.2);
}

/* 字号控制 */
.articles-page__content--sm .articles-page__original { font-size: 15px; }
.articles-page__content--sm .articles-page__translation { font-size: 13px; }
.articles-page__content--md .articles-page__original { font-size: 17px; }
.articles-page__content--md .articles-page__translation { font-size: 15px; }
.articles-page__content--lg .articles-page__original { font-size: 19px; }
.articles-page__content--lg .articles-page__translation { font-size: 17px; }

/* ---------- 注释 ---------- */
.articles-page__section-title {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  color: var(--guo-ink);
  letter-spacing: 2px;
  margin-bottom: var(--spacing-md);
  padding-left: var(--spacing-md);
  position: relative;
}

.articles-page__section-title::before {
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

.articles-page__annotations {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.articles-page__annotation {
  display: flex;
  gap: var(--spacing-sm);
  padding: var(--spacing-sm) var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-md);
}

.articles-page__ann-term {
  flex-shrink: 0;
  font-family: var(--guo-brush);
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-seal);
  min-width: 60px;
}

.articles-page__ann-explain {
  flex: 1;
  font-size: 13px;
  color: var(--guo-ink-light);
  line-height: 1.6;
}

/* ---------- 背诵入口 ---------- */
.articles-page__recite-btn {
  width: 100%;
  height: 46px;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px dashed var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
  transition: background 0.2s;
}

.articles-page__recite-btn:hover {
  background: var(--guo-cyan-light);
}

/* ---------- 通用返回按钮 ---------- */
.articles-page__back-btn {
  padding: var(--spacing-sm) var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 14px;
  transition: background 0.2s;
}

.articles-page__back-btn:hover {
  background: var(--guo-cyan-dark);
}

@media (min-width: 430px) {
  .articles-page__title {
    letter-spacing: 6px;
  }
}
</style>
