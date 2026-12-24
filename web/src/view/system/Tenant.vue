<template>
  <el-row class="main-container">
    <el-col class="right-col">
      <el-card shadow="never">
        <template #header>
          <el-row>
            <search-form :schema="searchSchema" :model="query" @search="search" @reset="reset"/>
          </el-row>
          <table-toolbar :delete-disabled="isTableSelect" @create="handleSaveClick()" @delete="handleDeleteClick(ids)">
            <el-button type="success" size="small" plain>
              <template #icon>
                <el-icon>
                  <i-lucide-upload/>
                </el-icon>
              </template>
              <span>导入</span>
            </el-button>
            <el-button type="warning" size="small" plain>
              <template #icon>
                <el-icon>
                  <i-lucide-download/>
                </el-icon>
              </template>
              <span>导出</span>
            </el-button>
          </table-toolbar>
        </template>

        <data-table :data="tableList" :columns="tableColumns" @selection-change="handleTableSelectionChange"
                    :pagination="pagination" @pagination-change="handlePaginationChange">
          <template #status="{ row }">
            <status-tag :value="row.status"/>
          </template>
          <template #actions="{ row }">
            <el-button type="primary" size="small" link @click="handleSaveClick(row)">
              <template #icon>
                <el-icon>
                  <i-lucide-pencil/>
                </el-icon>
              </template>
              <span>编辑</span>
            </el-button>
            <el-button type="danger" size="small" link @click="handleDeleteClick([row.id])">
              <template #icon>
                <el-icon>
                  <i-lucide-trash/>
                </el-icon>
              </template>
              <span>删除</span>
            </el-button>
          </template>
        </data-table>
      </el-card>
    </el-col>
  </el-row>

  <detail-dialog v-model="detailsDialogVisible" :data="tenant" :items="detailItems" width="30%" min-width="500px">
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="tenant" :schema="formSchema"
                 :rules="saveDialogFormRules" width="20%" min-width="400px" label-width="85px"
                 @submit="handleSaveSubmit">
      <template #code="{ model }">
        <el-input v-model="model.code" :disabled="!!model.id" @dblclick="handleTenantCodeInputClick"/>
      </template>
    </form-dialog>
</template>

<script lang="ts" setup>
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import FormDialog from '@/components/FormDialog.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import {statusOptions, type SearchFormItem, type TableColumn, type DetailItem, type FormField} from '@/model'
import StatusTag from '@/components/StatusTag.vue'
import {Tenant} from '@/api/system'
import type {FormRules} from 'element-plus'
import {useTablePage} from '@/composables/useTablePage'

const tenant = ref<Tenant>(new Tenant())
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
} = useTablePage<Tenant>({
  pageList: Tenant.pageList,
  deleted: Tenant.deleted,
  query: {code: '', name: ''},
  deleteMessage: '确认删除当前所选择的租户吗?'
})

const searchSchema: SearchFormItem[] = [
  {prop: 'code', label: '租户编码', type: 'input', placeholder: '请输入租户编码'},
  {prop: 'name', label: '租户名称', type: 'input', placeholder: '请输入租户名称'}
]
const tableColumns: TableColumn[] = [
  {prop: 'code', label: '租户编码'},
  {prop: 'name', label: '租户名称'},
  {prop: 'status', label: '状态', slot: 'status'},
  {prop: 'createUser', label: '创建人'},
  {prop: 'createTime', label: '创建时间'},
  {label: '操作', fixed: 'right', width: 150, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '租户编码', prop: 'code'},
  {label: '租户名称', prop: 'name'},
  {label: '租户状态', prop: 'status', slot: 'status'},
  {label: '创建人', prop: 'createUser'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'code', label: '租户编码', slot: 'code'},
  {prop: 'name', label: '租户名称'},
  {prop: 'status', label: '租户状态', type: 'radio', options: statusOptions}
]

const handleSaveClick = (data?: Tenant) => {
  if (!data) {
    data = new Tenant() // 新增
    data.code = parseInt(((Math.random() * 9 + 1) * 100000).toString()).toString()
  }
  tenant.value = {...data}
  saveDialogTitle.value = data.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}


/**************************** 详情弹窗 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 详情弹窗 ****************************/


/**************************** 编辑弹窗 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  code: [
    {required: true, message: '请输入租户ID', trigger: 'blur'},
    {pattern: '^[a-zA-Z0-9]{1,20}$', message: '只允许输入数字和字母', trigger: 'blur'},
    {min: 4, max: 10, message: '长度范围应为4-10位字符', trigger: 'blur'}
  ],
  name: [
    {required: true, message: '请输入租户名称', trigger: 'blur'},
    {min: 1, max: 20, message: '长度范围应为1-20位字符', trigger: 'blur'}
  ]
})

const handleSaveSubmit = async () => {
  const {code, msg} = await Tenant.save(tenant.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}
const handleTenantCodeInputClick = () => {
  tenant.value.code = parseInt(((Math.random() * 9 + 1) * 100000).toString()).toString()
}
/**************************** 编辑弹窗 ****************************/


/**************************** API和初始化 ****************************/
refresh()
/**************************** API和初始化 ****************************/
</script>

<style scoped>
</style>