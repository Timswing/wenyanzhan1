<script setup lang="ts">
/**
 * ConfirmDialog 确认弹窗
 * Props:
 *   - visible:  是否显示（v-model:visible）
 *   - title:    弹窗标题
 *   - content:  弹窗内容（纯文本或 HTML 字符串）
 *   - confirmText: 确认按钮文字
 *   - cancelText:  取消按钮文字
 *   - type:     按钮主题 primary | danger
 * Emits:
 *   - update:visible: 支持 v-model 双向绑定
 *   - confirm:  点击确认
 *   - cancel:   点击取消 / 遮罩
 */
withDefaults(
  defineProps<{
    visible: boolean
    title?: string
    content?: string
    confirmText?: string
    cancelText?: string
    type?: 'primary' | 'danger'
  }>(),
  { confirmText: '确认', cancelText: '取消', type: 'primary' },
)

const emit = defineEmits<{
  'update:visible': [value: boolean]
  confirm: []
  cancel: []
}>()

function onConfirm(): void {
  emit('confirm')
  emit('update:visible', false)
}

function onCancel(): void {
  emit('cancel')
  emit('update:visible', false)
}
</script>

<template>
  <Teleport to="body">
    <Transition name="dialog-fade">
      <div v-if="visible" class="confirm-dialog" role="dialog" aria-modal="true">
        <div class="confirm-dialog__mask" @click="onCancel" />
        <div class="confirm-dialog__box">
          <header v-if="title" class="confirm-dialog__header">
            <h2 class="confirm-dialog__title">{{ title }}</h2>
          </header>
          <div v-if="content" class="confirm-dialog__body" v-html="content" />
          <div v-else-if="$slots.default" class="confirm-dialog__body">
            <slot />
          </div>
          <footer class="confirm-dialog__footer">
            <button class="confirm-dialog__btn confirm-dialog__btn--cancel" @click="onCancel">
              {{ cancelText }}
            </button>
            <button
              class="confirm-dialog__btn confirm-dialog__btn--confirm"
              :class="{ 'confirm-dialog__btn--danger': type === 'danger' }"
              @click="onConfirm"
            >
              {{ confirmText }}
            </button>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.confirm-dialog {
  position: fixed;
  inset: 0;
  z-index: 9000;
  display: flex;
  align-items: center;
  justify-content: center;
}

.confirm-dialog__mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
}

.confirm-dialog__box {
  position: relative;
  background: var(--color-bg);
  border-radius: var(--radius-lg);
  min-width: 360px;
  max-width: 90vw;
  box-shadow: var(--shadow-lg);
  overflow: hidden;
}

.confirm-dialog__header {
  padding: var(--spacing-md) var(--spacing-lg);
  border-bottom: 1px solid var(--color-border);
}

.confirm-dialog__title {
  font-size: 16px;
  font-weight: 500;
  color: var(--color-text);
  margin: 0;
}

.confirm-dialog__body {
  padding: var(--spacing-lg);
  color: var(--color-text);
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.confirm-dialog__footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
  padding: var(--spacing-md) var(--spacing-lg);
  border-top: 1px solid var(--color-border);
}

.confirm-dialog__btn {
  padding: var(--spacing-xs) var(--spacing-lg);
  border-radius: var(--radius-md);
  font-size: 14px;
  cursor: pointer;
  transition: opacity 0.2s;
}

.confirm-dialog__btn:hover {
  opacity: 0.9;
}

.confirm-dialog__btn--cancel {
  background: var(--color-bg-secondary);
  color: var(--color-text);
  border: 1px solid var(--color-border);
}

.confirm-dialog__btn--confirm {
  background: var(--color-primary);
  color: var(--color-text-inverse);
}

.confirm-dialog__btn--confirm.confirm-dialog__btn--danger {
  background: var(--color-danger);
}

/* Transition */
.dialog-fade-enter-active,
.dialog-fade-leave-active {
  transition: opacity 0.2s;
}
.dialog-fade-enter-from,
.dialog-fade-leave-to {
  opacity: 0;
}
</style>
