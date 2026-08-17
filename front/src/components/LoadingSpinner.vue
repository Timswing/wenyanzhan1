<script setup lang="ts">
/**
 * LoadingSpinner 加载组件
 * Props:
 *   - size:  尺寸（px），默认 32
 *   - color: 圆圈颜色，默认 var(--color-primary)
 *   - tip:   提示文字，可选
 */
withDefaults(
  defineProps<{
    size?: number
    color?: string
    tip?: string
  }>(),
  { size: 32, color: '' },
)
</script>

<template>
  <div class="loading-spinner" role="status" aria-label="加载中">
    <span
      class="loading-spinner__ring"
      :style="{
        width: `${size}px`,
        height: `${size}px`,
        borderColor: color || 'var(--color-primary)',
      }"
    />
    <p v-if="tip" class="loading-spinner__tip">{{ tip }}</p>
  </div>
</template>

<style scoped>
.loading-spinner {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  gap: var(--spacing-sm);
}

.loading-spinner__ring {
  border: 3px solid var(--color-border);
  border-top-color: var(--color-primary);
  border-radius: var(--radius-full);
  animation: spinner-rotate 0.8s linear infinite;
}

.loading-spinner__tip {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

@keyframes spinner-rotate {
  to {
    transform: rotate(360deg);
  }
}
</style>
