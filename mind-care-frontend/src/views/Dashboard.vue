<template>
  <div>
    <el-card shadow="never" class="hero">
      <h2>你好，{{ store.realName || store.username }} 👋</h2>
      <p>这里是你的一站式心理健康空间：预约咨询、完成测评、阅读科普，或在树洞倾诉心事。</p>
    </el-card>
    <el-row :gutter="16" class="cards" v-if="stats">
      <el-col :span="6" v-for="c in counters" :key="c.label">
        <el-card shadow="never"><div class="num">{{ c.value }}</div><div class="label">{{ c.label }}</div></el-card>
      </el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :span="8" v-for="q in quick" :key="q.title">
        <el-card shadow="hover" class="quick" @click="$router.push(q.path)">
          <el-icon :size="28" :style="{color:'#0f766e'}"><component :is="q.icon" /></el-icon>
          <h3>{{ q.title }}</h3><p>{{ q.desc }}</p>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useUserStore } from '../store/user'
import { statisticsApi } from '../api'
const store = useUserStore()
const stats = ref(null)
const counters = computed(() => stats.value ? [
  { label: '注册用户', value: stats.value.totalUsers },
  { label: '预约总数', value: stats.value.totalAppointments },
  { label: '测评报告', value: stats.value.totalReports },
  { label: '已发布资讯', value: stats.value.totalArticles }
] : [])
const quick = [
  { title: '预约咨询', desc: '查看咨询师空闲时段并在线预约', path: '/appointment', icon: 'Calendar' },
  { title: '心理测评', desc: 'SCL-90 等量表在线作答与报告', path: '/assessment', icon: 'DataAnalysis' },
  { title: '资讯中心', desc: '心理科普与活动通知', path: '/article', icon: 'Reading' },
  { title: '匿名倾诉', desc: '说出困扰，咨询师温柔回应', path: '/confession', icon: 'ChatDotRound' },
  { title: '数据统计', desc: '预约与测评结果汇总分析', path: '/statistics', icon: 'TrendCharts' },
  { title: '用户管理', desc: '角色分配与咨询师认证审核', path: '/system/user', icon: 'User' }
].filter(q => !q.path.includes('statistics') || store.has('ADMIN') || store.has('COUNSELOR'))
  .filter(q => !q.path.includes('system') || store.has('ADMIN'))
onMounted(async () => {
  if (!store.has('ADMIN') && !store.has('COUNSELOR')) return
  try { stats.value = await statisticsApi.overview({}) } catch { /* 无权限时忽略 */ }
})
</script>

<style scoped>
.hero { background: linear-gradient(120deg, #ecfdf5, #fff); margin-bottom: 16px; }
.hero h2 { margin: 0 0 8px; color: #065f46; }
.hero p { color: #4b5563; margin: 0; }
.cards { margin-bottom: 16px; }
.num { font-size: 28px; font-weight: 700; color: #0f766e; }
.label { color: #6b7280; font-size: 13px; }
.quick { cursor: pointer; text-align: center; margin-bottom: 16px; }
.quick h3 { margin: 10px 0 4px; font-size: 16px; }
.quick p { margin: 0; color: #9ca3af; font-size: 12px; }
</style>
