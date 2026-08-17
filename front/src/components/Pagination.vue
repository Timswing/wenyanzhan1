<script setup lang="ts">
import { computed } from 'vue'

/**
 * Pagination 分页组件
 * Props:
 *   - page:       当前页码（1-based）
 *   - pageSize:   每页条数
 *   - total:      总记录数
 *   - pageSizes:  可选 pageSize 下拉选项
 * Emits:
 *   - change:     页码/条数变化 (page, pageSize) => void
 */
const props = withDefaults(
  defineProps<{
    page: number
    pageSize: number
    total: number
    pageSizes?: number[]
  }>(),
  { pageSizes: () => [10, 20, 50, 100] },
)

const emit = defineEmits<{
  change: [page: number, pageSize: number]
}>()

/** 计算总页数 */
const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

/** 是否为首页 / 末页 */
const isFirst = computed(() => props.page <= 1)
const isLast = computed(() => props.page >= totalPages.value)

function goPrev(): void {
  if (!isFirst.value) emit('change', props.page - 1, props.pageSize)
}

function goNext(): void {
  if (!isLast.value) emit('change', props.page + 1, props.pageSize)
}

function onPageSizeChange(e: Event): void {
  const target = e.target as HTMLSelectElement
  const newSize = Number(target.value)
  // 切换每页条数时，回到第 1 页
  emit('change', 1, newSize)
}
</script>

<template>
  <div class="pagination" role="navigation" aria-label="分页">
    <span class="pagination__info">
      共 {{ total }} 条，第 {{ page }} / {{ totalPages }} 页
    </span>

    <button
      class="pagination__btn"
      :disabled="isFirst"
      @click="goPrev"
      aria-label="上一页"
    >
      上一页
    </button>

    <button
      class="pagination__btn"
      :disabled="isLast"
      @click="goNext"
      aria-label="下一页"
    >
      下一页
    </button>

    <label v-if="pageSizes.length" class="pagination__size">
      <span>每页</span>
      <select :value="pageSize" @change="onPageSizeChange">
        <option v-for="s in pageSizes" :key="s" :value="s">{{ s }}</option>
      </select>
      <span>条</span>
    </label>
  </div>
</template>

<style scoped>
.pagination {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-sm) 0;
  font-size: 14px;
  color: var(--color-text);
}

.pagination__info {
  color: var(--color-text-secondary);
}

.pagination__btn {
  padding: var(--spacing-xs) var(--spacing-md);
  border: 1px solid var(--color-border);
  background: var(--color-bg);
  border-radius: var(--radius-sm);
  cursor: pointer;
  color: var(--color-text);
}

.pagination__btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.pagination__btn:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.pagination__size {
  display: inline-flex;
  align-items: center;
  gap: var(--spacing-xs);
  color: var(--color-text-secondary);
}

.pagination__size select {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 2px 6px;
  background: var(--color-bg);
  color: var(--color-text);
}
</style>
