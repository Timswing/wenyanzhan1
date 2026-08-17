<script setup lang="ts">
/**
 * ErrorTip 错误提示
 * Props:
 *   - title:   错误标题
 *   - message: 错误详细信息
 * Emits:
 *   - retry:   用户点击重试时触发
 */
defineProps<{
  title?: string
  message?: string
}>()

const emit = defineEmits<{
  retry: []
}>()
</script>

<template>
  <div class="error-tip" role="alert">
    <div class="error-tip__icon" aria-hidden="true">⚠️</div>
    <p v-if="title" class="error-tip__title">{{ title }}</p>
    <p v-if="message" class="error-tip__message">{{ message }}</p>
    <button v-if="$slots.retry || true" class="error-tip__retry" @click="emit('retry')">
      <slot name="retry">重试</slot>
    </button>
  </div>
</template>

<style scoped>
.error-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--spacing-md);
  gap: var(--spacing-sm);
  text-align: center;
}

.error-tip__icon {
  font-size: 40px;
  line-height: 1;
}

.error-tip__title {
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text);
  margin: var(--spacing-sm) 0 0;
}

.error-tip__message {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
  word-break: break-word;
  max-width: 600px;
}

.error-tip__retry {
  margin-top: var(--spacing-sm);
  padding: var(--spacing-xs) var(--spacing-md);
  background: var(--color-primary);
  color: var(--color-text-inverse);
  border-radius: var(--radius-md);
  cursor: pointer;
}

.error-tip__retry:hover {
  opacity: 0.9;
}
</style>
