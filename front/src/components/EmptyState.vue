<script setup lang="ts">
/**
 * EmptyState 空状态展示
 * Props:
 *   - icon:        图标 emoji 或占位符，默认 📭
 *   - title:       主标题
 *   - description: 描述文字
 * Slot:
 *   - default:     底部操作按钮区
 */
withDefaults(
  defineProps<{
    icon?: string
    title?: string
    description?: string
  }>(),
  { icon: '📭', title: '暂无数据' },
)
</script>

<template>
  <div class="empty-state" role="status">
    <div class="empty-state__icon" aria-hidden="true">{{ icon }}</div>
    <p v-if="title" class="empty-state__title">{{ title }}</p>
    <p v-if="description" class="empty-state__description">{{ description }}</p>
    <div v-if="$slots.default" class="empty-state__actions">
      <slot />
    </div>
  </div>
</template>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--spacing-xl);
  gap: var(--spacing-sm);
  color: var(--color-text-secondary);
  text-align: center;
}

.empty-state__icon {
  font-size: 48px;
  line-height: 1;
}

.empty-state__title {
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text);
  margin: var(--spacing-sm) 0 0;
}

.empty-state__description {
  font-size: 14px;
  margin: 0;
}

.empty-state__actions {
  margin-top: var(--spacing-md);
}
</style>
