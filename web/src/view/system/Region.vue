<template>
  <el-row class="main-container">
    <el-col class="right-col">
      <el-card shadow="never">
        <template #header>
          <el-row>
            <search-form :schema="searchSchema" :model="query" @search="search" @reset="reset"/>
          </el-row>
          <table-toolbar :show-create="false" :delete-disabled="isTableSelect" @delete="handleDeleteClick(ids)"/>
        </template>

        <data-table lazy :load="lazyLoad" :data="treeTable.data" :tree-props="treeTable.props"
                            :columns="tableColumns" @selection-change="handleTableSelectionChange">
                  <template #status="{ row }">
                    <status-tag :value="row.status"/>
                  </template>
                  <template #actions="{ row }">
                    <el-button link type="primary" size="small" @click="handleSaveClick()">
                      <template #icon>
                        <el-icon>
                          <i-lucide-plus/>
                        </el-icon>
                      </template>
                      <span>新增</span>
                    </el-button>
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

  <detail-dialog v-model="detailsDialogVisible" :data="region" :items="detailItems" width="30%" min-width="500px">
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="region" :schema="formSchema"
                 :rules="saveDialogFormRules" width="30%" min-width="500px" label-width="85px" status-icon
                 @submit="handleSaveSubmit">
      <template #parentId="{ model }">
        <el-tree-select node-key="id" v-model="model.parentId" :data="treeSelect.data" :props="treeSelect.props"
                        filterable clearable check-strictly :render-after-expand="false"
                        :filter-node-method="filterNodeMethod" @node-click="handleParentNodeClick"/>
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
import {Region} from '@/api/system'
import type {FormRules} from 'element-plus'
import {useTreePage} from '@/composables/useTreePage'

const region = ref<Region>(new Region())
const treeTable = ref<any>({
  data: [] as Region[],
  props: {children: 'children', hasChildren: 'isLeaf'}
})

/**************************** 查询表单 ****************************/
const searchSchema: SearchFormItem[] = [
  {prop: 'name', label: '区域名称', type: 'input', placeholder: '请输入区域名称'},
  {prop: 'status', label: '状态', type: 'select', placeholder: '区域状态', clearable: true, options: statusOptions}
]
const {
  query,
  ids,
  isTableSelect,
  refresh,
  search,
  reset,
  handleTableSelectionChange,
  handleDeleteClick
} = useTreePage<Region>({
  treeList: async (data) => {
    const list = await Region.lazyList({...data, parentId: '0'})
    treeTable.value.data = list
    return list
  },
  deleted: Region.deleted,
  query: {name: '', status: ''},
  deleteMessage: '确认删除当前所选择的区域吗?'
})
/**************************** 查询表单 ****************************/


/**************************** 表格树形列表 ****************************/
const tableColumns: TableColumn[] = [
  {prop: 'name', label: '区域名称'},
  {prop: 'code', label: '区域编码'},
  {prop: 'status', label: '状态', slot: 'status'},
  {prop: 'sort', label: '排序'},
  {label: '操作', fixed: 'right', width: 260, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '上级区域', prop: 'parentId', show: data => data.parentId && data.parentId !== '0', formatter: data => Region.getParentName(data.parentId, [])},
  {label: '区域名称', prop: 'name'},
  {label: '区域编码', prop: 'code'},
  {label: '区域状态', prop: 'status', slot: 'status'},
  {label: '排序', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'parentId', label: '上级区域', slot: 'parentId'},
  {prop: 'name', label: '区域名称'},
  {prop: 'code', label: '区域编码'},
  {prop: 'status', label: '状态', type: 'select', placeholder: '区域状态', options: statusOptions},
  {prop: 'sort', label: '排序', type: 'number', componentProps: {min: 1}}
]

const handleViewClick = (data: Region) => {
  region.value = data
  detailsDialogVisible.value = true
}

const handleSaveClick = (data?: Region) => {
  region.value = data
      ? {...data, parentId: data.parentId === '0' ? '' : data.parentId}
      : new Region()
  saveDialogTitle.value = data?.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

const lazyLoad = async (node: Region, treeNode: unknown, resolve: (data: Region[]) => void) => {
  if (!node.isLeaf) return resolve([])
  const children = await Region.lazyList({parentId: node.id})
  resolve(children)
}
/**************************** 表格树形列表 ****************************/


/**************************** 详情弹窗 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 详情弹窗 ****************************/


/**************************** 编辑弹窗 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  parentId: [{
    validator: (rule: any, value: string, callback: any) => {
      if (value && value === region.value.id) {
        callback(new Error('上级区域不能选择自身'))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  name: [{required: true, message: '请输入区域名称', trigger: 'blur'}]
})
const treeSelect = ref<any>({
  data: [] as Region[],
  props: {label: 'name', value: 'id', children: 'children'}
})

const handleSaveSubmit = async () => {
  const {code, msg} = await Region.save(region.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}
const filterNodeMethod = (value: string, data: any) => data.name?.includes(value)
const handleParentNodeClick = (node: Region) => {
  const maxSort = Math.max(0, ...(node.children?.map((c) => c.sort || 0) || []))
  region.value.sort = maxSort + 1
}
/**************************** 编辑弹窗 ****************************/


/**************************** API和初始化 ****************************/
const init = async () => {
  await refresh()
  treeSelect.value.data = await Region.treeList()
}
init()
/**************************** API和初始化 ****************************/
</script>
