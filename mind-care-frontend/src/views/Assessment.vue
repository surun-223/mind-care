<template>
  <div>
    <el-tabs v-model="tab">
      <el-tab-pane label="量表中心" name="scales">
        <div class="scales-head">
          <span>共 {{ scales.length }} 套量表</span>
          <el-button v-if="isManager" type="primary" @click="openScaleEditor()">新增量表</el-button>
        </div>
        <el-row :gutter="16">
          <el-col :span="8" v-for="s in scales" :key="s.id">
            <el-card shadow="hover" class="scale-card">
              <h3>{{ s.scaleName }}</h3>
              <p>{{ s.description }}</p>
              <div class="meta">{{ s.questionCount }} 题 · 约 {{ Math.ceil(s.questionCount / 3) }} 分钟 · {{ s.scaleCode }}</div>
              <el-button type="primary" @click="start(s.id)">开始测评</el-button>
              <template v-if="isManager">
                <el-button type="warning" @click="openScaleEditor(s)">编辑</el-button>
                <el-button type="danger" text @click="toggleScale(s)">{{ s.status === 1 ? '停用' : '启用' }}</el-button>
              </template>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
      <el-tab-pane label="测评记录" name="reports">
        <el-alert v-if="isManager" type="info" :closable="false" show-icon class="mb"
          title="老师端仅显示需关注的测评（轻度、中度、重度）；结果为「正常」的问卷不会推送到这里。" />
        <el-card shadow="never">
          <el-table :data="reports" size="small">
            <el-table-column label="报告编号" prop="reportNo" width="190" />
            <el-table-column label="量表ID" prop="scaleId" width="90" />
            <el-table-column label="总分" prop="totalScore" width="90" />
            <el-table-column label="等级"><template #default="{row}"><el-tag :type="levelType(row.level)" size="small">{{ levelName(row.level) }}</el-tag></template></el-table-column>
            <el-table-column label="生成时间" prop="createTime" />
            <el-table-column label="操作" width="200"><template #default="{row}">
              <el-button link type="primary" @click="viewReport(row.id)">查看报告</el-button>
              <el-button link type="success" @click="downloadReport(row.id)">下载报告</el-button>
              <el-button v-if="isManager" link type="warning" @click="openAnswers(row)">查看作答</el-button>
            </template></el-table-column>
          </el-table>
          <el-pagination background layout="prev,pager,next" :total="total" v-model:current-page="page.page" :page-size="page.size" @current-change="loadReports" />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="testVisible" :title="scale?.scaleName" width="760px" top="4vh">
      <div class="question" v-for="q in scale?.questions || []" :key="q.questionNo">
        <div class="q-title">{{ q.questionNo }}. {{ q.content }}</div>
        <el-radio-group v-model="answers[q.questionNo]">
          <el-radio v-for="o in q.options" :key="o.label" :value="o.score">{{ o.label }}</el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <el-button @click="testVisible=false">取消</el-button>
        <el-button type="primary" @click="submit">提交并生成报告</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resultVisible" title="测评报告" width="640px">
      <div v-if="result">
        <el-result :icon="result.level === 'NORMAL' ? 'success' : 'warning'" :title="levelName(result.level)" :sub-title="`总分 ${result.totalScore} · 阳性因子 ${result.positiveItems} 项`">
          <template #extra>
            <div class="factor" v-for="(v,k) in result.dimensionScores" :key="k">{{ k }}：<b>{{ v }}</b></div>
          </template>
        </el-result>
        <el-alert :title="result.conclusion" type="info" :closable="false" show-icon />
        <div class="suggestion">{{ result.suggestion }}</div>
      </div>
    </el-dialog>

    <el-dialog v-model="scaleEditorVisible" :title="scaleForm.id ? '编辑量表' : '新增量表'" width="820px" top="4vh">
      <el-form :model="scaleForm" label-width="80px">
        <el-form-item label="编码"><el-input v-model="scaleForm.scaleCode" placeholder="如 SAS / STRESS" :disabled="!!scaleForm.id" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="scaleForm.scaleName" placeholder="量表名称" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="scaleForm.description" placeholder="一句话简介" /></el-form-item>
        <el-form-item label="题目">
          <el-table :data="scaleForm.questions" size="small" max-height="340">
            <el-table-column label="题号" width="70"><template #default="{row,$index}">{{ $index + 1 }}</template></el-table-column>
            <el-table-column label="题目内容"><template #default="{row}"><el-input v-model="row.content" size="small" placeholder="输入题目" /></template></el-table-column>
            <el-table-column label="因子" width="150"><template #default="{row}"><el-select v-model="row.dimension" size="small" filterable allow-create default-first-option placeholder="因子编码"><el-option v-for="d in dimensions" :key="d.code" :label="d.code + ' ' + d.name" :value="d.code" /></el-select></template></el-table-column>
            <el-table-column label="操作" width="70"><template #default="{row,$index}"><el-button link type="danger" size="small" @click="scaleForm.questions.splice($index,1)">删除</el-button></template></el-table-column>
          </el-table>
          <el-button size="small" type="dashed" class="add-q" @click="addQuestion">+ 添加题目</el-button>
          <div class="tip">选项默认使用「没有 / 很轻 / 中等 / 偏重 / 严重」1~5 分，报告等级与因子均分自动生成。</div>
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="scaleEditorVisible=false">取消</el-button><el-button type="primary" @click="saveScale">保存量表</el-button></template>
    </el-dialog>

    <el-dialog v-model="answersVisible" :title="`逐题作答 · ${answerTitle}`" width="760px" top="5vh">
      <el-table :data="answerRows" size="small" max-height="480">
        <el-table-column label="题号" prop="questionNo" width="70" />
        <el-table-column label="题目" prop="content" show-overflow-tooltip />
        <el-table-column label="因子" prop="dimension" width="80" />
        <el-table-column label="学生选择" prop="selectedLabel" width="110" />
        <el-table-column label="得分" prop="score" width="70" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { assessmentApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const isManager = computed(() => store.has('ADMIN') || store.has('COUNSELOR'))
const answersVisible = ref(false); const answerRows = ref([]); const answerTitle = ref('')
const openAnswers = async row => {
  answerTitle.value = row.reportNo
  answerRows.value = await assessmentApi.answers(row.recordId)
  answersVisible.value = true
}
const tab = ref('scales')
const scales = ref([]); const scale = ref(null); const reports = ref([]); const total = ref(0)
const loadScales = async () => { scales.value = await assessmentApi.scales() }
const dimensions = [
  { code: 'SOM', name: '躯体化' }, { code: 'OBS', name: '强迫症状' }, { code: 'INT', name: '人际关系敏感' },
  { code: 'DEP', name: '抑郁' }, { code: 'ANX', name: '焦虑' }, { code: 'HOS', name: '敌对' },
  { code: 'STRESS', name: '压力' }, { code: 'STUDY', name: '学业' }, { code: 'SOCIAL', name: '人际' },
  { code: 'CAREER', name: '就业' }
]
const scaleEditorVisible = ref(false)
const scaleForm = reactive({ id: null, scaleCode: '', scaleName: '', description: '', questions: [] })
const openScaleEditor = async s => {
  if (s) {
    const detail = await assessmentApi.scale(s.id)
    Object.assign(scaleForm, {
      id: s.id, scaleCode: s.scaleCode, scaleName: s.scaleName, description: s.description,
      questions: detail.questions.map(q => ({ questionNo: q.questionNo, content: q.content, dimension: q.dimension }))
    })
  } else {
    Object.assign(scaleForm, { id: null, scaleCode: '', scaleName: '', description: '', questions: [{ questionNo: 1, content: '', dimension: 'ANX' }] })
  }
  scaleEditorVisible.value = true
}
const addQuestion = () => scaleForm.questions.push({ questionNo: scaleForm.questions.length + 1, content: '', dimension: 'ANX' })
const saveScale = async () => {
  if (!scaleForm.scaleCode || !scaleForm.scaleName) return ElMessage.warning('请填写编码和名称')
  if (!scaleForm.questions.length || scaleForm.questions.some(q => !q.content || !q.dimension)) return ElMessage.warning('请完整填写题目与因子')
  await assessmentApi.saveScale({ ...scaleForm })
  scaleEditorVisible.value = false; ElMessage.success('量表已保存'); loadScales()
}
const toggleScale = async s => {
  await ElMessageBox.confirm(`确认${s.status === 1 ? '停用' : '启用'}「${s.scaleName}」？`, '提示')
  await assessmentApi.setScaleStatus(s.id, s.status === 1 ? 0 : 1)
  ElMessage.success('操作成功'); loadScales()
}
const page = reactive({ page: 1, size: 10 })
const answers = reactive({})
const testVisible = ref(false); const resultVisible = ref(false); const result = ref(null)
const levelName = l => ({ NORMAL: '正常', MILD: '轻度', MODERATE: '中度', SEVERE: '重度' }[l] || l)
const levelType = l => ({ NORMAL: 'success', MILD: 'warning', MODERATE: 'danger', SEVERE: 'danger' }[l] || 'info')
const start = async id => {
  scale.value = await assessmentApi.scale(id)
  Object.keys(answers).forEach(k => delete answers[k])
  testVisible.value = true
}
const submit = async () => {
  const items = Object.entries(answers).map(([no, score]) => ({ questionNo: Number(no), score }))
  if (items.length !== (scale.value?.questions.length || 0)) return ElMessage.warning('请完成全部题目')
  result.value = await assessmentApi.submit({ scaleId: scale.value.id, answers: items, durationSeconds: 120 })
  testVisible.value = false; resultVisible.value = true; loadReports()
}
const viewReport = async id => { result.value = await assessmentApi.report(id); resultVisible.value = true }
const downloadReport = async id => {
  const { filename, content } = await assessmentApi.exportReport(id)
  const blob = new Blob(['\ufeff' + content], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url; a.download = filename; a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('报告已下载')
}
const loadReports = async () => { const d = await assessmentApi.reports(page); reports.value = d.records; total.value = d.total }
onMounted(async () => { loadScales(); loadReports() })
</script>

<style scoped>
.scale-card h3 { margin: 0 0 8px; color: #0f766e; }
.scale-card p { color: #6b7280; font-size: 13px; min-height: 40px; }
.meta { color: #9ca3af; font-size: 12px; margin-bottom: 12px; }
.question { padding: 10px 0; border-bottom: 1px dashed #e5e7eb; }
.q-title { margin-bottom: 6px; font-weight: 500; }
:deep(.el-radio) { margin-right: 14px; }
.factor { display: inline-block; margin: 6px 12px; font-size: 14px; }
.suggestion { margin-top: 12px; line-height: 1.8; color: #374151; }
:deep(.el-pagination) { justify-content: flex-end; margin-top: 12px; }
.scales-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; color: #6b7280; font-size: 13px; }
.add-q { width: 100%; margin-top: 8px; }
.tip { color: #9ca3af; font-size: 12px; margin-top: 6px; }
.mb { margin-bottom: 12px; }
</style>
