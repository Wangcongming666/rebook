<template>
  <div class="workspace-page">
    <header class="ws-header">
      <div>
        <h2>👑 平台运营总控台（超级管理员专属）</h2>
        <p class="ws-sub">全站用户规模、内容审核健康度、近 7 日预计算宽表趋势与热门话题大盘</p>
      </div>
      <el-button type="danger" round size="small" @click="recompute">🔄 手动重算今日宽表</el-button>
    </header>

    <div class="kpi-grid" v-if="overview">
      <div class="kpi-card">
        <div class="kpi-label">全站注册用户</div>
        <div class="kpi-val">{{ overview.totalUsers }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">今日活跃用户 (DAU)</div>
        <div class="kpi-val ok">{{ overview.dailyActiveUsers ?? 0 }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">已发布笔记总数</div>
        <div class="kpi-val">{{ overview.publishedNotes }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">待审 / 申诉积压</div>
        <div class="kpi-val warn">{{ overview.pendingNotes }}</div>
      </div>
      <div class="kpi-card clickable" @click="router.push('/reviewer/queue')">
        <div class="kpi-label">审核员上报待终审</div>
        <div class="kpi-val danger">{{ overview.escalatedNotes ?? 0 }}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">全站审核通过率</div>
        <div class="kpi-val ok">{{ overview.approvalRate }}%</div>
      </div>
    </div>

    <div class="charts-grid">
      <el-card shadow="never" class="chart-card">
        <template #header>全站近 7 天流量与互动趋势（预计算宽表）</template>
        <div ref="trendEl" style="width: 100%; height: 340px" />
      </el-card>

      <el-card shadow="never" class="chart-card">
        <template #header>全站热门话题热度排行（Top 8）</template>
        <div ref="topicEl" style="width: 100%; height: 340px" />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const router = useRouter()
const overview = ref<any>(null)
const trendEl = ref<HTMLElement | null>(null)
const topicEl = ref<HTMLElement | null>(null)
let trendChart: echarts.ECharts | null = null
let topicChart: echarts.ECharts | null = null

async function loadPlatform() {
  const res: any = await http.get('/analytics/platform', { params: { days: 7 } })
  overview.value = res
  await nextTick()

  const trend = res.dailyTrend || []
  if (trendEl.value) {
    if (!trendChart) trendChart = echarts.init(trendEl.value)
    trendChart.setOption({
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
  }

  const topics = res.hotTopics || []
  if (topicEl.value) {
    if (!topicChart) topicChart = echarts.init(topicEl.value)
    topicChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 100, right: 24, top: 16, bottom: 24 },
      xAxis: { type: 'value', axisLabel: { color: '#999' } },
      yAxis: { type: 'category', data: topics.map((t: any) => '#' + t.name).reverse(), axisLabel: { color: '#999' } },
      series: [
        { name: '热度分', type: 'bar', data: topics.map((t: any) => Math.round(Number(t.hotScore || 0) * 10) / 10).reverse(), itemStyle: { color: '#ff2442', borderRadius: [0, 6, 6, 0] } }
      ]
    })
  }
}

async function recompute() {
  await http.post('/analytics/recompute')
  ElMessage.success('已触发全站当日统计宽表重算')
  loadPlatform()
}

onMounted(loadPlatform)
</script>

<style scoped>
.workspace-page { max-width: 1200px; margin: 0 auto; }
.ws-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 20px; }
.ws-sub { font-size: 13px; color: var(--xhs-muted); margin-top: 6px; }
.kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 14px; margin-bottom: 20px; }
.kpi-card { background: var(--xhs-surface); border: 1px solid var(--xhs-border); padding: 20px; border-radius: 16px; transition: border-color 0.15s, transform 0.15s; }
.kpi-card.clickable { cursor: pointer; }
.kpi-card.clickable:hover { border-color: var(--xhs-red); transform: translateY(-1px); }
.kpi-label { font-size: 13px; color: var(--xhs-muted); }
.kpi-val { font-size: 30px; font-weight: 800; margin-top: 8px; color: var(--xhs-text); }
.kpi-val.warn { color: #f59e0b; }
.kpi-val.danger { color: #ff2442; }
.kpi-val.ok { color: #10b981; }
.charts-grid { display: grid; grid-template-columns: 1.3fr 1fr; gap: 18px; }
.chart-card { border-radius: 16px; }
</style>
