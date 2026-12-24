<template>
  <div class="main-container">
    <el-card shadow="never" class="toolbar-card">
      <el-row justify="space-between" align="middle">
        <span class="card-tip">
          评测对 50 道种子题双判分：关键词命中（回答质量）+ 引用命中（RAG 可追溯性），并统计 token 消耗与耗时。
        </span>
        <el-button type="primary" :loading="running" @click="startRun">
          <template #icon>
            <el-icon>
              <i-lucide-play/>
            </el-icon>
          </template>
          {{ running ? '评测进行中…' : '开始新一轮评测' }}
        </el-button>
      </el-row>
    </el-card>

    <data-table :data="runs" :columns="columns" :selection="false" row-key="runNo">
      <template #runNo="scope">
        <el-link type="primary" @click="openDetail(scope.row.runNo)">{{ scope.row.runNo }}</el-link>
      </template>
      <template #status="scope">
        <el-tag size="small" :type="statusMeta(scope.row.status).type as any">{{ statusMeta(scope.row.status).label }}</el-tag>
      </template>
      <template #answerRate="scope">{{ percent(scope.row.answerRate) }}</template>
      <template #citationRate="scope">{{ percent(scope.row.citationRate) }}</template>
      <template #operation="scope">
        <el-button size="small" plain @click="openDetail(scope.row.runNo)">明细</el-button>
        <el-button size="small" plain type="primary" @click="exportRun(scope.row)">
          <template #icon>
            <el-icon>
              <i-lucide-download/>
            </el-icon>
          </template>
          导出
        </el-button>
      </template>
    </data-table>

    <el-drawer v-model="detailVisible" size="680px" :title="`评测明细 · ${detailRunNo}`">
      <template v-if="detail">
        <div class="metric-grid">
          <div class="metric-card">
            <div class="metric-label">回答命中率</div>
            <div class="metric-value">{{ percent(detail.answerRate) }}</div>
          </div>
          <div class="metric-card">
            <div class="metric-label">引用命中率</div>
            <div class="metric-value">{{ percent(detail.citationRate) }}</div>
          </div>
          <div class="metric-card">
            <div class="metric-label">通过 / 总题</div>
            <div class="metric-value">{{ detail.passed }} / {{ detail.total }}</div>
          </div>
          <div class="metric-card">
            <div class="metric-label">Token 消耗</div>
            <div class="metric-value">{{ detail.promptTokens + detail.completionTokens }}</div>
          </div>
          <div class="metric-card">
            <div class="metric-label">耗时</div>
            <div class="metric-value">{{ Math.round((detail.durationMs || 0) / 1000) }}s</div>
          </div>
          <div class="metric-card">
            <div class="metric-label">模型</div>
            <div class="metric-value metric-model">{{ detail.model }}</div>
          </div>
        </div>
        <el-table :data="detail.results || []" border size="small" class="result-table">
          <el-table-column label="题目" min-width="180">
            <template #default="scope">
              <el-tooltip :content="scope.row.question" placement="top" :show-after="300">
                <span class="question-text">{{ scope.row.question }}</span>
              </el-tooltip>
            </template>
          </el-table-column>
          <el-table-column label="关键词" width="90" align="center">
            <template #default="scope">
              <el-tag size="small" :type="scope.row.keywordPassed ? 'success' : 'danger'">
                {{ scope.row.keywordPassed ? '通过' : '未过' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="引用" width="90" align="center">
            <template #default="scope">
              <el-tag size="small" :type="scope.row.citationPassed ? 'success' : 'danger'">
                {{ scope.row.citationHit }}/{{ scope.row.citationTotal }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <el-skeleton v-else :rows="8" animated/>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import {Eval, type EvalRunVO} from '@/api/tickmate'
import {authStore} from '@/store/system'
import type {TableColumn} from '@/model'
import DataTable from '@/components/DataTable.vue'
import {useTablePage} from '@/composables/useTablePage'

const statusMeta = (status: string) =>
    ({RUNNING: {label: '运行中', type: 'warning'}, DONE: {label: '已完成', type: 'success'}, FAILED: {label: '失败', type: 'danger'}}[status] || {label: status, type: 'info'})

const columns: TableColumn[] = [
  {prop: 'runNo', label: '评测轮次', width: 220, slot: 'runNo', showOverflowTooltip: true},
  {prop: 'model', label: '模型', minWidth: 160, showOverflowTooltip: true},
  {prop: 'passed', label: '通过', width: 80, align: 'center'},
  {prop: 'total', label: '总题数', width: 80, align: 'center'},
  {prop: 'answerRate', label: '回答命中', width: 100, align: 'center', slot: 'answerRate'},
  {prop: 'citationRate', label: '引用命中', width: 100, align: 'center', slot: 'citationRate'},
  {prop: 'cost', label: '花费(元)', width: 100, align: 'right'},
  {prop: 'durationMs', label: '耗时(ms)', width: 100, align: 'right'},
  {prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status'},
  {prop: 'createTime', label: '开始时间', width: 170},
  {prop: 'operation', label: '操作', width: 150, slot: 'operation', fixed: 'right'}
]

const percent = (rate?: number) => (rate == null ? '-' : `${(rate * 100).toFixed(1)}%`)

const {tableList: runs, pagination, refresh, handlePaginationChange} = useTablePage<EvalRunVO>({
  pageList: async (data) => {
    const response = await Eval.runs(data.current, data.size)
    return response
  },
  deleted: async () => ({code: 200, msg: '', data: null}),
  query: {},
  deleteMessage: ''
})

const running = ref(false)
const startRun = async () => {
  await ElMessageBox.confirm(
      '评测将逐题调用大模型回答并判分，会产生一定的 token 费用（约 50 题）。开始？',
      '开始评测', {type: 'info'}
  )
  running.value = true
  try {
    const response = await Eval.run()
    ElMessage.success(`评测完成：回答命中 ${percent(response.data?.answerRate)}，引用命中 ${percent(response.data?.citationRate)}`)
    await refresh()
  } catch {
    // 统一提示
  } finally {
    running.value = false
  }
}

const detailVisible = ref(false)
const detailRunNo = ref('')
const detail = ref<EvalRunVO | null>(null)

const openDetail = async (runNo: string) => {
  detailRunNo.value = runNo
  detailVisible.value = true
  detail.value = null
  try {
    const response = await Eval.detail(runNo)
    detail.value = response.data
  } catch {
    // 统一提示
  }
}

const exportRun = (row: EvalRunVO) => {
  // export 端点返回 Markdown 文件流；带 token 直接下载需要 blob，简化为 window.open 由浏览器下载
  const auth = authStore().authInfo
  const url = `${Eval.exportUrl(row.runNo)}`
  fetch(url, {
    headers: {
      [auth.tokenHeader || 'Authorization']: `${auth.tokenPrefix || 'Bearer'} ${auth.accessToken}`,
      'tenantId': auth.tenantId || '000000'
    }
  }).then(async response => {
    if (!response.ok) {
      ElMessage.error(`导出失败（HTTP ${response.status}）`)
      return
    }
    const blob = await response.blob()
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `${row.runNo}.md`
    link.click()
    URL.revokeObjectURL(link.href)
  }).catch(() => ElMessage.error('导出失败'))
}

onMounted(() => {
  refresh()
})
</script>

<style scoped>
.toolbar-card {
  margin-bottom: 12px;
}

.card-tip {
  font-size: 13px;
  color: #64748b;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.metric-card {
  border: var(--tk-border);
  border-radius: var(--tk-radius-sm);
  padding: 12px 14px;
  background: var(--tk-bg-page);
}

.metric-label {
  font-size: 12px;
  color: #64748b;
}

.metric-value {
  margin-top: 6px;
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.metric-model {
  font-size: 13px;
}

.result-table {
  margin-top: 4px;
}

.question-text {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
