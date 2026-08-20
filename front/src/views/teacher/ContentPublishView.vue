<script setup lang="ts">
// A-26 内容发布管理
// 篇目 / 词条 / 题库 / 挖空规则：全部走真实接口
import { ref, onMounted } from 'vue'
import {
  getUnits,
  searchWords,
  getWordDetail,
  createWord,
  createWordMeaning,
  updateWord,
  deleteWord,
} from '@/api/vocabulary'
import type { Unit, Word, WordMeaning } from '@/types/vocabulary'
import {
  getArticlePage,
  createArticleItem,
  updateArticleStatus,
  deleteArticleItem,
  type ArticleRow,
} from '@/api/articles'
import { request } from '@/api/request'
import type { ApiResponse } from '@/types'
import {
  getQuestionBankPage,
  createQuestionBank,
  updateQuestionBank,
  deleteQuestionBank,
  getQuestionPage,
  createQuestion,
  updateQuestion,
  deleteQuestion,
  type QuestionBank,
  type QuestionRow,
  type QuestionOption,
} from '@/api/question'
import {
  getClozeRules,
  createClozeRule,
  deleteClozeRule,
  type ClozeRule,
} from '@/api/cloze'
import Toast from '@/components/Toast.vue'

type TabKey = 'article' | 'word' | 'quiz' | 'cloze'

const tabs: { key: TabKey; label: string }[] = [
  { key: 'article', label: '篇目' },
  { key: 'word', label: '词条' },
  { key: 'quiz', label: '题库' },
  { key: 'cloze', label: '挖空规则' },
]

const activeTab = ref<TabKey>('article')

// ===== 篇目（真实接口） =====
const articles = ref<ArticleRow[]>([])
const articleTotal = ref(0)
const articleLoading = ref(false)

async function loadArticles(): Promise<void> {
  articleLoading.value = true
  try {
    const res = await getArticlePage({ page: 1, page_size: 50 })
    articles.value = res.data?.items ?? []
    articleTotal.value = res.data?.total ?? 0
  } catch {
    articles.value = []
    articleTotal.value = 0
  } finally {
    articleLoading.value = false
  }
}

onMounted(() => {
  loadArticles()
  loadUnits()
  loadWords()
  loadQuizBanks()
  loadQuizzes()
  loadClozeRules()
})

async function toggleArticleStatus(a: ArticleRow): Promise<void> {
  const next = a.status === 1 ? 0 : 1
  try {
    await updateArticleStatus(a.id, next)
    a.status = next
    showToast('success', next === 1 ? '篇目已发布' : '篇目已下架')
  } catch {
    showToast('error', '操作失败，请重试')
  }
}

async function removeArticle(a: ArticleRow): Promise<void> {
  try {
    await deleteArticleItem(a.id)
    articles.value = articles.value.filter((x) => x.id !== a.id)
    articleTotal.value = Math.max(0, articleTotal.value - 1)
    showToast('success', '篇目已删除')
  } catch {
    showToast('error', '删除失败，请重试')
  }
}

function articleStatusLabel(s: number): string {
  return s === 1 ? '已发布' : s === 2 ? '已下线' : '草稿'
}

// ===== 题库与题目（真实接口） =====
const quizBanks = ref<QuestionBank[]>([])
const quizzes = ref<QuestionRow[]>([])
const quizTotal = ref(0)
const quizzesLoading = ref(false)
const selectedBankId = ref<number | undefined>(undefined)
const quizTypeOptions: { value: string; label: string }[] = [
  { value: 'single_choice', label: '单选题' },
  { value: 'multi_choice', label: '多选题' },
  { value: 'fill_blank', label: '填空题' },
  { value: 'translation', label: '翻译题' },
  { value: 'punctuation', label: '断句题' },
]

async function loadQuizBanks(): Promise<void> {
  try {
    const res = await getQuestionBankPage({ page: 1, page_size: 100 })
    quizBanks.value = res.data?.items ?? []
  } catch {
    quizBanks.value = []
  }
}

async function loadQuizzes(): Promise<void> {
  quizzesLoading.value = true
  try {
    const res = await getQuestionPage({
      page: 1,
      page_size: 100,
      bank_id: selectedBankId.value,
    })
    quizzes.value = res.data?.items ?? []
    quizTotal.value = res.data?.total ?? 0
  } catch {
    quizzes.value = []
    quizTotal.value = 0
  } finally {
    quizzesLoading.value = false
  }
}

function quizTypeLabel(t?: string): string {
  return quizTypeOptions.find((o) => o.value === t)?.label ?? t ?? '未知题型'
}

function bankName(id?: number): string {
  if (!id) return '未分题库'
  return quizBanks.value.find((b) => b.id === id)?.name ?? `题库${id}`
}

function questionStatusLabel(s?: number): string {
  return s === 1 ? '已发布' : s === 2 ? '已下线' : '草稿'
}

// ===== 题库表单（新建题库） =====
const bankForm = ref({
  name: '',
  bank_type: 2,
  publish: true,
})

function resetBank(): void {
  bankForm.value = { name: '', bank_type: 2, publish: true }
}

async function submitBank(): Promise<void> {
  if (!bankForm.value.name.trim()) {
    showToast('warning', '请输入题库名称')
    return
  }
  try {
    await createQuestionBank({
      name: bankForm.value.name.trim(),
      bank_type: bankForm.value.bank_type,
      unit_id: selectedBankId.value ? undefined : undefined,
      status: bankForm.value.publish ? 1 : 0,
    })
    closeModal()
    showToast('success', '题库已创建')
    await loadQuizBanks()
  } catch {
    showToast('error', '创建题库失败，请重试')
  }
}

async function toggleBankStatus(b: QuestionBank): Promise<void> {
  const next = b.status === 1 ? 0 : 1
  try {
    await updateQuestionBank({ id: b.id, status: next })
    b.status = next
    showToast('success', next === 1 ? '题库已发布' : '题库已下架')
  } catch {
    showToast('error', '操作失败，请重试')
  }
}

async function removeBank(b: QuestionBank): Promise<void> {
  try {
    await deleteQuestionBank(b.id)
    quizBanks.value = quizBanks.value.filter((x) => x.id !== b.id)
    if (selectedBankId.value === b.id) {
      selectedBankId.value = undefined
    }
    showToast('success', '题库已删除')
    await loadQuizzes()
  } catch {
    showToast('error', '删除失败，请重试')
  }
}

// ===== 题目表单（含选项） =====
const quizForm = ref({
  stem: '',
  question_type: 'single_choice',
  bank_id: undefined as number | undefined,
  difficulty: 2,
  optionA: '',
  optionB: '',
  optionC: '',
  optionD: '',
  correct: 'A',
  explanation: '',
})

function resetQuiz(): void {
  quizForm.value = {
    stem: '',
    question_type: 'single_choice',
    bank_id: selectedBankId.value,
    difficulty: 2,
    optionA: '',
    optionB: '',
    optionC: '',
    optionD: '',
    correct: 'A',
    explanation: '',
  }
}

function buildOptions(): QuestionOption[] {
  const optionVals = [quizForm.value.optionA, quizForm.value.optionB, quizForm.value.optionC, quizForm.value.optionD]
  const correctIdx = ['A', 'B', 'C', 'D'].indexOf(quizForm.value.correct)
  return optionVals
    .map((text, idx) => ({
      text,
      is_correct: idx === correctIdx ? 1 : 0,
    }))
    .filter((o) => o.text.trim())
}

async function submitQuiz(): Promise<void> {
  const f = quizForm.value
  if (!f.stem.trim()) {
    showToast('warning', '请输入题干')
    return
  }
  if (!f.optionA.trim() || !f.optionB.trim()) {
    showToast('warning', '至少填写 A、B 两个选项')
    return
  }
  try {
    await createQuestion({
      bank_id: f.bank_id,
      question_type: f.question_type,
      answer_type: f.question_type === 'single_choice' || f.question_type === 'multi_choice' ? 1 : 2,
      stem: f.stem.trim(),
      answer: f.correct,
      analysis: f.explanation.trim() || undefined,
      difficulty: f.difficulty,
      status: 1,
      options: buildOptions(),
    })
    closeModal()
    showToast('success', '题目已发布')
    await loadQuizzes()
  } catch {
    showToast('error', '题目发布失败，请重试')
  }
}

async function toggleQuestionStatus(q: QuestionRow): Promise<void> {
  const next = q.status === 1 ? 0 : 1
  try {
    await updateQuestion({ id: q.id, status: next })
    q.status = next
    showToast('success', next === 1 ? '题目已发布' : '题目已下架')
  } catch {
    showToast('error', '操作失败，请重试')
  }
}

async function removeQuestion(q: QuestionRow): Promise<void> {
  try {
    await deleteQuestion(q.id)
    quizzes.value = quizzes.value.filter((x) => x.id !== q.id)
    quizTotal.value = Math.max(0, quizTotal.value - 1)
    showToast('success', '题目已删除')
  } catch {
    showToast('error', '删除失败，请重试')
  }
}

// ===== 挖空规则（真实接口） =====
const clozeRules = ref<ClozeRule[]>([])
const clozeTotal = ref(0)
const clozeLoading = ref(false)
const clozeArticleId = ref<number | undefined>(undefined)

const clozeTypeOptions = [
  { value: 1, label: '关键字' },
  { value: 2, label: '词组' },
  { value: 3, label: '整句' },
]

async function loadClozeRules(): Promise<void> {
  clozeLoading.value = true
  try {
    const res = await getClozeRules({ article_id: clozeArticleId.value, page: 1, size: 100 })
    clozeRules.value = res.data?.records ?? []
    clozeTotal.value = res.data?.total ?? 0
  } catch {
    clozeRules.value = []
    clozeTotal.value = 0
  } finally {
    clozeLoading.value = false
  }
}

function clozeTypeLabel(t?: number): string {
  return clozeTypeOptions.find((o) => o.value === t)?.label ?? `类型${t}`
}

// ===== 句子列表（挖空规则选择用） =====
interface SentenceRow {
  id: number
  article_id?: number
  sequence?: number
  original_text?: string
}

const sentences = ref<SentenceRow[]>([])

async function loadSentences(articleId?: number): Promise<void> {
  sentences.value = []
  if (!articleId) return
  try {
    const res = await request.get(
      `/article-sentences/article/${articleId}`,
    ) as unknown as ApiResponse<SentenceRow[]>
    sentences.value = res.data ?? []
  } catch {
    sentences.value = []
  }
}

function sentenceText(id?: number): string {
  const s = sentences.value.find((x) => x.id === id)
  return s?.original_text ? `#${s.sequence ?? ''} ${s.original_text}` : `句子 #${id}`
}

// ===== 挖空规则表单 =====
const clozeForm = ref({
  sentence_id: undefined as number | undefined,
  cloze_type: 2,
  position: '',
  answer: '',
  hint: '',
})

function resetCloze(): void {
  clozeForm.value = {
    sentence_id: undefined,
    cloze_type: 2,
    position: '',
    answer: '',
    hint: '',
  }
}

async function submitCloze(): Promise<void> {
  const f = clozeForm.value
  if (!clozeArticleId.value) {
    showToast('warning', '请先选择篇目')
    return
  }
  if (!f.sentence_id) {
    showToast('warning', '请选择句子')
    return
  }
  if (!f.answer.trim()) {
    showToast('warning', '请输入挖空答案')
    return
  }
  try {
    await createClozeRule({
      article_id: clozeArticleId.value,
      sentence_id: f.sentence_id,
      cloze_type: f.cloze_type,
      position: f.position.trim() || undefined,
      answer: f.answer.trim(),
      hint: f.hint.trim() || undefined,
    })
    closeModal()
    showToast('success', '挖空规则已创建')
    await loadClozeRules()
  } catch {
    showToast('error', '创建失败，请重试')
  }
}

async function removeClozeRule(r: ClozeRule): Promise<void> {
  try {
    await deleteClozeRule(r.id!)
    clozeRules.value = clozeRules.value.filter((x) => x.id !== r.id)
    clozeTotal.value = Math.max(0, clozeTotal.value - 1)
    showToast('success', '规则已删除')
  } catch {
    showToast('error', '删除失败，请重试')
  }
}

// ===== 词条（真实接口） =====
const units = ref<Unit[]>([])
const words = ref<Array<Word & { meanings: WordMeaning[] }>>([])
const wordsLoading = ref(false)

async function loadUnits(): Promise<void> {
  try {
    const res = await getUnits()
    units.value = (res.data ?? []) as Unit[]
  } catch {
    units.value = []
  }
}

async function loadWords(): Promise<void> {
  wordsLoading.value = true
  try {
    const res = await searchWords({ page: 1, page_size: 100 })
    const list = (res.data?.items ?? []) as Word[]
    // search 列表不嵌套义项，逐词补拉详情以展示多义项
    const enriched = await Promise.all(
      list.map(async (w) => {
        let meanings: WordMeaning[] = []
        try {
          const d = await getWordDetail(w.id)
          meanings = (d.data?.meanings ?? []) as WordMeaning[]
        } catch {
          meanings = []
        }
        return { ...w, meanings }
      }),
    )
    words.value = enriched
  } catch {
    words.value = []
  } finally {
    wordsLoading.value = false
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

// ========== 弹窗 ==========
const modalVisible = ref(false)
/** 是否处于"新建题库"独立弹窗（题库 Tab 列表顶部按钮） */
const isBankModal = ref(false)

function closeModal(): void {
  modalVisible.value = false
}

// ===== 篇目表单 =====
const articleForm = ref({
  title: '',
  author: '',
  dynasty: '',
  source: '',
  publish: true,
})

function resetArticle(): void {
  articleForm.value = {
    title: '',
    author: '',
    dynasty: '',
    source: '',
    publish: true,
  }
}

async function submitArticle(): Promise<void> {
  const f = articleForm.value
  if (!f.title.trim()) {
    showToast('warning', '请输入篇目标题')
    return
  }
  try {
    await createArticleItem({
      title: f.title.trim(),
      author: f.author.trim() || '佚名',
      dynasty: f.dynasty.trim() || '未知',
      source: f.source.trim() || undefined,
      status: f.publish ? 1 : 0,
    })
    closeModal()
    showToast('success', f.publish ? '篇目已发布' : '篇目已存为草稿')
    await loadArticles()
  } catch {
    showToast('error', '发布失败，请重试')
  }
}

// ===== 词条表单（多义项，真实接口） =====
const partOfSpeechOptions = ['名词', '动词', '形容词', '副词', '介词', '连词']
const wordTypeOptions = [
  { value: 1, label: '实词' },
  { value: 2, label: '虚词' },
]
const meaningTagOptions = ['通假', '古今异义', '词类活用', '一词多义', '偏义复词']

interface MeaningDraft {
  meaning: string
  example: string
  translation: string
  meaning_tag: string
}

function emptyMeaning(): MeaningDraft {
  return { meaning: '', example: '', translation: '', meaning_tag: '' }
}

const wordForm = ref({
  word: '',
  word_type: 1,
  part_of_speech: '名词',
  pinyin: '',
  unit_id: 0,
  meanings: [] as MeaningDraft[],
})

function resetWord(): void {
  wordForm.value = {
    word: '',
    word_type: 1,
    part_of_speech: '名词',
    pinyin: '',
    unit_id: units.value[0]?.id ?? 0,
    meanings: [emptyMeaning()],
  }
}

function addMeaning(): void {
  wordForm.value.meanings.push(emptyMeaning())
}

function removeMeaning(idx: number): void {
  wordForm.value.meanings.splice(idx, 1)
}

async function submitWord(): Promise<void> {
  const f = wordForm.value
  if (!f.word.trim()) {
    showToast('warning', '请输入词条')
    return
  }
  const valid = f.meanings.filter((m) => m.meaning.trim())
  if (!valid.length) {
    showToast('warning', '至少填写一个义项释义')
    return
  }
  try {
    const created = await createWord({
      word: f.word.trim(),
      pinyin: f.pinyin.trim() || undefined,
      word_type: f.word_type,
      part_of_speech: f.part_of_speech,
      unit_id: f.unit_id || undefined,
      status: 1,
    })
    const wordId = Number(created.data)
    for (const [i, m] of valid.entries()) {
      await createWordMeaning({
        word_id: wordId,
        meaning_seq: i + 1,
        meaning: m.meaning.trim(),
        example: m.example.trim() || undefined,
        translation: m.translation.trim() || undefined,
        meaning_tag: m.meaning_tag || undefined,
      })
    }
    closeModal()
    showToast('success', '词条已发布')
    await loadWords()
  } catch {
    showToast('error', '词条发布失败，请重试')
  }
}

// ===== 打开/提交（按当前 tab 分发） =====
function openCreate(): void {
  isBankModal.value = false
  if (activeTab.value === 'article') resetArticle()
  else if (activeTab.value === 'word') resetWord()
  else if (activeTab.value === 'quiz') resetQuiz()
  else {
    resetCloze()
    loadSentences(clozeArticleId.value)
  }
  modalVisible.value = true
}

/** 新建题库弹窗（题库 Tab 专用） */
function openBankModal(): void {
  isBankModal.value = true
  resetBank()
  modalVisible.value = true
}

function submitCreate(): void {
  if (isBankModal.value) {
    submitBank()
    return
  }
  if (activeTab.value === 'article') submitArticle()
  else if (activeTab.value === 'word') submitWord()
  else if (activeTab.value === 'quiz') submitQuiz()
  else submitCloze()
}

// ===== 发布/下架 / 删除 =====
async function toggleWordStatus(w: Word): Promise<void> {
  const next = w.status === 1 ? 0 : 1
  try {
    await updateWord({ id: w.id, status: next })
    w.status = next
    showToast('success', next === 1 ? '词条已发布' : '词条已下架')
  } catch {
    showToast('error', '操作失败，请重试')
  }
}

async function removeWord(w: Word): Promise<void> {
  try {
    await deleteWord(w.id)
    words.value = words.value.filter((x) => x.id !== w.id)
    showToast('success', '词条已删除')
  } catch {
    showToast('error', '删除失败，请重试')
  }
}

// ===== 辅助 =====
function unitName(uid?: number): string {
  if (!uid) return '未分单元'
  return units.value.find((u) => u.id === uid)?.name ?? `单元${uid}`
}

function statusLabel(s: number): string {
  return s === 1 ? '已发布' : s === 2 ? '已下线' : '草稿'
}
</script>

<template>
  <div class="pub">
    <!-- 顶部 -->
    <header class="pub__header">
      <div class="pub__brand">
        <div class="pub__seal" aria-hidden="true">发</div>
        <div class="pub__brand-text">
          <h1 class="pub__title">内容发布管理</h1>
          <p class="pub__sub">篇目 / 词条 / 题库 / 挖空规则 · 全部真实数据</p>
        </div>
      </div>
    </header>

    <section class="pub__panel">
      <!-- 标签切换 -->
      <div class="pub__tabs">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="pub__tab"
          type="button"
          :class="{ 'pub__tab--active': activeTab === t.key }"
          @click="activeTab = t.key"
        >
          {{ t.label }}
        </button>
        <button class="pub__new" type="button" @click="openCreate">+ 新建{{ activeTab === 'quiz' ? '题目' : tabs.find((t) => t.key === activeTab)?.label }}</button>
      </div>

      <!-- 篇目列表（真实接口） -->
      <div v-if="activeTab === 'article'" class="pub__list">
        <p v-if="articleLoading" class="pub__empty">加载中...</p>
        <template v-else>
          <div v-for="a in articles" :key="a.id" class="pub__item">
            <div class="pub__item-main">
              <p class="pub__item-title">{{ a.title }}</p>
              <p class="pub__item-sub">{{ a.author }} · {{ a.dynasty }}</p>
              <p class="pub__item-desc">{{ a.source || '暂无出处' }}</p>
            </div>
            <div class="pub__item-actions">
              <span
                class="pub__badge"
                :class="a.status === 1 ? 'pub__badge--ok' : 'pub__badge--off'"
              >
                {{ articleStatusLabel(a.status) }}
              </span>
              <button class="pub__act" type="button" @click="toggleArticleStatus(a)">
                {{ a.status === 1 ? '下架' : '发布' }}
              </button>
              <button class="pub__act" type="button" @click="removeArticle(a)">删除</button>
            </div>
          </div>
          <p v-if="!articles.length" class="pub__empty">暂无篇目</p>
        </template>
      </div>

      <!-- 词条列表（真实接口 + 多义项） -->
      <div v-else-if="activeTab === 'word'" class="pub__list">
        <p v-if="wordsLoading" class="pub__empty">加载中...</p>
        <template v-else>
          <div v-for="w in words" :key="w.id" class="pub__item">
            <div class="pub__item-main">
              <p class="pub__item-title">
                {{ w.word }}
                <span class="pub__item-pos">[{{ w.part_of_speech || '未标词性' }}]</span>
                <span class="pub__item-unit">{{ unitName(w.unit_id) }}</span>
              </p>
              <p class="pub__item-desc">
                {{ (w.meanings || []).map((m) => m.meaning).filter(Boolean).join('；') || '暂无义项' }}
              </p>
            </div>
            <div class="pub__item-actions">
              <span
                class="pub__badge"
                :class="w.status === 1 ? 'pub__badge--ok' : 'pub__badge--off'"
              >
                {{ statusLabel(w.status) }}
              </span>
              <button class="pub__act" type="button" @click="toggleWordStatus(w)">
                {{ w.status === 1 ? '下架' : '发布' }}
              </button>
              <button class="pub__act" type="button" @click="removeWord(w)">删除</button>
            </div>
          </div>
          <p v-if="!words.length" class="pub__empty">暂无词条</p>
        </template>
      </div>

      <!-- 题库列表（真实接口：题库切换 + 题目 CRUD） -->
      <div v-else-if="activeTab === 'quiz'" class="pub__list">
        <div class="pub__bankbar">
          <select
            v-model="selectedBankId"
            class="pub__bank-select"
            @change="loadQuizzes"
          >
            <option :value="undefined">全部题库</option>
            <option v-for="b in quizBanks" :key="b.id" :value="b.id">{{ b.name }}</option>
          </select>
          <button class="pub__act" type="button" @click="openBankModal">新建题库</button>
        </div>

        <div v-for="b in quizBanks" :key="`bank-${b.id}`" class="pub__item">
          <div class="pub__item-main">
            <p class="pub__item-title">{{ b.name }}</p>
            <p class="pub__item-sub">题库 · {{ bankName(b.id) }}</p>
          </div>
          <div class="pub__item-actions">
            <span
              class="pub__badge"
              :class="b.status === 1 ? 'pub__badge--ok' : 'pub__badge--off'"
            >
              {{ questionStatusLabel(b.status) }}
            </span>
            <button class="pub__act" type="button" @click="toggleBankStatus(b)">
              {{ b.status === 1 ? '下架' : '发布' }}
            </button>
            <button class="pub__act" type="button" @click="removeBank(b)">删除</button>
          </div>
        </div>

        <p v-if="quizzesLoading" class="pub__empty">加载中...</p>
        <template v-else>
          <div v-for="q in quizzes" :key="q.id" class="pub__item pub__item--multi">
            <div class="pub__item-main">
              <p class="pub__item-title">{{ q.stem }}</p>
              <p class="pub__item-sub">
                {{ quizTypeLabel(q.question_type) }} · {{ bankName(q.bank_id) }} · 难度 {{ q.difficulty ?? '未知' }}
              </p>
              <p class="pub__item-desc">{{ q.analysis || '暂无解析' }}</p>
            </div>
            <div class="pub__item-actions">
              <span
                class="pub__badge"
                :class="q.status === 1 ? 'pub__badge--ok' : 'pub__badge--off'"
              >
                {{ questionStatusLabel(q.status) }}
              </span>
              <button class="pub__act" type="button" @click="toggleQuestionStatus(q)">
                {{ q.status === 1 ? '下架' : '发布' }}
              </button>
              <button class="pub__act" type="button" @click="removeQuestion(q)">删除</button>
            </div>
          </div>
          <p v-if="!quizzes.length" class="pub__empty">暂无题目</p>
        </template>
      </div>

      <!-- 挖空规则列表（真实接口） -->
      <div v-else class="pub__list">
        <div class="pub__bankbar">
          <select v-model="clozeArticleId" class="pub__bank-select" @change="loadClozeRules">
            <option :value="undefined">全部篇目</option>
            <option v-for="a in articles" :key="a.id" :value="a.id">{{ a.title }}</option>
          </select>
        </div>
        <p v-if="clozeLoading" class="pub__empty">加载中...</p>
        <template v-else>
          <div v-for="r in clozeRules" :key="r.id" class="pub__item pub__item--multi">
            <div class="pub__item-main">
              <p class="pub__item-title">{{ r.sentence_text || `句子 #${r.sentence_id}` }}</p>
              <p class="pub__item-sub">
                {{ clozeTypeLabel(r.cloze_type) }} · 答案：{{ r.answer }}
              </p>
              <p class="pub__item-desc">{{ r.hint ? `提示：${r.hint}` : '无提示' }}</p>
            </div>
            <div class="pub__item-actions">
              <span class="pub__badge pub__badge--ok">启用</span>
              <button class="pub__act" type="button" @click="removeClozeRule(r)">删除</button>
            </div>
          </div>
          <p v-if="!clozeRules.length" class="pub__empty">暂无挖空规则</p>
        </template>
      </div>
    </section>

    <!-- 新建弹窗 -->
    <Teleport to="body">
      <Transition name="modal-fade">
        <div v-if="modalVisible" class="modal__mask" @click.self="closeModal">
          <div class="modal__card">
            <h3 class="modal__title">新建{{ isBankModal ? '题库' : tabs.find((t) => t.key === activeTab)?.label }}</h3>

            <!-- 题库表单（独立弹窗：新建题库） -->
            <form v-if="isBankModal" class="modal__form" @submit.prevent="submitCreate">
              <label class="modal__field">
                <span class="modal__label">题库名称</span>
                <input v-model="bankForm.name" class="modal__input" type="text" placeholder="如：单元一 词义辨析" maxlength="30" />
              </label>
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">题库类型</span>
                  <select v-model="bankForm.bank_type" class="modal__input">
                    <option :value="1">单元闯关</option>
                    <option :value="2">独立刷题</option>
                    <option :value="3">专项练习</option>
                    <option :value="4">错题重练</option>
                  </select>
                </label>
                <label class="modal__field">
                  <span class="modal__label">发布状态</span>
                  <select v-model="bankForm.publish" class="modal__input">
                    <option :value="true">立即发布</option>
                    <option :value="false">存为草稿</option>
                  </select>
                </label>
              </div>
              <div class="modal__actions">
                <button type="button" class="modal__btn" @click="closeModal">取消</button>
                <button type="submit" class="modal__btn modal__btn--primary">创建</button>
              </div>
            </form>

            <!-- 篇目表单（真实接口） -->
            <form v-if="activeTab === 'article'" class="modal__form" @submit.prevent="submitCreate">
              <label class="modal__field">
                <span class="modal__label">篇目标题</span>
                <input v-model="articleForm.title" class="modal__input" type="text" placeholder="如：醉翁亭记" maxlength="30" />
              </label>
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">作者</span>
                  <input v-model="articleForm.author" class="modal__input" type="text" placeholder="如：欧阳修" />
                </label>
                <label class="modal__field">
                  <span class="modal__label">朝代</span>
                  <input v-model="articleForm.dynasty" class="modal__input" type="text" placeholder="如：北宋" />
                </label>
              </div>
              <label class="modal__field">
                <span class="modal__label">出处</span>
                <input v-model="articleForm.source" class="modal__input" type="text" placeholder="如：《欧阳文忠公集》" maxlength="60" />
              </label>
              <label class="modal__field">
                <span class="modal__label">发布状态</span>
                <select v-model="articleForm.publish" class="modal__input">
                  <option :value="true">立即发布</option>
                  <option :value="false">存为草稿</option>
                </select>
              </label>
              <div class="modal__actions">
                <button type="button" class="modal__btn" @click="closeModal">取消</button>
                <button type="submit" class="modal__btn modal__btn--primary">发布</button>
              </div>
            </form>

            <!-- 词条表单（多义项，真实接口） -->
            <form v-else-if="activeTab === 'word'" class="modal__form" @submit.prevent="submitCreate">
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">词条</span>
                  <input v-model="wordForm.word" class="modal__input" type="text" placeholder="如：走" maxlength="4" />
                </label>
                <label class="modal__field">
                  <span class="modal__label">读音</span>
                  <input v-model="wordForm.pinyin" class="modal__input" type="text" placeholder="如：zǒu" maxlength="24" />
                </label>
              </div>
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">类型</span>
                  <select v-model="wordForm.word_type" class="modal__input">
                    <option v-for="t in wordTypeOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
                  </select>
                </label>
                <label class="modal__field">
                  <span class="modal__label">词性</span>
                  <select v-model="wordForm.part_of_speech" class="modal__input">
                    <option v-for="p in partOfSpeechOptions" :key="p" :value="p">{{ p }}</option>
                  </select>
                </label>
              </div>
              <label class="modal__field">
                <span class="modal__label">所属单元</span>
                <select v-model="wordForm.unit_id" class="modal__input">
                  <option value="0">未分单元</option>
                  <option v-for="u in units" :key="u.id" :value="u.id">{{ u.name }}</option>
                </select>
              </label>

              <div class="modal__field">
                <span class="modal__label">义项（一个词可对应多个语义，至少填写一个释义）</span>
                <div class="mean">
                  <div v-for="(m, idx) in wordForm.meanings" :key="idx" class="mean__card">
                    <div class="mean__head">
                      <span class="mean__index">义项 {{ idx + 1 }}</span>
                      <button
                        type="button"
                        class="mean__remove"
                        :disabled="wordForm.meanings.length <= 1"
                        @click="removeMeaning(idx)"
                      >
                        移除
                      </button>
                    </div>
                    <input v-model="m.meaning" class="modal__input" type="text" placeholder="释义，如：跑、奔跑" />
                    <input v-model="m.example" class="modal__input" type="text" placeholder="例句（可选）" />
                    <input v-model="m.translation" class="modal__input" type="text" placeholder="例句译文（可选）" />
                    <select v-model="m.meaning_tag" class="modal__input">
                      <option value="">标签（可选）</option>
                      <option v-for="t in meaningTagOptions" :key="t" :value="t">{{ t }}</option>
                    </select>
                  </div>
                </div>
                <button type="button" class="mean__add" @click="addMeaning">+ 添加义项</button>
              </div>
              <div class="modal__actions">
                <button type="button" class="modal__btn" @click="closeModal">取消</button>
                <button type="submit" class="modal__btn modal__btn--primary">发布</button>
              </div>
            </form>

            <!-- 题目表单（真实接口，含选项） -->
            <form v-else-if="activeTab === 'quiz'" class="modal__form" @submit.prevent="submitCreate">
              <label class="modal__field">
                <span class="modal__label">题干</span>
                <textarea v-model="quizForm.stem" class="modal__textarea" rows="2" placeholder='如："走"在"夸父与日逐走"中的含义是？'></textarea>
              </label>
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">题型</span>
                  <select v-model="quizForm.question_type" class="modal__input">
                    <option v-for="t in quizTypeOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
                  </select>
                </label>
                <label class="modal__field">
                  <span class="modal__label">所属题库</span>
                  <select v-model="quizForm.bank_id" class="modal__input">
                    <option :value="undefined">未分题库</option>
                    <option v-for="b in quizBanks" :key="b.id" :value="b.id">{{ b.name }}</option>
                  </select>
                </label>
              </div>
              <label class="modal__field">
                <span class="modal__label">难度</span>
                <select v-model="quizForm.difficulty" class="modal__input">
                  <option :value="1">★ 简单</option>
                  <option :value="2">★★ 中等</option>
                  <option :value="3">★★★ 较难</option>
                  <option :value="4">★★★★ 困难</option>
                  <option :value="5">★★★★★ 极难</option>
                </select>
              </label>
              <div class="modal__options">
                <label class="modal__opt">
                  <span class="modal__opt-key">A</span>
                  <input v-model="quizForm.optionA" class="modal__input" type="text" placeholder="选项 A" />
                </label>
                <label class="modal__opt">
                  <span class="modal__opt-key">B</span>
                  <input v-model="quizForm.optionB" class="modal__input" type="text" placeholder="选项 B" />
                </label>
                <label class="modal__opt">
                  <span class="modal__opt-key">C</span>
                  <input v-model="quizForm.optionC" class="modal__input" type="text" placeholder="选项 C（可选）" />
                </label>
                <label class="modal__opt">
                  <span class="modal__opt-key">D</span>
                  <input v-model="quizForm.optionD" class="modal__input" type="text" placeholder="选项 D（可选）" />
                </label>
              </div>
              <label class="modal__field">
                <span class="modal__label">正确答案</span>
                <select v-model="quizForm.correct" class="modal__input">
                  <option value="A">A</option>
                  <option value="B">B</option>
                  <option value="C">C</option>
                  <option value="D">D</option>
                </select>
              </label>
              <label class="modal__field">
                <span class="modal__label">解析</span>
                <textarea v-model="quizForm.explanation" class="modal__textarea" rows="2" placeholder="答案解析"></textarea>
              </label>
              <div class="modal__actions">
                <button type="button" class="modal__btn" @click="closeModal">取消</button>
                <button type="submit" class="modal__btn modal__btn--primary">发布</button>
              </div>
            </form>

            <!-- 挖空规则表单 -->
            <form v-else class="modal__form" @submit.prevent="submitCreate">
              <label class="modal__field">
                <span class="modal__label">篇目</span>
                <select
                  v-model="clozeArticleId"
                  class="modal__input"
                  @change="loadSentences(clozeArticleId)"
                >
                  <option :value="undefined">请选择篇目</option>
                  <option v-for="a in articles" :key="a.id" :value="a.id">{{ a.title }}</option>
                </select>
              </label>
              <label class="modal__field">
                <span class="modal__label">句子</span>
                <select v-model="clozeForm.sentence_id" class="modal__input">
                  <option :value="undefined">请选择句子</option>
                  <option v-for="s in sentences" :key="s.id" :value="s.id">{{ sentenceText(s.id) }}</option>
                </select>
              </label>
              <div class="modal__row">
                <label class="modal__field">
                  <span class="modal__label">挖空类型</span>
                  <select v-model="clozeForm.cloze_type" class="modal__input">
                    <option v-for="t in clozeTypeOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
                  </select>
                </label>
                <label class="modal__field">
                  <span class="modal__label">位置</span>
                  <input v-model="clozeForm.position" class="modal__input" type="text" placeholder="如 3,7,12（可选）" />
                </label>
              </div>
              <label class="modal__field">
                <span class="modal__label">挖空答案</span>
                <input v-model="clozeForm.answer" class="modal__input" type="text" placeholder="挖空处答案" />
              </label>
              <label class="modal__field">
                <span class="modal__label">提示（可选）</span>
                <input v-model="clozeForm.hint" class="modal__input" type="text" placeholder="提示文案" />
              </label>
              <div class="modal__actions">
                <button type="button" class="modal__btn" @click="closeModal">取消</button>
                <button type="submit" class="modal__btn modal__btn--primary">保存</button>
              </div>
            </form>
          </div>
        </div>
      </Transition>
    </Teleport>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
.pub {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg-secondary);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* 顶部 */
.pub__header {
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-sm);
}

.pub__brand {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.pub__seal {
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

.pub__brand-text {
  min-width: 0;
}

.pub__title {
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
}

.pub__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 面板 */
.pub__panel {
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.pub__tabs {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-md);
  flex-wrap: wrap;
}

.pub__tab {
  padding: var(--spacing-xs) var(--spacing-lg);
  font-size: 14px;
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-full);
  background: var(--color-bg);
  transition: color 0.2s, border-color 0.2s, background 0.2s;
}

.pub__tab--active {
  color: var(--color-text-inverse);
  background: var(--color-danger);
  border-color: var(--color-danger);
}

.pub__new {
  margin-left: auto;
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 13px;
  color: var(--color-text-inverse);
  background: var(--color-primary);
  border-radius: var(--radius-md);
  transition: opacity 0.2s;
}

.pub__new:hover {
  opacity: 0.85;
}

/* 列表 */
.pub__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.pub__bankbar {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-xs);
}

.pub__bank-select {
  height: 36px;
  min-width: 180px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 13px;
  color: var(--color-text);
  background: var(--color-bg);
}

.pub__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
}

.pub__item--multi {
  align-items: flex-start;
}

.pub__item-main {
  flex: 1;
  min-width: 0;
}

.pub__item-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text);
}

.pub__item-pos {
  margin-left: var(--spacing-xs);
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-secondary);
}

.pub__item-unit {
  margin-left: var(--spacing-xs);
  font-size: 11px;
  color: var(--color-primary);
}

.pub__item-sub {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.pub__item-desc {
  margin-top: var(--spacing-xs);
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

.pub__item-actions {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  flex-shrink: 0;
}

.pub__badge {
  flex-shrink: 0;
  padding: 2px var(--spacing-sm);
  font-size: 11px;
  border-radius: var(--radius-full);
}

.pub__badge--ok {
  color: var(--color-success);
  background: var(--color-bg);
  border: 1px solid var(--color-success);
}

.pub__badge--off {
  color: var(--color-text-placeholder);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
}

.pub__act {
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 12px;
  color: var(--color-danger);
  border: 1px solid var(--color-danger);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: background 0.2s, color 0.2s;
}

.pub__act:hover {
  background: var(--color-danger);
  color: var(--color-text-inverse);
}

.pub__empty {
  padding: var(--spacing-xl);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
}

/* 弹窗 */
.modal__mask {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--spacing-md);
  background: rgba(17, 24, 39, 0.45);
  z-index: 9000;
}

.modal__card {
  width: 100%;
  max-width: 460px;
  max-height: 90vh;
  overflow-y: auto;
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-lg);
}

.modal__title {
  font-size: 17px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
  text-align: center;
  margin-bottom: var(--spacing-lg);
}

.modal__form {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.modal__row {
  display: flex;
  gap: var(--spacing-md);
}

.modal__row .modal__field {
  flex: 1;
}

.modal__field {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.modal__label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.modal__input {
  width: 100%;
  height: 40px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg);
  transition: border-color 0.2s;
}

.modal__textarea {
  width: 100%;
  padding: var(--spacing-sm) var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg);
  resize: vertical;
  font-family: inherit;
}

.modal__input::placeholder,
.modal__textarea::placeholder {
  color: var(--color-text-placeholder);
}

.modal__file {
  width: 100%;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.modal__file-tip {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-success);
}

.modal__input:focus,
.modal__textarea:focus {
  outline: none;
  border-color: var(--color-danger);
}

.modal__options {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--spacing-sm);
}

/* 多义项编辑 */
.mean {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-sm);
}

.mean__card {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
  padding: var(--spacing-md);
  border: 1px solid var(--color-divider);
  border-radius: var(--radius-md);
  background: var(--color-bg-secondary);
}

.mean__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.mean__index {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-danger);
}

.mean__remove {
  padding: 2px var(--spacing-sm);
  font-size: 12px;
  color: var(--color-text-placeholder);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: color 0.2s, border-color 0.2s;
}

.mean__remove:hover:not(:disabled) {
  color: var(--color-danger);
  border-color: var(--color-danger);
}

.mean__remove:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.mean__add {
  align-self: flex-start;
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 13px;
  color: var(--color-danger);
  border: 1px dashed var(--color-danger);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  opacity: 0.85;
  transition: background 0.2s, color 0.2s, opacity 0.2s;
}

.mean__add:hover {
  background: var(--color-danger);
  color: var(--color-text-inverse);
  opacity: 1;
}

.modal__opt {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.modal__opt-key {
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: var(--color-text-inverse);
  background: var(--color-danger);
  border-radius: var(--radius-full);
}

.modal__opt .modal__input {
  height: 36px;
}

.modal__actions {
  display: flex;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-sm);
}

.modal__btn {
  flex: 1;
  height: 42px;
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: background 0.2s;
}

.modal__btn--primary {
  color: var(--color-text-inverse);
  background: var(--color-danger);
  border-color: var(--color-danger);
}

.modal-fade-enter-active,
.modal-fade-leave-active {
  transition: opacity 0.2s;
}

.modal-fade-enter-from,
.modal-fade-leave-to {
  opacity: 0;
}

@media (max-width: 480px) {
  .modal__row,
  .modal__options {
    grid-template-columns: 1fr;
  }
  .modal__row {
    flex-direction: column;
  }
}
</style>
