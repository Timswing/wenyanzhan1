<script setup lang="ts">
// A-25 数据导出（对接后端 /teacher/export/* 真实 CSV 生成与文件下载）
import { ref, computed, onMounted } from 'vue'
import {
  EXPORT_TYPES,
  createExportTask,
  getExportTasks,
  downloadExportFile,
  triggerDownload,
  type ExportJob,
} from '@/api/export'
import { getClasses } from '@/api/class'
import type { ClassInfo } from '@/types/class'
import Toast from '@/components/Toast.vue'

// 任务列表（后端按 id 倒序返回）
const tasks = ref<ExportJob[]>([])
const loading = ref(false)

// 可选类型
const typeOptions: string[] = [...EXPORT_TYPES]

// 班级下拉（范围）：全部班级 + 教师自己的班级
const classList = ref<ClassInfo[]>([])
const scopeOptions = computed(() => [
  { id: 'all', name: '全部班级' },
  ...classList.value.map((c) => ({ id: String(c.id), name: c.name })),
])

const newType = ref<string>('班级成绩')
const newScope = ref<string>('all')
const creating = ref(false)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

// ========== 加载 ==========
async function loadClasses(): Promise<void> {
  try {
    const res = await getClasses({ status: 'all' })
    classList.value = res.data ?? []
  } catch {
    classList.value = []
  }
}

async function loadTasks(): Promise<void> {
  loading.value = true
  try {
    const res = await getExportTasks()
    tasks.value = res.data ?? []
  } catch {
    tasks.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadClasses()
  loadTasks()
})

// ========== 新建导出任务（后端同步生成 CSV） ==========
async function onCreate(): Promise<void> {
  if (creating.value) return
  creating.value = true
  try {
    await createExportTask(newType.value, newScope.value)
    showToast('success', '导出完成，可下载')
    // 刷新列表以展示后端生成好的任务与文件信息
    await loadTasks()
  } catch (e) {
    const msg =
      e && typeof e === 'object' && 'message' in e && typeof e.message === 'string'
        ? e.message
        : '导出失败，请稍后重试'
    showToast('error', msg)
  } finally {
    creating.value = false
  }
}

// ========== 状态辅助 ==========
function statusText(s: ExportJob['status']): string {
  return s === 'success' ? '已完成' : s === 'processing' ? '生成中' : '失败'
}

function statusClass(s: ExportJob['status']): string {
  return s === 'success'
    ? 'exp__status--ok'
    : s === 'processing'
      ? 'exp__status--run'
      : 'exp__status--fail'
}

// ========== 下载（真实 CSV 文件流） ==========
async function onDownload(task: ExportJob): Promise<void> {
  if (task.status !== 'success') {
    showToast('warning', `${statusText(task.status)}的任务暂不可下载`)
    return
  }
  try {
    const { blob, filename } = await downloadExportFile(task.id)
    triggerDownload(blob, filename)
    showToast('success', `已开始下载：${filename}`)
  } catch {
    showToast('error', '文件下载失败，请稍后重试')
  }
}
</script>

<template>
  <div class="exp">
    <!-- 顶部 -->
    <header class="exp__header">
      <div class="exp__brand">
        <div class="exp__seal" aria-hidden="true">出</div>
        <div class="exp__brand-text">
          <h1 class="exp__title">数据导出</h1>
          <p class="exp__sub">共 {{ tasks.length }} 个任务 · 后端生成的 CSV 数据文件</p>
        </div>
      </div>
    </header>

    <!-- 新建导出 -->
    <section class="exp__panel">
      <h2 class="exp__panel-title">新建导出任务</h2>
      <div class="exp__form">
        <label class="exp__field">
          <span class="exp__label">导出类型</span>
          <select v-model="newType" class="exp__select">
            <option v-for="t in typeOptions" :key="t" :value="t">{{ t }}</option>
          </select>
        </label>
        <label class="exp__field">
          <span class="exp__label">导出范围</span>
          <select v-model="newScope" class="exp__select">
            <option v-for="s in scopeOptions" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </label>
        <button
          class="exp__submit"
          type="button"
          :disabled="creating"
          @click="onCreate"
        >
          {{ creating ? '生成中...' : '开始导出' }}
        </button>
      </div>
    </section>

    <!-- 导出列表 -->
    <section class="exp__panel">
      <div class="exp__panel-head">
        <h2 class="exp__panel-title">导出列表</h2>
      </div>
      <div class="exp__table">
        <div class="exp__thead">
          <span>类型</span>
          <span>范围</span>
          <span>状态</span>
          <span>行数</span>
          <span>大小</span>
          <span>生成时间</span>
          <span>操作</span>
        </div>
        <div v-if="!tasks.length" class="exp__empty">暂无导出任务</div>
        <div v-for="t in tasks" :key="t.id" class="exp__trow">
          <span class="exp__cell-type">{{ t.type }}</span>
          <span class="exp__cell-scope">{{ t.scope }}</span>
          <span class="exp__status" :class="statusClass(t.status)">{{ statusText(t.status) }}</span>
          <span>{{ t.rows || '-' }}</span>
          <span>{{ t.size }}</span>
          <span class="exp__cell-time">{{ t.created_at }}</span>
          <span>
            <button
              class="exp__dl"
              type="button"
              :disabled="t.status !== 'success'"
              @click="onDownload(t)"
            >
              下载
            </button>
          </span>
        </div>
      </div>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
.exp {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg-secondary);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* 顶部 */
.exp__header {
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-sm);
}

.exp__brand {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.exp__seal {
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

.exp__brand-text {
  min-width: 0;
}

.exp__title {
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
}

.exp__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 面板 */
.exp__panel {
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.exp__panel-head {
  margin-bottom: var(--spacing-md);
}

.exp__panel-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
  margin-bottom: var(--spacing-md);
}

.exp__panel-title::before {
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

/* 新建表单 */
.exp__form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--spacing-md);
}

.exp__field {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.exp__label {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.exp__select {
  height: 40px;
  min-width: 160px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text);
  background: var(--color-bg);
}

.exp__select:focus {
  outline: none;
  border-color: var(--color-danger);
}

.exp__submit {
  height: 40px;
  padding: 0 var(--spacing-lg);
  font-size: 14px;
  color: var(--color-text-inverse);
  background: var(--color-danger);
  border-radius: var(--radius-md);
  transition: opacity 0.2s;
}

.exp__submit:hover:not(:disabled) {
  opacity: 0.85;
}

.exp__submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 表格 */
.exp__table {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
  overflow-x: auto;
}

.exp__thead,
.exp__trow {
  display: grid;
  grid-template-columns: 1.2fr 2fr 0.9fr 0.7fr 0.8fr 1.4fr 0.8fr;
  gap: var(--spacing-sm);
  align-items: center;
  padding: var(--spacing-sm) var(--spacing-md);
  min-width: 640px;
}

.exp__thead {
  font-size: 12px;
  color: var(--color-text-secondary);
  background: var(--color-bg-secondary);
  border-radius: var(--radius-md);
}

.exp__trow {
  font-size: 13px;
  color: var(--color-text);
  border-bottom: 1px solid var(--color-divider);
}

.exp__cell-type {
  font-weight: 600;
}

.exp__cell-scope {
  color: var(--color-text-secondary);
}

.exp__cell-time {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.exp__status {
  font-size: 12px;
  padding: 2px var(--spacing-sm);
  border-radius: var(--radius-full);
  text-align: center;
}

.exp__status--ok {
  color: var(--color-success);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-success);
}

.exp__status--run {
  color: var(--color-warning);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-warning);
}

.exp__status--fail {
  color: var(--color-text-placeholder);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
}

.exp__dl {
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 12px;
  color: var(--color-danger);
  border: 1px solid var(--color-danger);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: background 0.2s, color 0.2s;
}

.exp__dl:hover:not(:disabled) {
  background: var(--color-danger);
  color: var(--color-text-inverse);
}

.exp__dl:disabled {
  color: var(--color-text-placeholder);
  border-color: var(--color-border);
  cursor: not-allowed;
}

.exp__empty {
  padding: var(--spacing-xl);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
}

@media (max-width: 640px) {
  .exp__form {
    flex-direction: column;
    align-items: stretch;
  }
  .exp__select {
    width: 100%;
  }
}
</style>
