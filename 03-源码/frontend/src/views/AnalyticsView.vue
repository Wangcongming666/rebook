<template>
  <div class="analytics-page">
    <div class="page-head">
      <div>
        <h2>📊 我的创作数据中心</h2>
        <p class="page-sub">
          展示您本人的近 {{ days }} 日曝光、点赞、收藏趋势及爆款笔记排行（来自预计算日统计宽表 <code>t_creator_daily_stat</code>）
        </p>
      </div>
      <el-radio-group v-model="days" size="small" @change="loadAnalytics">
        <el-radio-button :value="7">近 7 日</el-radio-button>
        <el-radio-button :value="30">近 30 日</el-radio-button>
      </el-radio-group>
    </div>

    <div class="kpi-grid" v-if="kpiCards.length">
      <div v-for="k in kpiCards" :key="k.label" class="kpi-card">
        <div class="kpi-label">{{ k.label }}</div>
        <div class="kpi-val">{{ k.value }}</div>
      </div>
    </div>

    <el-card shadow="never" style="margin-top: 18px; border-radius: 16px">
      <template #header>近 {{ days }} 天个人笔记流量与互动趋势</template>
      <div ref="chartEl" style="width: 100%; height: 360px" />
    </el-card>

    <el-card v-if="topNotes.length" shadow="never" style="margin-top: 18px; border-radius: 16px">
      <template #header>🔥 个人爆款笔记排行（Top 5）</template>
      <el-table :data="topNotes" style="width: 100%">
        <el-table-column prop="title" label="笔记标题" min-width="240" />
        <el-table-column prop="channel" label="频道" width="90" />
        <el-table-column prop="viewCount" label="浏览" width="90" />
        <el-table-column prop="likeCount" label="点赞" width="90" />
        <el-table-column prop="favoriteCount" label="收藏" width="90" />
        <el-table-column label="热度" width="100">
          <template #default="{ row }">{{ Math.round(Number(row.hotScore || 0)) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import http from '../api/http'

const days = ref<7 | 30>(7)
const kpiCards = ref<{ label: string; value: string | number }[]>([])
const topNotes = ref<any[]>([])
const chartEl = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

async function loadAnalytics() {
  const res: any = await http.get('/analytics/creator', { params: { days: days.value } })
  kpiCards.value = [
    { label: '累计发布笔记', value: res.totalNotes ?? 0 },
    { label: `近${days.value}日总曝光`, value: res.totalViews ?? 0 },
    { label: `近${days.value}日总点赞`, value: res.totalLikes ?? 0 },
    { label: `近${days.value}日总收藏`, value: res.totalFavorites ?? 0 }
  ]
  topNotes.value = res.topNotes || []
  const trend = res.dailyTrend || []
  await nextTick()
  if (!chartEl.value) return
  if (!chart) {
    chart = echarts.init(chartEl.value)
  }
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['曝光量', '点赞数', '收藏数'], textStyle: { color: '#999' } },
    grid: { left: 56, right: 24, top: 44, bottom: 32 },
    xAxis: { type: 'category', data: trend.map((d: any) => d.statDate), axisLabel: { color: '#999' } },
    yAxis: { type: 'value', axisLabel: { color: '#999' } },
    series: [
      {
        name: '曝光量',
        type: 'line',
        smooth: true,
        showSymbol: true,
        areaStyle: { color: 'rgba(255, 36, 66, 0.08)' },
        data: trend.map((d: any) => d.viewCount),
        itemStyle: { color: '#ff2442' }
      },
      {
        name: '点赞数',
        type: 'line',
        smooth: true,
        showSymbol: true,
        data: trend.map((d: any) => d.likeCount),
        itemStyle: { color: '#f59e0b' }
      },
      {
        name: '收藏数',
        type: 'line',
        smooth: true,
        showSymbol: true,
        data: trend.map((d: any) => d.favoriteCount),
        itemStyle: { color: '#3b82f6' }
      }
    ]
  })
}

function handleResize() {
  chart?.resize()
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  loadAnalytics()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.analytics-page { max-width: 1100px; margin: 0 auto; }
.page-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 18px; flex-wrap: wrap; }
.page-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
.page-sub code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; padding: 1px 6px; border-radius: 6px; background: var(--xhs-surface); }
.kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.kpi-card { background: var(--xhs-surface); border: 1px solid var(--xhs-border); padding: 18px 20px; border-radius: 14px; }
.kpi-label { font-size: 13px; color: var(--xhs-muted); }
.kpi-val { font-size: 26px; font-weight: 800; margin-top: 6px; color: var(--xhs-text); }
@media (max-width: 768px) {
  .kpi-grid { grid-template-columns: repeat(2, 1fr); gap: 10px; }
  .kpi-card { padding: 14px; }
  .kpi-val { font-size: 22px; }
}
</style>
