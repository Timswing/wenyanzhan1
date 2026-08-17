<script setup lang="ts">
// A-28 全局内容管理（公共内容库列表 · 搜索 · 编辑 · 下架）
// 数据来自 @/mock/data（mockContentList），不调真实接口
import { ref, computed } from 'vue'
import { mockContentList } from '@/mock/data'
import type { MockContentItem, ContentType, ContentStatus } from '@/mock/data'
import Toast from '@/components/Toast.vue'

// ========== 列表数据 ==========
const contents = ref<MockContentItem[]>(
  mockContentList.map((c) => ({ ...c })),
)

// ========== 搜索 + 类型筛选 ==========
const searchKeyword = ref('')
const typeFilter = ref<'全部' | ContentType>('全部')
const statusFilter = ref<'全部' | ContentStatus>('全部')

const filteredList = computed(() => {
  return contents.value.filter((c) => {
    const matchType = typeFilter.value === '全部' || c.type === typeFilter.value
    const matchStatus = statusFilter.value === '全部' || c.status === statusFilter.value
    const matchKeyword = !searchKeyword.value
      || c.title.includes(searchKeyword.value)
      || c.author.includes(searchKeyword.value)
    return matchType && matchStatus && matchKeyword
  })
})

const typeOptions: Array<'全部' | ContentType> = ['全部', '篇目', '词条', '题库']
const statusOptions: Array<'全部' | ContentStatus> = ['全部', '已发布', '已下架', '草稿']

// ========== 下架 ==========
function takeOff(id: number): void {
  const target = contents.value.find((c) => c.id === id)
  if (!target) return
  if (target.status === '已下架') {
    showToast('该内容已处于下架状态', 'info')
    return
  }
  target.status = '已下架'
  target.updated_at = new Date().toISOString().slice(0, 16).replace('T', ' ')
  showToast('《' + target.title + '》已下架')
}

// ========== 编辑（Mock 弹窗） ==========
const editVisible = ref(false)
const editForm = ref<MockContentItem | null>(null)

function openEdit(id: number): void {
  const target = contents.value.find((c) => c.id === id)
  if (!target) return
  editForm.value = { ...target }
  editVisible.value = true
}

function closeEdit(): void {
  editVisible.value = false
  editForm.value = null
}

function submitEdit(): void {
  if (!editForm.value || !editForm.value.title) {
    showToast('标题不能为空', 'info')
    return
  }
  const idx = contents.value.findIndex((c) => c.id === editForm.value!.id)
  if (idx >= 0) {
    contents.value[idx] = {
      ...editForm.value,
      updated_at: new Date().toISOString().slice(0, 16).replace('T', ' '),
    }
  }
  editVisible.value = false
  showToast('修改已保存')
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
  <div class="cm">
    <!-- 顶部标题区 -->
    <header class="cm__header">
      <div class="cm__header-left">
        <h1 class="cm__title">全局内容管理</h1>
        <p class="cm__sub">
          共 {{ filteredList.length }} / {{ contents.length }} 条内容
        </p>
      </div>
    </header>

    <!-- 过滤与搜索栏 -->
    <section class="cm__toolbar">
      <div class="cm__search">
        <input
          v-model="searchKeyword"
          class="cm__search-input"
          type="text"
          placeholder="🔍 搜索标题 / 作者"
        />
      </div>
      <div class="cm__filters">
        <select v-model="typeFilter" class="cm__select">
          <option v-for="opt in typeOptions" :key="opt" :value="opt">类型：{{ opt }}</option>
        </select>
        <select v-model="statusFilter" class="cm__select">
          <option v-for="opt in statusOptions" :key="opt" :value="opt">状态：{{ opt }}</option>
        </select>
      </div>
    </section>

    <!-- 表格列表 -->
    <section class="cm__table-wrap">
      <table class="cm__table">
        <thead>
          <tr>
            <th class="cm__th">ID</th>
            <th class="cm__th">标题</th>
            <th class="cm__th">类型</th>
            <th class="cm__th">发布状态</th>
            <th class="cm__th">作者</th>
            <th class="cm__th">更新时间</th>
            <th class="cm__th">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="item in filteredList"
            :key="item.id"
            class="cm__row"
            :class="{
              'cm__row--offline': item.status === '已下架',
              'cm__row--draft': item.status === '草稿',
            }"
          >
            <td class="cm__td cm__td--id">#{{ item.id }}</td>
            <td class="cm__td cm__td--title">{{ item.title }}</td>
            <td class="cm__td">
              <span
                class="cm__badge cm__badge--type"
                :class="{
                  'cm__badge--pianmu': item.type === '篇目',
                  'cm__badge--citiao': item.type === '词条',
                  'cm__badge--tiku': item.type === '题库',
                }"
              >{{ item.type }}</span>
            </td>
            <td class="cm__td">
              <span
                class="cm__badge cm__badge--status"
                :class="{
                  'cm__badge--published': item.status === '已发布',
                  'cm__badge--offline': item.status === '已下架',
                  'cm__badge--draft': item.status === '草稿',
                }"
              >{{ item.status }}</span>
            </td>
            <td class="cm__td">{{ item.author }}</td>
            <td class="cm__td cm__td--date">{{ item.updated_at }}</td>
            <td class="cm__td cm__td--actions">
              <button class="cm__btn cm__btn--edit" type="button" @click="openEdit(item.id)">
                编辑
              </button>
              <button
                class="cm__btn cm__btn--offline"
                :class="{ 'cm__btn--disabled': item.status === '已下架' }"
                type="button"
                @click="takeOff(item.id)"
              >{{ item.status === '已下架' ? '已下架' : '下架' }}</button>
            </td>
          </tr>
          <tr v-if="filteredList.length === 0">
            <td colspan="7" class="cm__td cm__empty">
              没有符合条件的内容
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- 编辑弹窗 -->
    <div v-if="editVisible && editForm" class="cm__modal-mask" @click.self="closeEdit">
      <div class="cm__modal">
        <h2 class="cm__modal-title">编辑内容</h2>
        <div class="cm__form">
          <label class="cm__form-field">
            <span class="cm__form-label">标题</span>
            <input v-model="editForm.title" class="cm__form-input" type="text" />
          </label>
          <label class="cm__form-field">
            <span class="cm__form-label">类型</span>
            <select v-model="editForm.type" class="cm__form-input">
              <option value="篇目">篇目</option>
              <option value="词条">词条</option>
              <option value="题库">题库</option>
            </select>
          </label>
          <label class="cm__form-field">
            <span class="cm__form-label">发布状态</span>
            <select v-model="editForm.status" class="cm__form-input">
              <option value="已发布">已发布</option>
              <option value="已下架">已下架</option>
              <option value="草稿">草稿</option>
            </select>
          </label>
          <label class="cm__form-field">
            <span class="cm__form-label">作者</span>
            <input v-model="editForm.author" class="cm__form-input" type="text" />
          </label>
        </div>
        <div class="cm__modal-actions">
          <button class="cm__modal-btn" type="button" @click="closeEdit">取消</button>
          <button class="cm__modal-btn cm__modal-btn--primary" type="button" @click="submitEdit">保存</button>
        </div>
      </div>
    </div>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" :duration="2000" />
  </div>
</template>

<style scoped>
.cm {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-warn: #d4a84b;
  --guo-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100vh;
  padding: clamp(16px, 4vw, 32px);
  background: var(--guo-beige);
  display: flex;
  flex-direction: column;
  gap: clamp(16px, 4vw, 28px);
  color: var(--guo-ink);
}

/* ---------- 顶部 ---------- */
.cm__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: clamp(16px, 4vw, 28px);
  background: var(--guo-beige-light);
  border-radius: 14px;
  border-left: 4px solid var(--guo-cyan);
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.cm__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  letter-spacing: 4px;
}

.cm__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

/* ---------- 工具栏 ---------- */
.cm__toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px;
  background: var(--guo-beige-light);
  border-radius: 14px;
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.cm__search {
  flex: 1 1 260px;
  min-width: 220px;
}

.cm__search-input {
  width: 100%;
  height: 40px;
  padding: 0 14px;
  border-radius: 8px;
  background: var(--guo-beige);
  font-size: 14px;
  color: var(--guo-ink);
  border: 1px solid transparent;
  transition: border-color 0.2s;
}

.cm__search-input:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

.cm__filters {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.cm__select {
  height: 40px;
  padding: 0 12px;
  border-radius: 8px;
  background: var(--guo-beige);
  font-size: 13px;
  color: var(--guo-ink);
  border: 1px solid transparent;
  cursor: pointer;
}

.cm__select:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

/* ---------- 表格 ---------- */
.cm__table-wrap {
  background: var(--guo-beige-light);
  border-radius: 14px;
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
  overflow-x: auto;
}

.cm__table {
  width: 100%;
  border-collapse: collapse;
  min-width: 720px;
}

.cm__th {
  padding: 14px 18px;
  text-align: left;
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink-light);
  border-bottom: 1px solid var(--guo-cyan-light);
  white-space: nowrap;
}

.cm__row {
  border-bottom: 1px solid rgba(107, 168, 154, 0.12);
  transition: background 0.15s;
}

.cm__row:hover {
  background: var(--guo-cyan-light);
}

.cm__row--offline {
  opacity: 0.55;
}

.cm__row--draft {
  background: rgba(212, 168, 75, 0.05);
}

.cm__td {
  padding: 12px 18px;
  font-size: 13px;
  color: var(--guo-ink);
  white-space: nowrap;
}

.cm__td--id {
  font-family: monospace;
  color: var(--guo-ink-light);
  font-size: 12px;
}

.cm__td--title {
  font-family: var(--guo-brush);
  font-weight: 600;
  font-size: 14px;
}

.cm__td--date {
  color: var(--guo-ink-light);
  font-size: 12px;
}

.cm__td--actions {
  display: flex;
  gap: 6px;
}

.cm__empty {
  padding: 48px 0;
  text-align: center;
  color: var(--guo-ink-light);
  font-size: 13px;
}

/* ---------- 徽章 ---------- */
.cm__badge {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 999px;
  font-weight: 600;
}

.cm__badge--type.cm__badge--pianmu {
  background: rgba(107, 168, 154, 0.15);
  color: var(--guo-cyan-dark);
}

.cm__badge--type.cm__badge--citiao {
  background: rgba(212, 168, 75, 0.15);
  color: #a07f2a;
}

.cm__badge--type.cm__badge--tiku {
  background: rgba(140, 98, 180, 0.15);
  color: #7a53a5;
}

.cm__badge--status.cm__badge--published {
  background: rgba(61, 139, 84, 0.12);
  color: #3d8b54;
}

.cm__badge--status.cm__badge--offline {
  background: rgba(184, 68, 45, 0.1);
  color: var(--guo-seal);
}

.cm__badge--status.cm__badge--draft {
  background: rgba(212, 168, 75, 0.15);
  color: #a07f2a;
}

/* ---------- 操作按钮 ---------- */
.cm__btn {
  height: 28px;
  padding: 0 14px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  transition: all 0.2s;
  cursor: pointer;
}

.cm__btn--edit {
  background: transparent;
  border: 1px solid var(--guo-cyan);
  color: var(--guo-cyan-dark);
}

.cm__btn--edit:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.cm__btn--offline {
  background: transparent;
  border: 1px solid var(--guo-seal);
  color: var(--guo-seal);
}

.cm__btn--offline:hover:not(.cm__btn--disabled) {
  background: var(--guo-seal);
  color: #fff;
}

.cm__btn--disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ---------- 编辑弹窗 ---------- */
.cm__modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(58, 54, 49, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 16px;
}

.cm__modal {
  width: 100%;
  max-width: 440px;
  background: var(--guo-beige-light);
  border-radius: 14px;
  padding: clamp(20px, 5vw, 28px);
  box-shadow: 0 12px 40px rgba(58, 54, 49, 0.25);
}

.cm__modal-title {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
  text-align: center;
  margin-bottom: 20px;
}

.cm__form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cm__form-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.cm__form-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink);
}

.cm__form-input {
  height: 38px;
  padding: 0 12px;
  border-radius: 8px;
  background: var(--guo-beige);
  font-size: 14px;
  color: var(--guo-ink);
  border: 1px solid transparent;
  transition: border-color 0.2s;
}

.cm__form-input:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

.cm__modal-actions {
  display: flex;
  gap: 8px;
  margin-top: 22px;
}

.cm__modal-btn {
  flex: 1;
  height: 40px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s;
}

.cm__modal-btn:not(.cm__modal-btn--primary) {
  background: var(--guo-beige);
  color: var(--guo-ink-light);
}

.cm__modal-btn--primary {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

.cm__modal-btn--primary:hover {
  background: var(--guo-cyan-dark);
}

@media (max-width: 560px) {
  .cm__header {
    flex-direction: column;
    align-items: stretch;
  }

  .cm__toolbar {
    flex-direction: column;
  }
}
</style>
