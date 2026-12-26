<template>
  <div>
    <el-card shadow="never" class="post-box">
      <div class="post-title">
        🌳 树洞来信 <span>你的身份将被匿名保护，咨询师不会看到真实账号</span>
        <el-button v-if="isManager" link type="danger" size="small" class="risk-btn" @click="openRisks">风险预警</el-button>
      </div>
      <el-input v-model="content" type="textarea" :rows="3" maxlength="2000" show-word-limit placeholder="写下此刻的困扰……" />
      <div class="post-actions">
        <el-checkbox-group v-model="moods">
          <el-checkbox v-for="m in moodOptions" :key="m" :value="m" size="small">{{ m }}</el-checkbox>
        </el-checkbox-group>
        <el-button type="primary" @click="publish">匿名发布</el-button>
      </div>
    </el-card>

    <el-card shadow="never" v-for="c in list" :key="c.id" class="post">
      <div class="head">
        <span class="nickname">{{ c.nickname }}</span>
        <el-tag v-for="t in parseTags(c.moodTags)" :key="t" size="small" type="info" class="tag">{{ t }}</el-tag>
        <span class="time">{{ c.createTime }}</span>
      </div>
      <div class="body">{{ c.content }}</div>
      <el-alert v-if="c.riskLevel === 'HIGH'" class="care" type="warning" :closable="false" show-icon
        title="我们注意到这条倾诉可能包含危机信号。请别独自承受——尽快联系学校心理中心或辅导员，必要时拨打当地心理援助热线。" />
      <div class="replies" v-if="c.replies?.length">
        <div class="reply" v-for="r in c.replies" :key="r.id">
          <b>{{ r.counselorName }}：</b>{{ r.content }} <span class="time">{{ r.createTime }}</span>
        </div>
      </div>
      <div class="actions">
        <el-button v-if="isManager" link type="primary" size="small" @click="openReply(c)">回复</el-button>
        <el-button v-if="isManager" link type="danger" size="small" @click="hide(c.id)">隐藏</el-button>
        <el-button v-if="c.own" link type="danger" size="small" @click="remove(c.id)">删除</el-button>
        <el-button link size="small" @click="loadDetail(c.id)">{{ c.replies?.length ? '收起/刷新' : '查看回复' }}</el-button>
      </div>
    </el-card>
    <el-pagination background layout="prev,pager,next" :total="total" v-model:current-page="query.page" :page-size="query.size" @current-change="load" />

    <el-dialog v-model="replyVisible" title="回复倾诉" width="520px">
      <el-input v-model="replyContent" type="textarea" :rows="4" placeholder="请温和、专业地回应……" />
      <template #footer>
        <el-checkbox v-model="anonymous" style="float:left">匿名回复</el-checkbox>
        <el-button @click="replyVisible=false">取消</el-button><el-button type="primary" @click="doReply">发送</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="riskVisible" title="风险预警（仅老师可见，请勿外传）" width="760px">
      <el-alert type="error" :closable="false" show-icon class="risk-note"
        title="以下倾诉命中危机关键词，内含发布学生真实身份，仅供心理危机干预使用。" />
      <el-empty v-if="!riskRows.length" description="暂无风险预警" />
      <el-table :data="riskRows" size="small" v-else>
        <el-table-column label="编号" prop="anonymousNo" width="130" />
        <el-table-column label="内容" prop="content" show-overflow-tooltip />
        <el-table-column label="命中词" prop="riskHit" width="120" />
        <el-table-column label="学生" prop="studentName" width="100" />
        <el-table-column label="电话" prop="phone" width="120" />
        <el-table-column label="时间" prop="createTime" width="160" />
        <el-table-column label="处理" width="90">
          <template #default="{row}">
            <el-tag v-if="row.riskHandled === 1" type="success" size="small">已介入</el-tag>
            <el-button v-else link type="danger" size="small" @click="handleRisk(row)">标记介入</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confessionApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const isManager = computed(() => store.has('ADMIN') || store.has('COUNSELOR'))
const list = ref([]); const total = ref(0); const query = reactive({ page: 1, size: 10 })
const content = ref(''); const moods = ref([]); const moodOptions = ['焦虑', '失眠', '学业压力', '人际', '情绪低落', '其他']
const replyVisible = ref(false); const replyContent = ref(''); const anonymous = ref(true); const currentId = ref(null)
const riskVisible = ref(false); const riskRows = ref([])
const parseTags = s => { try { return s ? JSON.parse(s) : [] } catch { return [] } }
const load = async () => { const d = await confessionApi.list(query); list.value = d.records; total.value = d.total }
const publish = async () => {
  if (!content.value.trim()) return ElMessage.warning('请先写下想说的话')
  await confessionApi.publish({ content: content.value, moodTags: JSON.stringify(moods.value) })
  content.value = ''; moods.value = []; ElMessage.success('已匿名发布'); load()
}
const loadDetail = async id => {
  const d = await confessionApi.detail(id)
  const item = list.value.find(x => x.id === id); if (item) item.replies = d.replies
}
const openReply = c => { currentId.value = c.id; replyContent.value = ''; replyVisible.value = true }
const doReply = async () => {
  await confessionApi.reply({ confessionId: currentId.value, content: replyContent.value, isAnonymous: anonymous.value ? 1 : 0 })
  replyVisible.value = false; ElMessage.success('回复成功'); load()
}
const hide = async id => { await ElMessageBox.confirm('确认隐藏该内容？', '提示'); await confessionApi.hide(id); ElMessage.success('已隐藏'); load() }
const openRisks = async () => { riskRows.value = await confessionApi.risks(); riskVisible.value = true }
const handleRisk = async row => {
  await ElMessageBox.confirm(`确认已联系 ${row.studentName} 进行危机干预？`, '风险处理', { type: 'warning' })
  await confessionApi.handleRisk(row.id); ElMessage.success('已标记为介入处理'); openRisks()
}
const remove = async id => {
  await ElMessageBox.confirm('删除后不可恢复，确认删除这条倾诉？', '提示', { type: 'warning' })
  await confessionApi.remove(id); ElMessage.success('已删除'); load()
}
onMounted(load)
</script>

<style scoped>
.post-box { margin-bottom: 16px; }
.post-title { font-weight: 600; color: #0f766e; margin-bottom: 10px; }
.post-title span { font-weight: 400; color: #9ca3af; font-size: 12px; margin-left: 8px; }
.post-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 10px; }
.post { margin-bottom: 12px; }
.head { display: flex; align-items: center; gap: 8px; }
.nickname { font-weight: 600; }
.tag { margin-right: 4px; }
.time { color: #9ca3af; font-size: 12px; margin-left: auto; }
.body { margin: 10px 0; line-height: 1.8; white-space: pre-wrap; }
.reply { background: #f0fdf4; padding: 8px 12px; border-radius: 6px; margin: 6px 0; font-size: 14px; }
.reply .time { margin-left: 8px; }
.actions { margin-top: 8px; }
.risk-btn { float: right; }
.care { margin: 10px 0; }
.risk-note { margin-bottom: 12px; }
:deep(.el-pagination) { justify-content: flex-end; }
</style>
