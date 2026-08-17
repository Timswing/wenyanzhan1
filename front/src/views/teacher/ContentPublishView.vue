<script setup lang="ts">
// A-26 内容发布管理
// 篇目 / 词条：真实接口（/articles、/words、/word-meanings）；题库：@/mock/data 本地模拟（后端未提供教师题库 CRUD）
import { ref, onMounted } from 'vue'
import { mockQuizBank } from '@/mock/data'
import type { MockQuizQuestion } from '@/mock/data'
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
import Toast from '@/components/Toast.vue'

type TabKey = 'article' | 'word' | 'quiz'
type QuizType = MockQuizQuestion['question_type']

const tabs: { key: TabKey; label: string }[] = [
  { key: 'article', label: '篇目' },
  { key: 'word', label: '词条' },
  { key: 'quiz', label: '题库' },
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

// 数据（本地副本，支持 CRUD）
const quizzes = ref<MockQuizQuestion[]>([...mockQuizBank])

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

// ===== 题库表单 =====
const quizTypeOptions: { value: QuizType; label: string }[] = [
  { value: 'meaning', label: '词义辨析' },
  { value: 'context', label: '语境理解' },
  { value: 'function', label: '用法判断' },
]
const quizForm = ref({
  stem: '',
  question_type: 'meaning' as QuizType,
  unit_id: 1,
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
    question_type: 'meaning',
    unit_id: units.value[0]?.id ?? 1,
    optionA: '',
    optionB: '',
    optionC: '',
    optionD: '',
    correct: 'A',
    explanation: '',
  }
}

function quizTypeLabel(t: QuizType): string {
  return quizTypeOptions.find((o) => o.value === t)?.label ?? t
}

function submitQuiz(): void {
  const f = quizForm.value
  if (!f.stem.trim()) {
    showToast('warning', '请输入题干')
    return
  }
  if (!f.optionA.trim() || !f.optionB.trim()) {
    showToast('warning', '至少填写 A、B 两个选项')
    return
  }
  const optionVals = [f.optionA, f.optionB, f.optionC, f.optionD]
  const correctIdx = ['A', 'B', 'C', 'D'].indexOf(f.correct)
  if (correctIdx < 0 || !optionVals[correctIdx].trim()) {
    showToast('warning', '正确答案对应的选项不能为空')
    return
  }
  const id = quizzes.value.length ? Math.max(...quizzes.value.map((q) => q.id)) + 1 : 1
  const options = [
    { key: 'A', text: f.optionA.trim() },
    { key: 'B', text: f.optionB.trim() },
    { key: 'C', text: f.optionC.trim() },
    { key: 'D', text: f.optionD.trim() },
  ].filter((o) => o.text)
  quizzes.value.unshift({
    id,
    question_type: f.question_type,
    unit_id: f.unit_id,
    stem: f.stem.trim(),
    options,
    correct_answer: f.correct,
    explanation: f.explanation.trim(),
  })
  closeModal()
  showToast('success', '题目已发布')
}

// ===== 打开/提交（按当前 tab 分发） =====
function openCreate(): void {
  if (activeTab.value === 'article') resetArticle()
  else if (activeTab.value === 'word') resetWord()
  else resetQuiz()
  modalVisible.value = true
}

function submitCreate(): void {
  if (activeTab.value === 'article') submitArticle()
  else if (activeTab.value === 'word') submitWord()
  else submitQuiz()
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
          <p class="pub__sub">篇目 / 词条真实数据 · 题库本地模拟</p>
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
        <button class="pub__new" type="button" @click="openCreate">+ 新建{{ tabs.find((t) => t.key === activeTab)?.label }}</button>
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

      <!-- 题库列表 -->
      <div v-else class="pub__list">
        <div v-for="q in quizzes" :key="q.id" class="pub__item pub__item--multi">
          <div class="pub__item-main">
            <p class="pub__item-title">{{ q.stem }}</p>
            <p class="pub__item-sub">
              {{ quizTypeLabel(q.question_type) }} · {{ unitName(q.unit_id) }} · 正确答案 {{ q.correct_answer }}
            </p>
            <p class="pub__item-desc">{{ q.explanation || '暂无解析' }}</p>
          </div>
          <span class="pub__badge pub__badge--ok">已发布</span>
        </div>
        <p v-if="!quizzes.length" class="pub__empty">暂无题目</p>
      </div>
    </section>

    <!-- 新建弹窗 -->
    <Teleport to="body">
      <Transition name="modal-fade">
        <div v-if="modalVisible" class="modal__mask" @click.self="closeModal">
          <div class="modal__card">
            <h3 class="modal__title">新建{{ tabs.find((t) => t.key === activeTab)?.label }}</h3>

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

            <!-- 题库表单 -->
            <form v-else class="modal__form" @submit.prevent="submitCreate">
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
                  <span class="modal__label">所属单元</span>
                  <select v-model="quizForm.unit_id" class="modal__input">
                    <option v-for="u in units" :key="u.id" :value="u.id">{{ u.name }}</option>
                  </select>
                </label>
              </div>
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
