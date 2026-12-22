<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TitleComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { statOverviewApi, statTopApi, statTrendApi } from '@/api/stat'
import { pageAllAbnormalApi } from '@/api/abnormal'
import type { StatOverview, TopItem, TrendItem } from '@/types/stat'
import type { AbnormalRecord } from '@/types/borrow'
import { abnormalTypeMeta, formatDateTime, handleStatusMeta } from '@/utils/format'
import { useUserStore } from '@/stores/user'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'

echarts.use([
  LineChart,
  BarChart,
  PieChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  TitleComponent,
  CanvasRenderer,
])

const userStore = useUserStore()
const overview = ref<StatOverview | null>(null)
const trend = ref<TrendItem[]>([])
const topItems = ref<TopItem[]>([])
const recentAbnormal = ref<AbnormalRecord[]>([])
const loading = ref(false)

const trendEl = ref<HTMLDivElement>()
const topEl = ref<HTMLDivElement>()
const rateEl = ref<HTMLDivElement>()

let lineChart: echarts.ECharts | null = null
let barChart: echarts.ECharts | null = null
let rateChart: echarts.ECharts | null = null

async function load() {
  loading.value = true
  try {
    const [overviewData, trendData, topData, abnormalData] = await Promise.all([
      statOverviewApi(),
      statTrendApi(),
      statTopApi(5),
      pageAllAbnormalApi({ page: 1, pageSize: 5 }),
    ])
    overview.value = overviewData
    trend.value = trendData
    topItems.value = topData
    recentAbnormal.value = abnormalData.records
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  renderTrend()
  renderTop()
  renderRate()
}

function renderTrend() {
  if (!trendEl.value) {
    return
  }
  lineChart?.dispose()
  lineChart = echarts.init(trendEl.value)
  lineChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['借出', '归还'], right: 4, top: 0, itemWidth: 12, itemHeight: 12 },
    grid: { left: 8, right: 16, top: 40, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category',
      data: trend.value.map((item) => item.month),
      axisLine: { lineStyle: { color: '#E6EDEA' } },
      axisTick: { show: false },
      axisLabel: { color: '#98A5A0' },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F5F3' } },
      axisLabel: { color: '#98A5A0' },
    },
    series: [
      {
        name: '借出',
        type: 'line',
        smooth: true,
        symbolSize: 8,
        data: trend.value.map((item) => item.borrowCount),
        lineStyle: { width: 3, color: '#0E9F6E' },
        itemStyle: { color: '#0E9F6E' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(14,159,110,0.22)' },
            { offset: 1, color: 'rgba(14,159,110,0)' },
          ]),
        },
      },
      {
        name: '归还',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: trend.value.map((item) => item.returnCount),
        lineStyle: { width: 2, color: '#F59E0B' },
        itemStyle: { color: '#F59E0B' },
      },
    ],
  })
}

function renderTop() {
  if (!topEl.value) {
    return
  }
  barChart?.dispose()
  barChart = echarts.init(topEl.value)
  const titles = topItems.value.map((item) => item.title).reverse()
  const values = topItems.value.map((item) => item.borrowCount).reverse()
  barChart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 8, right: 40, top: 10, bottom: 4, containLabel: true },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#F0F5F3' } },
      axisLabel: { color: '#98A5A0' },
    },
    yAxis: {
      type: 'category',
      data: titles,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#5A6B63', width: 120, overflow: 'truncate' },
    },
    series: [
      {
        type: 'bar',
        data: values,
        barWidth: 14,
        itemStyle: {
          borderRadius: [0, 8, 8, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#12B981' },
            { offset: 1, color: '#0B7A55' },
          ]),
        },
        label: { show: true, position: 'right', color: '#5A6B63', fontSize: 12 },
      },
    ],
  })
}

function renderRate() {
  if (!rateEl.value) {
    return
  }
  rateChart?.dispose()
  rateChart = echarts.init(rateEl.value)
  const rate = overview.value?.abnormalRate ?? 0
  rateChart.setOption({
    series: [
      {
        type: 'pie',
        radius: ['62%', '82%'],
        avoidLabelOverlap: false,
        label: { show: false },
        labelLine: { show: false },
        data: [
          { value: rate, name: '异常率', itemStyle: { color: '#EF4444', borderRadius: 8 } },
          { value: Math.max(0, 100 - rate), name: '正常', itemStyle: { color: '#EAF6F1', borderRadius: 8 } },
        ],
      },
    ],
    title: {
      text: `${rate}%`,
      subtext: '异常率',
      left: 'center',
      top: '38%',
      textStyle: { fontSize: 26, color: '#10231C', fontWeight: 700 },
      subtextStyle: { fontSize: 12, color: '#98A5A0' },
    },
  })
}

function handleResize() {
  lineChart?.resize()
  barChart?.resize()
  rateChart?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  lineChart?.dispose()
  barChart?.dispose()
  rateChart?.dispose()
})
</script>

<template>
  <div class="page-shell" v-loading="loading">
    <PageHeader
      eyebrow="ADMIN · INSIGHTS"
      title="统计看板"
      subtitle="实时洞察物品流转、借用趋势与异常处理情况。"
    >
      <el-button @click="load">刷新数据</el-button>
    </PageHeader>

    <section class="stat-grid">
      <StatCard
        label="在册闲置"
        :value="overview?.itemTotal ?? 0"
        :hint="`其中可借 ${overview?.availableCount ?? 0} 件`"
        tone="green"
      >
        <template #icon><el-icon :size="20"><Box /></el-icon></template>
      </StatCard>
      <StatCard
        label="进行中的预约"
        :value="overview?.activeReservationCount ?? 0"
        :hint="`借用中 ${overview?.borrowingCount ?? 0} 条`"
        tone="amber"
      >
        <template #icon><el-icon :size="20"><Calendar /></el-icon></template>
      </StatCard>
      <StatCard
        label="已归还记录"
        :value="overview?.returnedCount ?? 0"
        :hint="`待审核物品 ${overview?.pendingAuditCount ?? 0} 件`"
        tone="blue"
      >
        <template #icon><el-icon :size="20"><CircleCheck /></el-icon></template>
      </StatCard>
      <StatCard
        label="异常率"
        :value="`${overview?.abnormalRate ?? 0}%`"
        :hint="`异常 ${overview?.abnormalCount ?? 0} 条 · 用户 ${overview?.userCount ?? 0} 人`"
        tone="rose"
      >
        <template #icon><el-icon :size="20"><Warning /></el-icon></template>
      </StatCard>
    </section>

    <section class="chart-grid">
      <div class="chart-card gl-card">
        <div class="chart-head">
          <div>
            <h3>月度借用趋势</h3>
            <p>近六个月借出与归还数量对比</p>
          </div>
          <span class="chart-badge">6 MONTHS</span>
        </div>
        <div ref="trendEl" class="chart"></div>
      </div>

      <div class="chart-card gl-card">
        <div class="chart-head">
          <div>
            <h3>热门物品 TOP 5</h3>
            <p>按累计借出次数排序</p>
          </div>
          <span class="chart-badge">POPULAR</span>
        </div>
        <div ref="topEl" class="chart"></div>
      </div>
    </section>

    <section class="bottom-grid">
      <div class="chart-card gl-card rate-card">
        <div class="chart-head">
          <div>
            <h3>异常占比</h3>
            <p>异常记录 / 已归还记录</p>
          </div>
        </div>
        <div ref="rateEl" class="rate-chart"></div>
        <div class="rate-legend">
          <span><i class="dot red"></i>异常记录 {{ overview?.abnormalCount ?? 0 }}</span>
          <span><i class="dot green"></i>已归还 {{ overview?.returnedCount ?? 0 }}</span>
        </div>
      </div>

      <div class="chart-card gl-card">
        <div class="chart-head">
          <div>
            <h3>最近异常记录</h3>
            <p>{{ userStore.isAdmin ? '最新 5 条登记，前往借用记录页处理' : '最新 5 条登记' }}</p>
          </div>
          <router-link v-if="userStore.isAdmin" to="/records" class="more-link">全部记录 →</router-link>
        </div>
        <el-table :data="recentAbnormal" size="small" class="recent-table">
          <el-table-column prop="itemTitle" label="物品" min-width="120" show-overflow-tooltip />
          <el-table-column label="类型" width="80">
            <template #default="{ row }">
              <el-tag :type="abnormalTypeMeta(row.type).type" effect="light" round size="small">
                {{ abnormalTypeMeta(row.type).text }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="handleStatusMeta(row.handleStatus).type" effect="plain" round size="small">
                {{ handleStatusMeta(row.handleStatus).text }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="登记时间" width="130">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <template #empty>
            <span class="dim">暂无异常记录</span>
          </template>
        </el-table>
      </div>
    </section>
  </div>
</template>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 16px;
  margin-bottom: 16px;
}

.chart-card {
  padding: 20px 22px;
}

.chart-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.chart-head h3 {
  font-size: 16px;
  letter-spacing: -0.02em;
}

.chart-head p {
  color: var(--gl-muted);
  font-size: 12px;
  margin-top: 2px;
}

.chart-badge {
  font-size: 10px;
  letter-spacing: 0.14em;
  color: var(--gl-primary-dark);
  background: var(--gl-surface-soft);
  padding: 4px 10px;
  border-radius: 999px;
}

.chart {
  width: 100%;
  height: 300px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 0.7fr 1.3fr;
  gap: 16px;
}

.rate-chart {
  width: 100%;
  height: 220px;
}

.rate-legend {
  display: flex;
  justify-content: center;
  gap: 18px;
  color: var(--gl-text-2);
  font-size: 12px;
}

.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 6px;
}

.dot.red {
  background: #ef4444;
}

.dot.green {
  background: #c9e9dc;
}

.more-link {
  font-size: 12px;
  color: var(--gl-primary-dark);
}

.more-link:hover {
  text-decoration: underline;
}

.recent-table {
  margin-top: 6px;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
}
</style>
