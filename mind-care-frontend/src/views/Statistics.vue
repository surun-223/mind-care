<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="开始"><el-date-picker v-model="range[0]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="默认近30天" /></el-form-item>
        <el-form-item label="结束"><el-date-picker v-model="range[1]" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-button type="primary" @click="load">查询</el-button>
      </el-form>
    </el-card>
    <el-row :gutter="16">
      <el-col :span="8"><div ref="pie1" class="chart"></div></el-col>
      <el-col :span="8"><div ref="pie2" class="chart"></div></el-col>
      <el-col :span="8"><div ref="bar" class="chart"></div></el-col>
    </el-row>
    <el-card shadow="never">
      <div class="section-title">咨询师完成量 TOP10</div>
      <el-table :data="data.topCounselors || []" size="small">
        <el-table-column label="咨询师ID" prop="counselorId" />
        <el-table-column label="完成咨询数" prop="cnt" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { statisticsApi } from '../api'
const range = ref([])
const data = ref({})
const pie1 = ref(); const pie2 = ref(); const bar = ref()
const statusName = { PENDING: '待确认', CONFIRMED: '已确认', COMPLETED: '已完成', CANCELLED: '已取消', REJECTED: '已拒绝' }
const levelName = { NORMAL: '正常', MILD: '轻度', MODERATE: '中度', SEVERE: '重度' }
const toPairs = (obj, names) => Object.entries(obj || {}).map(([k, v]) => ({ name: names[k] || k, value: v }))
const render = async () => {
  await nextTick()
  echarts.init(pie1.value).setOption({
    title: { text: '预约状态分布', left: 'center' }, tooltip: { trigger: 'item' },
    series: { type: 'pie', radius: '60%', data: toPairs(data.value.appointmentStatus, statusName) }
  })
  echarts.init(pie2.value).setOption({
    title: { text: '测评等级分布', left: 'center' }, tooltip: { trigger: 'item' },
    series: { type: 'pie', radius: '60%', data: toPairs(data.value.reportLevel, levelName) }
  })
  const scales = data.value.scaleSummary || []
  echarts.init(bar.value).setOption({
    title: { text: '量表使用与均分', left: 'center' }, tooltip: {},
    xAxis: { data: scales.map(s => '量表' + s.scaleId) }, yAxis: {},
    series: [{ type: 'bar', data: scales.map(s => Number(s.cnt)) }]
  })
}
const load = async () => {
  data.value = await statisticsApi.overview({ start: range.value[0], end: range.value[1] })
  render()
}
onMounted(load)
</script>

<style scoped>
.chart { height: 320px; background: #fff; border-radius: 8px; margin-bottom: 16px; }
.section-title { font-weight: 600; margin-bottom: 12px; }
</style>
