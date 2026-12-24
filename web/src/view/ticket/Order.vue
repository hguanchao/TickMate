<template>
  <div class="main-container">
    <search-form :model="query" :schema="searchSchema" @search="handleSearch" @reset="handleReset"/>

    <data-table
        :data="tableList"
        :columns="columns"
        selection
        row-key="orderNo"
        :pagination="pagination"
        @selection-change="handleTableSelectionChange"
        @pagination-change="handlePaginationChange"
    >
      <template #orderNo="scope">
        <el-link type="primary" @click="openDetail(scope.row.orderNo)">{{ scope.row.orderNo }}</el-link>
      </template>
      <template #status="scope">
        <el-tag size="small" :type="orderStatusMeta(scope.row.status).type as any">
          {{ orderStatusMeta(scope.row.status).label }}
        </el-tag>
      </template>
      <template #totalAmount="scope">
        <span style="color: #ef4444; font-weight: 600">¥{{ scope.row.totalAmount }}</span>
      </template>
      <template #operation="scope">
        <el-button v-if="scope.row.status === 'PENDING_PAYMENT'" type="warning" size="small" plain
                   @click="payOrder(scope.row)">支付
        </el-button>
        <el-button v-if="scope.row.status === 'PENDING_PAYMENT'" type="info" size="small" plain
                   @click="cancelOrder(scope.row)">取消
        </el-button>
        <el-button v-if="scope.row.status === 'PAID'" type="danger" size="small" plain
                   @click="refundOrder(scope.row)">退款
        </el-button>
        <el-button size="small" plain @click="openDetail(scope.row.orderNo)">详情</el-button>
      </template>
    </data-table>

    <el-drawer v-model="detailVisible" title="订单详情" size="520px">
      <el-skeleton v-if="detailLoading" :rows="6" animated/>
      <template v-else-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="orderStatusMeta(detail.status).type as any">
              {{ orderStatusMeta(detail.status).label }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="景区">{{ detail.scenicName }}</el-descriptions-item>
          <el-descriptions-item label="游玩日期">{{ detail.visitDate }}</el-descriptions-item>
          <el-descriptions-item label="时段">{{ detail.timeSlot || '全天' }}</el-descriptions-item>
          <el-descriptions-item label="下单渠道">{{ detail.channel || '-' }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ detail.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ detail.createTime }}</el-descriptions-item>
          <el-descriptions-item label="游客（脱敏）">{{ detail.visitors || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="detail.items || []" border size="small" class="item-table">
          <el-table-column label="票种" prop="ticketName"/>
          <el-table-column label="单价" width="100" align="right">
            <template #default="scope">¥{{ scope.row.unitPrice }}</template>
          </el-table-column>
          <el-table-column label="数量" prop="quantity" width="70" align="center"/>
          <el-table-column label="小计" width="110" align="right">
            <template #default="scope">¥{{ scope.row.subtotal }}</template>
          </el-table-column>
        </el-table>
        <div class="detail-total">
          订单总额：<strong style="color: #ef4444">¥{{ detail.totalAmount }}</strong>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import {Order, OrderStatusOptions, orderStatusMeta, type OrderVO} from '@/api/tickmate'
import type {SearchFormItem, TableColumn} from '@/model'
import {useTablePage} from '@/composables/useTablePage'
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'

const searchSchema: SearchFormItem[] = [
  {
    label: '订单状态',
    prop: 'status',
    type: 'select',
    options: OrderStatusOptions.map(({value, label}) => ({value, label})),
    clearable: true
  }
]

const columns: TableColumn[] = [
  {prop: 'orderNo', label: '订单号', width: 220, slot: 'orderNo', showOverflowTooltip: true},
  {prop: 'scenicName', label: '景区', minWidth: 130, showOverflowTooltip: true},
  {prop: 'visitDate', label: '游玩日期', width: 110, align: 'center'},
  {prop: 'timeSlot', label: '时段', width: 100, align: 'center'},
  {prop: 'totalAmount', label: '金额', width: 110, align: 'right', slot: 'totalAmount'},
  {prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status'},
  {prop: 'channel', label: '渠道', width: 90, align: 'center'},
  {prop: 'createTime', label: '下单时间', width: 170},
  {prop: 'operation', label: '操作', width: 220, slot: 'operation', fixed: 'right'}
]

const {query, tableList, pagination, ids, refresh, handleTableSelectionChange, handlePaginationChange} =
    useTablePage<OrderVO>({
      pageList: (data) => Order.pageList({page: data.current, size: data.size, status: data.status}),
      deleted: async () => ({code: 200, msg: '', data: null}),
      query: {status: ''},
      deleteMessage: ''
    })

const handleSearch = () => refresh()
const handleReset = () => refresh()

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<OrderVO | null>(null)

const openDetail = async (orderNo: string) => {
  detailVisible.value = true
  detailLoading.value = true
  try {
    const response = await Order.detail(orderNo)
    detail.value = response.data
  } finally {
    detailLoading.value = false
  }
}

const payOrder = async (row: OrderVO) => {
  await ElMessageBox.confirm(`确认为订单 ${row.orderNo} 模拟支付 ¥${row.totalAmount}？`, '模拟支付', {type: 'warning'})
  const response = await Order.mockPay(row.orderNo)
  ElMessage.success('支付成功')
  row.status = response.data.status
  row.payTime = response.data.payTime
}

const cancelOrder = async (row: OrderVO) => {
  await ElMessageBox.confirm(`确认为订单 ${row.orderNo} 发起取消？`, '取消订单', {type: 'warning'})
  const response = await Order.refund(row.orderNo, 'CANCEL')
  ElMessage.success('订单已取消')
  if (response.data.order) {
    row.status = response.data.order.status
  } else {
    await refresh()
  }
}

const refundOrder = async (row: OrderVO) => {
  await ElMessageBox.confirm(`确认为订单 ${row.orderNo} 发起退款 ¥${row.totalAmount}？`, '退款', {type: 'warning'})
  const response = await Order.refund(row.orderNo, 'REFUND')
  ElMessage.success('退款成功')
  if (response.data.order) {
    row.status = response.data.order.status
  } else {
    await refresh()
  }
}

onMounted(() => {
  refresh()
})
</script>

<style scoped>
.item-table {
  margin-top: 12px;
}

.detail-total {
  margin-top: 10px;
  text-align: right;
  font-size: 14px;
}
</style>
