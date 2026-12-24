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
          <template #tenantId="{ row }">
            {{ Tenant.getName(row.tenantId, tenantList) }}
          </template>
          <template #status="{ row }">
            <status-tag :value="row.status"/>
          </template>
          <template #actions="{ row }">
            <el-button link type="primary" size="small" @click="handleViewClick(row)">
              <template #icon>
                <el-icon>
                  <i-lucide-search/>
                </el-icon>
              </template>
              <span>查看</span>
            </el-button>
            <el-button link type="primary" size="small" @click="handleSaveClick(row)">
              <template #icon>
                <el-icon>
                  <i-lucide-pencil/>
                </el-icon>
              </template>
              <span>编辑</span>
            </el-button>
            <el-button link type="danger" size="small" @click="handleDeleteClick([row.id])">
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

  <detail-dialog v-model="detailsDialogVisible" :data="post" :items="detailItems" width="30%" min-width="500px">
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="post" :schema="formSchema"
                 :rules="saveDialogFormRules" width="20%" min-width="400px" label-width="85px"
                 @submit="handleSaveSubmit"/>
</template>

<script lang="ts" setup>
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import FormDialog from '@/components/FormDialog.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import {statusOptions, type SearchFormItem, type TableColumn, type DetailItem, type FormField} from '@/model'
import StatusTag from '@/components/StatusTag.vue'
import {Post, Tenant} from '@/api/system'
import type {FormRules} from 'element-plus'
import {useTablePage} from '@/composables/useTablePage'

const post = ref<Post>(new Post())
const tenantList = ref<Tenant[]>([])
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
} = useTablePage<Post>({
  pageList: Post.pageList,
  deleted: Post.deleted,
  query: {tenantId: '', code: '', name: ''},
  deleteMessage: '确认删除当前所选择的岗位吗?'
})

const searchSchema = computed<SearchFormItem[]>(() => [
  {prop: 'tenantId', label: '所属租户', type: 'select', placeholder: '所属租户', clearable: true, options: tenantList.value.map(item => ({label: item.name, value: item.code}))},
  {prop: 'name', label: '岗位名称', type: 'input', placeholder: '请输入岗位名称'},
  {prop: 'code', label: '岗位编号', type: 'input', placeholder: '请输入岗位编号'}
])
const tableColumns: TableColumn[] = [
  {prop: 'tenantId', label: '所属租户', slot: 'tenantId'},
  {prop: 'name', label: '岗位名称'},
  {prop: 'code', label: '岗位编号'},
  {prop: 'status', label: '状态', slot: 'status'},
  {prop: 'sort', label: '显示顺序'},
  {label: '操作', fixed: 'right', width: 200, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '岗位名称', prop: 'name'},
  {label: '岗位编码', prop: 'code'},
  {label: '岗位状态', prop: 'status', slot: 'status'},
  {label: '显示顺序', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'name', label: '岗位名称'},
  {prop: 'code', label: '岗位编码'},
  {prop: 'status', label: '岗位状态', type: 'radio', options: statusOptions},
  {prop: 'sort', label: '显示顺序', type: 'number', componentProps: {min: 1}}
]

const handleViewClick = (data: Post) => {
  post.value = data
  detailsDialogVisible.value = true
}

const handleSaveClick = (data?: Post) => {
  if (!data) {
    data = new Post() // 新增
  }
  post.value = {...data}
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
  name: [
    {required: true, message: '请输入岗位名称', trigger: 'blur'},
    {min: 4, max: 15, message: '长度范围应为4-15位字符', trigger: 'blur'}
  ],
  code: [
    {required: true, message: '请输入岗位编码', trigger: 'blur'},
    {min: 4, max: 20, message: '长度范围应为4-20位字符', trigger: 'blur'}
  ]
})

const handleSaveSubmit = async () => {
  const {code, msg} = await Post.save(post.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}/**************************** 编辑弹窗 ****************************/


/**************************** API和初始化 ****************************/
const init = async () => {
  // 初始化租户列表数据
  tenantList.value = await Tenant.list()
  await refresh()
}
init()
/**************************** API和初始化 ****************************/
</script>