<script setup lang="ts">
// A-21 班级管理（对接真实 /teacher/classes 接口）
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  getClasses,
  createClass,
  rotateClassCode,
  getClassStudents,
  resetStudentPassword,
  updateClass,
} from '@/api/class'
import type { ClassInfo, ClassStudent } from '@/types/class'
import EmptyState from '@/components/EmptyState.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import Toast from '@/components/Toast.vue'

const router = useRouter()

const classes = ref<ClassInfo[]>([])
const loading = ref(true)
const creating = ref(false)
const newClassName = ref('')

// 学生名单：expandedId 记录展开的班级，studentsMap 缓存各班级名单
const expandedId = ref<number | null>(null)
const studentsMap = ref<Record<number, ClassStudent[]>>({})
const studentsLoading = ref(false)
const busyId = ref<number | null>(null)

// ========== Toast ==========
const toastVisible = ref(false)
const toastType = ref<'success' | 'info' | 'warning' | 'error'>('info')
const toastMessage = ref('')

function showToast(type: typeof toastType.value, message: string): void {
  toastType.value = type
  toastMessage.value = message
  toastVisible.value = true
}

async function loadClasses(): Promise<void> {
  loading.value = true
  try {
    const res = await getClasses()
    classes.value = res.data ?? []
  } catch {
    classes.value = []
  } finally {
    loading.value = false
  }
}

async function onCreateClass(): Promise<void> {
  const name = newClassName.value.trim()
  if (!name) {
    showToast('warning', '请输入班级名称')
    return
  }
  creating.value = true
  try {
    await createClass({ name })
    showToast('success', '班级创建成功')
    newClassName.value = ''
    await loadClasses()
  } catch {
    showToast('error', '创建失败，请稍后重试')
  } finally {
    creating.value = false
  }
}

async function onRotateCode(c: ClassInfo): Promise<void> {
  try {
    const res = await rotateClassCode(c.id)
    c.class_code = res.data ?? c.class_code
    c.status = 'active'
    showToast('success', '班级码已轮换')
  } catch {
    showToast('error', '轮换失败，请稍后重试')
  }
}

/** 启停班级码（PATCH status） */
async function onToggleStatus(c: ClassInfo): Promise<void> {
  if (busyId.value !== null) return
  busyId.value = c.id
  const target = c.status === 'active' ? 'inactive' : 'active'
  try {
    await updateClass(c.id, { status: target })
    c.status = target
    showToast('success', target === 'active' ? '班级已启用' : '班级已停用')
  } catch {
    showToast('error', '操作失败，请稍后重试')
  } finally {
    busyId.value = null
  }
}

/** 展开/收起学生名单（首次展开时懒加载） */
async function onToggleStudents(c: ClassInfo): Promise<void> {
  if (expandedId.value === c.id) {
    expandedId.value = null
    return
  }
  expandedId.value = c.id
  if (studentsMap.value[c.id]) return
  studentsLoading.value = true
  try {
    const res = await getClassStudents(c.id)
    studentsMap.value[c.id] = res.data ?? []
  } catch {
    studentsMap.value[c.id] = []
  } finally {
    studentsLoading.value = false
  }
}

/** 重置学生密码为默认值 */
async function onResetPassword(c: ClassInfo, s: ClassStudent): Promise<void> {
  if (busyId.value !== null) return
  busyId.value = s.student_id
  try {
    const res = await resetStudentPassword(c.id, s.student_id)
    const pwd = res.data ?? '123456'
    showToast('success', `${s.name} 密码已重置为 ${pwd}`)
  } catch {
    showToast('error', '重置失败，请稍后重试')
  } finally {
    busyId.value = null
  }
}

// 教师端首页无上级页面，返回按历史后退；勿再推自身路径污染历史栈
function onBack(): void {
  router.back()
}

onMounted(loadClasses)
</script>

<template>
  <div class="classes-page">
    <header class="classes-page__header">
      <button class="classes-page__back" type="button" aria-label="返回" @click="onBack">←</button>
      <h1 class="classes-page__title">班级管理</h1>
      <div class="classes-page__seal" aria-hidden="true">班</div>
    </header>

    <!-- 新建班级 -->
    <section class="classes-page__panel classes-page__create">
      <form class="classes-page__create-form" @submit.prevent="onCreateClass">
        <input
          v-model="newClassName"
          class="classes-page__create-input"
          type="text"
          placeholder="输入新班级名称"
          autocomplete="off"
        />
        <button
          class="classes-page__create-btn"
          type="submit"
          :disabled="creating"
        >
          {{ creating ? '创建中...' : '新建班级' }}
        </button>
      </form>
    </section>

    <!-- 班级列表 -->
    <section class="classes-page__panel">
      <div v-if="loading" class="classes-page__center">
        <LoadingSpinner :size="28" tip="加载班级..." />
      </div>
      <EmptyState
        v-else-if="!classes.length"
        icon="🏫"
        title="暂无班级"
        description="点击上方「新建班级」创建第一个班级"
      />
      <ul v-else class="classes-page__list">
        <li
          v-for="c in classes"
          :key="c.id"
          class="classes-page__card"
        >
          <div class="classes-page__card-main" @click="onToggleStudents(c)">
            <h2 class="classes-page__card-name">{{ c.name }}</h2>
            <p class="classes-page__card-meta">
              班级码：{{ c.class_code }} ·
              <span :class="['classes-page__status', c.status === 'active' ? 'is-active' : 'is-inactive']">
                {{ c.status === 'active' ? '生效中' : '已停用' }}
              </span>
              · {{ c.student_count }} 名学生
            </p>
          </div>
          <div class="classes-page__card-actions">
            <button
              class="classes-page__mini-btn"
              type="button"
              :disabled="busyId !== null"
              @click="onToggleStatus(c)"
            >
              {{ c.status === 'active' ? '停用' : '启用' }}
            </button>
            <button
              class="classes-page__mini-btn"
              type="button"
              @click="onRotateCode(c)"
            >
              轮换班级码
            </button>
          </div>

          <!-- 学生名单（展开） -->
          <div v-if="expandedId === c.id" class="classes-page__students">
            <div v-if="studentsLoading" class="classes-page__center">
              <LoadingSpinner :size="22" tip="加载名单..." />
            </div>
            <p v-else-if="!studentsMap[c.id]?.length" class="classes-page__students-empty">
              暂无在籍学生
            </p>
            <ul v-else class="classes-page__students-list">
              <li
                v-for="s in studentsMap[c.id]"
                :key="s.student_id"
                class="classes-page__student"
              >
                <span class="classes-page__student-name">{{ s.name }}</span>
                <span class="classes-page__student-no">{{ s.student_number }}</span>
                <button
                  class="classes-page__reset-btn"
                  type="button"
                  :disabled="busyId !== null"
                  @click="onResetPassword(c, s)"
                >
                  {{ busyId === s.student_id ? '重置中...' : '重置密码' }}
                </button>
              </li>
            </ul>
          </div>
        </li>
      </ul>
    </section>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" />
  </div>
</template>

<style scoped>
/* 国风局部样式：与 WordsView 一致的浅青配色 */
.classes-page {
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

.classes-page__header {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.classes-page__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.classes-page__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.classes-page__title {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.classes-page__seal {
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

.classes-page__panel {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.classes-page__center {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}

.classes-page__create-form {
  display: flex;
  gap: var(--spacing-sm);
}

.classes-page__create-input {
  flex: 1;
  height: 44px;
  padding: 0 var(--spacing-md);
  border: 1px solid var(--guo-cyan);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--guo-ink);
  background: var(--guo-beige);
  transition: border-color 0.2s;
}

.classes-page__create-input::placeholder {
  color: var(--guo-ink-light);
  opacity: 0.6;
}

.classes-page__create-input:focus {
  outline: none;
  border-color: var(--guo-cyan-dark);
}

.classes-page__create-btn {
  flex-shrink: 0;
  padding: 0 var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: 14px;
  letter-spacing: 1px;
  transition: background 0.2s, opacity 0.2s;
}

.classes-page__create-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.classes-page__create-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.classes-page__list {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.classes-page__card {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--spacing-sm) var(--spacing-md);
  padding: var(--spacing-md);
  background: var(--guo-beige);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(107, 168, 154, 0.25);
}

.classes-page__card-main {
  flex: 1;
  min-width: 0;
  cursor: pointer;
}

.classes-page__card-name {
  font-family: var(--guo-brush);
  font-size: 17px;
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 2px;
  margin-bottom: var(--spacing-xs);
}

.classes-page__card-meta {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.classes-page__status.is-active {
  color: var(--guo-cyan-dark);
}

.classes-page__status.is-inactive {
  color: var(--guo-seal);
}

.classes-page__card-actions {
  display: flex;
  gap: var(--spacing-xs);
  flex-shrink: 0;
}

.classes-page__mini-btn,
.classes-page__reset-btn {
  flex-shrink: 0;
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-cyan);
  color: var(--guo-cyan-dark);
  font-size: 13px;
  transition: background 0.2s;
}

.classes-page__mini-btn:hover:not(:disabled),
.classes-page__reset-btn:hover:not(:disabled) {
  background: var(--guo-cyan-light);
}

.classes-page__mini-btn:disabled,
.classes-page__reset-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ---- 学生名单 ---- */
.classes-page__students {
  flex-basis: 100%;
  padding: var(--spacing-md);
  border-top: 1px dashed rgba(107, 168, 154, 0.35);
}

.classes-page__students-empty {
  font-size: 13px;
  color: var(--guo-ink-light);
  padding: var(--spacing-xs) 0;
}

.classes-page__students-list {
  display: flex;
  flex-direction: column;
}

.classes-page__student {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-sm) 0;
}

.classes-page__student + .classes-page__student {
  border-top: 1px solid rgba(107, 168, 154, 0.15);
}

.classes-page__student-name {
  flex: 1;
  font-family: var(--guo-brush);
  font-size: 15px;
  color: var(--guo-ink);
}

.classes-page__student-no {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.classes-page__reset-btn {
  border-color: var(--guo-seal);
  color: var(--guo-seal);
  font-size: 12px;
  padding: 2px var(--spacing-sm);
}

.classes-page__reset-btn:hover:not(:disabled) {
  background: rgba(184, 68, 45, 0.08);
}

@media (min-width: 430px) {
  .classes-page__title {
    letter-spacing: 6px;
  }
}
</style>