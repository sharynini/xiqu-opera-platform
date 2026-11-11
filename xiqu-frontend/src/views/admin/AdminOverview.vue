<template>
  <div class="overview-page">
    <header class="page-header">
      <h2 class="page-title">数据概览</h2>
      <p class="page-subtitle">平台运营数据监测</p>
    </header>

    <div v-if="loading" class="loading-box">
      <span class="loading-icon">🪭</span>
      <p>数据加载中...</p>
    </div>

    <template v-else>
      <!-- 统计卡片 -->
      <div class="stat-cards">
        <div v-for="card in statCards" :key="card.key" class="stat-card">
          <div class="stat-icon">{{ card.icon }}</div>
          <div class="stat-info">
            <p class="stat-label">{{ card.label }}</p>
            <p class="stat-value">{{ card.value }}</p>
          </div>
        </div>
      </div>

      <!-- 图表区 -->
      <div class="charts-row">
        <div class="chart-box">
          <h3>剧目分类分布</h3>
          <div ref="categoryChartRef" class="chart"></div>
        </div>
        <div class="chart-box">
          <h3>年代分布</h3>
          <div ref="dynastyChartRef" class="chart"></div>
        </div>
      </div>

      <div class="chart-box chart-full">
        <h3>近 7 天用户注册趋势</h3>
        <div ref="growthChartRef" class="chart chart-tall"></div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, nextTick } from 'vue'
import * as echarts from 'echarts'
import axios from '@/api/http'
import { ElMessage } from 'element-plus'

const loading = ref(true)
const overview = ref({})
const categoryData = ref([])
const dynastyData = ref([])
const growthData = ref([])

const categoryChartRef = ref(null)
const dynastyChartRef = ref(null)
const growthChartRef = ref(null)

let categoryChart = null
let dynastyChart = null
let growthChart = null

const CHART_COLORS = ['#C62D2D', '#D4AF37', '#2E5A88', '#7CBAA5', '#8B0000', '#E8453C', '#A52424', '#E5C76B']

const statCards = computed(() => [
  { key: 'operas', icon: '🎭', label: '总剧目数', value: overview.value.totalOperas ?? '-' },
  { key: 'users', icon: '👤', label: '总用户数', value: overview.value.totalUsers ?? '-' },
  { key: 'posts', icon: '📜', label: '总帖子数', value: overview.value.totalPosts ?? '-' },
  { key: 'ai', icon: '🤖', label: 'AI 问答次数', value: overview.value.totalAiChats ?? '-' }
])

async function fetchData() {
  loading.value = true
  try {
    const [ov, cat, dyn, growth] = await Promise.all([
      axios.get('/admin/overview'),
      axios.get('/admin/stat/category'),
      axios.get('/admin/stat/dynasty'),
      axios.get('/admin/stat/user-growth')
    ])
    if (ov.data.success) overview.value = ov.data.data
    if (cat.data.success) categoryData.value = cat.data.data || []
    if (dyn.data.success) dynastyData.value = dyn.data.data || []
    if (growth.data.success) growthData.value = growth.data.data || []
  } catch (e) {
    ElMessage.error('加载统计数据失败')
  } finally {
    loading.value = false
    await nextTick()
    initCharts()
  }
}

function initCharts() {
  if (categoryChartRef.value) {
    categoryChart = echarts.init(categoryChartRef.value)
    categoryChart.setOption({
      color: CHART_COLORS,
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { bottom: 0, textStyle: { color: '#666' } },
      series: [{
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['50%', '45%'],
        label: { color: '#444' },
        data: categoryData.value.map(item => ({ name: item.name, value: item.value }))
      }]
    })
  }
  if (dynastyChartRef.value) {
    dynastyChart = echarts.init(dynastyChartRef.value)
    dynastyChart.setOption({
      color: CHART_COLORS,
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', data: dynastyData.value.map(item => item.name) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{ type: 'bar', barWidth: '45%', itemStyle: { borderRadius: [4, 4, 0, 0] }, data: dynastyData.value.map(item => item.value) }]
    })
  }
  if (growthChartRef.value) {
    growthChart = echarts.init(growthChartRef.value)
    growthChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', boundaryGap: false, data: growthData.value.map(item => item.date) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.15 },
        lineStyle: { color: '#C62D2D', width: 2 },
        itemStyle: { color: '#C62D2D' },
        data: growthData.value.map(item => item.count)
      }]
    })
  }
}

function handleResize() {
  categoryChart?.resize()
  dynastyChart?.resize()
  growthChart?.resize()
}

onMounted(() => {
  fetchData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  categoryChart?.dispose()
  dynastyChart?.dispose()
  growthChart?.dispose()
})
</script>

<style scoped>
.overview-page { max-width: 1200px; }

.page-header { margin-bottom: 24px; }
.page-title { margin: 0 0 4px; color: #1A1A1A; font-size: 22px; }
.page-subtitle { margin: 0; color: #999; font-size: 13px; }

.loading-box { text-align: center; padding: 80px 0; color: #999; }
.loading-icon { font-size: 32px; display: inline-block; animation: spin 1.2s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

.stat-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #fff;
  border-radius: 12px;
  padding: 20px 22px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}
.stat-icon { font-size: 30px; }
.stat-label { margin: 0 0 4px; color: #999; font-size: 13px; }
.stat-value { margin: 0; color: #C62D2D; font-size: 26px; font-weight: 600; }

.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}
.chart-box {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
}
.chart-box h3 { margin: 0 0 12px; font-size: 15px; color: #1A1A1A; }
.chart { height: 280px; }
.chart-full { margin-bottom: 8px; }
.chart-tall { height: 300px; }

@media (max-width: 900px) {
  .charts-row { grid-template-columns: 1fr; }
}
</style>
