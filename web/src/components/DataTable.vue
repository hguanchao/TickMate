<template>
  <el-table
      v-bind="$attrs"
      :data="data"
      :row-key="rowKey"
      :border="border"
      :table-layout="tableLayout"
      :header-cell-style="headerCellStyle"
      :lazy="lazy"
      :load="load"
      :tree-props="treeProps"
      @selection-change="handleSelectionChange"
  >
    <el-table-column v-if="selection" type="selection" width="50" align="center" :selectable="selectable"/>
    <el-table-column
        v-for="column in columns"
        :key="column.prop || column.slot || column.label"
        :prop="column.prop"
        :label="column.label"
        :width="column.width"
        :min-width="column.minWidth"
        :align="column.align"
        :fixed="column.fixed"
        :show-overflow-tooltip="column.showOverflowTooltip"
    >
      <template #default="scope">
        <slot v-if="column.slot" :name="column.slot" v-bind="scope"/>
        <span v-else>{{ column.prop ? scope.row[column.prop] : '' }}</span>
      </template>
    </el-table-column>
  </el-table>
  <el-row v-if="pagination" justify="center" style="margin-top: 10px">
    <el-pagination
        size="small"
        :layout="pagination.layout || 'total, sizes, prev, pager, next, jumper'"
        :page-sizes="pagination.pageSizes || [10, 30, 50, 100]"
        :total="pagination.total"
        v-model:current-page="innerCurrent"
        v-model:page-size="innerSize"
        @change="handlePageChange"
    />
  </el-row>
</template>

<script setup lang="ts">
import type {PaginationConfig, TableColumn} from '@/model'

defineOptions({inheritAttrs: false})

// 放宽作用域插槽类型：scope.row 由调用方按页面实体自行断言，避免 DefaultRow 与业务类型的强校验报错
defineSlots<Record<string, (scope: { row: any; $index: number }) => any>>()

const props = withDefaults(defineProps<{
  data: any[]
  columns: TableColumn[]
  rowKey?: string
  border?: boolean
  selection?: boolean
  selectable?: (row: any) => boolean
  tableLayout?: 'fixed' | 'auto'
  headerCellStyle?: Record<string, any>
  lazy?: boolean
  load?: (row: any, treeNode: unknown, resolve: (data: any[]) => void) => void
  treeProps?: Record<string, any>
  pagination?: PaginationConfig
}>(), {
  rowKey: 'id',
  border: true,
  selection: true,
  tableLayout: 'fixed',
  headerCellStyle: () => ({background: '#f5f7fa'}),
  lazy: false
})

const emit = defineEmits<{
  'selection-change': [val: any[]]
  'pagination-change': [pagination: { current: number; size: number }]
}>()

const innerCurrent = ref(props.pagination?.current ?? 1)
const innerSize = ref(props.pagination?.size ?? 10)

watch(() => props.pagination?.current, (val) => {
  if (val != null) innerCurrent.value = val
})
watch(() => props.pagination?.size, (val) => {
  if (val != null) innerSize.value = val
})

const handleSelectionChange = (val: any[]) => emit('selection-change', val)
const handlePageChange = (currentPage: number, pageSize: number) => {
  emit('pagination-change', {current: currentPage, size: pageSize})
}
</script>
