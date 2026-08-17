<script setup lang="ts">
// A-16 复习任务（对接 /review/tasks 列表 + 刷新 + 完成）
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getReviewTasks, refreshReviewTasks, answerReviewTask } from '@/api/review'
import type { ReviewTask, ReviewTaskStatus } from '@/types/review'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import Toast from '@/components/Toast.vue'

const router = useRouter()

const tasks = ref<ReviewTask[]>([])
const loading = ref(true)
const refreshing = ref(false)
const completingId = ref<number | null>(null)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

async function loadTasks(): Promise<void> {
  loading.value = true
  try {
    const res = await getReviewTasks()
    tasks.value = res.data ?? []
  } catch {
    tasks.value = []
  } finally {
    loading.value = false
  }
}

async function onRefresh(): Promise<void> {
  refreshing.value = true
  try {
    // TODO: 接入真实算法结果（后端骨架取占位任务）
    const res = await refreshReviewTasks()
    tasks.value = res.data ?? []
    showToast('success', '已刷新今日复习任务')
  } catch {
    showToast('error', '刷新失败，请稍后重试')
  } finally {
    refreshing.value = false
  }
}

async function onComplete(task: ReviewTask): Promise<void> {
  completingId.value = task.id
  try {
    await answerReviewTask(task.id, { correct: true })
    task.status = 'completed'
    showToast('success', '已完成本任务')
  } catch {
    showToast('error', '操作失败，请稍后重试')
  } finally {
    completingId.value = null
  }
}

function statusLabel(status: number | ReviewTaskStatus): string {
  const map: Record<ReviewTaskStatus, string> = {
    pending: '待复习',
    completed: '已完成',
    expired: '已过期',
    cancelled: '已取消',
  }
  return map[status as ReviewTaskStatus] ?? String(status)
}

function onBack(): void {
  router.push('/student/dashboard')
}

onMounted(loadTasks)
</script>

<template>
  <div class="review-page">
    <header class="review-page__header">
      <button class="review-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <h1 class="review-page__title">复习任务</h1>
      <div class="review-page__seal" aria-hidden="true">温</div>
    </header>

    <section class="review-page__panel">
      <div v-if="loading" class="review-page__center">
        <LoadingSpinner :size="28" tip="加载复习任务..." />
      </div>
      <EmptyState
        v-else-if="!tasks.length"
        icon="📦"
        title="暂无复习任务"
        description="今日没有待复习的内容，可点击下方刷新生成"
      >
        <button
          class="review-page__refresh-btn"
          type="button"
          :disabled="refreshing"
          @click="onRefresh"
        >
          {{ refreshing ? '刷新中...' : '刷新任务' }}
        </button>
      </EmptyState>
      <template v-else>
        <ul class="review-page__list">
          <li
            v-for="task in tasks"
            :key="task.id"
            class="review-page__card"
            :class="{ 'review-page__card--completed': task.status === 'completed' }"
          >
            <div class="review-page__card-head">
              <span
                class="review-page__status"
                :class="`review-page__status--${task.status}`"
              >{{ statusLabel(task.status) }}</span>
            </div>
            <p class="review-page__content">{{ task.content }}</p>
            <div class="review-page__card-foot">
              <span v-if="task.interval_days" class="review-page__meta">间隔 {{ task.interval_days }} 天</span>
              <span v-if="task.next_review_at" class="review-page__meta">
                下次复习 {{ new Date(task.next_review_at).toLocaleDateString() }}
              </span>
              <button
                v-if="task.status === 'pending'"
                class="review-page__done-btn"
                type="button"
                :disabled="completingId === task.id"
                @click="onComplete(task)"
              >
                {{ completingId === task.id ? '处理中...' : '已完成' }}
              </button>
            </div>
          </li>
        </ul>

        <button
          class="review-page__refresh-btn review-page__refresh-btn--bottom"
          type="button"
          :disabled="refreshing"
          @click="onRefresh"
        >
          {{ refreshing ? '刷新中...' : '刷新任务' }}
        </button>
      </template>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：与 WordsView 一致的浅青配色 */
.review-page {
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

.review-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.review-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.review-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.review-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.review-page__seal {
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

.review-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.review-page__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

.review-page__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.review-page__card {
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.25);
}

.review-page__card--completed {
  opacity: 0.6;
  background: var(--guo-cyan-light);
}

.review-page__card-head {
  margin-bottom: var(--spacing-xs);
}

.review-page__status {
  display: inline-block;
  font-size: 12px;
  padding: 1px 8px;
  border-radius: var(--radius-sm);
}

.review-page__status--pending {
  color: var(--guo-cyan-dark);
  background: var(--guo-cyan-light);
  border: 1px solid var(--guo-cyan);
}

.review-page__status--completed {
  color: #4f8f80;
  background: #dff0ec;
}

.review-page__status--expired {
  color: var(--guo-seal);
  background: #f6e3de;
}

.review-page__status--cancelled {
  color: var(--guo-ink-light);
  background: var(--guo-beige-light);
}

.review-page__content {
  font-family: var(--guo-brush);
  font-size: 16px;
  color: var(--guo-ink);
  line-height: 1.6;
  margin-bottom: var(--spacing-sm);
}

.review-page__card-foot {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.review-page__meta {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.review-page__done-btn {
  margin-left: auto;
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 13px;
  transition: background 0.2s, opacity 0.2s;
}

.review-page__done-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.review-page__done-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.review-page__refresh-btn {
  padding: var(--spacing-sm) var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 14px;
  transition: background 0.2s, opacity 0.2s;
}

.review-page__refresh-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.review-page__refresh-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.review-page__refresh-btn--bottom {
  width: 100%;
  height: 46px;
  margin-top: var(--spacing-lg);
  font-family: var(--guo-brush);
  font-size: 15px;
  letter-spacing: 2px;
}

@media (min-width: 430px) {
  .review-page__title {
    letter-spacing: 6px;
  }
}
</style>