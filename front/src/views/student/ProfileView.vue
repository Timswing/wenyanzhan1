<script setup lang="ts">
// A-18 个人中心（用户信息 · 学习计划 · 偏好设置 · 报告入口）
// 学习计划接入真实后端 API；偏好设置暂保留 mock 不改
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { mockProfile, mockPreference } from '@/mock/data'
import type { MockPreference } from '@/mock/data'
import Toast from '@/components/Toast.vue'
import ConfirmDialog from '@/components/ConfirmDialog.vue'
import LoadingSpinner from '@/components/LoadingSpinner.vue'
import ErrorTip from '@/components/ErrorTip.vue'
import { clearAuth } from '@/utils/auth'
import { getLearningPlan, updateLearningPlan, type LearningPlan } from '@/api/learningPlan'
import {
  createReportShare,
  revokeReportShare,
  type ReportShare,
} from '@/api/share'

const router = useRouter()

// ========== 用户信息 ==========
const profile = ref({ ...mockProfile })

// ========== 学习计划（真实 API，snake_case）==========
const plan = ref<LearningPlan>({
  daily_minutes: 30,
  daily_questions: 20,
  reminder_time: '20:00',
  enabled: true,
})
const planLoading = ref(false)
const planError = ref(false)
const planErrorMsg = ref('')
const savingPlan = ref(false)

// ========== 偏好设置 ==========
const pref = ref<MockPreference>({ ...mockPreference })
const fontSizes: MockPreference['font_size'][] = ['小', '中', '大']
const themes: MockPreference['theme'][] = ['米白', '墨绿', '夜读']

const themeDesc: Record<MockPreference['theme'], string> = {
  '米白': '护眼米白 · 默认',
  '墨绿': '墨绿沉静 · 夜读',
  '夜读': '暗色深空 · 静心',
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

// ========== 学习计划加载与保存 ==========
async function loadPlan(): Promise<void> {
  planLoading.value = true
  planError.value = false
  try {
    const { data } = await getLearningPlan()
    // 接口返回空时表单保留默认值（data 为 null/undefined 不覆盖）
    if (data) plan.value = data
  } catch (e: unknown) {
    planError.value = true
    planErrorMsg.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    planLoading.value = false
  }
}

async function savePlan(): Promise<void> {
  if (savingPlan.value) return
  savingPlan.value = true
  try {
    await updateLearningPlan(plan.value)
    showToast('学习计划已保存')
  } catch {
    showToast('保存失败，请重试', 'info')
  } finally {
    savingPlan.value = false
  }
}

function savePref(): void {
  showToast('偏好已保存')
}

// ========== 学习报告与分享 ==========
type ReportType = 'daily' | 'weekly' | 'monthly'
const reportTypes: { value: ReportType; label: string }[] = [
  { value: 'daily', label: '日报告' },
  { value: 'weekly', label: '周报告' },
  { value: 'monthly', label: '月报告' },
]
const selectedReportType = ref<ReportType>('daily')

const validDaysOptions = [1, 7, 30]
const selectedValidDays = ref<number>(7)

const sharing = ref(false)
const shareResult = ref<ReportShare | null>(null)
const revoking = ref(false)

// 报告类型映射到 reportId（占位：待后端报告实体就绪后改为查询真实 report_id）
function reportIdOfType(t: ReportType): number {
  return t === 'daily' ? 1 : t === 'weekly' ? 2 : 3
}

// 生成分享链接（loading 防重复）
async function generateShare(): Promise<void> {
  if (sharing.value) return
  sharing.value = true
  shareResult.value = null
  try {
    const reportId = reportIdOfType(selectedReportType.value)
    const { data } = await createReportShare(reportId, selectedValidDays.value)
    shareResult.value = data
    showToast('分享链接已生成')
  } catch {
    showToast('生成分享失败，请重试', 'info')
  } finally {
    sharing.value = false
  }
}

// 复制链接到剪贴板
async function copyShareLink(): Promise<void> {
  if (!shareResult.value) return
  try {
    await navigator.clipboard.writeText(shareResult.value.share_url)
    showToast('链接已复制')
  } catch {
    showToast('复制失败，请手动复制', 'info')
  }
}

// 撤销分享
async function revokeShare(): Promise<void> {
  if (revoking.value || !shareResult.value) return
  revoking.value = true
  try {
    const reportId = reportIdOfType(selectedReportType.value)
    await revokeReportShare(reportId, shareResult.value.share_id)
    shareResult.value = null
    showToast('已撤销分享')
  } catch {
    showToast('撤销失败，请重试', 'info')
  } finally {
    revoking.value = false
  }
}

// 格式化过期时间（原生 Date，禁止 dayjs）
function formatExpire(at: string): string {
  try {
    const d = new Date(at)
    if (isNaN(d.getTime())) return at
    return d.toLocaleString('zh-CN', { hour12: false })
  } catch {
    return at
  }
}

function goBack(): void {
  router.push('/student/dashboard')
}

// ========== 退出登录 ==========
const logoutVisible = ref(false)

function onLogoutClick(): void {
  logoutVisible.value = true
}

function confirmLogout(): void {
  clearAuth()
  router.push('/student/login')
}

// ========== 生命周期 ==========
onMounted(() => {
  loadPlan()
})
</script>

<template>
  <div class="profile">
    <!-- 顶部用户卡片 -->
    <header class="profile__hero">
      <button class="profile__back" type="button" @click="goBack">←</button>
      <div class="profile__avatar">{{ profile.avatar }}</div>
      <div class="profile__hero-info">
        <h1 class="profile__name">{{ profile.name }}</h1>
        <p class="profile__meta">{{ profile.class_name }} · {{ profile.student_number }}</p>
      </div>
      <div class="profile__seal" aria-hidden="true">学</div>
    </header>

    <!-- 学习数据概览 -->
    <section class="profile__stats">
      <div class="profile__stat">
        <span class="profile__stat-value">{{ profile.streak_days }}</span>
        <span class="profile__stat-label">连续天数</span>
      </div>
      <div class="profile__stat">
        <span class="profile__stat-value">{{ profile.total_vocab }}</span>
        <span class="profile__stat-label">词汇掌握</span>
      </div>
      <div class="profile__stat">
        <span class="profile__stat-value">{{ profile.total_recite }}</span>
        <span class="profile__stat-label">背诵完成</span>
      </div>
      <div class="profile__stat">
        <span class="profile__stat-value">{{ profile.accuracy }}%</span>
        <span class="profile__stat-label">正确率</span>
      </div>
    </section>

    <!-- 学习计划 -->
    <section class="profile__section">
      <h2 class="profile__section-title">
        <span class="profile__section-icon">📚</span>
        学习计划
      </h2>
      <div class="profile__card">
        <!-- 加载中 -->
        <div v-if="planLoading" class="profile__plan-state">
          <LoadingSpinner />
        </div>
        <!-- 加载失败 -->
        <ErrorTip
          v-else-if="planError"
          title="加载失败"
          :message="planErrorMsg"
          @retry="loadPlan"
        />
        <!-- 表单 -->
        <template v-else>
          <!-- 每日时长 -->
          <div class="profile__field">
            <span class="profile__field-label">每日学习时长</span>
            <div class="profile__number-row">
              <input
                v-model.number="plan.daily_minutes"
                class="profile__number-input"
                type="number"
                min="5"
                max="240"
                step="5"
              />
              <span class="profile__number-unit">分钟</span>
            </div>
          </div>

          <!-- 每日题量 -->
          <div class="profile__field">
            <span class="profile__field-label">每日刷题数量</span>
            <div class="profile__number-row">
              <input
                v-model.number="plan.daily_questions"
                class="profile__number-input"
                type="number"
                min="5"
                max="200"
                step="5"
              />
              <span class="profile__number-unit">题</span>
            </div>
          </div>

          <!-- 提醒时间 -->
          <div class="profile__field">
            <span class="profile__field-label">每日提醒时间</span>
            <input
              v-model="plan.reminder_time"
              class="profile__time-input"
              type="time"
            />
          </div>

          <!-- 启用开关 -->
          <div class="profile__field profile__field--row">
            <span class="profile__field-label">学习计划开关</span>
            <button
              class="profile__toggle"
              :class="{ 'profile__toggle--on': plan.enabled }"
              type="button"
              role="switch"
              :aria-checked="plan.enabled"
              @click="plan.enabled = !plan.enabled"
            >
              <span class="profile__toggle-knob" />
            </button>
          </div>

          <button
            class="profile__save-btn"
            type="button"
            :disabled="savingPlan"
            @click="savePlan"
          >{{ savingPlan ? '保存中…' : '保存计划' }}</button>
        </template>
      </div>
    </section>

    <!-- 偏好设置 -->
    <section class="profile__section">
      <h2 class="profile__section-title">
        <span class="profile__section-icon">⚙️</span>
        偏好设置
      </h2>
      <div class="profile__card">
        <!-- 字体大小 -->
        <div class="profile__field">
          <span class="profile__field-label">字体大小</span>
          <div class="profile__chips">
            <button
              v-for="f in fontSizes"
              :key="f"
              class="profile__chip"
              :class="{ 'profile__chip--active': pref.font_size === f }"
              type="button"
              @click="pref.font_size = f"
            >{{ f }}</button>
          </div>
        </div>

        <!-- 主题 -->
        <div class="profile__field">
          <span class="profile__field-label">阅读主题</span>
          <div class="profile__chips">
            <button
              v-for="t in themes"
              :key="t"
              class="profile__chip profile__chip--theme"
              :class="{
                'profile__chip--active': pref.theme === t,
                'profile__chip--theme-beige': pref.theme === t && t === '米白',
                'profile__chip--theme-green': pref.theme === t && t === '墨绿',
                'profile__chip--theme-dark': pref.theme === t && t === '夜读',
              }"
              type="button"
              @click="pref.theme = t"
            >{{ t }}</button>
          </div>
          <p class="profile__field-desc">{{ themeDesc[pref.theme] }}</p>
        </div>

        <button class="profile__save-btn" type="button" @click="savePref">保存偏好</button>
      </div>
    </section>

    <!-- 学习报告与分享 -->
    <section class="profile__section">
      <h2 class="profile__section-title">
        <span class="profile__section-icon">📊</span>
        学习报告与分享
      </h2>
      <div class="profile__card">
        <!-- 报告类型选择 -->
        <div class="profile__field">
          <span class="profile__field-label">报告类型</span>
          <div class="profile__chips">
            <button
              v-for="rt in reportTypes"
              :key="rt.value"
              class="profile__chip"
              :class="{ 'profile__chip--active': selectedReportType === rt.value }"
              type="button"
              @click="selectedReportType = rt.value"
            >{{ rt.label }}</button>
          </div>
        </div>

        <!-- 有效期选择 -->
        <div class="profile__field">
          <span class="profile__field-label">分享有效期</span>
          <div class="profile__chips">
            <button
              v-for="d in validDaysOptions"
              :key="d"
              class="profile__chip"
              :class="{ 'profile__chip--active': selectedValidDays === d }"
              type="button"
              @click="selectedValidDays = d"
            >{{ d }} 天</button>
          </div>
        </div>

        <!-- 生成分享按钮 -->
        <button
          class="profile__save-btn"
          type="button"
          :disabled="sharing"
          @click="generateShare"
        >{{ sharing ? '生成中…' : '生成分享链接' }}</button>

        <!-- 生成结果展示 -->
        <div v-if="shareResult" class="profile__share-result">
          <div class="profile__share-link-row">
            <input
              :value="shareResult.share_url"
              class="profile__share-link-input"
              type="text"
              readonly
            />
            <button
              class="profile__share-copy-btn"
              type="button"
              :disabled="revoking"
              @click="copyShareLink"
            >复制链接</button>
          </div>
          <p class="profile__share-expire">
            有效期 {{ shareResult.valid_days }} 天 · 过期：{{ formatExpire(shareResult.expire_at) }}
          </p>
          <button
            class="profile__share-revoke-btn"
            type="button"
            :disabled="revoking"
            @click="revokeShare"
          >{{ revoking ? '撤销中…' : '撤销分享' }}</button>
        </div>
      </div>
    </section>

    <!-- 退出登录按钮：放页面最下方，浅红边框提示危险操作 -->
    <div class="profile__logout-wrap">
      <button class="profile__logout-btn" type="button" @click="onLogoutClick">
        退出登录
      </button>
    </div>

    <!-- 退出登录确认弹窗 -->
    <ConfirmDialog
      v-model:visible="logoutVisible"
      title="退出登录"
      content="确定要退出登录吗？"
      confirm-text="退出"
      cancel-text="取消"
      type="danger"
      @confirm="confirmLogout"
    />

    <Toast v-model:visible="toastVisible" :type="toastType" :message="toastMessage" :duration="2000" />
  </div>
</template>

<style scoped>
.profile {
  --guo-beige: #f5efe2;
  --guo-beige-light: #faf6ee;
  --guo-cyan: #6ba89a;
  --guo-cyan-dark: #4f8f80;
  --guo-cyan-light: #e8f2ef;
  --guo-ink: #3a3631;
  --guo-ink-light: #6b645a;
  --guo-seal: #b8442d;
  --guo-brush: 'STKaiti', 'KaiTi', '楷体', 'STSong', 'SimSun', serif;

  min-height: 100%;
  padding: clamp(6px, 0.8vw, 10px) clamp(var(--spacing-md), 4vw, var(--spacing-lg)) clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige);
  background-image:
    radial-gradient(circle at 10% 0%, rgba(107, 168, 154, 0.08) 0%, transparent 40%),
    radial-gradient(circle at 90% 100%, rgba(184, 68, 45, 0.05) 0%, transparent 40%);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  color: var(--guo-ink);
}

/* ---------- 用户卡片 ---------- */
.profile__hero {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  border-left: 4px solid var(--guo-seal);
  box-shadow: var(--shadow-sm);
}

.profile__back {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  background: var(--guo-cyan-light);
  color: var(--guo-cyan-dark);
  font-size: 18px;
  transition: background 0.2s, color 0.2s;
}

.profile__back:hover {
  background: var(--guo-cyan);
  color: #fff;
}

.profile__avatar {
  flex-shrink: 0;
  width: clamp(48px, 14vw, 60px);
  height: clamp(48px, 14vw, 60px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-full);
  background: var(--guo-cyan);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: clamp(24px, 7vw, 30px);
  font-weight: 700;
}

.profile__hero-info {
  flex: 1;
  min-width: 0;
}

.profile__name {
  font-family: var(--guo-brush);
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 700;
  color: var(--guo-ink);
  letter-spacing: 2px;
}

.profile__meta {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.profile__seal {
  flex-shrink: 0;
  width: clamp(32px, 9vw, 38px);
  height: clamp(32px, 9vw, 38px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--guo-seal);
  color: #fff;
  font-family: var(--guo-brush);
  font-size: clamp(16px, 5vw, 18px);
  font-weight: 700;
}

/* ---------- 数据概览 ---------- */
.profile__stats {
  display: flex;
  gap: var(--spacing-xs);
  padding: var(--spacing-md) clamp(var(--spacing-sm), 3vw, var(--spacing-md));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.profile__stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.profile__stat-value {
  font-family: var(--guo-brush);
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 700;
  color: var(--guo-cyan-dark);
  line-height: 1;
}

.profile__stat-label {
  font-size: 11px;
  color: var(--guo-ink-light);
}

/* ---------- 通用 section ---------- */
.profile__section {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.profile__section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--guo-ink);
  padding-left: 4px;
}

.profile__section-icon {
  font-size: 16px;
}

/* ---------- 卡片 ---------- */
.profile__card {
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-md);
}

/* ---------- 字段 ---------- */
.profile__field {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-xs);
}

.profile__field-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--guo-ink);
}

.profile__field-desc {
  font-size: 12px;
  color: var(--guo-ink-light);
}

/* ---------- Chips ---------- */
.profile__chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-xs);
}

.profile__chip {
  height: 32px;
  padding: 0 14px;
  border-radius: var(--radius-md);
  background: var(--guo-beige);
  font-size: 13px;
  color: var(--guo-ink);
  transition: background 0.2s, color 0.2s;
}

.profile__chip:hover {
  background: var(--guo-cyan-light);
}

.profile__chip--active {
  background: var(--guo-cyan);
  color: #fff;
  font-weight: 600;
}

/* 主题专属选中配色：让选中状态更醒目 */
.profile__chip--theme-beige {
  background: #d4a84b !important;
  color: #fff !important;
  font-weight: 600;
}

.profile__chip--theme-green {
  background: #3d6b52 !important;
  color: #fff !important;
  font-weight: 600;
}

.profile__chip--theme-dark {
  background: #2a2a35 !important;
  color: #e0dccc !important;
  font-weight: 600;
}

/* ---------- 时间输入 ---------- */
.profile__time-input {
  width: 100%;
  height: 36px;
  padding: 0 var(--spacing-sm);
  border-radius: var(--radius-md);
  background: var(--guo-beige);
  font-size: 14px;
  color: var(--guo-ink);
}

/* ---------- 保存按钮 ---------- */
.profile__save-btn {
  align-self: flex-end;
  height: 36px;
  padding: 0 var(--spacing-lg);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  transition: background 0.2s;
}

.profile__save-btn:hover {
  background: var(--guo-cyan-dark);
}

/* ---------- 报告卡片 ---------- */
.profile__reports {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.profile__report-card {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--guo-beige-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
  text-align: left;
  transition: transform 0.15s, box-shadow 0.15s;
}

.profile__report-card:hover {
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.profile__report-icon {
  flex-shrink: 0;
  font-size: 28px;
}

.profile__report-body {
  flex: 1;
  min-width: 0;
}

.profile__report-title {
  font-family: var(--guo-brush);
  font-size: 16px;
  font-weight: 600;
  color: var(--guo-ink);
}

.profile__report-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--guo-ink-light);
}

.profile__report-arrow {
  flex-shrink: 0;
  font-size: 20px;
  color: var(--guo-ink-light);
}

@media (max-width: 480px) {
  .profile__stat-label {
    font-size: 10px;
  }
}

/* ---------- 退出登录按钮（危险操作，浅红描边，不抢主色） ---------- */
.profile__logout-wrap {
  margin-top: clamp(var(--spacing-sm), 3vw, var(--spacing-md));
  padding-bottom: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

.profile__logout-btn {
  width: 100%;
  height: 46px;
  border-radius: var(--radius-md);
  background: var(--guo-beige-light);
  border: 1px solid #d99a92;
  color: #b8442d;
  font-family: var(--guo-brush);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 4px;
  cursor: pointer;
  transition: background 0.2s ease, border-color 0.2s ease, color 0.2s ease;
}

.profile__logout-btn:hover {
  background: #fbecea;
  border-color: #b8442d;
  color: #8a2f1f;
}

.profile__logout-btn:active {
  transform: scale(0.99);
}

/* ---------- 学习计划表单（数字输入 + 开关） ---------- */
.profile__plan-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 160px;
}

.profile__number-row {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}

.profile__number-input {
  flex: 1;
  height: 36px;
  padding: 0 var(--spacing-sm);
  border-radius: var(--radius-md);
  background: var(--guo-beige);
  font-size: 14px;
  color: var(--guo-ink);
}

.profile__number-input:focus {
  outline: none;
  box-shadow: 0 0 0 2px var(--guo-cyan-light);
}

.profile__number-unit {
  flex-shrink: 0;
  font-size: 13px;
  color: var(--guo-ink-light);
}

/* 启用开关 */
.profile__field--row {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
}

.profile__toggle {
  position: relative;
  width: 44px;
  height: 24px;
  border-radius: var(--radius-full);
  background: var(--guo-beige);
  border: 1px solid rgba(107, 168, 154, 0.4);
  transition: background 0.2s, border-color 0.2s;
  cursor: pointer;
}

.profile__toggle--on {
  background: var(--guo-cyan);
  border-color: var(--guo-cyan-dark);
}

.profile__toggle-knob {
  position: absolute;
  top: 2px;
  left: 2px;
  width: 18px;
  height: 18px;
  border-radius: var(--radius-full);
  background: #fff;
  box-shadow: var(--shadow-sm);
  transition: transform 0.2s;
}

.profile__toggle--on .profile__toggle-knob {
  transform: translateX(20px);
}

/* ---------- 分享结果展示 ---------- */
.profile__share-result {
  margin-top: var(--spacing-sm);
  padding: var(--spacing-md);
  background: var(--guo-cyan-light);
  border-radius: var(--radius-lg);
  border-left: 3px solid var(--guo-cyan);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-sm);
}

.profile__share-link-row {
  display: flex;
  gap: var(--spacing-sm);
  align-items: stretch;
}

.profile__share-link-input {
  flex: 1;
  min-width: 0;
  height: 36px;
  padding: 0 var(--spacing-sm);
  border-radius: var(--radius-md);
  background: var(--guo-beige-light);
  font-size: 13px;
  color: var(--guo-ink);
  font-family: monospace;
}

.profile__share-copy-btn {
  flex-shrink: 0;
  height: 36px;
  padding: 0 var(--spacing-md);
  border-radius: var(--radius-md);
  background: var(--guo-cyan);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  transition: background 0.2s, opacity 0.2s;
}

.profile__share-copy-btn:hover:not(:disabled) {
  background: var(--guo-cyan-dark);
}

.profile__share-copy-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.profile__share-expire {
  font-size: 12px;
  color: var(--guo-ink-light);
}

.profile__share-revoke-btn {
  align-self: flex-start;
  height: 32px;
  padding: 0 var(--spacing-md);
  border-radius: var(--radius-md);
  background: transparent;
  border: 1px solid var(--guo-seal);
  color: var(--guo-seal);
  font-size: 12px;
  transition: background 0.2s, opacity 0.2s;
}

.profile__share-revoke-btn:hover:not(:disabled) {
  background: rgba(184, 68, 45, 0.08);
}

.profile__share-revoke-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>