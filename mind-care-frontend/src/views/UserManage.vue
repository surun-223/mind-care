<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="关键词"><el-input v-model="query.keyword" placeholder="姓名/账号" clearable /></el-form-item>
        <el-form-item label="状态"><el-select v-model="query.status" clearable style="width:120px"><el-option label="启用" :value="1" /><el-option label="禁用" :value="0" /></el-select></el-form-item>
        <el-form-item label="认证"><el-select v-model="query.certification" clearable style="width:130px"><el-option label="待审核" :value="1" /><el-option label="已认证" :value="2" /></el-select></el-form-item>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button type="warning" @click="query.certification = 1; load()">待认证审核</el-button>
        <el-button v-if="isSuper" type="success" @click="openCode">管理员邀请码</el-button>
      </el-form>
      <el-table :data="list" size="small">
        <el-table-column label="ID" prop="id" width="70" />
        <el-table-column label="账号" prop="username" />
        <el-table-column label="姓名" prop="realName" />
        <el-table-column label="手机" prop="phone" />
        <el-table-column label="角色"><template #default="{row}"><el-tag v-for="r in row.roles" :key="r" size="small" class="tag">{{ roleName(r) }}</el-tag></template></el-table-column>
        <el-table-column label="状态"><template #default="{row}"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template></el-table-column>
        <el-table-column label="咨询师认证"><template #default="{row}"><el-tag :type="row.certification === 2 ? 'success' : 'warning'" size="small">{{ ['未认证','待审核','已认证'][row.certification] }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="{row}">
            <el-button link type="primary" :disabled="!canManage(row)" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.certification === 1" link type="success" @click="certify(row.id, 2)">通过认证</el-button>
            <el-button v-if="row.certification === 1" link type="danger" @click="certify(row.id, 0)">驳回</el-button>
            <el-button link type="danger" :disabled="!canManage(row)" @click="remove(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination background layout="prev,pager,next" :total="total" v-model:current-page="query.page" :page-size="query.size" @current-change="load" />
    </el-card>

    <el-dialog v-model="visible" title="编辑用户" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="form.status"><el-option label="启用" :value="1" /><el-option label="禁用" :value="0" /></el-select></el-form-item>
        <el-form-item label="角色"><el-select v-model="form.roleCodes" multiple><el-option label="学生" value="STUDENT" /><el-option label="心理咨询师" value="COUNSELOR" /><el-option label="管理员" value="ADMIN" /><el-option v-if="isSuper" label="超级管理员" value="SUPER_ADMIN" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="codeVisible" title="管理员注册邀请码" width="440px">
      <el-alert type="info" :closable="false" show-icon class="mb"
        title="把该邀请码提供给需要注册管理员账号的人；只有超级管理员能查看和修改。" />
      <el-input v-model="adminCode" placeholder="邀请码" />
      <template #footer>
        <el-button @click="codeVisible=false">关闭</el-button>
        <el-button type="primary" @click="saveCode">保存新邀请码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const list = ref([]); const total = ref(0); const query = reactive({ page: 1, size: 10, keyword: '', status: null, certification: null })
const visible = ref(false); const form = reactive({})
const codeVisible = ref(false); const adminCode = ref('')
const isSuper = computed(() => store.has('SUPER_ADMIN'))
const roleName = r => ({ STUDENT: '学生', COUNSELOR: '咨询师', ADMIN: '管理员', SUPER_ADMIN: '超级管理员' }[r] || r)
// 不能操作自己；普通管理员不能操作超级管理员；超管不能操作自己（但可操作普通管理员）
const canManage = row => !(row.id === store.userId) && !(row.roles?.includes('SUPER_ADMIN') && !isSuper.value)
const load = async () => { const d = await userApi.page(query); list.value = d.records; total.value = d.total }
const openEdit = row => { Object.assign(form, { ...row, roleCodes: row.roles || [] }); visible.value = true }
const save = async () => { await userApi.update(form); ElMessage.success('保存成功'); visible.value = false; load() }
const certify = async (id, certification) => { await userApi.certify(id, certification); ElMessage.success('已处理'); load() }
const remove = async id => { await ElMessageBox.confirm('确认删除该用户？', '提示', { type: 'warning' }); await userApi.remove(id); ElMessage.success('已删除'); load() }
const openCode = async () => { adminCode.value = await userApi.adminCode(); codeVisible.value = true }
const saveCode = async () => { await userApi.updateAdminCode(adminCode.value); ElMessage.success('邀请码已更新'); codeVisible.value = false }
onMounted(load)
</script>

<style scoped>
.tag { margin-right: 4px; }
.mb { margin-bottom: 12px; }
:deep(.el-pagination) { justify-content: flex-end; margin-top: 12px; }
</style>
