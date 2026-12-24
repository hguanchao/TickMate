<template>
  <div class="main-container">
    <el-card shadow="never" class="toolbar-card">
      <el-row justify="space-between" align="middle">
        <span class="card-tip">
          政策文档发布后版本自增；点击「重建向量库」对全部已发布文档重新切片并向量化（pgvector），供对话购票 RAG 引用。
        </span>
        <div>
          <el-button type="warning" plain :loading="rebuilding" @click="rebuild">
            <template #icon>
              <el-icon>
                <i-lucide-database/>
              </el-icon>
            </template>
            重建向量库
          </el-button>
          <el-button type="primary" @click="openEditor()">
            <template #icon>
              <el-icon>
                <i-lucide-plus/>
              </el-icon>
            </template>
            发布文档
          </el-button>
        </div>
      </el-row>
    </el-card>

    <data-table :data="docs" :columns="columns" :selection="false" row-key="id">
      <template #title="scope">
        <el-link type="primary" @click="openEditor(scope.row)">{{ scope.row.title }}</el-link>
      </template>
      <template #version="scope">
        <el-tag size="small">v{{ scope.row.version }}</el-tag>
      </template>
      <template #status="scope">
        <status-tag :value="scope.row.status === 'PUBLISHED' ? 1 : 0" active-label="已发布" inactive-label="草稿"/>
      </template>
      <template #chunkCount="scope">{{ scope.row.chunkCount ?? '-' }}</template>
    </data-table>

    <el-dialog v-model="editorVisible" :title="editingId ? '编辑并重新发布' : '发布政策文档'" width="680px"
               :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="例如：黄山景区退改签政策" maxlength="100"/>
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <el-input v-model="form.content" type="textarea" :autosize="{minRows: 10, maxRows: 18}"
                    placeholder="粘贴政策全文，建议一次发布一篇完整文档"/>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type {FormInstance, FormRules} from 'element-plus'
import {Policy, type PolicyDocVO} from '@/api/tickmate'
import type {TableColumn} from '@/model'
import DataTable from '@/components/DataTable.vue'
import StatusTag from '@/components/StatusTag.vue'

const columns: TableColumn[] = [
  {prop: 'title', label: '文档标题', minWidth: 220, slot: 'title', showOverflowTooltip: true},
  {prop: 'version', label: '版本', width: 90, align: 'center', slot: 'version'},
  {prop: 'status', label: '状态', width: 100, align: 'center', slot: 'status'},
  {prop: 'chunkCount', label: '向量分片', width: 100, align: 'center', slot: 'chunkCount'},
  {prop: 'updateTime', label: '更新时间', width: 170},
  {prop: 'createTime', label: '创建时间', width: 170}
]

const docs = ref<PolicyDocVO[]>([])
const loading = ref(false)

const refresh = async () => {
  loading.value = true
  try {
    const response = await Policy.docs()
    docs.value = response.data || []
  } finally {
    loading.value = false
  }
}

const editorVisible = ref(false)
const submitting = ref(false)
const editingId = ref('')
const formRef = ref<FormInstance>()
const form = ref({title: '', content: ''})
const rules: FormRules = {
  title: [{required: true, message: '请输入文档标题', trigger: 'blur'}],
  content: [{required: true, message: '请输入文档正文', trigger: 'blur'}]
}

const openEditor = (doc?: PolicyDocVO) => {
  editingId.value = doc?.id || ''
  form.value = {title: doc?.title || '', content: doc?.content || ''}
  editorVisible.value = true
}

const submit = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const response = await Policy.upsert({
      id: editingId.value || undefined,
      title: form.value.title,
      content: form.value.content
    })
    ElMessage.success(`发布成功（v${response.data?.version}），已提交异步索引构建`)
    editorVisible.value = false
    await refresh()
  } catch {
    // 统一提示
  } finally {
    submitting.value = false
  }
}

const rebuilding = ref(false)
const rebuild = async () => {
  await ElMessageBox.confirm('将提交一份新的政策索引构建任务，完成后自动切换，期间线上检索继续使用当前版本。继续？', '重建向量库', {type: 'warning'})
  rebuilding.value = true
  try {
    await Policy.rebuild()
    ElMessage.success('已提交向量库重建任务，新版本完成后自动生效')
    await refresh()
  } catch {
    // 统一提示
  } finally {
    rebuilding.value = false
  }
}

onMounted(() => {
  refresh()
})
</script>

<style scoped>
.toolbar-card {
  margin-bottom: 12px;
}

.card-tip {
  font-size: 13px;
  color: #64748b;
}
</style>
