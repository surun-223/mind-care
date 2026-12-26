<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">🌱 心灵驿站</div>
      <el-menu :default-active="route.path" router background-color="#f7faf8" text-color="#374151" active-text-color="#0f766e">
        <el-menu-item v-for="m in menus" :key="m.path" :index="'/app/' + m.path">
          <el-icon><component :is="m.meta.icon" /></el-icon>
          <span>{{ m.meta.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="crumb">{{ route.meta.title }}</div>
        <div class="user">
          <span>{{ store.realName || store.username }}</span>
          <el-tag size="small" type="success" v-for="r in store.roles" :key="r" class="role-tag">{{ roleName(r) }}</el-tag>
          <el-button size="small" text type="primary" @click="openProfile">个人中心</el-button>
          <el-button size="small" text @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main"><router-view /></el-main>
    </el-container>
  </el-container>

  <el-dialog v-model="profileVisible" title="个人中心" width="480px">
    <el-form :model="profileForm" label-width="80px">
      <el-form-item label="账号"><el-input :model-value="store.username" disabled /></el-form-item>
      <el-form-item label="姓名"><el-input v-model="profileForm.realName" /></el-form-item>
      <el-form-item label="手机"><el-input v-model="profileForm.phone" maxlength="11" /></el-form-item>
      <el-form-item label="邮箱"><el-input v-model="profileForm.email" /></el-form-item>
      <el-form-item label="头像">
        <div class="avatar-row">
          <el-avatar v-if="profileForm.avatar" :src="profileForm.avatar" :size="48" />
          <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
            <el-button size="small">上传头像</el-button>
          </el-upload>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="profileVisible=false">取消</el-button>
      <el-button type="primary" @click="saveProfile">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '../store/user'
import { fileApi, confessionApi } from '../api'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const children = router.options.routes.find(r => r.path === '/app').children
const menus = computed(() => children.filter(m => !m.meta.roles || m.meta.roles.some(r => store.roles.includes(r))))
const roleName = r => ({ STUDENT: '学生', COUNSELOR: '咨询师', ADMIN: '管理员', SUPER_ADMIN: '超级管理员' }[r] || r)
const logout = () => { store.logout(); router.push('/') }
const profileVisible = ref(false)
const profileForm = reactive({ realName: '', phone: '', email: '', avatar: '' })
const openProfile = () => {
  Object.assign(profileForm, { realName: store.realName, phone: store.phone, email: store.email, avatar: store.avatar })
  profileVisible.value = true
}
const uploadAvatar = async ({ file }) => {
  const data = await fileApi.upload(file, 'AVATAR')
  profileForm.avatar = data.url
  ElMessage.success('头像已上传，记得保存')
}
const saveProfile = async () => {
  await store.updateProfile({ ...profileForm })
  profileVisible.value = false
  ElMessage.success('个人资料已更新')
}
// 老师/管理员登录时有未介入的高风险倾诉，弹窗预警（每用户每浏览器会话一次）
onMounted(async () => {
  if (!store.has('COUNSELOR') && !store.has('ADMIN')) return
  const key = 'mc_risk_notified_' + store.userId
  if (sessionStorage.getItem(key)) return
  try {
    const rows = await confessionApi.risks()
    const pending = rows.filter(r => r.riskHandled !== 1)
    if (!pending.length) return
    sessionStorage.setItem(key, '1')
    const latest = pending[0]
    const detail = pending.slice(0, 3)
      .map(r => `· ${r.studentName}（${r.phone}）：${r.riskHit} — ${r.createTime}`).join('\n')
    const message = `当前有 ${pending.length} 条高风险倾诉尚未介入：\n\n${detail}`
      + (pending.length > 3 ? '\n…' : '')
      + '\n\n请及时查看并联系相关学生进行心理危机干预。'
    try {
      await ElMessageBox.confirm(message, '风险预警', {
        confirmButtonText: '我知道了', cancelButtonText: '查看预警列表', type: 'warning'
      })
    } catch (e) {
      if (e === 'cancel') router.push('/confession')
    }
  } catch { /* 接口异常时静默，不阻断进入系统 */ }
})
</script>

<style scoped>
.layout { height: 100%; }
.aside { background: #f7faf8; border-right: 1px solid #e5e7eb; }
.logo { height: 60px; display: flex; align-items: center; padding-left: 20px; font-weight: 700; color: #0f766e; font-size: 18px; }
.header { background: #fff; border-bottom: 1px solid #e5e7eb; display: flex; align-items: center; justify-content: space-between; }
.crumb { font-size: 17px; font-weight: 600; color: #111827; }
.user { display: flex; align-items: center; gap: 8px; font-size: 14px; }
.role-tag { margin-right: 4px; }
.main { background: #f3f5f4; padding: 18px; }
.avatar-row { display: flex; align-items: center; gap: 12px; }
</style>
