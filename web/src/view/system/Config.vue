<template>
  <el-row class="main-container">
    <el-col class="right-col">
      <el-card shadow="never">
        <template #header>
          <el-row>
            <search-form :schema="searchSchema" :model="query" @search="search" @reset="reset"/>
          </el-row>
          <table-toolbar :delete-disabled="isTableSelect" @create="handleSaveClick()" @delete="handleDeleteClick(ids)"/>
        </template>

        <data-table :data="tableList" :columns="tableColumns" @selection-change="handleTableSelectionChange"
                    :pagination="pagination" @pagination-change="handlePaginationChange">
          <template #isInternal="{ row }">
            <status-tag :value="row.isInternal" :active-value="1" active-label="是" inactive-label="否" active-type="warning" inactive-type="info"/>
          </template>
          <template #actions="{ row }">
            <el-button link type="primary" size="small" @click="handleViewClick(row)">
              <template #icon><el-icon><i-lucide-search/></el-icon></template>
              <span>查看</span>
            </el-button>
            <el-button link type="primary" size="small" @click="handleSaveClick(row)">
              <template #icon><el-icon><i-lucide-pencil/></el-icon></template>
              <span>编辑</span>
            </el-button>
            <el-button link type="danger" size="small" @click="handleDeleteClick([row.id])">
              <template #icon><el-icon><i-lucide-trash/></el-icon></template>
              <span>删除</span>
            </el-button>
          </template>
        </data-table>
      </el-card>
    </el-col>
  </el-row>

  <detail-dialog v-model="detailsDialogVisible" :data="config" :items="detailItems" width="35%" min-width="520px">
    <template #isInternal="{ data }">
      <status-tag :value="data.isInternal" :active-value="1" active-label="是" inactive-label="否" active-type="warning" inactive-type="info"/>
    </template>
  </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="config" :schema="formSchema"
               :rules="saveDialogFormRules" width="35%" min-width="520px" label-width="90px"
               @submit="handleSaveSubmit"/>
</template>

<script lang="ts" setup>
import { Config } from '@/api/system'
import DataTable from '@/components/DataTable.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import FormDialog from '@/components/FormDialog.vue'
import SearchForm from '@/components/SearchForm.vue'
import StatusTag from '@/components/StatusTag.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import { useTablePage } from '@/composables/useTablePage'
import { yesNoOptions, type DetailItem, type FormField, type SearchFormItem, type TableColumn } from '@/model'
import type { FormRules } from 'element-plus'

const config = ref<Config>(new Config())
const {
  query,
  tableList,
  pagination,
  ids,
  isTableSelect,
  refresh,
  search,
  reset,
  handleTableSelectionChange,
  handlePaginationChange,
  handleDeleteClick
} = useTablePage<Config>({
  pageList: Config.pageList,
  deleted: Config.deleted,
  query: {name: '', code: '', isInternal: ''},
  deleteMessage: '确认删除当前所选择的配置吗?'
})

const searchSchema: SearchFormItem[] = [
  {prop: 'name', label: '配置名称', type: 'input', placeholder: '请输入配置名称'},
  {prop: 'code', label: '配置键名', type: 'input', placeholder: '请输入配置键名'},
  {prop: 'isInternal', label: '内置配置', type: 'select', placeholder: '请选择', clearable: true, options: yesNoOptions}
]
const tableColumns: TableColumn[] = [
  {prop: 'name', label: '配置名称'},
  {prop: 'code', label: '配置键名'},
  {prop: 'value', label: '配置值'},
  {label: '内置配置', align: 'center', slot: 'isInternal'},
  {prop: 'createTime', label: '创建时间'},
  {label: '操作', fixed: 'right', width: 200, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '配置名称', prop: 'name'},
  {label: '配置键名', prop: 'code'},
  {label: '配置值', prop: 'value'},
  {label: '内置配置', slot: 'isInternal'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'name', label: '配置名称'},
  {prop: 'code', label: '配置键名'},
  {prop: 'value', label: '配置值', type: 'textarea', componentProps: {rows: 4}},
  {prop: 'isInternal', label: '内置配置', type: 'radio', options: yesNoOptions}
]

const handleViewClick = (data: Config) => {
  config.value = data
  detailsDialogVisible.value = true
}
const handleSaveClick = (data?: Config) => {
  config.value = data ? {...data} : new Config()
  saveDialogTitle.value = data?.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

const detailsDialogVisible = ref<boolean>(false)

const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  name: [{required: true, message: '请输入配置名称', trigger: 'blur'}],
  code: [{required: true, message: '请输入配置键名', trigger: 'blur'}],
  value: [{required: true, message: '请输入配置值', trigger: 'blur'}]
})
const handleSaveSubmit = async () => {
  const {code, msg} = await Config.save(config.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}

refresh()
</script>
