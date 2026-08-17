<script setup lang="ts">
// A-30 审计日志查看（操作日志列表 · 筛选 · 搜索）
// 数据来自 @/mock/data（mockAuditLogs），不调真实接口
import { ref, computed } from 'vue'
import { mockAuditLogs } from '@/mock/data'
import type { MockAuditLog, AuditAction } from '@/mock/data'

// ========== 列表 ==========
const logs = ref<MockAuditLog[]>(mockAuditLogs.map((l) => ({ ...l })))

// ========== 筛选 ==========
const searchKeyword = ref('')
const actionFilter = ref<'全部' | AuditAction>('全部')

const actionOptions: Array<'全部' | AuditAction> = [
  '全部', '登录', '登出', '密码重置', '内容发布', '内容下架', '账号创建', '账号禁用', '参数修改',
]

const filteredList = computed(() => {
  return logs.value.filter((l) => {
    const matchAction = actionFilter.value === '全部' || l.action === actionFilter.value
    const matchKeyword = !searchKeyword.value
      || l.operator.includes(searchKeyword.value)
      || l.detail.includes(searchKeyword.value)
      || l.ip.includes(searchKeyword.value)
    return matchAction && matchKeyword
  })
})

// ========== 操作类型配色 ==========
const actionColorMap: Record<AuditAction, string> = {
  '登录': 'cyan',
  '登出': 'gray',
  '密码重置': 'seal',
  '内容发布': 'green',
  '内容下架': 'seal',
  '账号创建': 'cyan',
  '账号禁用': 'seal',
  '参数修改': 'warn',
}

function actionColor(action: AuditAction): string {
  return actionColorMap[action] || 'gray'
}
</script>

<template>
  <div class="al">
    <!-- 顶部 -->
    <header class="al__header">
      <div class="al__header-left">
        <h1 class="al__title">审计日志</h1>
        <p class="al__sub">共 {{ filteredList.length }} / {{ logs.length }} 条记录</p>
      </div>
    </header>

    <!-- 工具栏 -->
    <section class="al__toolbar">
      <div class="al__search">
        <input
          v-model="searchKeyword"
          class="al__search-input"
          type="text"
          placeholder="🔍 搜索操作人 / 详情 / IP"
        />
      </div>
      <select v-model="actionFilter" class="al__select">
        <option v-for="opt in actionOptions" :key="opt" :value="opt">
          {{ opt === '全部' ? '全部操作' : opt }}
        </option>
      </select>
    </section>

    <!-- 日志表格 -->
    <section class="al__table-wrap">
      <table class="al__table">
        <thead>
          <tr>
            <th class="al__th">时间</th>
            <th class="al__th">操作人</th>
            <th class="al__th">操作类型</th>
            <th class="al__th">详情</th>
            <th class="al__th">IP 地址</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="log in filteredList"
            :key="log.id"
            class="al__row"
          >
            <td class="al__td al__td--time">{{ log.time }}</td>
            <td class="al__td al__td--operator">{{ log.operator }}</td>
            <td class="al__td">
              <span
                class="al__badge"
                :class="`al__badge--${actionColor(log.action)}`"
              >{{ log.action }}</span>
            </td>
            <td class="al__td al__td--detail">{{ log.detail }}</td>
            <td class="al__td al__td--ip">{{ log.ip }}</td>
          </tr>
          <tr v-if="filteredList.length === 0">
            <td colspan="5" class="al__empty">没有符合条件的日志</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<style scoped>
.al {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-warn: #d4a84b;
  --guo-green: #3d8b54;
  --guo-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100vh;
  padding: clamp(16px, 4vw, 32px);
  background: var(--guo-beige);
  display: flex;
  flex-direction: column;
  gap: clamp(16px, 4vw, 24px);
  color: var(--guo-ink);
}

/* ---------- 顶部 ---------- */
.al__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: clamp(16px, 4vw, 28px);
  background: var(--guo-beige-light);
  border-radius: 14px;
  border-left: 4px solid var(--guo-cyan);
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.al__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  letter-spacing: 4px;
}

.al__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

/* ---------- 工具栏 ---------- */
.al__toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px;
  background: var(--guo-beige-light);
  border-radius: 14px;
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.al__search {
  flex: 1 1 260px;
  min-width: 220px;
}

.al__search-input {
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

.al__search-input:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

.al__select {
  height: 40px;
  padding: 0 12px;
  border-radius: 8px;
  background: var(--guo-beige);
  font-size: 13px;
  color: var(--guo-ink);
  border: 1px solid transparent;
  cursor: pointer;
}

.al__select:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

/* ---------- 表格 ---------- */
.al__table-wrap {
  background: var(--guo-beige-light);
  border-radius: 14px;
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
  overflow-x: auto;
}

.al__table {
  width: 100%;
  border-collapse: collapse;
  min-width: 720px;
}

.al__th {
  padding: 14px 18px;
  text-align: left;
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink-light);
  border-bottom: 1px solid var(--guo-cyan-light);
  white-space: nowrap;
}

.al__row {
  border-bottom: 1px solid rgba(107, 168, 154, 0.12);
  transition: background 0.15s;
}

.al__row:hover {
  background: var(--guo-cyan-light);
}

.al__td {
  padding: 12px 18px;
  font-size: 13px;
  color: var(--guo-ink);
  white-space: nowrap;
}

.al__td--time {
  font-family: monospace;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.al__td--operator {
  font-family: var(--guo-brush);
  font-weight: 600;
  font-size: 14px;
}

.al__td--detail {
  white-space: normal;
  max-width: 320px;
}

.al__td--ip {
  font-family: monospace;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.al__empty {
  padding: 48px 0;
  text-align: center;
  color: var(--guo-ink-light);
  font-size: 13px;
}

/* ---------- 操作类型徽章 ---------- */
.al__badge {
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 999px;
  font-weight: 600;
  white-space: nowrap;
}

.al__badge--cyan {
  background: rgba(107, 168, 154, 0.15);
  color: var(--guo-cyan-dark);
}

.al__badge--green {
  background: rgba(61, 139, 84, 0.12);
  color: var(--guo-green);
}

.al__badge--seal {
  background: rgba(184, 68, 45, 0.1);
  color: var(--guo-seal);
}

.al__badge--warn {
  background: rgba(212, 168, 75, 0.15);
  color: #a07f2a;
}

.al__badge--gray {
  background: rgba(107, 100, 90, 0.12);
  color: var(--guo-ink-light);
}

@media (max-width: 560px) {
  .al__toolbar {
    flex-direction: column;
  }
}
</style>
