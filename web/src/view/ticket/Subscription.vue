<template>
  <div class="main-container">
    <el-card shadow="never" class="toolbar-card">
      <el-row justify="space-between" align="middle">
        <span class="card-tip">放票订阅每分钟自动扫描一次余票，命中后仅提醒，不代抢。订单仍需在对话台或订单页人工确认。</span>
        <el-button type="primary" @click="openSubscribe">
          <template #icon>
            <el-icon>
              <i-lucide-bell/>
            </el-icon>
          </template>
          新建订阅
        </el-button>
      </el-row>
    </el-card>

    <data-table :data="list" :columns="columns" :selection="false" row-key="id">
      <template #status="scope">
        <el-tag size="small" :type="statusMeta(scope.row.status).type as any">{{ statusMeta(scope.row.status).label }}</el-tag>
      </template>
      <template #remainQty="scope">
        <span v-if="scope.row.remainQty != null" :style="scope.row.remainQty > 0 ? 'color: #16a34a; font-weight:600' : ''">
          {{ scope.row.remainQty }}
        </span>
        <span v-else>-</span>
      </template>
      <template #operation="scope">
        <el-button v-if="scope.row.status === 'ACTIVE'" type="danger" size="small" plain @click="cancel(scope.row)">
          取消订阅
        </el-button>
        <el-button v-else size="small" plain disabled>已结束</el-button>
      </template>
    </data-table>

    <el-dialog v-model="subscribeVisible" title="新建放票订阅" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="景区" prop="scenicId">
          <el-select v-model="form.scenicId" placeholder="请选择景区" style="width: 100%">
            <el-option v-for="area in areas" :key="area.id" :label="area.name" :value="area.id"/>
          </el-select>
        </el-form-item>
        <el-form-item label="游玩日期" prop="visitDate">
          <el-date-picker v-model="form.visitDate" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD"
                          :disabled-date="disabledDate" style="width: 100%"/>
        </el-form-item>
        <el-form-item label="时段" prop="timeSlot">
          <el-select v-model="form.timeSlot" placeholder="全部时段" clearable style="width: 100%">
            <el-option label="上午" value="AM"/>
            <el-option label="下午" value="PM"/>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="subscribeVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">订阅</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type {FormInstance, FormRules} from 'element-plus'
import {ScenicApi, Subscription, type ReleaseSubscriptionVO, type ScenicAreaVO} from '@/api/tickmate'
import type {TableColumn} from '@/model'
import DataTable from '@/components/DataTable.vue'

const columns: TableColumn[] = [
  {prop: 'scenicName', label: '景区', minWidth: 140, showOverflowTooltip: true},
  {prop: 'visitDate', label: '游玩日期', width: 110, align: 'center'},
  {prop: 'timeSlot', label: '时段', width: 90, align: 'center'},
  {prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status'},
  {prop: 'remainQty', label: '最近余票', width: 100, align: 'center', slot: 'remainQty'},
  {prop: 'channel', label: '提醒渠道', width: 100, align: 'center'},
  {prop: 'lastCheckTime', label: '最近检查', width: 170},
  {prop: 'createTime', label: '订阅时间', width: 170},
  {prop: 'operation', label: '操作', width: 110, slot: 'operation', fixed: 'right'}
]

const statusMeta = (status: string) =>
    ({ACTIVE: {label: '监听中', type: 'success'}, TRIGGERED: {label: '已提醒', type: 'warning'}, CANCELLED: {label: '已取消', type: 'info'}}[status] || {label: status, type: 'info'})

const list = ref<ReleaseSubscriptionVO[]>([])
const areas = ref<ScenicAreaVO[]>([])

const refresh = async () => {
  try {
    const response = await Subscription.my()
    list.value = response.data || []
  } catch {
    list.value = []
  }
}

const subscribeVisible = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = ref({scenicId: '', visitDate: '', timeSlot: ''})
const rules: FormRules = {
  scenicId: [{required: true, message: '请选择景区', trigger: 'change'}],
  visitDate: [{required: true, message: '请选择游玩日期', trigger: 'change'}]
}

const disabledDate = (date: Date) => date.getTime() < Date.now() - 86400000

const openSubscribe = async () => {
  if (!areas.value.length) {
    try {
      const response = await ScenicApi.areas()
      areas.value = response.data || []
    } catch {
      ElMessage.error('景区列表加载失败')
    }
  }
  subscribeVisible.value = true
}

const submit = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await Subscription.subscribe({
      scenicId: form.value.scenicId,
      visitDate: form.value.visitDate,
      timeSlot: form.value.timeSlot || undefined
    })
    ElMessage.success('订阅成功，放票后将自动提醒')
    subscribeVisible.value = false
    await refresh()
  } catch {
    // 统一提示
  } finally {
    submitting.value = false
  }
}

const cancel = async (row: ReleaseSubscriptionVO) => {
  await ElMessageBox.confirm(`确定取消「${row.scenicName} ${row.visitDate}」的放票订阅？`, '取消订阅', {type: 'warning'})
  await Subscription.cancel(row.id)
  ElMessage.success('已取消订阅')
  await refresh()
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
</style>
