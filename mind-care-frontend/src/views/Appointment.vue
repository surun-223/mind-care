<template>
  <div>
    <el-tabs v-model="tab">
      <el-tab-pane label="空闲时段" name="slots" v-if="isStudent">
        <el-card shadow="never">
          <el-form inline>
            <el-form-item label="咨询师">
              <el-select v-model="query.counselorId" filterable placeholder="选择老师" style="width:200px" @change="loadSlots">
                <el-option v-for="c in counselors" :key="c.userId" :label="c.name + (c.title ? ' · ' + c.title : '')" :value="c.userId" />
              </el-select>
            </el-form-item>
            <el-form-item label="开始"><el-date-picker v-model="query.startDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
            <el-form-item label="结束"><el-date-picker v-model="query.endDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
            <el-button type="primary" @click="loadSlots">查询</el-button>
          </el-form>
          <div class="teacher-card" v-if="currentCounselor">
            <b>{{ currentCounselor.name }}</b>
            <el-tag size="small" type="success" class="ml">{{ currentCounselor.title }}</el-tag>
            <span class="ml">擅长：{{ currentCounselor.specialties || '—' }}</span>
            <span class="ml">办公室：{{ currentCounselor.office || '—' }}</span>
            <span class="ml">未来 30 天可约 {{ currentCounselor.freeSlots }} 个时段</span>
            <span class="ml" v-if="currentCounselor.reviewCount">
              <el-rate :model-value="currentCounselor.rating" disabled size="small" /> {{ currentCounselor.rating }} 分（{{ currentCounselor.reviewCount }} 条评价）
            </span>
            <el-button link type="primary" size="small" class="ml" @click="openReviews(currentCounselor)">查看评价</el-button>
            <div class="intro">{{ currentCounselor.introduction }}</div>
          </div>
          <el-table :data="slots" size="small">
            <el-table-column label="咨询师" prop="counselorName" />
            <el-table-column label="日期" prop="workDate" />
            <el-table-column label="时段" prop="timeSlot" />
            <el-table-column label="状态"><el-tag type="success" size="small">可预约</el-tag></el-table-column>
            <el-table-column label="操作">
              <template #default="{ row }"><el-button link type="primary" @click="openBook(row)">预约</el-button></template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="我的预约" name="mine">
        <el-card shadow="never">
          <el-form inline>
            <el-form-item label="状态">
              <el-select v-model="pageQuery.status" clearable placeholder="全部" style="width:140px">
                <el-option v-for="s in statuses" :key="s.value" :label="s.label" :value="s.value" />
              </el-select>
            </el-form-item>
            <el-button type="primary" @click="loadMine">查询</el-button>
          </el-form>
          <el-table :data="list" size="small">
            <el-table-column label="预约单号" prop="appointmentNo" width="180" />
            <el-table-column label="咨询师" prop="counselorName" />
            <el-table-column label="日期" prop="appointmentDate" />
            <el-table-column label="时段" prop="timeSlot" />
            <el-table-column label="状态"><template #default="{ row }"><el-tag :type="tagType(row.status)" size="small">{{ statusName(row.status) }}</el-tag></template></el-table-column>
            <el-table-column label="诉求" prop="reason" show-overflow-tooltip />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button v-if="isManager && row.status === 'PENDING'" link type="primary" @click="audit(row.id,'CONFIRM')">确认</el-button>
                <el-button v-if="isManager && row.status === 'PENDING'" link type="danger" @click="audit(row.id,'REJECT')">拒绝</el-button>
                <el-button v-if="isManager && row.status === 'CONFIRMED'" link type="success" @click="audit(row.id,'COMPLETE')">完成</el-button>
                <el-button v-if="['PENDING','CONFIRMED'].includes(row.status)" link type="warning" @click="cancel(row.id)">取消</el-button>
                <el-button v-if="row.status === 'COMPLETED' && !isManager" link type="success" @click="openReview(row)">评价</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination background layout="prev,pager,next" :total="total" v-model:current-page="pageQuery.page" :page-size="pageQuery.size" @current-change="loadMine" />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="排班管理" name="schedule" v-if="!isStudent">
        <el-card shadow="never">
          <div class="teacher-card">当前排班老师：<b>{{ store.realName || store.username }}</b></div>
          <el-form inline>
            <el-form-item label="日期"><el-date-picker v-model="schedule.workDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
            <el-form-item label="开始"><el-time-picker v-model="schedule.startTime" value-format="HH:mm" format="HH:mm" /></el-form-item>
            <el-form-item label="结束"><el-time-picker v-model="schedule.endTime" value-format="HH:mm" format="HH:mm" /></el-form-item>
            <el-button type="primary" @click="saveSchedule">新增时段</el-button>
          </el-form>
          <el-table :data="slots" size="small">
            <el-table-column label="老师" prop="counselorName" width="120" />
            <el-table-column label="日期" prop="workDate" /><el-table-column label="时段" prop="timeSlot" />
            <el-table-column label="状态" prop="status" />
            <el-table-column label="操作"><template #default="{ row }"><el-button link type="danger" @click="delSchedule(row.id)">删除</el-button></template></el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="bookVisible" title="确认预约" width="420px">
      <p>咨询师：{{ current.counselorName }}　时段：{{ current.workDate }} {{ current.timeSlot }}</p>
      <el-input v-model="reason" type="textarea" :rows="3" placeholder="简要描述你的咨询诉求（可选）" />
      <template #footer><el-button @click="bookVisible=false">取消</el-button><el-button type="primary" @click="doBook">提交预约</el-button></template>
    </el-dialog>

    <el-dialog v-model="reviewVisible" title="评价本次咨询" width="460px">
      <p class="review-target">咨询师：{{ reviewTarget.counselorName }}　{{ reviewTarget.appointmentDate }}</p>
      <div class="rate-row">总体评分：<el-rate v-model="reviewForm.rating" :max="5" /></div>
      <el-input v-model="reviewForm.content" type="textarea" :rows="4" placeholder="说说你的咨询体验，帮助其他同学参考（可选）" />
      <template #footer><el-button @click="reviewVisible=false">取消</el-button><el-button type="primary" @click="doReview">提交评价</el-button></template>
    </el-dialog>

    <el-dialog v-model="reviewsVisible" :title="`${reviewTeacher.name || ''} 的学生评价`" width="560px">
      <el-empty v-if="!reviewRows.length" description="暂无评价" />
      <div v-for="r in reviewRows" :key="r.id" class="review-item">
        <div><el-rate :model-value="r.rating" disabled size="small" /><span class="time">{{ r.createTime }}</span></div>
        <div class="who">{{ r.studentName }}</div>
        <div class="text">{{ r.content || '该学生未填写文字评价' }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { appointmentApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const isStudent = computed(() => store.has('STUDENT') && !store.has('ADMIN'))
const isManager = computed(() => store.has('ADMIN') || store.has('COUNSELOR'))
const tab = ref(isStudent.value ? 'slots' : 'mine')
const slots = ref([]); const list = ref([]); const total = ref(0)
const counselors = ref([])
const currentCounselor = computed(() => counselors.value.find(c => c.userId === query.counselorId))
const query = reactive({})
const pageQuery = reactive({ page: 1, size: 10 })
const schedule = reactive({})
const reason = ref(''); const current = ref({}); const bookVisible = ref(false)
const reviewVisible = ref(false); const reviewForm = reactive({ rating: 5, content: '' }); const reviewTarget = ref({})
const reviewsVisible = ref(false); const reviewRows = ref([]); const reviewTeacher = ref({})
const statuses = [
  { value: 'PENDING', label: '待确认' }, { value: 'CONFIRMED', label: '已确认' },
  { value: 'COMPLETED', label: '已完成' }, { value: 'CANCELLED', label: '已取消' }, { value: 'REJECTED', label: '已拒绝' }
]
const statusName = s => statuses.find(x => x.value === s)?.label || s
const tagType = s => ({ CONFIRMED: 'success', COMPLETED: 'info', CANCELLED: 'danger', REJECTED: 'danger' }[s] || 'warning')
const loadSlots = async () => {
  // 管理员不传 counselorId 看全部；学生/咨询师必须选定老师
  if (!query.counselorId && !store.has('ADMIN')) { slots.value = []; return }
  slots.value = await appointmentApi.schedules({ ...query })
}
const loadMine = async () => { const d = await appointmentApi.page(pageQuery); list.value = d.records; total.value = d.total }
const openBook = row => { current.value = row; reason.value = ''; bookVisible.value = true }
const doBook = async () => {
  await appointmentApi.book({ scheduleId: current.value.id, reason: reason.value })
  ElMessage.success('预约提交成功，等待咨询师确认'); bookVisible.value = false; loadSlots(); loadMine()
}
const audit = async (id, action) => {
  await appointmentApi.audit({ id, action }); ElMessage.success('操作成功'); loadMine()
}
const cancel = async id => {
  await ElMessageBox.prompt('请输入取消原因', '取消预约', { inputPlaceholder: '如：时间冲突' })
    .then(async ({ value }) => { await appointmentApi.audit({ id, action: 'CANCEL', reason: value }); ElMessage.success('已取消'); loadMine(); loadSlots() })
    .catch(() => {})
}
const openReview = row => { reviewTarget.value = row; reviewForm.rating = 5; reviewForm.content = ''; reviewVisible.value = true }
const doReview = async () => {
  await appointmentApi.review({ appointmentId: reviewTarget.value.id, rating: reviewForm.rating, content: reviewForm.content })
  reviewVisible.value = false; ElMessage.success('评价已提交，感谢你的反馈'); loadMine(); loadSlots()
}
const openReviews = async c => {
  reviewTeacher.value = c; reviewRows.value = await appointmentApi.reviews(c.userId); reviewsVisible.value = true
}
const saveSchedule = async () => { await appointmentApi.saveSchedule(schedule); ElMessage.success('排班已添加'); loadSlots() }
const delSchedule = async id => { await appointmentApi.deleteSchedule(id); ElMessage.success('已删除'); loadSlots() }
onMounted(async () => {
  counselors.value = await appointmentApi.counselors()
  if (store.has('ADMIN')) {
    // 管理员看全部排班
    query.counselorId = null
  } else if (store.has('COUNSELOR')) {
    // 咨询师只看自己的排班
    query.counselorId = store.userId
  } else if (counselors.value.length) {
    // 学生默认选第一位老师
    query.counselorId = counselors.value[0].userId
  }
  loadSlots(); loadMine()
})
</script>

<style scoped>
:deep(.el-table) { margin: 12px 0; }
:deep(.el-pagination) { justify-content: flex-end; }
.teacher-card { background: #f0fdf4; border: 1px solid #d1fae5; border-radius: 8px; padding: 10px 14px; margin-top: 10px; font-size: 13px; color: #374151; }
.ml { margin-left: 10px; }
.intro { margin-top: 6px; color: #6b7280; }
.review-target { font-size: 14px; color: #374151; }
.rate-row { display: flex; align-items: center; margin-bottom: 12px; }
.review-item { border-bottom: 1px dashed #e5e7eb; padding: 10px 0; }
.review-item .who { color: #9ca3af; font-size: 12px; margin: 4px 0; }
.review-item .text { font-size: 14px; }
.review-item .time { color: #9ca3af; font-size: 12px; margin-left: 10px; }
</style>
