<template>
  <div class="register-page">
    <div class="card">
      <h1>注册账号</h1>
      <p class="sub">请选择身份并填写实名信息，心理咨询师需管理员审核通过后方可接单</p>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="身份" prop="roleCode">
          <el-radio-group v-model="form.roleCode">
            <el-radio value="STUDENT">学生</el-radio>
            <el-radio value="COUNSELOR">心理咨询师</el-radio>
            <el-radio value="ADMIN">管理员</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="学号 / 工号" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名（实名核验）" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="选填" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item v-if="form.roleCode === 'ADMIN'" label="邀请码" prop="inviteCode">
          <el-input v-model="form.inviteCode" placeholder="请输入超级管理员提供的邀请码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再次输入密码" />
        </el-form-item>
      </el-form>
      <el-alert v-if="form.roleCode === 'COUNSELOR'" type="warning" :closable="false" show-icon
        title="咨询师注册后为「待认证」状态，管理员审核通过后才会出现在咨询师列表中。" class="notice" />
      <el-alert v-if="form.roleCode === 'ADMIN'" type="info" :closable="false" show-icon
        title="管理员注册需超级管理员提供的邀请码；超级管理员账号由系统内置，无法通过注册获得。" class="notice" />
      <el-button type="primary" class="btn" :loading="loading" @click="submit">提交注册</el-button>
      <div class="footer">已有账号？<el-link type="primary" @click="$router.push('/login')">返回登录</el-link></div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ roleCode: 'STUDENT', username: '', realName: '', phone: '', email: '', password: '', confirmPassword: '', inviteCode: '' })
const rules = {
  roleCode: [{ required: true, message: '请选择身份', trigger: 'change' }],
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '手机号格式错误', trigger: 'blur' }],
  inviteCode: [{ validator: (rule, value, callback) => form.roleCode !== 'ADMIN' || (value && value.trim()) ? callback() : callback(new Error('请输入管理员邀请码')), trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '密码至少 6 位', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: (rule, value, callback) => value === form.password ? callback() : callback(new Error('两次密码不一致')), trigger: 'blur' }
  ]
}
const submit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await authApi.register({
      username: form.username, password: form.password, realName: form.realName,
      phone: form.phone, email: form.email, roleCode: form.roleCode, inviteCode: form.inviteCode
    })
    ElMessage.success(form.roleCode === 'COUNSELOR' ? '注册成功，请等待管理员认证' : '注册成功，请登录')
    router.push('/login')
  } finally { loading.value = false }
}
</script>

<style scoped>
.register-page { min-height: 100%; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #e8f5f0, #f8fafc); padding: 24px 0; }
.card { width: 480px; padding: 32px; background: #fff; border-radius: 16px; box-shadow: 0 12px 40px rgba(15,118,110,.12); }
h1 { margin: 0; text-align: center; color: #0f766e; font-size: 24px; }
.sub { text-align: center; color: #6b7280; margin: 8px 0 24px; font-size: 13px; }
.btn { width: 100%; margin-top: 6px; }
.notice { margin-bottom: 12px; }
.footer { margin-top: 16px; text-align: center; font-size: 13px; color: #6b7280; }
</style>
