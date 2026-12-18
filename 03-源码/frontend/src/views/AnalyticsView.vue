<template>
  <div class="analytics-page">
    <div style="margin-bottom: 18px">
      <h2>📊 我的创作数据中心</h2>
      <p style="font-size: 13px; color: var(--xhs-muted); margin-top: 6px">
        仅展示您本人的近 7 日曝光、点赞、收藏趋势（来自预计算日统计宽表 `t_creator_daily_stat`）
      </p>
    </div>

    <div class="kpi-grid" v-if="kpiCards.length">
      <div v-for="k in kpiCards" :key="k.label" class="kpi-card">
        <div class="kpi-label">{{ k.label }}</div>
        <div class="kpi-val">{{ k.value }}</div>
      </div>
    </div>

    <el-card shadow="never" style="margin-top: 18px; border-radius: 16px">
      <template #header>近 7 天个人笔记流量与互动趋势</template>
      <div ref="chartEl" style="width: 100%; height: 360px" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import http from '../api/http'

const kpiCards = ref<{ label: string; value: string | number }[]>([])
const chartEl = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

onMounted(async () => {
  const res: any = await http.get('/analytics/creator', { params: { days: 7 } })
  kpiCards.value = [
    { label: '累计发布笔记', value: res.totalNotes ?? 0 },
    { label: '近7日总曝光', value: res.totalViews },
    { label: '近7日总点赞', value: res.totalLikes },
    { label: '近7日总收藏', value: res.totalFavorites }
  ]
  const trend = res.dailyTrend || []
  await nextTick()
  if (!chartEl.value) return
  chart = echarts.init(chartEl.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['曝光量', '点赞数', '收藏数'], textStyle: { color: '#999' } },
    xAxis: { type: 'category', data: trend.map((d: any) => d.statDate), axisLabel: { color: '#999' } },
    yAxis: { type: 'value', axisLabel: { color: '#999' } },
    series: [
      { name: '曝光量', type: 'line', smooth: true, data: trend.map((d: any) => d.viewCount), itemStyle: { color: '#ff2442' } },
      { name: '点赞数', type: 'line', smooth: true, data: trend.map((d: any) => d.likeCount), itemStyle: { color: '#f59e0b' } },
      { name: '收藏数', type: 'line', smooth: true, data: trend.map((d: any) => d.favoriteCount), itemStyle: { color: '#3b82f6' } }
    ]
  })
})
</script>

<style scoped>
.analytics-page { max-width: 1100px; margin: 0 auto; }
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
