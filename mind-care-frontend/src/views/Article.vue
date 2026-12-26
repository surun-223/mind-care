<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="分类">
          <el-select v-model="categoryId" clearable placeholder="全部分类" @change="load">
            <el-option v-for="c in categories" :key="c.id" :label="c.categoryName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词"><el-input v-model="query.keyword" placeholder="标题/摘要" clearable /></el-form-item>
        <el-button type="primary" @click="load">搜索</el-button>
        <el-button v-if="isAdmin" type="success" @click="openEditor()">发布资讯</el-button>
      </el-form>
      <el-table :data="list" size="small">
        <el-table-column label="标题" prop="title" show-overflow-tooltip />
        <el-table-column label="分类" prop="categoryName" width="110" />
        <el-table-column label="作者" prop="authorName" width="110" />
        <el-table-column label="阅读" prop="viewCount" width="80" />
        <el-table-column label="发布时间" prop="publishTime" width="170" />
        <el-table-column label="操作" width="200">
          <template #default="{row}">
            <el-button link type="primary" @click="detail(row.id)">阅读</el-button>
            <template v-if="isAdmin">
              <el-button link type="warning" @click="openEditor(row)">编辑</el-button>
              <el-button link type="danger" @click="offline(row.id)">下架</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination background layout="prev,pager,next" :total="total" v-model:current-page="query.page" :page-size="query.size" @current-change="load" />
    </el-card>

    <el-dialog v-model="detailVisible" :title="article?.title" width="720px">
      <div class="summary">{{ article?.summary }}</div>
      <div class="content" v-html="article?.content"></div>
    </el-dialog>

    <el-dialog v-model="editorVisible" :title="form.id ? '编辑资讯' : '发布资讯'" width="680px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="分类"><el-select v-model="form.categoryId"><el-option v-for="c in categories" :key="c.id" :label="c.categoryName" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" /></el-form-item>
        <el-form-item label="封面URL"><el-input v-model="form.coverImage" placeholder="可先通过文件上传接口获取 URL" /></el-form-item>
        <el-form-item label="正文"><el-input v-model="form.content" type="textarea" :rows="8" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="form.status"><el-option label="草稿" value="DRAFT" /><el-option label="发布" value="PUBLISHED" /></el-select></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="editorVisible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { articleApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const isAdmin = computed(() => store.has('ADMIN'))
const categories = ref([]); const list = ref([]); const total = ref(0)
const categoryId = ref(null); const query = reactive({ page: 1, size: 10, keyword: '' })
const article = ref(null); const detailVisible = ref(false)
const editorVisible = ref(false); const form = reactive({})
const load = async () => { const d = await articleApi.list({ ...query, categoryId: categoryId.value }); list.value = d.records; total.value = d.total }
const detail = async id => { article.value = await articleApi.detail(id); detailVisible.value = true }
const openEditor = row => { Object.assign(form, row || { id: null, categoryId: categories.value[0]?.id, status: 'DRAFT', isTop: 0 }); editorVisible.value = true }
const save = async () => { await articleApi.save(form); ElMessage.success('保存成功'); editorVisible.value = false; load() }
const offline = async id => { await ElMessageBox.confirm('确认下架该资讯？', '提示'); await articleApi.offline(id); ElMessage.success('已下架'); load() }
onMounted(async () => { categories.value = await articleApi.categories(); load() })
</script>

<style scoped>
.summary { color: #6b7280; margin-bottom: 12px; }
.content { line-height: 1.9; color: #374151; }
:deep(.el-pagination) { justify-content: flex-end; margin-top: 12px; }
</style>
