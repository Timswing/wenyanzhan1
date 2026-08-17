<script setup lang="ts">
// A-22 班级看板 · 数据来自 GET /teacher/classes/overview 实时聚合
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getClassOverviewList, type ClassOverview } from '@/api/analysis'

const route = useRoute()
const router = useRouter()

// ========== 班级看板数据 ==========
const overviews = ref<ClassOverview[]>([])
const loading = ref(true)

async function loadOverview(): Promise<void> {
  loading.value = true
  try {
    const res = await getClassOverviewList()
    overviews.value = res.data ?? []
  } catch {
    overviews.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)

// ========== 当前聚焦班级（来自路由 :id，缺省取第一个） ==========
const focusedId = computed<number>(() => {
  const raw = route.params.id
  const n = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(n) && n > 0 ? n : 0
})

const focusedClass = computed<ClassOverview | null>(() => {
  if (!overviews.value.length) return null
  return overviews.value.find((c) => c.class_id === focusedId.value) ?? overviews.value[0]
})

// ========== 统计卡片（真实聚合） ==========
interface StatCard {
  key: string
  label: string
  value: string
  unit: string
  icon: string
}

const stats = computed<StatCard[]>(() => {
  const c = focusedClass.value
  const students = c?.student_count ?? 0
  const active = c?.active_count ?? 0
  return [
    { key: 'students', label: '在籍学生', value: String(students), unit: '人', icon: '👥' },
    {
      key: 'active',
      label: '近 7 日活跃',
      value: String(active),
      unit: students > 0 ? `/ ${students} 人` : '人',
      icon: '🔥',
    },
    { key: 'acc', label: '平均正确率', value: String(c?.avg_accuracy ?? 0), unit: '%', icon: '🎯' },
    { key: 'quiz', label: '累计刷题', value: String(c?.total_attempts ?? 0), unit: '次', icon: '⚔️' },
  ]
})

// ========== 各班级学习进展（近 7 日真实作答趋势） ==========
interface ClassProgress {
  id: number
  name: string
  percent: number
  bars: number[]
  focused: boolean
}

const progressList = computed<ClassProgress[]>(() => {
  return overviews.value.map((c) => {
    const values = c.daily.map((d) => d.attempts)
    const max = Math.max(...values, 1)
    const bars = values.map((v) => Math.round((v / max) * 100))
    return {
      id: c.class_id,
      name: c.class_name,
      percent: c.avg_accuracy,
      bars,
      focused: c.class_id === focusedId.value,
    }
  })
})

// ========== 跳转 ==========
function goBack(): void {
  router.push('/teacher/classes')
}

function focusClass(c: ClassProgress): void {
  if (c.id === focusedId.value) return
  router.push(`/teacher/dashboard/${c.id}`)
}
</script>

<template>
  <div class="tdash">
    <!-- 顶部 -->
    <header class="tdash__header">
      <div class="tdash__brand">
        <button class="tdash__back" type="button" @click="goBack">← 返回</button>
        <div class="tdash__brand-text">
          <h1 class="tdash__title">班级看板</h1>
          <p class="tdash__sub">
            {{ focusedClass ? focusedClass.class_name : '加载中...' }} · 班级实时聚合
          </p>
        </div>
        <div class="tdash__seal" aria-hidden="true">看</div>
      </div>
    </header>

    <!-- 统计卡片 -->
    <section class="tdash__stats">
      <div v-for="s in stats" :key="s.key" class="tdash__stat">
        <span class="tdash__stat-icon" aria-hidden="true">{{ s.icon }}</span>
        <div class="tdash__stat-body">
          <p class="tdash__stat-value">
            {{ s.value }}<span class="tdash__stat-unit">{{ s.unit }}</span>
          </p>
          <p class="tdash__stat-label">{{ s.label }}</p>
        </div>
      </div>
    </section>

    <!-- 各班级学习进展 -->
    <section class="tdash__panel">
      <div class="tdash__panel-head">
        <h2 class="tdash__panel-title">各班级学习进展</h2>
        <span class="tdash__panel-tip">近 7 日作答趋势 · 实时数据</span>
      </div>

      <div v-if="loading" class="tdash__state">加载中...</div>
      <div v-else-if="!progressList.length" class="tdash__state">暂无班级数据</div>
      <div v-else class="tdash__grid">
        <article
          v-for="p in progressList"
          :key="p.id"
          class="tdash__prog"
          :class="{ 'tdash__prog--focus': p.focused }"
          @click="focusClass(p)"
        >
          <div class="tdash__prog-head">
            <span class="tdash__prog-name">{{ p.name }}</span>
            <span class="tdash__prog-pct">{{ p.percent }}%</span>
          </div>

          <div class="tdash__bars">
            <div
              v-for="(h, i) in p.bars"
              :key="i"
              class="tdash__bar"
              :style="{ height: `${h}%` }"
            />
          </div>

          <p class="tdash__prog-foot">
            近 7 日作答趋势
            <span v-if="p.focused" class="tdash__prog-tag">当前</span>
          </p>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
.tdash {
  min-height: 100vh;
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  background: var(--color-bg-secondary);
  display: flex;
  flex-direction: column;
  gap: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
}

/* 顶部 */
.tdash__header {
  padding: clamp(var(--spacing-lg), 5vw, var(--spacing-xl));
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  border-top: 3px solid var(--color-danger);
  box-shadow: var(--shadow-sm);
}

.tdash__brand {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}

.tdash__back {
  flex-shrink: 0;
  padding: var(--spacing-xs) var(--spacing-md);
  font-size: 13px;
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-bg);
  transition: color 0.2s, border-color 0.2s;
}

.tdash__back:hover {
  color: var(--color-danger);
  border-color: var(--color-danger);
}

.tdash__brand-text {
  flex: 1;
  min-width: 0;
}

.tdash__title {
  font-size: clamp(18px, 5vw, 22px);
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 2px;
}

.tdash__sub {
  margin-top: var(--spacing-xs);
  font-size: 12px;
  color: var(--color-text-secondary);
}

.tdash__seal {
  flex-shrink: 0;
  width: clamp(40px, 12vw, 52px);
  height: clamp(40px, 12vw, 52px);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  background: var(--color-danger);
  color: var(--color-text-inverse);
  font-size: clamp(18px, 5vw, 24px);
  font-weight: 700;
}

/* 统计卡片 */
.tdash__stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--spacing-md);
}

.tdash__stat {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
  padding: var(--spacing-md) var(--spacing-lg);
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-sm);
}

.tdash__stat-icon {
  flex-shrink: 0;
  font-size: 26px;
  line-height: 1;
}

.tdash__stat-value {
  font-size: clamp(20px, 5vw, 24px);
  font-weight: 700;
  color: var(--color-text);
  letter-spacing: 1px;
}

.tdash__stat-unit {
  margin-left: 2px;
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.tdash__stat-label {
  margin-top: 2px;
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* 面板 */
.tdash__panel {
  background: var(--color-bg);
  border-radius: var(--radius-xl);
  padding: clamp(var(--spacing-md), 4vw, var(--spacing-lg));
  box-shadow: var(--shadow-sm);
}

.tdash__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-md);
  gap: var(--spacing-sm);
}

.tdash__panel-title {
  position: relative;
  padding-left: var(--spacing-md);
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
}

.tdash__panel-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 16px;
  background: var(--color-danger);
  border-radius: var(--radius-sm);
}

.tdash__panel-tip {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

.tdash__state {
  padding: var(--spacing-xl);
  text-align: center;
  font-size: 14px;
  color: var(--color-text-secondary);
}

/* 班级进展网格 */
.tdash__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--spacing-md);
}

.tdash__prog {
  padding: var(--spacing-md);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, transform 0.2s;
}

.tdash__prog:hover {
  border-color: var(--color-danger);
  box-shadow: var(--shadow-sm);
  transform: translateY(-2px);
}

.tdash__prog--focus {
  border-color: var(--color-danger);
  background: var(--color-bg);
  box-shadow: var(--shadow-sm);
}

.tdash__prog-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-sm);
}

.tdash__prog-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 1px;
}

.tdash__prog-pct {
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 700;
  color: var(--color-danger);
}

/* CSS 柱状图占位 */
.tdash__bars {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  height: 80px;
  padding: var(--spacing-xs) 0;
}

.tdash__bar {
  flex: 1;
  min-width: 6px;
  min-height: 3px;
  background: var(--color-primary-light);
  border-radius: var(--radius-sm) var(--radius-sm) 0 0;
  transition: height 0.4s ease, background 0.2s;
}

.tdash__prog--focus .tdash__bar {
  background: var(--color-danger);
}

.tdash__prog-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-xs);
  margin-top: var(--spacing-xs);
  font-size: 11px;
  color: var(--color-text-secondary);
}

.tdash__prog-tag {
  padding: 1px var(--spacing-xs);
  font-size: 10px;
  color: var(--color-text-inverse);
  background: var(--color-danger);
  border-radius: var(--radius-full);
}

@media (min-width: 640px) {
  .tdash__stats {
    grid-template-columns: repeat(4, 1fr);
  }
}
</style>
