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

  <detail-dialog v-model="detailsDialogVisible" :data="dict" :items="detailItems" width="30%" min-width="500px"/>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="dict" :schema="formSchema"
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
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import FormDialog from '@/components/FormDialog.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import type {SearchFormItem, TableColumn, DetailItem, FormField} from '@/model'
import {Dict} from '@/api/system'
import type {FormRules} from 'element-plus'
import {useTablePage} from '@/composables/useTablePage'

const dict = ref<Dict>(new Dict())
const parentTree = ref<any>({
  data: [] as Dict[],
  props: {label: 'label', value: 'id', children: 'children'}
})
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
} = useTablePage<Dict>({
  pageList: Dict.pageList,
  deleted: Dict.deleted,
  query: {code: '', label: ''},
  deleteMessage: '确认删除当前所选择的字典吗? 删除父节点会一并删除子节点。',
  afterRefresh: async () => {
    parentTree.value.data = await Dict.treeList({})
  }
})

const searchSchema: SearchFormItem[] = [
  {prop: 'code', label: '字典码', type: 'input', placeholder: '请输入字典码'},
  {prop: 'label', label: '字典标签', type: 'input', placeholder: '请输入字典标签'}
]

const tableColumns: TableColumn[] = [
  {prop: 'label', label: '字典标签'},
  {prop: 'code', label: '字典码'},
  {prop: 'value', label: '字典值'},
  {prop: 'sort', label: '排序', align: 'center'},
  {label: '操作', fixed: 'right', width: 200, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '上级字典', prop: 'parentId', show: data => data.parentId && data.parentId !== '0', formatter: data => Dict.getParentLabel(data.parentId, parentTree.value.data)},
  {label: '字典标签', prop: 'label'},
  {label: '字典码', prop: 'code'},
  {label: '字典值', prop: 'value', formatter: data => data.value || '-'},
  {label: '排序', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'parentId', label: '上级字典', slot: 'parentId'},
  {prop: 'label', label: '字典标签'},
  {prop: 'code', label: '字典码'},
  {prop: 'value', label: '字典值', placeholder: '顶级字典可留空'},
  {prop: 'sort', label: '排序', type: 'number', componentProps: {min: 1}}
]

const handleViewClick = (data: Dict) => {
  dict.value = data
  detailsDialogVisible.value = true
}
const handleSaveClick = (data?: Dict) => {
  dict.value = data ? {...data, parentId: data.parentId === '0' ? '' : data.parentId} : new Dict()
  saveDialogTitle.value = data?.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

const detailsDialogVisible = ref<boolean>(false)

const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  parentId: [{
    validator: (rule: any, value: string, callback: any) => {
      if (value && value === dict.value.id) {
        callback(new Error('上级字典不能选择自身'))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  label: [{required: true, message: '请输入字典标签', trigger: 'blur'}],
  code: [{required: true, message: '请输入字典码', trigger: 'blur'}]
})
const handleSaveSubmit = async () => {
  const {code, msg} = await Dict.save(dict.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}
const filterNodeMethod = (value: string, data: any) => data.label.includes(value)
const handleParentNodeClick = (node: Dict) => {
  const maxSort = Math.max(0, ...(node.children?.map((item) => item.sort || 0) || []))
  dict.value.sort = maxSort + 1
}

refresh()
</script>
