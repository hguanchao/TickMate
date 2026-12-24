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
        <data-table :data="treeTableList" :columns="tableColumns" @selection-change="handleTableSelectionChange">
                  <template #tenantId="{ row }">
                    {{ Tenant.getName(row.tenantId, optionList) }}
                  </template>
                  <template #type="{ row }">
                    <el-tag :type="row.type === 0 ? 'primary' : row.type === 1 ? 'success' : 'info'">
                      {{ row.type === 0 ? '目录' : row.type === 1 ? '菜单' : '按钮' }}
                    </el-tag>
                  </template>
                  <template #icon="{ row }">
                    <el-icon :size="20">
                      <menu-icon :name="row.icon"/>
                    </el-icon>
                  </template>
                  <template #status="{ row }">
                    <status-tag :value="row.status"/>
                  </template>
                  <template #actions="{ row }">
                    <el-button link type="primary" size="small" v-if="row.type !== 2"
                               @click="handleSaveClick(row, true)">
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

  <detail-dialog v-model="detailsDialogVisible" :data="menu" :items="detailItems" :column="2" width="50%" min-width="500px">
      <template #tenantId="{ data }">
        {{ Tenant.getName(data.tenantId, optionList) }}
      </template>
      <template #type="{ data }">
        <el-tag :type="data.type === 0 ? 'primary' : data.type === 1 ? 'success' : 'info'">
          {{ data.type === 0 ? '目录' : data.type === 1 ? '菜单' : '按钮' }}
        </el-tag>
      </template>
      <template #icon="{ data }">
        <el-icon :size="20">
          <menu-icon :name="data.icon"/>
        </el-icon>
      </template>
      <template #isShow="{ data }">
        <status-tag :value="data.isShow" active-label="显示" inactive-label="隐藏" active-type="success" inactive-type="info"/>
      </template>
      <template #isFrame="{ data }">
        <status-tag :value="data.isFrame" active-label="是" inactive-label="否" active-type="success" inactive-type="info"/>
      </template>
      <template #isCache="{ data }">
        <status-tag :value="data.isCache" active-label="缓存" inactive-label="不缓存" active-type="success" inactive-type="info"/>
      </template>
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="menu" :schema="formSchema"
                 :rules="saveDialogFormRules" width="40%" min-width="500px" label-width="85px" status-icon
                 @submit="handleSaveSubmit">
      <template #parentId="{ model }">
        <el-tree-select filterable clearable check-strictly v-model="model.parentId" :render-after-expand="false"
                        :filter-node-method="filterNodeMethod" :data="parentTree.data" :props="parentTree.props"
                        @node-click="handleParentNodeClick"/>
      </template>
      <template #icon="{ model }">
        <el-select v-model="model.icon" placeholder="菜单图标" popper-class="tk-menu-icon-select" filterable>
          <el-option v-for="key in menuIconNames" :key="key" :label="key" :value="key">
            <span class="tk-menu-icon-option">
              <el-icon :size="25">
                <menu-icon :name="key"/>
              </el-icon>
            </span>
          </el-option>
        </el-select>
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
import {Menu, Tenant} from '@/api/system'
import type {FormRules} from 'element-plus'
import MenuIcon from '@/components/MenuIcon.vue'
import {menuIconNames} from '@/utils/icons'
import {useTreePage} from '@/composables/useTreePage'

const menu = ref<Menu>(new Menu())
const optionList = ref<Tenant[]>([])
/**************************** 查询表单 ****************************/
const searchSchema = computed<SearchFormItem[]>(() => [
  {prop: 'tenantId', label: '所属租户', type: 'select', placeholder: '所属租户', clearable: true, options: optionList.value.map(item => ({label: item.name, value: item.code}))},
  {prop: 'name', label: '菜单名称', type: 'input', placeholder: '请输入名称'},
  {prop: 'type', label: '菜单类型', type: 'select', placeholder: '菜单类型', clearable: true, options: [{label: '目录', value: 0}, {label: '菜单', value: 1}, {label: '按钮', value: 2}]},
  {prop: 'status', label: '状态', type: 'select', placeholder: '菜单状态', clearable: true, options: statusOptions}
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
} = useTreePage<Menu>({
  treeList: Menu.treeList,
  deleted: Menu.deleted,
  query: {tenantId: '', name: '', type: '', status: ''},
  deleteMessage: '确认删除当前所选择的菜单吗?',
  afterRefresh: async () => {
    parentTree.value.data = await Menu.treeList({})
  }
})
/**************************** 查询表单 ****************************/

/**************************** 表格树形列表 ****************************/
const tableColumns: TableColumn[] = [
  {prop: 'name', label: '菜单名称'},
  {prop: 'tenantId', label: '所属租户', slot: 'tenantId'},
  {prop: 'type', label: '菜单类型', slot: 'type'},
  {prop: 'icon', label: '图标', align: 'center', slot: 'icon'},
  {prop: 'path', label: '路由地址'},
  {prop: 'perms', label: '权限标识'},
  {prop: 'status', label: '状态', slot: 'status'},
  {prop: 'sort', label: '排序'},
  {label: '操作', fixed: 'right', width: 250, align: 'center', slot: 'actions'}
]

const handleViewClick = (data: Menu) => {
  menu.value = data
  detailsDialogVisible.value = true
}

const handleSaveClick = (data?: Menu, isChild?: boolean) => {
  if (!data) {
    data = new Menu() // 新增
  } else if (isChild) {
    const maxSort = Math.max(0, ...(data.children?.map((c) => c.sort || 0) || []))
    data = {...new Menu(), parentId: data.id, type: data.type === 0 ? 1 : 2, sort: maxSort + 1}
  }
  menu.value = {...data, parentId: data.parentId === '0' ? '' : data.parentId}
  saveDialogTitle.value = data.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

/**************************** 表格树形列表 ****************************/

/**************************** 详情弹窗 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 详情弹窗 ****************************/

/**************************** 编辑弹窗 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const parentTree = ref<any>({
  data: [] as Menu[],
  props: {
    label: 'name',
    value: 'id',
    children: 'children'
  }
})
const saveDialogFormRules = ref<FormRules>({
  parentId: [{
    validator: (rule: any, value: string, callback: any) => {
      if (value && value === menu.value.id) {
        callback(new Error('上级菜单不能选择自身'))
      } else {
        callback()
      }
    },
    trigger: 'change'
  }],
  name: [
    {required: true, message: '请输入菜单名称', trigger: 'blur'},
    {min: 3, max: 50, message: '长度应为3到50位', trigger: 'blur'}
  ]
})

const handleSaveSubmit = async () => {
  const {code, msg} = await Menu.save(menu.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}
const detailItems: DetailItem[] = [
  {label: '所属租户', prop: 'tenantId', slot: 'tenantId'},
  {label: '上级菜单', prop: 'parentId', show: data => data.parentId != '0', formatter: data => Menu.getParentName(data.parentId, parentTree.value.data)},
  {label: '菜单名称', prop: 'name'},
  {label: '菜单类型', prop: 'type', slot: 'type'},
  {label: '菜单图标', prop: 'icon', slot: 'icon'},
  {label: '路由地址', prop: 'path'},
  {label: '组件路径', prop: 'component'},
  {label: '权限标识', prop: 'perms'},
  {label: '是否显示', prop: 'isShow', slot: 'isShow'},
  {label: '是否为外链', prop: 'isFrame', slot: 'isFrame'},
  {label: '是否缓存', prop: 'isCache', slot: 'isCache'},
  {label: '菜单状态', prop: 'status', slot: 'status'},
  {label: '排序序号', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'parentId', label: '上级菜单', span: 24, slot: 'parentId'},
  {prop: 'name', label: '菜单名称', span: 12},
  {prop: 'type', label: '菜单类型', type: 'select', span: 12, placeholder: '菜单类型', options: [{label: '目录', value: 0}, {label: '菜单', value: 1}, {label: '按钮', value: 2}]},
  {prop: 'icon', label: '菜单图标', span: 12, slot: 'icon'},
  {prop: 'path', label: '路由地址', span: 12},
  {prop: 'component', label: '组件路径', span: 12},
  {prop: 'perms', label: '权限标识', span: 12},
  {prop: 'isShow', label: '是否显示', type: 'radio', span: 12, options: [{label: '显示', value: 1}, {label: '隐藏', value: 0}]},
  {prop: 'isFrame', label: '是否为外链', type: 'radio', span: 12, options: [{label: '是', value: 1}, {label: '否', value: 0}]},
  {prop: 'isCache', label: '是否缓存', type: 'radio', span: 12, options: [{label: '缓存', value: 1}, {label: '不缓存', value: 0}]},
  {prop: 'status', label: '菜单状态', type: 'radio', span: 12, options: statusOptions},
  {prop: 'sort', label: '排序序号', type: 'number', span: 12, componentProps: {min: 1}}
]

const filterNodeMethod = (value: string, data: any) => {
  return data.name.includes(value)
}

const handleParentNodeClick = (node: Menu) => {
  const childSortList = node.children?.map((item) => item.sort || 0) || []
  const maxSort = childSortList.length > 0 ? Math.max(...childSortList) : 0
  menu.value.sort = maxSort + 1
}
/**************************** 编辑弹窗 ****************************/

/**************************** API和初始化 ****************************/
const init = async () => {
  await refresh()
  optionList.value = await Tenant.list()
}
init()
/**************************** API和初始化 ****************************/
</script>

<style>
.tk-menu-icon-select .el-select-dropdown__list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
}

.tk-menu-icon-select .el-select-dropdown__list .el-select-dropdown__item {
  padding: 0 30px;
}

.tk-menu-icon-select .tk-menu-icon-option {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
}
</style>
