<script setup lang="ts">
// A-15 错题本（对接 /wrong-questions/list 列表 + 移除 + 标记巩固）
// 后端 LEFT JOIN 题目表返回 question_content + options，直接渲染，不再二次请求
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getWrongQuestions, deleteWrongQuestion, consolidateWrongQuestion } from '@/api/wrong'
import type { WrongQuestion } from '@/types/wrong'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import Toast from '@/components/Toast.vue'

const router = useRouter()

const questions = ref<WrongQuestion[]>([])
const loading = ref(true)
const deletingId = ref<number | null>(null)
const consolidatingId = ref<number | null>(null)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

async function loadQuestions(): Promise<void> {
  loading.value = true
  try {
    const res = await getWrongQuestions()
    questions.value = res.data ?? []
  } catch {
    questions.value = []
  } finally {
    loading.value = false
  }
}

async function onRemove(q: WrongQuestion): Promise<void> {
  deletingId.value = q.id
  try {
    await deleteWrongQuestion(q.id)
    questions.value = questions.value.filter((x) => x.id !== q.id)
    showToast('success', '已移除该错题')
  } catch {
    showToast('error', '移除失败，请稍后重试')
  } finally {
    deletingId.value = null
  }
}

async function onConsolidate(q: WrongQuestion): Promise<void> {
  consolidatingId.value = q.id
  try {
    // TODO: 接入真实巩固计数算法（后端骨架仅更新标记）
    const target = !q.is_consolidated
    await consolidateWrongQuestion(q.id, target)
    q.is_consolidated = target
    showToast('success', target ? '已标记为已巩固' : '已取消巩固标记')
  } catch {
    showToast('error', '操作失败，请稍后重试')
  } finally {
    consolidatingId.value = null
  }
}

function onBack(): void {
  router.push('/student/dashboard')
}

onMounted(loadQuestions)
</script>

<template>
  <div class="wrong-page">
    <header class="wrong-page__header">
      <button class="wrong-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <h1 class="wrong-page__title">错题本</h1>
      <div class="wrong-page__seal" aria-hidden="true">错</div>
    </header>

    <section class="wrong-page__panel">
      <div v-if="loading" class="wrong-page__center">
        <LoadingSpinner :size="28" tip="加载错题..." />
      </div>
      <EmptyState
        v-else-if="!questions.length"
        icon="🎉"
        title="暂无错题"
        description="答错的题目会自动收录到这里"
      />
      <ul v-else class="wrong-page__list">
        <li
          v-for="q in questions"
          :key="q.id"
          class="wrong-page__card"
          :class="{ 'wrong-page__card--consolidated': q.is_consolidated }"
        >
          <div class="wrong-page__card-head">
            <span v-if="q.is_consolidated" class="wrong-page__badge">已巩固</span>
            <span class="wrong-page__count">答错 {{ q.correct_count }} 次</span>
          </div>

          <p class="wrong-page__content">{{ q.question_content }}</p>

          <ul class="wrong-page__options">
            <li
              v-for="opt in q.options"
              :key="opt.key"
              class="wrong-page__option"
            >
              <span class="wrong-page__option-key">{{ opt.key }}</span>
              <span class="wrong-page__option-text">{{ opt.text }}</span>
            </li>
          </ul>

          <p v-if="q.analysis" class="wrong-page__analysis">{{ q.analysis }}</p>

          <div class="wrong-page__actions">
            <button
              class="wrong-page__consolidate-btn"
              type="button"
              :disabled="consolidatingId === q.id"
              @click="onConsolidate(q)"
            >
              {{ consolidatingId === q.id ? '处理中...' : q.is_consolidated ? '取消巩固' : '标记巩固' }}
            </button>
            <button
              class="wrong-page__remove-btn"
              type="button"
              :disabled="deletingId === q.id"
              @click="onRemove(q)"
            >
              {{ deletingId === q.id ? '移除中...' : '移除' }}
            </button>
          </div>
        </li>
      </ul>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：与 WordsView 一致的浅青配色 */
.wrong-page {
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
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  color: var(--guo-ink);
}

.wrong-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.wrong-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.wrong-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.wrong-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.wrong-page__seal {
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

.wrong-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.wrong-page__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

.wrong-page__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.wrong-page__card {
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.25);
}

.wrong-page__card--consolidated {
  opacity: 0.7;
  background: var(--guo-cyan-light);
}

.wrong-page__card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-sm);
}

.wrong-page__badge {
  font-size: 11px;
  padding: 1px 8px;
  border-radius: var(--radius-sm);
  color: #4f8f80;
  background: #dff0ec;
  border: 1px solid #4f8f80;
}

.wrong-page__count {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.wrong-page__content {
  font-family: var(--guo-brush);
  font-size: 16px;
  color: var(--guo-ink);
  line-height: 1.7;
  margin-bottom: var(--spacing-sm);
}

.wrong-page__options {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
  margin-bottom: var(--spacing-sm);
}

.wrong-page__option {
  display: flex;
  align-items: flex-start;
  gap: var(--spacing-sm);
  font-size: 14px;
  color: var(--guo-ink-light);
  line-height: 1.6;
}

.wrong-page__option-key {
  flex-shrink: 0;
  width: 20px;
  font-family: var(--guo-brush);
  color: var(--guo-cyan-dark);
}

.wrong-page__analysis {
  padding: var(--spacing-sm) var(--spacing-md);
  background: var(--guo-beige-light);
  border-left: 3px solid var(--guo-cyan);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  font-size: 13px;
  color: var(--guo-ink-light);
  line-height: 1.6;
  margin-bottom: var(--spacing-sm);
}

.wrong-page__actions {
  display: flex;
  gap: var(--spacing-sm);
}

.wrong-page__consolidate-btn {
  flex: 1;
  padding: var(--spacing-sm) 0;
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 13px;
  transition: background 0.2s, opacity 0.2s;
}

.wrong-page__consolidate-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.wrong-page__consolidate-btn:disabled,
.wrong-page__remove-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.wrong-page__remove-btn {
  flex: 1;
  padding: var(--spacing-sm) 0;
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-seal);
  color: var(--guo-seal);
  font-size: 13px;
  transition: background 0.2s;
}

.wrong-page__remove-btn:hover:not(:disabled) {
  background: #f6e3de;
}

@media (min-width: 430px) {
  .wrong-page__title {
    letter-spacing: 6px;
  }
}
</style>