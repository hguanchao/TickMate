<template>
  <el-dialog
      :model-value="visible"
      title="确认下单 · 游客信息"
      width="560px"
      :close-on-click-modal="false"
      @update:model-value="$emit('update:visible', $event)"
  >
    <el-alert
        :title="`按实名制要求，请填写 ${requiredCount} 位游客的真实信息（演示环境可使用虚构证件号）`"
        type="info"
        :closable="false"
        class="visitor-alert"
    />
    <el-form ref="formRef" :model="form" label-width="90px">
      <div v-for="(visitor, index) in form.visitors" :key="index">
        <el-form-item
            :label="`游客 ${index + 1} 姓名`"
            :prop="`visitors.${index}.name`"
            :rules="[{required: true, message: '请输入姓名', trigger: 'blur'}]"
        >
          <el-input v-model="visitor.name" placeholder="与证件一致的姓名"/>
        </el-form-item>
        <el-form-item
            label="身份证号"
            :prop="`visitors.${index}.idCardNo`"
            :rules="[{required: true, message: '请输入身份证号', trigger: 'blur'},
                     {pattern: /^(\d{15}|\d{17}[\dXx])$/, message: '身份证号格式不正确', trigger: 'blur'}]"
        >
          <el-input v-model="visitor.idCardNo" placeholder="18 位身份证号"/>
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="$emit('cancel')">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交订单</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import {ref} from 'vue'
import type {FormInstance} from 'element-plus'
import type {VisitorInput} from '@/api/tickmate'

const props = defineProps<{
  visible: boolean
  submitting: boolean
  requiredCount: number
  form: { visitors: VisitorInput[] }
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  cancel: []
  confirm: []
}>()

const formRef = ref<FormInstance>()

const submit = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().then(() => true).catch(() => false)
  if (valid) emit('confirm')
}

defineExpose({formRef})
</script>

<style scoped>
.visitor-alert {
  margin-bottom: 14px;
}
</style>
