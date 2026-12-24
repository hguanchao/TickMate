<template>
  <el-row class="main-container">
    <el-col class="right-col">
      <el-card shadow="never">
        <template #header>
          <el-row>
            <search-form :schema="searchSchema" :model="query" :disabled="queryDisabled" @search="search"
              @reset="reset" />
          </el-row>
          <table-toolbar :delete-disabled="isTableSelect" @create="handleSaveClick()"
            @delete="handleDeleteClick(ids)" />
        </template>
        <data-table :data="treeTableList" :columns="tableColumns" @selection-change="handleTableSelectionChange">
          <template #tenantId="{ row }">
            {{ Tenant.getName(row.tenantId, optionList) }}
          </template>
          <template #status="{ row }">
            <status-tag :value="row.status" />
          </template>
          <template #actions="{ row }">
            <el-button link type="primary" size="small" @click="handleViewClick(row)">
              <template #icon>
                <el-icon>
                  <i-lucide-search />
                </el-icon>
              </template>
              <span>查看</span>
            </el-button>
            <el-button link type="primary" size="small" @click="handleSaveClick(row)">
              <template #icon>
                <el-icon>
                  <i-lucide-pencil />
                </el-icon>
              </template>
              <span>编辑</span>
            </el-button>
            <el-button link type="danger" size="small" @click="handleDeleteClick([row.id])">
              <template #icon>
                <el-icon>
                  <i-lucide-trash />
                </el-icon>
              </template>
              <span>删除</span>
            </el-button>
          </template>
        </data-table>
      </el-card>
    </el-col>
  </el-row>

  <detail-dialog v-model="detailsDialogVisible" :data="dept" :items="detailItems" width="30%" min-width="500px">
      <template #tenantId="{ data }">
        {{ Tenant.getName(data.tenantId, optionList) }}
      </template>
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="dept" :schema="formSchema"
                 :rules="saveDialogFormRules" width="30%" min-width="500px" label-width="85px" status-icon
                 @submit="handleSaveSubmit">
      <template #parentId="{ model }">
        <el-tree-select filterable clearable check-strictly v-model="model.parentId" :render-after-expand="false"
                        :filter-node-method="filterNodeMethod" :data="parentTree.data" :props="parentTree.props"
                        @node-click="handleParentNodeClick"/>
      </template>
    </form-dialog>
</template>

<script lang="ts" setup>
import { Dept, Tenant } from '@/api/system'
import DataTable from '@/components/DataTable.vue'
import FormDialog from '@/components/FormDialog.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import SearchForm from '@/components/SearchForm.vue'
import StatusTag from '@/components/StatusTag.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import { useTreePage } from '@/composables/useTreePage'
import {statusOptions, type SearchFormItem, type TableColumn, type DetailItem, type FormField} from '@/model'
import type { FormRules } from 'element-plus'

const dept = ref<Dept>(new Dept())
const queryDisabled = ref<boolean>(true)
const optionList = ref<Tenant[]>([])
/**************************** 查询表单 ****************************/
const searchSchema = computed<SearchFormItem[]>(() => [
  { prop: 'tenantId', label: '所属租户', type: 'select', placeholder: '所属租户', clearable: true, options: optionList.value.map(item => ({ label: item.name, value: item.code })) },
  { prop: 'name', label: '部门名称', type: 'input', placeholder: '请输入部门名称' },
  { prop: 'status', label: '状态', type: 'select', placeholder: '部门状态', clearable: true, options: statusOptions }
])
const {
  query,
  tableList: treeTableList,
  ids,
  isTableSelect,
  refresh,
  search,
  reset,
  handleTableSelectionChange,
  handleDeleteClick
} = useTreePage<Dept>({
  treeList: Dept.treeList,
  deleted: Dept.deleted,
  query: { tenantId: '', name: '', status: '' },
  deleteMessage: '确认删除当前所选择的部门吗?',
  refreshOnReset: false
})
watch(
  () => [query.value.tenantId, query.value.name, query.value.status],
  (newVal) => {
    const flag = !newVal[0] && !newVal[1] && !newVal[2].toString()
    queryDisabled.value = flag
    if (flag) refresh()
  }
)
/**************************** 查询表单 ****************************/

/**************************** 表格树形列表 ****************************/
const tableColumns: TableColumn[] = [
  { prop: 'name', label: '部门名称' },
  { prop: 'tenantId', label: '所属租户', slot: 'tenantId' },
  { prop: 'code', label: '部门编码' },
  { prop: 'status', label: '状态', slot: 'status' },
  { prop: 'sort', label: '排序' },
  { label: '操作', fixed: 'right', width: 200, align: 'center', slot: 'actions' }
]

const handleViewClick = (data: Dept) => {
  dept.value = data
  detailsDialogVisible.value = true
}
const handleSaveClick = (data?: Dept) => {
  if (!data) {
    data = new Dept()
  }
  dept.value = {
    ...data,
    parentId: data.parentId === '0' ? '' : data.parentId
  }
  saveDialogVisible.value = true
  saveDialogTitle.value = data.id ? '编辑' : '新增'
}

/**************************** 表格树形列表 ****************************/

/**************************** 详情弹窗 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 详情弹窗 ****************************/

/**************************** 编辑弹窗 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const parentTree = ref<any>({
  data: [] as Dept[],
  props: {
    label: 'name',
    value: 'id',
    children: 'children'
  }
})
const saveDialogFormRules = ref<FormRules>({
  parentId: [{
    validator: (rule: any, value: string, callback: any) => {
      if (value && value === dept.value.id) {
        callback(new Error('上级部门不能选择自身'))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  code: [
    { required: true, message: '请输入部门编码', trigger: 'blur' },
    { min: 2, max: 20, message: '长度应为2到20位', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入部门名称', trigger: 'blur' },
    { min: 3, max: 50, message: '长度应为3到50位', trigger: 'blur' }
  ]
})

const handleSaveSubmit = async () => {
  const {code, msg} = await Dept.save(dept.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}
const detailItems: DetailItem[] = [
  {label: '所属租户', prop: 'tenantId', slot: 'tenantId'},
  {label: '上级部门', prop: 'parentId', show: data => data.parentId != '0', formatter: data => Dept.getParentName(data.parentId, parentTree.value.data)},
  {label: '部门名称', prop: 'name'},
  {label: '部门编码', prop: 'code'},
  {label: '部门状态', prop: 'status', slot: 'status'},
  {label: '排序序号', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'parentId', label: '上级部门', slot: 'parentId'},
  {prop: 'name', label: '部门名称'},
  {prop: 'code', label: '部门编码'},
  {prop: 'status', label: '部门状态', type: 'select', placeholder: '部门状态', options: statusOptions},
  {prop: 'sort', label: '排序序号', type: 'number', componentProps: {min: 1}}
]

const filterNodeMethod = (value: string, data: any) => {
  return data.name.includes(value)
}

const handleParentNodeClick = (node: Dept) => {
  dept.value.sort = node.children
    ? Math.max.apply(Math, node.children.map((item) => item.sort ? item.sort + 1 : 1))
    : 1
}
/**************************** 编辑弹窗 ****************************/

/**************************** API和初始化 ****************************/
const init = async () => {
  optionList.value = await Tenant.list()
  treeTableList.value = await Dept.treeList(query.value)
  parentTree.value.data = await Dept.treeList({})
}
init()
/**************************** API和初始化 ****************************/
</script>
