<template>
  <div class="dash-page">
    <!-- 顶部 4 个核心指标卡片 -->
    <div class="kpi-grid">
      <div class="cb-card kpi-card">
        <div class="kpi-label">注册学生总数</div>
        <div class="kpi-val">{{ stats?.totalStudents ?? 0 }}</div>
        <div class="kpi-sub">活跃校园交换社区成员</div>
      </div>
      <div class="cb-card kpi-card">
        <div class="kpi-label">在架 / 总物品数</div>
        <div class="kpi-val">{{ stats?.onShelfItems ?? 0 }} <span class="kpi-dim">/ {{ stats?.totalItems ?? 0 }}</span></div>
        <div class="kpi-sub">可参与交换与匹配的闲置物品</div>
      </div>
      <div class="cb-card kpi-card">
        <div class="kpi-label">已完成 / 总交换单</div>
        <div class="kpi-val">{{ stats?.completedOrders ?? 0 }} <span class="kpi-dim">/ {{ stats?.totalOrders ?? 0 }}</span></div>
        <div class="kpi-sub">真实校园以物换物成交</div>
      </div>
      <div class="cb-card kpi-card accent">
        <div class="kpi-label">平台交换成功率</div>
        <div class="kpi-val">{{ stats?.exchangeSuccessRate ?? 0 }}%</div>
        <div class="kpi-sub">已完成占已完结订单比例</div>
      </div>
    </div>

    <!-- 待办事项快捷入口 -->
    <div class="todo-bar">
      <div class="todo-chip" @click="router.push('/admin/content?tab=items&status=PENDING_REVIEW')">
        <span>待审核物品</span>
        <el-tag :type="(stats?.pendingItemAudits || 0) > 0 ? 'danger' : 'info'" effect="dark" round>
          {{ stats?.pendingItemAudits ?? 0 }}
        </el-tag>
      </div>
      <div class="todo-chip" @click="router.push('/admin/users?certStatus=PENDING')">
        <span>待审核学号认证</span>
        <el-tag :type="(stats?.pendingCertAudits || 0) > 0 ? 'warning' : 'info'" effect="dark" round>
          {{ stats?.pendingCertAudits ?? 0 }}
        </el-tag>
      </div>
      <div class="todo-chip" @click="router.push('/admin/orders?disputeOnly=true')">
        <span>待仲裁纠纷订单</span>
        <el-tag :type="(stats?.disputedOrders || 0) > 0 ? 'danger' : 'info'" effect="dark" round>
          {{ stats?.disputedOrders ?? 0 }}
        </el-tag>
      </div>
      <div class="todo-chip" @click="router.push('/admin/governance?tab=reports')">
        <span>待处理违规举报</span>
        <el-tag :type="(stats?.pendingReports || 0) > 0 ? 'danger' : 'info'" effect="dark" round>
          {{ stats?.pendingReports ?? 0 }}
        </el-tag>
      </div>

      <div style="margin-left: auto">
        <el-radio-group v-model="days" size="small" @change="loadStats">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="14">近 14 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- ECharts 图表 2x2 矩阵 -->
    <div class="charts-grid">
      <div class="cb-card chart-card">
        <h3>用户增长与交换单趋势（近 {{ days }} 天）</h3>
        <div ref="trendChartRef" class="chart-box" />
      </div>

      <div class="cb-card chart-card">
        <h3>热门品类统计（物品数 vs 成交交换数）</h3>
        <div ref="categoryChartRef" class="chart-box" />
      </div>

      <div class="cb-card chart-card">
        <h3>交换单状态分布与成功率</h3>
        <div ref="statusChartRef" class="chart-box" />
      </div>

      <div class="cb-card chart-card">
        <h3>学生信用等级分布</h3>
        <div ref="creditChartRef" class="chart-box" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { adminApi } from '@/api'
import type { DashboardStats } from '@/types'

const router = useRouter()
const days = ref(14)
const stats = ref<DashboardStats | null>(null)

const trendChartRef = ref<HTMLElement | null>(null)
const categoryChartRef = ref<HTMLElement | null>(null)
const statusChartRef = ref<HTMLElement | null>(null)
const creditChartRef = ref<HTMLElement | null>(null)

let charts: echarts.ECharts[] = []

function disposeCharts() {
  charts.forEach((c) => c.dispose())
  charts = []
}

function renderCharts(d: DashboardStats) {
  disposeCharts()

  // 1. 用户增长与订单趋势
  if (trendChartRef.value) {
    const c = echarts.init(trendChartRef.value)
    c.setOption({
      tooltip: { trigger: 'axis' },
      legend: { bottom: 0, data: ['新增学生', '新增交换意向', '完成交换'] },
      grid: { left: 40, right: 20, top: 20, bottom: 42 },
      xAxis: { type: 'category', data: d.growthTrends.map((p) => p.date) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: '新增学生',
          type: 'line',
          smooth: true,
          areaStyle: { opacity: 0.14 },
          itemStyle: { color: '#2563eb' },
          data: d.growthTrends.map((p) => p.newUsers)
        },
        {
          name: '新增交换意向',
          type: 'line',
          smooth: true,
          areaStyle: { opacity: 0.14 },
          itemStyle: { color: '#d97706' },
          data: d.growthTrends.map((p) => p.newOrders)
        },
        {
          name: '完成交换',
          type: 'line',
          smooth: true,
          areaStyle: { opacity: 0.18 },
          itemStyle: { color: '#0f766e' },
          data: d.growthTrends.map((p) => p.completedOrders)
        }
      ]
    })
    charts.push(c)
  }

  // 2. 热门品类双柱图
  if (categoryChartRef.value) {
    const c = echarts.init(categoryChartRef.value)
    c.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { bottom: 0, data: ['发布物品数', '已完成交换数'] },
      grid: { left: 40, right: 20, top: 20, bottom: 42 },
      xAxis: { type: 'category', data: d.hotCategories.map((i) => i.categoryName) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: '发布物品数',
          type: 'bar',
          barMaxWidth: 26,
          itemStyle: { color: '#14b8a6', borderRadius: [6, 6, 0, 0] },
          data: d.hotCategories.map((i) => i.itemCount)
        },
        {
          name: '已完成交换数',
          type: 'bar',
          barMaxWidth: 26,
          itemStyle: { color: '#d97706', borderRadius: [6, 6, 0, 0] },
          data: d.hotCategories.map((i) => i.completedExchangeCount)
        }
      ]
    })
    charts.push(c)
  }

  // 3. 订单状态环形分布图
  if (statusChartRef.value) {
    const c = echarts.init(statusChartRef.value)
    c.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} 单 ({d}%)' },
      legend: { bottom: 0 },
      series: [
        {
          type: 'pie',
          radius: ['45%', '72%'],
          center: ['50%', '44%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: true, formatter: '{b}: {c}' },
          data: d.orderStatusDistribution
        }
      ]
    })
    charts.push(c)
  }

  // 4. 信用等级分布
  if (creditChartRef.value) {
    const c = echarts.init(creditChartRef.value)
    const colors = ['#059669', '#2563eb', '#d97706', '#dc2626']
    c.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 74, right: 24, top: 18, bottom: 24 },
      xAxis: { type: 'value', minInterval: 1 },
      yAxis: { type: 'category', data: d.creditLevelDistribution.map((x) => x.name) },
      series: [
        {
          type: 'bar',
          barMaxWidth: 24,
          data: d.creditLevelDistribution.map((x, idx) => ({
            value: x.value,
            itemStyle: { color: colors[idx % colors.length], borderRadius: [0, 6, 6, 0] }
          }))
        }
      ]
    })
    charts.push(c)
  }
}

async function loadStats() {
  const res = await adminApi.dashboard(days.value)
  stats.value = res.data
  await nextTick()
  renderCharts(res.data)
}

function handleResize() {
  charts.forEach((c) => c.resize())
}

onMounted(() => {
  loadStats()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  disposeCharts()
})
</script>

<style scoped>
.dash-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 1000px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.kpi-card {
  padding: 18px 20px;
}

.kpi-card.accent {
  background: linear-gradient(135deg, #0f766e, #115e59);
  color: #fff;
  border-color: transparent;
}

.kpi-label {
  font-size: 13px;
  opacity: 0.78;
}

.kpi-val {
  font-size: 30px;
  font-weight: 800;
  margin: 6px 0 4px;
}

.kpi-dim {
  font-size: 16px;
  font-weight: 500;
  opacity: 0.65;
}

.kpi-sub {
  font-size: 12px;
  opacity: 0.72;
}

.todo-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.todo-chip {
  background: #fff;
  border: 1px solid var(--cb-border);
  border-radius: 10px;
  padding: 8px 14px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: border-color 0.15s;
}

.todo-chip:hover {
  border-color: var(--cb-primary);
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 1000px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}

.chart-card {
  padding: 18px 20px;
}

.chart-card h3 {
  margin: 0 0 12px;
  font-size: 15px;
}

.chart-box {
  height: 300px;
  width: 100%;
}
</style>
