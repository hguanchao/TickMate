<template>
  <el-row class="main-container" :gutter="10">
    <el-col :xs="24" :sm="6" :xl="6">
      <el-card shadow="never">
        <template #header>
          <el-input v-model="deptKeywords" placeholder="请输入部门名称">
            <template #prefix>
              <el-icon>
                <i-lucide-search/>
              </el-icon>
            </template>
          </el-input>
        </template>
        <el-tree ref="deptTreeRef" node-key="id" check-strictly show-checkbox :data="deptTreeList"
                 :props="deptTreeProps" @check-change="handleDeptTreeCheckChange"
                 :filter-node-method="handleDeptTreeFilterNode"/>
      </el-card>
    </el-col>
    <el-col :xs="24" :sm="18" :xl="18">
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
              <span>授权角色</span>
            </el-button>
          </table-toolbar>
        </template>

        <data-table :data="tableList" :columns="tableColumns" :selectable="handleDisabledSelectTable"
                            @selection-change="handleTableSelectionChange"
                    :pagination="pagination" @pagination-change="handlePaginationChange">
                  <template #tenantId="{ row }">
                    {{ Tenant.getName(row.tenantId, tenantList) }}
                  </template>
                  <template #deptId="{ row }">
                    {{ Dept.getName(row.deptId, deptTreeList) }}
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
                    <el-button type="primary" size="small" link @click="handleSaveClick(row)">
                      <template #icon>
                        <el-icon>
                          <i-lucide-pencil/>
                        </el-icon>
                      </template>
                      <span>编辑</span>
                    </el-button>
                    <el-button type="primary" size="small" link @click="handleAuthorizeClick(row)">
                      <template #icon>
                        <el-icon>
                          <i-lucide-user-round-check/>
                        </el-icon>
                      </template>
                      <span>授权</span>
                    </el-button>
                    <el-button type="danger" size="small" link v-if="row.isSuper != 1"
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

  <detail-dialog v-model="detailsDialogVisible" :data="user" :items="detailItems" :column="2" width="50%" min-width="550px">
      <template #tenantId="{ data }">
        {{ Tenant.getName(data.tenantId, tenantList) }}
      </template>
      <template #deptId="{ data }">
        {{ Dept.getName(data.deptId, deptTreeList) }}
      </template>
      <template #postId="{ data }">
        {{ Post.getName(data.postId, postList) }}
      </template>
      <template #roleId="{ data }">
        {{ Role.getName(data.roleId, roleList) }}
      </template>
      <template #status="{ data }">
        <status-tag :value="data.status"/>
      </template>
    </detail-dialog>

  <form-dialog v-model="saveDialogVisible" :title="saveDialogTitle" :model="user" :schema="formSchema"
                 :rules="saveDialogFormRules" width="40%" min-width="550px" label-width="80" status-icon
                 @submit="handleSaveSubmit">
      <template #tenantId="{ model }">
        <el-select placeholder="请选择所属租户" v-model="model.tenantId">
          <el-option v-for="item in tenantList" :key="item.id" :label="item.name" :value="item.code"/>
        </el-select>
      </template>
      <template #account="{ model }">
        <el-input placeholder="请输入用户账号" v-model.trim="model.account" :disabled="model.isSuper === 1"/>
      </template>
      <template #deptId="{ model }">
        <el-tree-select node-key="id" filterable check-strictly check-on-click-node collapse-tags
                        collapse-tags-tooltip :max-collapse-tags="1" :render-after-expand="false"
                        placeholder="请选择所属部门" v-model="model.deptId" :data="deptTreeList"
                        :props="deptTreeProps"/>
      </template>
    </form-dialog>

  <el-dialog title="授权用户角色" v-model="authorizeDialogVisible" style="width: 20%; min-width: 250px">
    <el-select v-model="authorizeRoleIds" placeholder="请选择授权角色">
      <el-option v-for="item in roleList" :key="item.id" :label="item.name" :value="item.id"/>
    </el-select>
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
import {authStore} from '@/store/system'
import {User, Dept, Role, Post, Tenant} from '@/api/system'
import {ElTree, type FormRules} from 'element-plus'
import {useTablePage} from '@/composables/useTablePage'

const user = ref<User>(new User())
/**************************** 部门树形列表 ****************************/
const deptTreeRef = ref<InstanceType<typeof ElTree>>()
const deptTreeList = ref<Dept[]>([])
const deptTreeProps = ref({label: 'name', value: 'id', children: 'children'})
const deptKeywords = ref<string>('')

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
} = useTablePage<User>({
  pageList: User.pageList,
  deleted: User.deleted,
  query: {tenantId: '', nickname: '', account: '', status: '', deptId: ''},
  deleteMessage: '确认删除当前所选择的用户吗?',
  afterReset: (query) => {
    query.deptId = ''
    deptTreeRef.value?.setCheckedKeys([], false)
  }
})

const handleDeptTreeFilterNode = (value: any, data: any) => {
  if (!value) return true
  return data.name.includes(value) || data.tenantId?.includes(value)
}

const handleDeptTreeCheckChange = (data: Dept, checked: boolean) => {
  if (!checked && query.value.deptId !== data.id) return
  deptTreeRef.value?.setCheckedKeys(checked ? [data.id] : [], false)
  query.value.deptId = checked ? data.id : ''
  refresh()
}

watch(deptKeywords, (val) => {
  deptTreeRef.value?.filter(val)
})
/**************************** 部门树形列表 ****************************/

const tableColumns: TableColumn[] = [
  {prop: 'tenantId', label: '所属租户', slot: 'tenantId'},
  {prop: 'nickname', label: '用户昵称'},
  {prop: 'account', label: '用户账号'},
  {prop: 'deptId', label: '所属部门', minWidth: 130, showOverflowTooltip: true, slot: 'deptId'},
  {prop: 'phone', label: '手机号码'},
  {prop: 'status', label: '状态', slot: 'status'},
  {label: '操作', fixed: 'right', width: 250, align: 'center', slot: 'actions'}
]

const handleViewClick = async (data: User) => {
  user.value = await User.detail(data.id)
  detailsDialogVisible.value = true
}

const handleSaveClick = async (data?: User) => {
  if (!data) {
    data = new User() // 新增
  } else {
    data = await User.detail(data.id)
  }
  user.value = {
    ...data,
    roleId: data.roleId?.split(',')[0] || ''
  }
  saveDialogTitle.value = data.id ? '编辑' : '新增'
  saveDialogVisible.value = true
}

function handleDisabledSelectTable(row: User) {
  return row.isSuper != 1
}
/**************************** 表格列表 ****************************/
/**************************** 查看详情 ****************************/
const detailsDialogVisible = ref<boolean>(false)
/**************************** 查看详情 ****************************/

/**************************** 新增/编辑用户 ****************************/
const saveDialogTitle = ref<string>('')
const saveDialogVisible = ref<boolean>(false)
const saveDialogFormRules = ref<FormRules>({
  account: [
    {required: true, message: '请输入用户账号', trigger: 'blur'},
    {min: 4, max: 15, message: '长度范围应为4-15位字符', trigger: 'blur'}
  ],
  nickname: [
    {required: true, message: '请输入用户昵称', trigger: 'blur'},
    {min: 1, max: 20, message: '长度范围应为1-20位字符', trigger: 'blur'}
  ],
  email: [{type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur'}],
  phone: [{
    pattern: '^(1[3456789]\\d{9}|0\\d{2,3}-?\\d{5,8})$',
    message: '请输入正确的手机号码(座机)',
    trigger: 'blur'
  }],
  roleId: [{required: true, message: '请选择授权角色', trigger: ['blur', 'change']}]
})

const handleSaveSubmit = async () => {
  const {code, msg} = await User.save(user.value)
  if (code === 200) {
    ElMessage.success(msg)
    saveDialogVisible.value = false
    await refresh()
  }
}/**************************** 新增/编辑用户 ****************************/

/**************************** 授权用户角色 ****************************/
const authorizeRoleIds = ref<string>('')
const authorizeDialogVisible = ref<boolean>(false)

const handleAuthorizeClick = (data?: User) => {
  authorizeRoleIds.value = ''
  authorizeDialogVisible.value = true
  if (data) {
    ids.value = [data.id]
    authorizeRoleIds.value = data.roleId?.split(',')[0] || ''
  }
}

const handleAuthorizeDialogClick = async () => {
  const response = await User.authorizeRole([authorizeRoleIds.value], ids.value)
  if (response.code === 200) {
    ElMessage.success(response.msg)
    authorizeDialogVisible.value = false
    await refresh()
  }
}
/**************************** 授权用户角色 ****************************/

/**************************** API和初始化 ****************************/
const tenantList = ref<Tenant[]>([])
const postList = ref<Post[]>([])
const roleList = ref<Role[]>([])

const searchSchema = computed<SearchFormItem[]>(() => [
  {prop: 'tenantId', label: '所属租户', type: 'select', placeholder: '所属租户', clearable: true, options: tenantList.value.map(item => ({label: item.name, value: item.code}))},
  {prop: 'nickname', label: '用户昵称', type: 'input', placeholder: '请输入用户昵称'},
  {prop: 'account', label: '用户账号', type: 'input', placeholder: '请输入用户账号'},
  {prop: 'status', label: '状态', type: 'select', placeholder: '账号状态', clearable: true, options: statusOptions}
])

const detailItems: DetailItem[] = [
  {label: '所属租户', prop: 'tenantId', slot: 'tenantId'},
  {label: '用户账号', prop: 'account'},
  {label: '用户昵称', prop: 'nickname'},
  {label: '手机号码', prop: 'phone'},
  {label: '邮箱', prop: 'email'},
  {label: '性别', prop: 'gender', formatter: data => data.gender === 1 ? '男' : '女'},
  {label: '生日', prop: 'birthday'},
  {label: '所属部门', prop: 'deptId', slot: 'deptId'},
  {label: '在职岗位', prop: 'postId', slot: 'postId'},
  {label: '授权角色', prop: 'roleId', slot: 'roleId'},
  {label: '账号状态', prop: 'status', slot: 'status'},
  {label: '创建时间', prop: 'createTime'}
]
const formSchema = computed<FormField[]>(() => [
  {prop: 'tenantId', label: '所属租户', span: 12, slot: 'tenantId', show: () => authStore().isSuperAdmin()},
  {prop: 'account', label: '用户账号', span: 12, slot: 'account'},
  {prop: 'nickname', label: '用户昵称', span: 12},
  {prop: 'phone', label: '手机号码', span: 12},
  {prop: 'email', label: '邮箱', span: 12},
  {prop: 'gender', label: '性别', type: 'select', span: 12, placeholder: '请选择性别', componentProps: {clearable: true}, options: [{label: '男', value: 1}, {label: '女', value: 2}]},
  {prop: 'birthday', label: '生日', type: 'date', span: 12, placeholder: '请选择生日'},
  {prop: 'deptId', label: '所属部门', span: 12, slot: 'deptId'},
  {prop: 'postId', label: '在职岗位', type: 'select', span: 12, placeholder: '请选择在职岗位', options: postList.value.map(item => ({label: item.name, value: item.id}))},
  {prop: 'roleId', label: '授权角色', type: 'select', span: 12, placeholder: '请选择授权角色', options: roleList.value.map(item => ({label: item.name, value: item.id}))},
  {prop: 'status', label: '账号状态', type: 'radio', span: 12, options: statusOptions}
])

const init = async () => {
  const [tenants, deptTree, posts, roles]
      = await Promise.all([Tenant.list(), Dept.treeList(), Post.list(), Role.list()])
  tenantList.value = tenants
  deptTreeList.value = deptTree
  postList.value = posts
  roleList.value = roles
  await refresh()
}
init()
/**************************** API和初始化 ****************************/
</script>

<style scoped>
</style>
