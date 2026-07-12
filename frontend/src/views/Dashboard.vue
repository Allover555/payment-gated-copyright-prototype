<template>
  <div class="dashboard" ref="pageRoot">
    <!-- Hero 欢迎区 -->
    <section class="hero">
      <div class="hero-bg">
        <div class="particle" v-for="i in 6" :key="i" :class="`p-${i}`"></div>
      </div>
      <div class="hero-content">
        <h1 class="hero-title">
          {{ greeting }}，<span class="hero-name">{{ userStore.nickname || userStore.username || '创作者' }}</span>
        </h1>
        <p class="hero-desc">用区块链守护你的每一份创意，让灵感永不被辜负</p>
        <div class="hero-actions">
          <button class="btn-hero-primary" @click="$router.push('/works/upload')">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>
            上传作品
          </button>
          <button class="btn-hero-ghost" @click="$router.push('/marketplace')">
            探索市场 →
          </button>
        </div>
      </div>
      <div class="hero-visual">
        <svg class="hero-shield" viewBox="0 0 120 140" fill="none">
          <path d="M60 8L12 30v40c0 30 20 52 48 62 28-10 48-32 48-62V30L60 8z" 
                fill="url(#shield-grad)" stroke="rgba(255,255,255,0.3)" stroke-width="1.5"/>
          <path d="M50 70l8 8 16-16" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" class="check-path"/>
          <defs>
            <linearGradient id="shield-grad" x1="12" y1="8" x2="108" y2="132">
              <stop offset="0%" stop-color="#00b894"/>
              <stop offset="100%" stop-color="#0984e3"/>
            </linearGradient>
          </defs>
        </svg>
      </div>
    </section>

    <!-- 数据统计 - 玻璃态 -->
    <section class="stats-section">
      <div class="stat-card glass" v-for="(stat, idx) in stats" :key="stat.label"
           :style="{ '--delay': idx * 0.1 + 's' }">
        <div class="stat-icon-wrap" :class="stat.color">
          <el-icon :size="22"><component :is="stat.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </div>
        <div class="stat-badge">{{ stat.trend }}</div>
      </div>
    </section>

    <!-- 收入概览 -->
    <section class="income-section">
      <h2 class="section-heading">收入概览</h2>
      <div class="income-grid">
        <div class="income-card">
          <div class="income-header">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
            </svg>
            <span>授权收入</span>
          </div>
          <div class="income-value"><i class="cur">¥</i>{{ fmtMoney(animated.licenseIncome) }}</div>
          <div class="income-sub">{{ dashData.activeLicenses ?? 0 }} 笔生效授权</div>
        </div>
        <div class="income-card">
          <div class="income-header">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M17 1l4 4-4 4M3 11V9a4 4 0 014-4h14"/>
            </svg>
            <span>转让收入</span>
          </div>
          <div class="income-value"><i class="cur">¥</i>{{ fmtMoney(animated.transferIncome) }}</div>
          <div class="income-sub">{{ dashData.completedTransfers ?? 0 }} 笔已完成转让</div>
        </div>
        <div class="income-card total">
          <div class="income-header">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 000 7h5a3.5 3.5 0 010 7H6"/>
            </svg>
            <span>累计总收入</span>
          </div>
          <div class="income-value"><i class="cur">¥</i>{{ fmtMoney(animated.totalIncome) }}</div>
          <div class="income-sub">授权 + 转让</div>
        </div>
        <div class="income-card warn">
          <div class="income-header">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z"/>
              <line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>
            </svg>
            <span>侵权举报</span>
          </div>
          <div class="income-value">{{ fmtInt(animated.infringementCount) }}</div>
          <div class="income-sub">涉及我的作品</div>
        </div>
      </div>
    </section>

    <!-- 数据趋势图 -->
    <section class="chart-section">
      <h2 class="section-heading">数据趋势</h2>
      <div class="chart-grid">
        <div class="chart-card">
          <div class="chart-card-header">
            <span>近 7 日动态</span>
            <div class="chart-toggle">
              <button :class="{ active: trendDays === 7 }" @click="loadTrend(7)">7天</button>
              <button :class="{ active: trendDays === 14 }" @click="loadTrend(14)">14天</button>
              <button :class="{ active: trendDays === 30 }" @click="loadTrend(30)">30天</button>
            </div>
          </div>
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
        <div class="chart-card">
          <div class="chart-card-header"><span>作品类型分布</span></div>
          <div ref="pieChartRef" class="chart-container"></div>
        </div>
      </div>
    </section>

    <!-- 快捷功能 - 现代卡片 -->
    <section class="features-section">
      <h2 class="section-heading">开始创作</h2>
      <div class="feature-grid">
        <router-link to="/works/upload" class="feature-card">
          <div class="feature-icon green">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M17 8l-5-5-5 5M12 3v12"/>
            </svg>
          </div>
          <h3>上传存证</h3>
          <p>将作品哈希上链，获取不可篡改的时间戳证明</p>
          <span class="feature-arrow">→</span>
        </router-link>

        <router-link to="/works" class="feature-card">
          <div class="feature-icon blue">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
              <path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/>
            </svg>
          </div>
          <h3>我的作品</h3>
          <p>管理版权资产，查看链上确权状态和授权记录</p>
          <span class="feature-arrow">→</span>
        </router-link>

        <router-link to="/marketplace" class="feature-card">
          <div class="feature-icon purple">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/>
              <path d="M1 1h4l2.68 13.39a2 2 0 002 1.61h9.72a2 2 0 002-1.61L23 6H6"/>
            </svg>
          </div>
          <h3>作品市场</h3>
          <p>发现优质创作，浏览并申请正版授权许可</p>
          <span class="feature-arrow">→</span>
        </router-link>

        <div class="feature-card chain-feature">
          <div class="feature-icon teal">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/>
              <path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/>
            </svg>
          </div>
          <h3>链上状态</h3>
          <p>FISCO-BCOS 2.x</p>
          <span class="chain-status">
            <span class="chain-dot"></span>已连接
          </span>
        </div>
      </div>
    </section>

    <!-- 推荐 / 用户评价 - Testimonial风格 -->
    <section class="testimonials-section">
      <h2 class="section-heading">创作者都在用</h2>
      <div class="testimonials-track">
        <div class="testimonial-card" v-for="(t, idx) in testimonials" :key="idx"
             :style="{ '--card-delay': idx * 0.12 + 's' }">
          <div class="t-quote">"{{ t.quote }}"</div>
          <div class="t-author">
            <div class="t-avatar" :style="{ background: t.color }">{{ t.name[0] }}</div>
            <div>
              <div class="t-name">{{ t.name }}</div>
              <div class="t-role">{{ t.role }}</div>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick, reactive } from 'vue'
import { gsap } from 'gsap'
import { useUserStore } from '../stores/user'
import { getDashboardStats, getDashboardTrend, getTypeDistribution } from '../api/work'
import { usePageIntro } from '../composables/usePageMotion'
import * as echarts from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([LineChart, PieChart, GridComponent, TooltipComponent, LegendComponent, TitleComponent, CanvasRenderer])

const userStore = useUserStore()
const pageRoot = ref<HTMLElement | null>(null)
const reducedMotion =
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches

usePageIntro(pageRoot, [
  { selector: '.hero', y: 16 },
  { selector: '.income-card', y: 18, stagger: 0.07, delay: 0.1 },
  { selector: '.chart-card', y: 20, stagger: 0.08, delay: 0.16 },
  { selector: '.features-section .feature-card', y: 18, stagger: 0.06, delay: 0.2 },
])

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const dashData = ref<any>({})
const trendDays = ref(7)
const trendChartRef = ref<HTMLElement>()
const pieChartRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

// ---- 数字滚动（CountUp）----
const animated = reactive({
  totalWorks: 0,
  confirmedWorks: 0,
  activeLicenses: 0,
  completedTransfers: 0,
  licenseIncome: 0,
  transferIncome: 0,
  totalIncome: 0,
  infringementCount: 0,
})

function playCountUp() {
  const d = dashData.value
  const targets: Record<keyof typeof animated, number> = {
    totalWorks: Number(d.totalWorks ?? 0),
    confirmedWorks: Number(d.confirmedWorks ?? 0),
    activeLicenses: Number(d.activeLicenses ?? 0),
    completedTransfers: Number(d.completedTransfers ?? 0),
    licenseIncome: Number(d.licenseIncome ?? 0),
    transferIncome: Number(d.transferIncome ?? 0),
    totalIncome: Number(d.totalIncome ?? 0),
    infringementCount: Number(d.infringementCount ?? 0),
  }
  if (reducedMotion) {
    Object.assign(animated, targets)
    return
  }
  gsap.to(animated, {
    ...targets,
    duration: 1.6,
    ease: 'power2.out',
    stagger: 0,
  })
}

const fmtInt = (v: number) => Math.round(v).toLocaleString('en-US')
const fmtMoney = (v: number) => {
  const target = Number.isInteger(v) ? v : Math.round(v * 100) / 100
  return target.toLocaleString('en-US', { maximumFractionDigits: 2 })
}

const stats = computed(() => [
  { label: '我的作品', value: fmtInt(animated.totalWorks), icon: 'Document', color: 'blue', trend: '总数' },
  { label: '已确权', value: fmtInt(animated.confirmedWorks), icon: 'CircleCheck', color: 'green', trend: '链上' },
  { label: '授权生效', value: fmtInt(animated.activeLicenses), icon: 'Connection', color: 'amber', trend: '授权中' },
  { label: '转让完成', value: fmtInt(animated.completedTransfers), icon: 'Refresh', color: 'purple', trend: '交易' },
])

async function loadTrend(days: number) {
  trendDays.value = days
  try {
    const res: any = await getDashboardTrend(days)
    const d = res.data
    if (!d) return
    await nextTick()
    if (!trendChartRef.value) return
    if (!trendChart) {
      trendChart = echarts.init(trendChartRef.value)
    }
    const labels = (d.labels as string[]).map((l: string) => l.substring(5))
    trendChart.setOption({
      animationDuration: 1100,
      animationEasing: 'cubicOut',
      animationDurationUpdate: 600,
      animationEasingUpdate: 'cubicInOut',
      tooltip: { trigger: 'axis' },
      legend: { data: ['作品', '授权', '转让'], bottom: 0 },
      grid: { top: 16, right: 16, bottom: 36, left: 40 },
      xAxis: { type: 'category', data: labels, boundaryGap: false,
        axisLine: { lineStyle: { color: '#e0e0e0' } },
        axisLabel: { color: '#999', fontSize: 11 } },
      yAxis: { type: 'value', minInterval: 1,
        axisLine: { show: false }, splitLine: { lineStyle: { color: '#f0f0f0' } },
        axisLabel: { color: '#999', fontSize: 11 } },
      series: [
        { name: '作品', type: 'line', smooth: true, data: d.works,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(0,184,148,0.3)' }, { offset: 1, color: 'rgba(0,184,148,0.02)' }
          ])}, lineStyle: { color: '#00b894', width: 2 }, itemStyle: { color: '#00b894' }, symbol: 'circle', symbolSize: 6 },
        { name: '授权', type: 'line', smooth: true, data: d.licenses,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(9,132,227,0.3)' }, { offset: 1, color: 'rgba(9,132,227,0.02)' }
          ])}, lineStyle: { color: '#0984e3', width: 2 }, itemStyle: { color: '#0984e3' }, symbol: 'circle', symbolSize: 6 },
        { name: '转让', type: 'line', smooth: true, data: d.transfers,
          areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(108,92,231,0.3)' }, { offset: 1, color: 'rgba(108,92,231,0.02)' }
          ])}, lineStyle: { color: '#6c5ce7', width: 2 }, itemStyle: { color: '#6c5ce7' }, symbol: 'circle', symbolSize: 6 },
      ],
    })
  } catch { /* 静默 */ }
}

async function loadPie() {
  try {
    const res: any = await getTypeDistribution()
    const d = res.data
    if (!d) return
    await nextTick()
    if (!pieChartRef.value) return
    if (!pieChart) {
      pieChart = echarts.init(pieChartRef.value)
    }
    pieChart.setOption({
      animationType: 'expansion',
      animationDuration: 950,
      animationEasing: 'cubicOut',
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { bottom: 0 },
      series: [{
        type: 'pie', radius: ['40%', '70%'], center: ['50%', '45%'],
        animationDelay: (idx: number) => idx * 110,
        label: { show: true, formatter: '{b}\n{d}%', fontSize: 12 },
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        data: (d as any[]).map((item: any, i: number) => ({
          ...item,
          itemStyle: { color: ['#00b894', '#0984e3', '#6c5ce7'][i] || '#e17055' }
        })),
      }],
    })
  } catch { /* 静默 */ }
}

function handleResize() {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(async () => {
  try {
    const res: any = await getDashboardStats()
    dashData.value = res.data || {}
  } catch { /* 静默 */ }

  playCountUp()
  await nextTick()
  loadTrend(7)
  loadPie()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})

const testimonials = [
  { name: '张艺', role: '独立摄影师', quote: '上传作品后秒出存证证书，比传统版权登记快了百倍', color: '#6c5ce7' },
  { name: '李墨', role: '平面设计师', quote: '链上确权让我的设计有了铁证，再也不怕被盗用', color: '#00b894' },
  { name: '王澄', role: '音乐制作人', quote: '授权交易透明安全，收益直接到账，体验很好', color: '#0984e3' },
  { name: '陈曦', role: '视频创作者', quote: '侵权取证一键导出 PDF，维权效率大大提升', color: '#e17055' },
]
</script>

<style scoped>
.dashboard {
  max-width: 1200px;
  margin: 0 auto;
}

/* ============ Hero ============ */
.hero {
  position: relative;
  border-radius: 20px;
  padding: 48px 40px;
  margin-bottom: 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  overflow: hidden;
  background:
    radial-gradient(52% 80% at 78% 18%, rgba(0, 184, 148, 0.16), transparent 70%),
    radial-gradient(40% 70% at 12% 90%, rgba(108, 92, 231, 0.14), transparent 72%),
    linear-gradient(135deg, #0c1526 0%, #16223c 55%, #0a111f 100%);
  border: 1px solid rgba(127, 216, 255, 0.08);
}

.hero-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
}

.particle {
  position: absolute;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(0, 184, 148, 0.5);
  animation: float 6s ease-in-out infinite;
}

.p-1 { top: 20%; left: 10%; animation-delay: 0s; }
.p-2 { top: 60%; left: 25%; animation-delay: 1s; width: 4px; height: 4px; background: rgba(9, 132, 227, 0.5); }
.p-3 { top: 30%; left: 55%; animation-delay: 2s; width: 8px; height: 8px; }
.p-4 { top: 75%; left: 70%; animation-delay: 0.5s; background: rgba(108, 92, 231, 0.4); }
.p-5 { top: 15%; left: 80%; animation-delay: 3s; width: 5px; height: 5px; }
.p-6 { top: 55%; left: 90%; animation-delay: 1.5s; background: rgba(255, 255, 255, 0.2); }

@keyframes float {
  0%, 100% { transform: translateY(0) scale(1); opacity: 0.6; }
  50% { transform: translateY(-20px) scale(1.3); opacity: 1; }
}

.hero-content {
  position: relative;
  z-index: 1;
  max-width: 520px;
}

.hero-title {
  font-size: 30px;
  font-weight: 700;
  color: #fff;
  line-height: 1.3;
  margin-bottom: 12px;
  letter-spacing: -0.5px;
}

.hero-name {
  background: linear-gradient(135deg, #00b894, #81ecec);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-desc {
  color: rgba(255, 255, 255, 0.7);
  font-size: 15px;
  line-height: 1.6;
  margin-bottom: 24px;
}

.hero-actions {
  display: flex;
  gap: 12px;
}

.btn-hero-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 4px 15px rgba(0, 184, 148, 0.4);
}

.btn-hero-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(0, 184, 148, 0.5);
}

.btn-hero-ghost {
  padding: 12px 24px;
  background: rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s;
  backdrop-filter: blur(4px);
}

.btn-hero-ghost:hover {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.4);
}

.hero-visual {
  position: relative;
  z-index: 1;
}

.hero-shield {
  width: 120px;
  height: 140px;
  filter: drop-shadow(0 10px 30px rgba(0, 184, 148, 0.3));
  animation: shield-float 4s ease-in-out infinite;
}

@keyframes shield-float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.check-path {
  stroke-dasharray: 40;
  stroke-dashoffset: 40;
  animation: draw-check 1.5s ease forwards 0.5s;
}

@keyframes draw-check {
  to { stroke-dashoffset: 0; }
}

/* ============ Stats ============ */
.stats-section {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 36px;
}

.stat-card.glass {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 16px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
  overflow: hidden;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04), 0 1px 2px rgba(0, 0, 0, 0.02);
  animation: fadeUp 0.5s ease both;
  animation-delay: var(--delay);
}

@keyframes fadeUp {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.stat-card.glass::after {
  content: '';
  position: absolute;
  top: 0;
  left: 12%;
  right: 12%;
  height: 2px;
  border-radius: 2px;
  background: linear-gradient(90deg, transparent, rgba(0, 184, 148, 0.45), transparent);
  opacity: 0;
  transition: opacity 0.35s;
}

.stat-card.glass:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.08);
  border-color: rgba(0, 184, 148, 0.3);
}

.stat-card.glass:hover::after {
  opacity: 1;
}

.stat-icon-wrap {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.35s var(--ease-out-expo, ease);
}

.stat-card.glass:hover .stat-icon-wrap {
  transform: translateY(-2px) scale(1.06) rotate(-3deg);
}

.stat-icon-wrap.blue { background: linear-gradient(135deg, #dbeafe, #bfdbfe); color: #2563eb; }
.stat-icon-wrap.green { background: linear-gradient(135deg, #d1fae5, #a7f3d0); color: #059669; }
.stat-icon-wrap.amber { background: linear-gradient(135deg, #fef3c7, #fde68a); color: #d97706; }
.stat-icon-wrap.purple { background: linear-gradient(135deg, #ede9fe, #ddd6fe); color: #7c3aed; }

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.stat-badge {
  font-size: 11px;
  padding: 3px 8px;
  background: var(--bg-hover);
  border-radius: 6px;
  color: var(--text-tertiary);
  font-weight: 500;
}

/* ============ Income ============ */
.income-section {
  margin-bottom: 36px;
}

.income-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.income-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 14px;
  padding: 22px 20px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.income-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
}

.income-card.total {
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-color: #a7f3d0;
}

.income-card.warn {
  background: linear-gradient(135deg, #fff7ed, #fef3c7);
  border-color: #fde68a;
}

.income-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  margin-bottom: 12px;
}

.income-header svg {
  color: var(--text-tertiary);
}

.income-card.total .income-header svg { color: #059669; }
.income-card.warn .income-header svg { color: #f59e0b; }

.income-value {
  font-size: 28px;
  font-weight: 800;
  color: var(--text-primary);
  letter-spacing: -0.5px;
  margin-bottom: 4px;
  font-variant-numeric: tabular-nums;
}

.income-value .cur {
  font-style: normal;
  font-size: 17px;
  font-weight: 700;
  margin-right: 2px;
  opacity: 0.72;
}

.income-card.total .income-value { color: #059669; }
.income-card.warn .income-value { color: #f59e0b; }

.income-sub {
  font-size: 12px;
  color: var(--text-tertiary);
}

@media (max-width: 768px) {
  .income-grid { grid-template-columns: repeat(2, 1fr); }
}

/* ============ Charts ============ */
.chart-section {
  margin-bottom: 36px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 3fr 2fr;
  gap: 16px;
}

.chart-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 14px;
  padding: 20px;
  transition: border-color 0.3s, box-shadow 0.3s;
}

.chart-card:hover {
  border-color: rgba(0, 184, 148, 0.28);
  box-shadow: 0 10px 30px rgba(0, 184, 148, 0.07);
}

.chart-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.chart-toggle {
  display: flex;
  gap: 4px;
}

.chart-toggle button {
  padding: 4px 12px;
  border: 1px solid var(--border-light);
  border-radius: 6px;
  background: #fff;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
}

.chart-toggle button.active {
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border-color: transparent;
}

.chart-toggle button:hover:not(.active) {
  border-color: #00b894;
  color: #00b894;
}

.chart-container {
  width: 100%;
  height: 260px;
}

@media (max-width: 768px) {
  .chart-grid { grid-template-columns: 1fr; }
}

/* ============ Features ============ */
.section-heading {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 18px;
  letter-spacing: -0.3px;
}

.features-section {
  margin-bottom: 36px;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.feature-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 24px 20px;
  position: relative;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.feature-card::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 16px;
  background: linear-gradient(135deg, transparent 0%, rgba(0, 184, 148, 0.03) 100%);
  opacity: 0;
  transition: opacity 0.3s;
}

.feature-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.08);
  border-color: transparent;
}

.feature-card:hover::before {
  opacity: 1;
}

.feature-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
}

.feature-icon.green { background: linear-gradient(135deg, #d1fae5, #a7f3d0); color: #059669; }
.feature-icon.blue { background: linear-gradient(135deg, #dbeafe, #bfdbfe); color: #2563eb; }
.feature-icon.purple { background: linear-gradient(135deg, #ede9fe, #ddd6fe); color: #7c3aed; }
.feature-icon.teal { background: linear-gradient(135deg, #ccfbf1, #99f6e4); color: #0d9488; }

.feature-card h3 {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.feature-card p {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.5;
  flex: 1;
}

.feature-arrow {
  position: absolute;
  top: 20px;
  right: 20px;
  font-size: 18px;
  color: var(--text-tertiary);
  opacity: 0;
  transform: translateX(-4px);
  transition: all 0.3s;
}

.feature-card:hover .feature-arrow {
  opacity: 1;
  transform: translateX(0);
}

.chain-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  padding: 4px 10px;
  background: rgba(0, 184, 148, 0.1);
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  color: #059669;
}

.chain-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #00b894;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; box-shadow: 0 0 0 0 rgba(0, 184, 148, 0.4); }
  50% { opacity: 0.8; box-shadow: 0 0 0 4px rgba(0, 184, 148, 0); }
}

/* ============ Testimonials ============ */
.testimonials-section {
  margin-bottom: 20px;
}

.testimonials-track {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.testimonial-card {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 16px;
  padding: 22px 20px;
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
  animation: fadeUp 0.5s ease both;
  animation-delay: var(--card-delay);
  position: relative;
  overflow: hidden;
}

.testimonial-card::after {
  content: '"';
  position: absolute;
  top: -10px;
  right: 16px;
  font-size: 64px;
  font-weight: 700;
  color: rgba(0, 184, 148, 0.08);
  font-family: Georgia, serif;
  line-height: 1;
}

.testimonial-card:hover {
  transform: translateY(-4px) scale(1.02);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.06);
  border-color: rgba(0, 184, 148, 0.2);
}

.t-quote {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin-bottom: 16px;
  font-style: italic;
}

.t-author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.t-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.t-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.t-role {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-top: 1px;
}

/* ============ 响应式 ============ */
@media (max-width: 1024px) {
  .stats-section,
  .feature-grid,
  .testimonials-track {
    grid-template-columns: repeat(2, 1fr);
  }
  .hero { padding: 36px 28px; }
  .hero-shield { width: 90px; height: 105px; }
}

@media (max-width: 640px) {
  .stats-section,
  .feature-grid,
  .testimonials-track {
    grid-template-columns: 1fr;
  }
  .hero {
    flex-direction: column;
    text-align: center;
    padding: 32px 20px;
  }
  .hero-visual { margin-top: 20px; }
  .hero-actions { justify-content: center; }
}
</style>
