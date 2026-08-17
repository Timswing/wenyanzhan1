<script setup lang="ts">
// A-29 系统参数配置（阈值表单 · 保存 Mock）
// 数据来自 @/mock/data（mockSystemConfig），不调真实接口
import { ref } from 'vue'
import { mockSystemConfig } from '@/mock/data'
import type { MockSystemConfig } from '@/mock/data'
import Toast from '@/components/Toast.vue'

// ========== 表单数据 ==========
const config = ref<MockSystemConfig>({ ...mockSystemConfig })
const original = ref<MockSystemConfig>({ ...mockSystemConfig })

// ========== 配置项元信息 ==========
interface ConfigField {
  key: keyof MockSystemConfig
  label: string
  unit: string
  min: number
  max: number
  step: number
  desc: string
}

const fields: ConfigField[] = [
  { key: 'pass_threshold',       label: '通关正确率阈值',   unit: '%',   min: 50, max: 100, step: 1,  desc: '学生练习正确率达到此值视为通关' },
  { key: 'review_interval_1',    label: '第一次复习间隔',   unit: '天',  min: 1,  max: 30,  step: 1,  desc: '新学内容后第一次复习的间隔天数' },
  { key: 'review_interval_2',    label: '第二次复习间隔',   unit: '天',  min: 2,  max: 30,  step: 1,  desc: '第一次复习后第二次复习的间隔天数' },
  { key: 'review_interval_3',    label: '第三次复习间隔',   unit: '天',  min: 3,  max: 60,  step: 1,  desc: '第二次复习后第三次复习的间隔天数' },
  { key: 'daily_question_limit', label: '每日刷题上限',     unit: '题',  min: 10, max: 200, step: 5,  desc: '学生每日最多刷题数量' },
  { key: 'daily_time_limit',     label: '每日学习时长上限', unit: '分钟', min: 15, max: 240, step: 5,  desc: '学生每日学习时长上限' },
  { key: 'tts_speed',            label: 'TTS 默认语速',     unit: '倍',  min: 0.5, max: 2,  step: 0.1, desc: '朗读功能默认语速倍率' },
  { key: 'blank_ratio',          label: '挖空比例',         unit: '%',   min: 10, max: 60,  step: 5,  desc: '篇章挖空练习的默认挖空比例' },
]

// ========== 保存 / 重置 / 重置默认 ==========
const toastVisible = ref(false)
const toastMessage = ref('')
const toastType = ref<'success' | 'info'>('success')

// 二次确认弹窗
const confirmVisible = ref(false)

function showToast(msg: string, type: 'success' | 'info' = 'success'): void {
  toastMessage.value = msg
  toastType.value = type
  toastVisible.value = true
}

function saveConfig(): void {
  // 校验范围
  for (const f of fields) {
    const val = config.value[f.key]
    if (val < f.min || val > f.max) {
      showToast(`${f.label}需在 ${f.min}–${f.max} ${f.unit} 范围内`, 'info')
      return
    }
  }
  original.value = { ...config.value }
  showToast('参数已保存')
}

function resetConfig(): void {
  config.value = { ...original.value }
  showToast('已恢复至上次保存值', 'info')
}

function openConfirm(): void {
  confirmVisible.value = true
}

function closeConfirm(): void {
  confirmVisible.value = false
}

function resetToDefault(): void {
  config.value = { ...mockSystemConfig }
  original.value = { ...mockSystemConfig }
  confirmVisible.value = false
  showToast('已重置为系统默认配置')
}

// 是否有未保存的改动
function isDirty(): boolean {
  return fields.some((f) => config.value[f.key] !== original.value[f.key])
}
</script>

<template>
  <div class="sc">
    <!-- 顶部 -->
    <header class="sc__header">
      <div class="sc__header-left">
        <h1 class="sc__title">系统参数配置</h1>
        <p class="sc__sub">配置全局学习阈值与规则参数</p>
      </div>
      <div class="sc__header-actions">
        <button class="sc__btn sc__btn--reset" type="button" :disabled="!isDirty()" @click="resetConfig">
          恢复
        </button>
        <button class="sc__btn sc__btn--save" type="button" :disabled="!isDirty()" @click="saveConfig">
          保存配置
        </button>
      </div>
    </header>

    <!-- 参数列表 -->
    <section class="sc__list">
      <div
        v-for="f in fields"
        :key="f.key"
        class="sc__item"
        :class="{ 'sc__item--dirty': config[f.key] !== original[f.key] }"
      >
        <div class="sc__item-info">
          <div class="sc__item-label">
            {{ f.label }}
            <span v-if="config[f.key] !== original[f.key]" class="sc__dirty-dot">●</span>
          </div>
          <div class="sc__item-desc">{{ f.desc }}</div>
          <div class="sc__item-range">范围 {{ f.min }}–{{ f.max }} {{ f.unit }}，步进 {{ f.step }}</div>
        </div>
        <div class="sc__item-control">
          <button
            class="sc__step-btn"
            type="button"
            :disabled="config[f.key] <= f.min"
            @click="config[f.key] = Math.max(f.min, +(config[f.key] - f.step).toFixed(1))"
          >−</button>
          <input
            v-model.number="config[f.key]"
            class="sc__input"
            type="number"
            :min="f.min"
            :max="f.max"
            :step="f.step"
          />
          <span class="sc__unit">{{ f.unit }}</span>
          <button
            class="sc__step-btn"
            type="button"
            :disabled="config[f.key] >= f.max"
            @click="config[f.key] = Math.min(f.max, +(config[f.key] + f.step).toFixed(1))"
          >+</button>
        </div>
      </div>
    </section>

    <!-- 底部保存栏 -->
    <footer class="sc__footer">
      <span class="sc__footer-hint">
        {{ isDirty() ? '有未保存的改动' : '所有参数已保存' }}
      </span>
      <div class="sc__footer-actions">
        <button class="sc__btn sc__btn--danger" type="button" @click="openConfirm">
          重置为默认配置
        </button>
        <button class="sc__btn sc__btn--save" type="button" :disabled="!isDirty()" @click="saveConfig">
          保存配置
        </button>
      </div>
    </footer>

    <!-- 二次确认弹窗 -->
    <div v-if="confirmVisible" class="sc__modal-mask" @click.self="closeConfirm">
      <div class="sc__modal">
        <h2 class="sc__modal-title">确认重置</h2>
        <p class="sc__modal-body">
          此操作将把所有参数恢复为系统默认值，当前未保存的改动将丢失。确定继续吗？
        </p>
        <div class="sc__modal-actions">
          <button class="sc__modal-btn" type="button" @click="closeConfirm">取消</button>
          <button class="sc__modal-btn sc__modal-btn--danger" type="button" @click="resetToDefault">
            确认重置
          </button>
        </div>
      </div>
    </div>

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" :duration="2000" />
  </div>
</template>

<style scoped>
.sc {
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
  gap: clamp(16px, 4vw, 24px);
  color: var(--guo-ink);
}

/* ---------- 顶部 ---------- */
.sc__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: clamp(16px, 4vw, 28px);
  background: var(--guo-beige-light);
  border-radius: 14px;
  border-left: 4px solid var(--guo-cyan);
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.sc__title {
  font-family: var(--guo-brush);
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  letter-spacing: 4px;
}

.sc__sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.sc__header-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

/* ---------- 参数列表 ---------- */
.sc__list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sc__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  background: var(--guo-beige-light);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(58, 54, 49, 0.04);
  transition: border-color 0.2s, box-shadow 0.2s;
  border: 1px solid transparent;
}

.sc__item--dirty {
  border-color: var(--guo-warn);
  box-shadow: 0 2px 12px rgba(212, 168, 75, 0.15);
}

.sc__item-info {
  flex: 1 1 auto;
  min-width: 0;
}

.sc__item-label {
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  display: flex;
  align-items: center;
  gap: 6px;
}

.sc__dirty-dot {
  color: var(--guo-warn);
  font-size: 10px;
}

.sc__item-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.sc__item-range {
  margin-top: 2px;
  font-size: 11px;
  color: var(--guo-ink-light);
  opacity: 0.7;
}

.sc__item-control {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 6px;
}

.sc__step-btn {
  width: 32px;
  height: 36px;
  border-radius: 8px;
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}

.sc__step-btn:hover:not(:disabled) {
  background: var(--guo-cyan);
  color: #fff;
}

.sc__step-btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.sc__input {
  width: 72px;
  height: 36px;
  text-align: center;
  border-radius: 8px;
  background: var(--guo-beige);
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  border: 1px solid transparent;
  -moz-appearance: textfield;
}

.sc__input::-webkit-outer-spin-button,
.sc__input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

.sc__input:focus {
  border-color: var(--guo-cyan);
  outline: none;
}

.sc__unit {
  font-size: 12px;
  color: var(--guo-ink-light);
  min-width: 32px;
}

/* ---------- 按钮 ---------- */
.sc__btn {
  height: 38px;
  padding: 0 20px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  transition: all 0.2s;
  cursor: pointer;
}

.sc__btn--save {
  background: var(--guo-cyan);
  color: #fff;
}

.sc__btn--save:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.sc__btn--save:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.sc__btn--reset {
  background: transparent;
  border: 1px solid var(--guo-ink-light);
  color: var(--guo-ink-light);
}

.sc__btn--reset:hover:not(:disabled) {
  border-color: var(--guo-seal);
  color: var(--guo-seal);
}

.sc__btn--reset:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.sc__btn--danger {
  background: transparent;
  border: 1px solid var(--guo-seal);
  color: var(--guo-seal);
}

.sc__btn--danger:hover {
  background: var(--guo-seal);
  color: #fff;
}

/* ---------- 底部 ---------- */
.sc__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  background: var(--guo-beige-light);
  border-radius: 12px;
  box-shadow: 0 2px 10px rgba(58, 54, 49, 0.06);
}

.sc__footer-hint {
  font-size: 13px;
  color: var(--guo-ink-light);
}

.sc__footer-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

/* ---------- 二次确认弹窗 ---------- */
.sc__modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(58, 54, 49, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 16px;
}

.sc__modal {
  width: 100%;
  max-width: 380px;
  background: var(--guo-beige-light);
  border-radius: 14px;
  padding: clamp(20px, 5vw, 28px);
  box-shadow: 0 12px 40px rgba(58, 54, 49, 0.25);
}

.sc__modal-title {
  font-family: var(--guo-brush);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
  text-align: center;
  margin-bottom: 14px;
  color: var(--guo-seal);
}

.sc__modal-body {
  font-size: 14px;
  line-height: 1.7;
  color: var(--guo-ink-light);
  text-align: center;
  margin-bottom: 22px;
}

.sc__modal-actions {
  display: flex;
  gap: 8px;
}

.sc__modal-btn {
  flex: 1;
  height: 40px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s;
}

.sc__modal-btn:not(.sc__modal-btn--danger) {
  background: var(--guo-beige);
  color: var(--guo-ink-light);
}

.sc__modal-btn--danger {
  background: var(--guo-seal);
  color: #fff;
  font-weight: 600;
}

.sc__modal-btn--danger:hover {
  background: #a03a26;
}

@media (max-width: 560px) {
  .sc__header {
    flex-direction: column;
    align-items: stretch;
  }

  .sc__header-actions {
    justify-content: flex-end;
  }

  .sc__item {
    flex-direction: column;
    align-items: stretch;
  }

  .sc__item-control {
    justify-content: flex-end;
  }

  .sc__footer {
    flex-direction: column;
    gap: 10px;
  }

  .sc__footer-actions {
    width: 100%;
    justify-content: stretch;
  }

  .sc__footer-actions .sc__btn {
    flex: 1;
  }
}
</style>
