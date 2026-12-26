<template>
  <div class="login-page" :style="{ '--accent': theme.color, '--accent-soft': theme.soft }">
    <div class="card">
      <h1>心理健康管理系统</h1>
      <p class="sub">请选择身份登录</p>

      <el-radio-group v-model="loginRole" class="role-switch" @change="applyDemo">
        <el-radio-button v-for="r in roleOptions" :key="r.code" :value="r.code">{{ r.label }}</el-radio-button>
      </el-radio-group>
      <div class="role-desc">{{ theme.desc }}</div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" @keyup.enter="submit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="账号" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="密码" size="large" />
        </el-form-item>
        <el-button class="btn" size="large" :loading="loading" @click="submit">{{ theme.label }}登录</el-button>
      </el-form>

      <div class="tips">演示账号：<b>{{ theme.account }}</b>　密码：123456（切换身份会自动填入）</div>
      <div class="register-link">还没有账号？<el-link type="primary" @click="$router.push('/register')">立即注册</el-link></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const roleOptions = [
  { code: 'STUDENT', label: '学生', account: '20240001', desc: '预约咨询 · 心理测评 · 匿名倾诉', color: '#0f766e', soft: '#e8f5f0' },
  { code: 'COUNSELOR', label: '心理咨询师', account: 'teacher01', desc: '处理预约 · 回复倾诉 · 管理量表', color: '#2563eb', soft: '#e8f0fe' },
  { code: 'ADMIN', label: '管理员', account: 'admin', desc: '用户审核 · 资讯发布 · 数据统计', color: '#7c3aed', soft: '#f1eafe' }
]
const loginRole = ref('STUDENT')
const theme = computed(() => roleOptions.find(r => r.code === loginRole.value))
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const applyDemo = () => {
  form.username = theme.value.account
  form.password = '123456'
}
const submit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await store.login(form)
    if (!data.roles.includes(loginRole.value)) {
      ElMessage.warning(`该账号实际身份为「${data.roles.join('/')}」，已按实际身份登录`)
    } else {
      ElMessage.success('登录成功')
    }
    router.push('/app/dashboard')
  } finally { loading.value = false }
}
onMounted(applyDemo)
</script>

<style scoped>
.login-page { min-height: 100%; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, var(--accent-soft), #f8fafc); }
.card { width: 420px; padding: 32px 36px; background: #fff; border-radius: 16px; box-shadow: 0 12px 40px rgba(15,118,110,.12); }
h1 { margin: 0; text-align: center; color: var(--accent); font-size: 24px; transition: color .2s; }
.sub { text-align: center; color: #6b7280; margin: 8px 0 18px; }
.role-switch { display: flex; width: 100%; }
.role-switch :deep(.el-radio-button) { flex: 1; }
.role-switch :deep(.el-radio-button__inner) { width: 100%; }
.role-desc { text-align: center; color: var(--accent); font-size: 12px; margin: 12px 0 18px; }
.btn { width: 100%; background: var(--accent); border-color: var(--accent); }
.btn:hover, .btn:focus { background: var(--accent); border-color: var(--accent); opacity: .9; }
.tips { margin-top: 18px; font-size: 12px; color: #9ca3af; text-align: center; }
.tips b { color: var(--accent); }
.register-link { margin-top: 8px; font-size: 13px; color: #6b7280; text-align: center; }
</style>
