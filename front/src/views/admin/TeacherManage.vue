<script setup lang="ts">
// A-27 教师账号管理（列表 · 启用/禁用 · 新建表单）
// 数据来自 @/mock/data（mockTeacherAccounts），不调真实接口
import { ref } from 'vue'
import { mockTeacherAccounts } from '@/mock/data'
import type { MockTeacherAccount } from '@/mock/data'
import Toast from '@/components/Toast.vue'

// ========== 列表数据 ==========
const teachers = ref<MockTeacherAccount[]>(
  mockTeacherAccounts.map((t) => ({ ...t })),
)

// ========== 启用/禁用 ==========
function toggleStatus(id: number): void {
  const target = teachers.value.find((t) => t.id === id)
  if (target) {
    target.status = target.status === '正常' ? '已禁用' : '正常'
    showToast(target.status === '正常' ? '已启用该账号' : '已禁用该账号')
  }
}

// ========== 新建弹窗 ==========
const modalVisible = ref(false)
const form = ref({ name: '', account: '', password: '', class_names: '' })

function openModal(): void {
  form.value = { name: '', account: '', password: '', class_names: '' }
  modalVisible.value = true
}

function closeModal(): void {
  modalVisible.value = false
}

function submitForm(): void {
  if (!form.value.name || !form.value.account || !form.value.password) {
    showToast('请填写完整信息', 'info')
    return
  }
  // Mock：往列表头部插入一条
  const newId = teachers.value.length > 0
    ? Math.max(...teachers.value.map((t) => t.id)) + 1
    : 1
  teachers.value.unshift({
    id: newId,
    name: form.value.name,
    account: form.value.account,
    class_names: form.value.class_names || '未分配',
    status: '正常',
    created_at: new Date().toISOString().slice(0, 10),
  })
  modalVisible.value = false
  showToast('创建成功')
}

// ========== Toast ==========
const toastVisible = ref(false)
const toastMessage = ref('')
const toastType = ref<'success' | 'info'>('success')

function showToast(msg: string, type: 'success' | 'info' = 'success'): void {
  toastMessage.value = msg
  toastType.value = type
  toastVisible.value = true
}
</script>

<template>
  <div class="tm">
    <!-- 顶部 -->
    <header class="tm__header">
      <div class="tm__header-left">
        <h1 class="tm__title">教师账号管理</h1>
        <p class="tm__sub">共 {{ teachers.length }} 个教师账号</p>
      </div>
      <button class="tm__create-btn" type="button" @click="openModal">
        + 新建教师账号
      </button>
    </header>

    <!-- 列表 -->
    <section class="tm__table-wrap">
      <table class="tm__table">
        <thead>
          <tr>
            <th class="tm__th">姓名</th>
            <th class="tm__th">教师账号</th>
            <th class="tm__th">所属班级</th>
            <th class="tm__th">状态</th>
            <th class="tm__th">创建日期</th>
            <th class="tm__th">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="t in teachers"
            :key="t.id"
            class="tm__row"
            :class="{ 'tm__row--disabled': t.status === '已禁用' }"
          >
            <td class="tm__td tm__td--name">{{ t.name }}</td>
            <td class="tm__td tm__td--account">{{ t.account }}</td>
            <td class="tm__td">{{ t.class_names }}</td>
            <td class="tm__td">
              <span
                class="tm__badge"
                :class="t.status === '正常' ? 'tm__badge--active' : 'tm__badge--disabled'"
              >{{ t.status }}</span>
            </td>
            <td class="tm__td tm__td--date">{{ t.created_at }}</td>
            <td class="tm__td">
              <button
                class="tm__action-btn"
                :class="t.status === '正常' ? 'tm__action-btn--disable' : 'tm__action-btn--enable'"
                type="button"
                @click="toggleStatus(t.id)"
              >{{ t.status === '正常' ? '禁用' : '启用' }}</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- 新建弹窗 -->
    <div v-if="modalVisible" class="tm__modal-mask" @click.self="closeModal">
      <div class="tm__modal">
        <h2 class="tm__modal-title">新建教师账号</h2>
        <div class="tm__form">
          <label class="tm__form-field">
            <span class="tm__form-label">姓名</span>
            <input v-model="form.name" class="tm__form-input" type="text" placeholder="请输入教师姓名" />
          </label>
          <label class="tm__form-field">
            <span class="tm__form-label">账号</span>
            <input v-model="form.account" class="tm__form-input" type="text" placeholder="如 teacher_xxx" />
          </label>
          <label class="tm__form-field">
            <span class="tm__form-label">密码</span>
            <input v-model="form.password" class="tm__form-input" type="password" placeholder="请输入初始密码" />
          </label>
          <label class="tm__form-field">
            <span class="tm__form-label">所属班级</span>
            <input v-model="form.class_names" class="tm__form-input" type="text" placeholder="如 高三（1）班" />
          </label>
        </div>
        <div class="tm__modal-actions">
          <button class="tm__modal-btn" type="button" @click="closeModal">取消</button>
          <button class="tm__modal-btn tm__modal-btn--primary" type="button" @click="submitForm">提交</button>
        </div>
      </div>
    </div>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" :duration="2000" />
  </div>
</template>

<style scoped>
.tm {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-correct: #3d8b54;
  --guo-wrong: #b8442d;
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
.tm__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-cyan);
  box-shadow: var(--shadow-sm);
}

.tm__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 4px;
}

.tm__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.tm__create-btn {
  flex-shrink: 0;
  height: 38px;
  padding: 0 var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  transition: background 0.2s;
}

.tm__create-btn:hover {
  background: var(--guo-cyan-dark);
}

/* ---------- 表格 ---------- */
.tm__table-wrap {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
  overflow-x: auto;
}

.tm__table {
  width: 100%;
  border-collapse: collapse;
  min-width: 640px;
}

.tm__th {
  padding: 14px 16px;
  text-align: left;
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink-light);
  border-bottom: 1px solid var(--guo-cyan-light);
  white-space: nowrap;
}

.tm__row {
  border-bottom: 1px solid rgba(107, 168, 154, 0.12);
  transition: background 0.15s;
}

.tm__row:hover {
  background: var(--guo-cyan-light);
}

.tm__row--disabled {
  opacity: 0.6;
}

.tm__td {
  padding: 12px 16px;
  font-size: 13px;
  color: var(--guo-ink);
  white-space: nowrap;
}

.tm__td--name {
  font-family: var(--guo-brush);
  font-weight: 600;
}

.tm__td--account {
  color: var(--guo-ink-light);
  font-family: monospace;
}

.tm__td--date {
  color: var(--guo-ink-light);
  font-size: 12px;
}

/* ---------- 状态徽章 ---------- */
.tm__badge {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: var(--radius-full);
  font-weight: 600;
}

.tm__badge--active {
  background: rgba(61, 139, 84, 0.12);
  color: var(--guo-correct);
}

.tm__badge--disabled {
  background: rgba(184, 68, 45, 0.1);
  color: var(--guo-wrong);
}

/* ---------- 操作按钮 ---------- */
.tm__action-btn {
  height: 28px;
  padding: 0 14px;
  border-radius: var(--radius-sm);
  font-size: 12px;
  font-weight: 500;
  transition: background 0.2s, color 0.2s;
}

.tm__action-btn--disable {
  background: transparent;
  border: 1px solid var(--guo-wrong);
  color: var(--guo-wrong);
}

.tm__action-btn--disable:hover {
  background: var(--guo-wrong);
  color: #fff;
}

.tm__action-btn--enable {
  background: transparent;
  border: 1px solid var(--guo-correct);
  color: var(--guo-correct);
}

.tm__action-btn--enable:hover {
  background: var(--guo-correct);
  color: #fff;
}

/* ---------- 弹窗 ---------- */
.tm__modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(58, 54, 49, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: var(--spacing-md);
}

.tm__modal {
  width: 100%;
  max-width: 400px;
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-lg), 5vw, 28px);
  box-shadow: var(--shadow-lg);
}

.tm__modal-title {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  color: var(--guo-ink);
  margin-bottom: var(--spacing-lg);
  text-align: center;
  letter-spacing: 2px;
}

.tm__form {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

.tm__form-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tm__form-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink);
}

.tm__form-input {
  height: 38px;
  padding: 0 var(--spacing-sm);
  border-radius: var(--radius-md);
  background: var(--guo-beige);
  font-size: 14px;
  color: var(--guo-ink);
  border: 1px solid transparent;
  transition: border-color 0.2s;
}

.tm__form-input:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

.tm__modal-actions {
  display: flex;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-lg);
}

.tm__modal-btn {
  flex: 1;
  height: 40px;
  border-radius: var(--radius-md);
  font-size: 14px;
  font-weight: 500;
  transition: background 0.2s;
}

.tm__modal-btn:not(.tm__modal-btn--primary) {
  background: var(--guo-beige);
  color: var(--guo-ink-light);
}

.tm__modal-btn--primary {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

.tm__modal-btn--primary:hover {
  background: var(--guo-cyan-dark);
}

@media (max-width: 480px) {
  .tm__header {
    flex-direction: column;
    align-items: stretch;
  }

  .tm__create-btn {
    width: 100%;
  }
}
</style>
