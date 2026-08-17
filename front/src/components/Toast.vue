<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'

/**
 * Toast 轻提示组件
 * Props:
 *   - visible:  是否显示（v-model:visible）
 *   - type:     类型 success | info | warning | error
 *   - message:  提示文字
 *   - duration: 自动关闭时长（ms），0 表示不自动关闭
 * Emits:
 *   - update:visible: 支持 v-model 双向绑定
 * 使用:
 *   <Toast v-model="show" type="success" message="操作成功" />
 *   或通过 useToast() 命令式调用（后续扩展）
 */
type ToastType = 'success' | 'info' | 'warning' | 'error'

const props = withDefaults(
  defineProps<{
    visible: boolean
    type?: ToastType
    message?: string
    duration?: number
  }>(),
  { type: 'info', duration: 3000 },
)

const emit = defineEmits<{
  'update:visible': [value: boolean]
}>()

/** 自动关闭定时器 */
let timer: ReturnType<typeof setTimeout> | null = null

function clearTimer(): void {
  if (timer) {
    clearTimeout(timer)
    timer = null
  }
}

/** 关闭 */
function close(): void {
  emit('update:visible', false)
}

/** 监听 visible 变化，自动启动/清除定时器 */
watch(
  () => props.visible,
  (v: boolean) => {
    clearTimer()
    if (v && props.duration > 0) {
      timer = setTimeout(close, props.duration)
    }
  },
  { immediate: true },
)

onBeforeUnmount(clearTimer)
</script>

<template>
  <Teleport to="body">
    <Transition name="toast-fade">
      <div v-if="visible" class="toast" :class="`toast--${type}`" role="alert">
        <span class="toast__icon" aria-hidden="true">
          {{
            type === 'success' ? '✅' :
            type === 'error' ? '❌' :
            type === 'warning' ? '⚠️' : 'ℹ️'
          }}
        </span>
        <span class="toast__message">{{ message }}</span>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.toast {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: var(--spacing-xs);
  padding: var(--spacing-xs) var(--spacing-md);
  border-radius: var(--radius-md);
  font-size: 14px;
  color: #fff;
  z-index: 9999;
  box-shadow: var(--shadow-md);
  pointer-events: auto;
}

.toast__icon {
  font-size: 16px;
  line-height: 1;
}

.toast__message {
  max-width: 80vw;
  word-break: break-word;
}

.toast--success {
  background: var(--color-success);
}
.toast--info {
  background: var(--color-info);
}
.toast--warning {
  background: var(--color-warning);
}
.toast--error {
  background: var(--color-danger);
}

/* Transition */
.toast-fade-enter-active,
.toast-fade-leave-active {
  transition: opacity 0.2s, transform 0.2s;
}
.toast-fade-enter-from,
.toast-fade-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-8px);
}
</style>
