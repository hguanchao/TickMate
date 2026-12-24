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
            <el-button size="small" plain :disabled="isTableSelect" @click="handleAuthorizeClick()">
              <template #icon>
                <el-icon>
                  <i-lucide-user-round-check/>
                </el-icon>
              </template>
              <span>授权菜单</span>
            </el-button>
          </table-toolbar>
        </template>

        <data-table :data="tableList" :columns="tableColumns" :selectable="handleSelectTable"
                            @selection-change="handleTableSelectionChange"
                    :pagination="pagination" @pagination-change="handlePaginationChange">
                  <template #tenantId="{ row }">
                    {{ Tenant.getName(row.tenantId, tenantList) }}
                  </template>
                  <template #status="{ row }">
                    <status-tag :value="row.status"/>
                  </template>
                  <template #actions="{ row }">
                    <el-button type="primary" size="small" link @click="handleViewClick(row)">
                      <template #icon>
                        <el-icon>
                          <i-lucide-search/>
                        </el-icon>
                      </template>
                      <span>查看</span>
                    </el-button>
                    <el-button type="primary" size="small" link v-if="handleSelectTable(row)"
                               @click="handleSaveClick(row)">
                      <template #icon>
                        <el-icon>
                          <i-lucide-pencil/>
                        </el-icon>
                      </template>
                      <span>编辑</span>
                    </el-button>
                    <el-button type="primary" link size="small" v-if="handleSelectTable(row)"
                               @click="handleAuthorizeClick(row.id)">
                      <template #icon>
                        <el-icon>
                          <i-lucide-user-round-check/>
                        </el-icon>
                      </template>
                      <span>授权</span>
                    </el-button>
                    <el-button type="danger" size="small" link v-if="handleSelectTable(row)"
                               @click="handleDeleteClick([row.id])">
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

  <detail-dialog v-model="detailsDialogVisible" :data="role" :items="detailItems" width="30%" min-width="500px">
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="role" :schema="formSchema"
                 :rules="saveDialogFormRules" width="20%" min-width="400px" label-width="85px"
                 :disabled="saveDialogFormDisabled" @open="handleSaveDialogOpen" @submit="handleSaveSubmit"/>

  <el-dialog title="授权角色菜单" v-model="authorizeDialogVisible" style="width: 25%; min-width: 300px">
    <el-input v-model="menuKeywords" placeholder="请输入菜单名称">
      <template #prefix>
        <el-icon>
          <i-lucide-search/>
        </el-icon>
      </template>
    </el-input>
    <el-tree ref="menuTreeRef" node-key="id" show-checkbox default-expand-all :data="menuTreeList"
             :props="menuTreeProps" :filter-node-method="handleMenuTreeFilterNode"
    />
    <template #footer>
        <span class="dialog-footer">
          <el-button @click="authorizeDialogVisible = false">
            取消
          </el-button>
          <el-button type="primary" @click="handleAuthorizeDialogClick()">
            确认
          </el-button>
        </span>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import SearchForm from '@/components/SearchForm.vue'
import DataTable from '@/components/DataTable.vue'
import FormDialog from '@/components/FormDialog.vue'
import DetailDialog from '@/components/DetailDialog.vue'
import TableToolbar from '@/components/TableToolbar.vue'
import {statusOptions, type SearchFormItem, type TableColumn, type DetailItem, type FormField} from '@/model'
import StatusTag from '@/components/StatusTag.vue'
import {Menu, Role, Tenant} from '@/api/system'
import {ElTree, type FormRules} from 'element-plus'
import {useTablePage} from '@/composables/useTablePage'

const role = ref<Role>(new Role())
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
} = useTablePage<Role>({
  pageList: Role.pageList,
  deleted: Role.deleted,
  query: {tenantId: '', code: '', name: ''},
  deleteMessage: '确认删除当前所选择的角色吗?'
})

const searchSchema = computed<SearchFormItem[]>(() => [
  {prop: 'tenantId', label: '所属租户', type: 'select', placeholder: '所属租户', clearable: true, options: tenantList.value.map(item => ({label: item.name, value: item.code}))},
  {prop: 'name', label: '角色名称', type: 'input', placeholder: '请输入角色名称'},
  {prop: 'code', label: '角色编号', type: 'input', placeholder: '请输入角色编号'}
])

const tableColumns: TableColumn[] = [
  {prop: 'tenantId', label: '所属租户', slot: 'tenantId'},
  {prop: 'name', label: '角色名称'},
  {prop: 'code', label: '角色编号'},
  {prop: 'status', label: '状态', slot: 'status'},
  {prop: 'sort', label: '排序'},
  {label: '操作', fixed: 'right', width: 250, align: 'center', slot: 'actions'}
]

const detailItems: DetailItem[] = [
  {label: '角色名称', prop: 'name'},
  {label: '角色编码', prop: 'code'},
  {label: '角色状态', prop: 'status', slot: 'status'},
  {label: '排序序号', prop: 'sort'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema: FormField[] = [
  {prop: 'name', label: '角色名称'},
  {prop: 'code', label: '角色编码'},
  {prop: 'status', label: '角色状态', type: 'radio', options: statusOptions},
  {prop: 'sort', label: '排序序号', type: 'number', componentProps: {min: 1}}
]

const handleViewClick = (data: Role) => {
  role.value = data
  detailsDialogVisible.value = true
}

const handleSaveClick = (data?: Role) => {
  if (!data) {
    data = new Role() // 新增
  }
  role.value = {...data}
  saveDialogTitle.value = data.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

const handleSelectTable = (row: Role) => {
  return row.code.toLowerCase() != 'admin'
}
/**************************** 表格列表 ****************************/
/**************************** 详情弹窗 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 详情弹窗 ****************************/


/**************************** 编辑弹窗 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormDisabled = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  name: [
    {required: true, message: '请输入角色名称', trigger: 'blur'},
    {min: 4, max: 15, message: '长度范围应为4-15位字符', trigger: 'blur'}
  ],
  code: [
    {required: true, message: '请输入角色编码', trigger: 'blur'},
    {min: 4, max: 20, message: '长度范围应为4-20位字符', trigger: 'blur'}
  ]
})

const handleSaveDialogOpen = () => {
  saveDialogFormDisabled.value = role.value.code.toLowerCase() === 'admin'
}

const handleSaveSubmit = async () => {
  const {code, msg} = await Role.save(role.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}/**************************** 编辑弹窗 ****************************/

/**************************** 授权角色菜单 ****************************/
const authorizeDialogVisible = ref<boolean>(false)
const menuTreeRef = ref<InstanceType<typeof ElTree>>()
const menuTreeList = ref<Menu[]>([])
const menuTreeProps = ref({label: 'name', value: 'id', children: 'children'})
const menuKeywords = ref<string>('')

const handleMenuTreeFilterNode = (value: any, data: any) => {
  if (!value) return true
  return data.name.includes(value) || data.tenantId?.includes(value)
}

const handleAuthorizeClick = async (id?: string) => {
  if (id) {
    ids.value = [id]
    const {data} = await Role.menuList(id)
    const menuIds = data.map(item => item.id)
    authorizeDialogVisible.value = true
    await nextTick()
    menuTreeRef.value?.setCheckedKeys(menuIds, false)
  } else {
    authorizeDialogVisible.value = true
    await nextTick()
    menuTreeRef.value?.setCheckedKeys([], false)
  }
}

const handleAuthorizeDialogClick = async () => {
  const authorizeIds = menuTreeRef.value?.getCheckedKeys(false) as string[]
  const response = await Role.authorizeMenu(authorizeIds, ids.value)
  if (response.code === 200) {
    ElMessage.success(response.msg)
    authorizeDialogVisible.value = false
  }
}

watch(menuKeywords, (val) => {
  menuTreeRef.value?.filter(val)
})
/**************************** 授权角色菜单 ****************************/

/**************************** API和初始化 ****************************/
const init = async () => {
  // 初始化租户列表数据
  tenantList.value = await Tenant.list()
  menuTreeList.value = await Menu.treeList({status: 1})
  await refresh()
}
init()
/**************************** API和初始化 ****************************/
</script>